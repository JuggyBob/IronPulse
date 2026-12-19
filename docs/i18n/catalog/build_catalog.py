# -*- coding: utf-8 -*-
"""Build the canonical English UI string catalog for IronPulse i18n.

Reads docs/i18n/audit/ui-strings.csv, deduplicates by (English source text,
semantic context), classifies each entry, assigns a feature resource file and
writes the four catalog deliverables. No app source is modified.
"""
import csv
import collections
import json
import os
import re

from catalog_lib import (
    load_rows, parse_source_expression, normalize_for_dedupe,
    placeholder_tokens, english_preview,
)

OUT_DIR = os.path.dirname(os.path.abspath(__file__))

# ---------------------------------------------------------------------------
# Rule helpers
# ---------------------------------------------------------------------------

# Short, genuinely feature-agnostic UI tokens that should be owned by common.
COMMON_TEXTS = {
    "cancel", "ok", "okay", "save", "delete", "close", "done", "continue",
    "yes", "no", "retry", "edit", "add", "remove", "back", "start", "open",
    "workout", "workouts", "exercises", "exercise", "settings", "home",
    "plan", "progress", "profile", "ai coach", "name", "age", "height",
    "weight", "date", "time", "reps", "sets", "kg", "lb", "rest", "complete",
    "completed", "loading", "error", "unknown", "none", "apply", "reset",
}

# Values that are stored/serialized as-is and must stay in English.
IDENTIFIER_RE = re.compile(r"^[a-z0-9][a-z0-9_.\-]*$")
ENUM_NAME_RE = re.compile(r"^[A-Z][A-Z0-9_]*$")

PROMPT_MARKERS = (
    "you are", "tool protocol", "request format", "reply with", "as json",
    "must strictly", '"category":', '"weekday":', "<tool", "no prose",
    "use them only when", "answer general", "generate a routine", "system prompt",
    "the tools below", "only when no catalog", "do not insert", " ironpulse ai ",
)
LOG_MARKERS = ("log.d(", "log.e(", "log.w(", "log.i(", "timber.", "exception(",
               "print(", "println(")
QUERY_MARKERS = ("select ", "pragma ", "insert ", "update ", "delete from",
                 "create table", "alter table", "drop table", "with ")


def note_cat(r):
    return r["notes"].split("|")[0].strip()


def note_detail(r):
    parts = r["notes"].split("|")
    return parts[1].strip() if len(parts) > 1 else ""


def is_fragment(r):
    return note_cat(r) == "concatenation fragment"


def is_ai_file(f):
    return f.startswith("data/ai/") or f in ("ui/screens/AiCoachScreen.kt",)


def is_log_or_query(r, text):
    low = text.lower()
    src = r["source_expression"].lower()
    if r["file"].startswith("data/dao/") and low.startswith(QUERY_MARKERS):
        return True, "SQL query (Room @Query)"
    if low.startswith(QUERY_MARKERS) and "@query" in src:
        return True, "SQL query (Room @Query)"
    if any(m in low for m in LOG_MARKERS) or "logger" in r["notes"].lower():
        return True, "Internal log / diagnostic message"
    return False, ""


def is_prompt(r, text):
    low = text.lower()
    if note_cat(r) in ("ai_prompt_or_long_literal", "ai_prompt_not_displayed",
                       "ai_prompt_or_instruction"):
        return True
    if is_ai_file(r["file"]) and note_cat(r) not in (
            "parameter message =", "user-readable update/install error (surfaced in dialog)",
            "notification text", "notification channel name / default timer name"):
        # Default rule for the data/ai layer: model/tool/protocol text is stable.
        if r["kind"] in ("text", "borderline", "template", "array", "subtitle",
                          "display_data", "message", "label"):
            if any(m in low for m in PROMPT_MARKERS) or len(text) > 60 or r["kind"] == "borderline":
                return True
    if any(m in low for m in PROMPT_MARKERS) and len(text) > 30:
        return True
    return False


def looks_like_identifier(r, text):
    if not IDENTIFIER_RE.match(text):
        return False
    # IDs typically carry a separator or are model/provider/tool codes.
    if any(ch in text for ch in ("_", ".", "-")):
        return True
    if r["file"].startswith("data/") and note_cat(r) in (
            "val/var display string", "enum/data display constructor",
            "display name/description pair"):
        # e.g. OPENROUTER("openrouter", "OpenRouter") -> first arg is the id.
        detail = note_detail(r)
        if re.search(r'\(\s*"%s"\s*,\s*"' % re.escape(text), detail):
            return True
    return False


def classify(r, text):
    """Return (kind, context_key, context_desc, extra_notes[])."""
    cat = note_cat(r)
    detail = note_detail(r)
    f = r["file"]
    low = text.lower()
    extra = []

    # 1. Accessibility first (screen-reader text is user-facing but its own kind).
    if cat in ("accessibility", "accessibility (context on adjacent line)"):
        return "accessibility", "a11y", "Accessibility content description", extra

    # 2. SQL / logs / diagnostics.
    flag, ctx = is_log_or_query(r, text)
    if flag:
        return "non_translatable", "sql_log", ctx, extra

    # 3. AI prompts, tool schemas, protocol constants.
    if is_prompt(r, text):
        extra.append("AI_MODEL_STABLE")
        return "non_translatable", "ai_protocol", "AI prompt / protocol constant (not displayed)", extra

    # 4. Notifications.
    if cat in ("notification text", "notification channel name / default timer name") or r["kind"] == "notification":
        if "channel" in cat:
            extra.append("NOTIFICATION_CHANNEL_IMMUTABLE")
        return "user_facing", "notification", "Notification text / channel name", extra

    # 5. Internal ids, enum keys, model/tool codes, stored values.
    if looks_like_identifier(r, text):
        return "non_translatable", "internal_id", "Internal identifier / enum / serialization key", extra
    if ENUM_NAME_RE.match(text) and f.startswith("data/"):
        return "non_translatable", "internal_id", "Enum constant name", extra

    # Fitness-level values stored in preferences/entities (not displayed labels).
    if text in ("Beginner", "Intermediate", "Advanced") and (
            f.startswith("data/preferences/") or f in ("data/model/Entities.kt",)):
        extra.append("STORED_VALUE_STABLE")
        return "non_translatable", "stored_value", "Persisted data value (keep stable)", extra

    # 6. Internal exception / error messages in data layer (never shown to user).
    if f.startswith("data/") and cat == "borderline" and (
            "exception" in r["source_expression"].lower() or "invalid(" in r["source_expression"].lower()
            or "throw " in r["source_expression"].lower()):
        return "non_translatable", "internal_error", "Internal error / validation message", extra

    # 7. Widget internal errors vs widget display text.
    if cat == "widget-related literal" or r["kind"] == "widget":
        src = r["source_expression"].lower()
        if "throw " in src or "backupexception" in src or "invalid(" in src:
            return "non_translatable", "internal_error", "Internal error / validation message", extra
        extra.append("WIDGET_9SP")
        return "user_facing", "widget_display", "Widget display text", extra

    # 8. Export headers / data-layer labels.
    if cat == "export header/label (user-visible in export)":
        return "data_label", "export_header", "Export column header / label", extra
    if f.startswith("data/export/"):
        return "data_label", "export_header", "Export column header / label", extra

    # 9. Weekday / month data labels.
    weekdays = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"}
    if text in weekdays:
        return "data_label", "weekday", "Weekday name data label", extra

    # 10. Exercise/category/muscle/equipment/unit data labels.
    data_label_cats = (
        "enum/data display constructor", "display name/description pair",
        "val/var display string", "local val/var display string",
        "display-looking literal in data model", "display-looking literal in data layer",
    )
    if f.startswith("data/model/") and (cat in data_label_cats or r["kind"] == "display_data"):
        ctx = "exercise_data" if any(k in f for k in ("Exercise", "Muscle", "Entities", "Weekday")) else "plan_data"
        return "data_label", ctx, "Exercise / category / equipment / unit data label" if ctx == "exercise_data" else "Plan / routine data label", extra
    if f.startswith("data/") and cat in data_label_cats:
        return "data_label", "data_generic", "Data model display label", extra

    # 11. Dynamic / formatted UI text.
    if r["kind"] == "template" or cat in ("interpolated string", "concatenation fragment"):
        # Already handled AI/SQL above; remaining interpolation is user-facing.
        extra.append("PLACEHOLDER_ORDER")
        return "dynamic", "dynamic_ui", "Dynamic formatted message (user-facing)", extra

    # 12. Ordinary user-facing UI text.
    if cat in ("parameter placeholder =",) or r["kind"] == "hint":
        return "user_facing", "ui_hint", "Input hint / placeholder", extra
    if r["kind"] == "title" or cat == "parameter title =":
        return "user_facing", "ui_title", "Dialog / screen title", extra
    if r["kind"] == "message" or cat in ("parameter message =", "user-readable update/install error (surfaced in dialog)"):
        return "user_facing", "ui_message", "User-facing message / status / error", extra
    if r["kind"] == "subtitle" or cat == "parameter subtitle =":
        return "user_facing", "ui_subtitle", "Descriptive subtitle", extra
    if r["kind"] == "label" or cat in ("parameter label =", "composable helper literal"):
        return "user_facing", "ui_label", "Field / section label", extra
    if r["kind"] == "array":
        return "user_facing", "ui_list", "List item / array label", extra
    if r["kind"] in ("text", "display_data") or cat in ("parameter text =", "parameter actionLabel =",
            "parameter detail =", "parameter body =", "parameter value =",
            "display-looking literal in UI source", "Text() composable",
            "Text() composable (literal on own line)"):
        return "user_facing", "ui_button", "Button / action / inline UI text", extra

    return "needs_review", "review", "Ambiguous — manual review required", extra


def feature_for(r, kind, context_key, norm):
    f = r["file"]
    low = norm.lower()
    # Generic shared tokens belong to common regardless of owning screen.
    if low in COMMON_TEXTS and context_key in ("ui_button", "ui_message", "ui_hint", "ui_title", "a11y"):
        return "strings_common.xml"
    if context_key in ("sql_log", "internal_id", "internal_error", "stored_value", "ai_protocol"):
        if is_ai_file(f) or f.startswith("data/ai/"):
            return "strings_ai.xml"
        if f.startswith("data/backup/"):
            return "strings_common.xml"
        if f.startswith("data/export/"):
            return "strings_common.xml"
        if f.startswith("data/dao/") or f.startswith("data/db/"):
            return "strings_common.xml"
        return "strings_common.xml"
    if f.startswith("widget/") or context_key == "widget_display":
        return "strings_widgets.xml"
    if is_ai_file(f) or f.startswith("data/ai/"):
        return "strings_ai.xml"
    if "OnboardingScreen" in f:
        return "strings_onboarding.xml"
    if "ProfileScreen" in f or "AthleteProfileCard" in f or context_key == "stored_value":
        return "strings_profile.xml"
    if "SettingsScreen" in f or "WidgetAppearanceScreen" in f or f.startswith("data/preferences/") or f.startswith("data/api/"):
        return "strings_settings.xml"
    if "HomeScreen" in f or "HomeComponents" in f or "HomeWidgetCards" in f or "HomeWidget" in f:
        return "strings_home.xml"
    if ("PlanScreen" in f or "CreateRoutineScreen" in f or "RoutineComponents" in f
            or "DayDropdown" in f or "PromptWorkoutRoutineDialog" in f
            or f in ("data/model/PlanTemplates.kt", "data/model/PredefinedRoutines.kt",
                     "data/model/RoutineModels.kt")):
        return "strings_plan.xml"
    if ("ProgressScreen" in f or "ProgressWeightSection" in f or "WorkoutHistoryComponents" in f
            or "History" in f):
        return "strings_progress.xml"
    if ("LogWorkoutScreen" in f or "RoutineWorkoutScreen" in f or "UnstructuredWorkoutDialog" in f
            or "ExerciseEditorDialog" in f or "CustomExerciseComponents" in f
            or "RestTimerComponents" in f or "RestTimerReceiver" in f
            or "ActiveWorkoutInterface" in f or f.startswith("data/model/")):
        return "strings_workout.xml"
    return "strings_common.xml"


# ---------------------------------------------------------------------------
# Reserved files/owners (decided by the orchestrator). These are excluded from
# the general extraction agent groups; the catalog itself is left intact.
# ---------------------------------------------------------------------------
RESERVED_RESERVED_FEATURES = {
    "strings_about.xml", "strings_widgets.xml", "strings_notifications.xml",
    "strings_ai.xml",
}


def reserved_owner(file):
    """Return (owner_label, status) when a Kotlin file is reserved, else None."""
    base = file.rsplit("/", 1)[-1]
    if base in ("AboutDialog.kt", "AppVersionFooter.kt"):
        return "RES-01 Pilot", "done"
    if base in ("MainActivity.kt", "SettingsScreen.kt", "MainViewModel.kt",
                "UserPreferencesRepos.kt", "UserPreferencesRepository.kt",
                "BackupPreferencesStore.kt"):
        return "RES-02 Locale core", "in progress"
    if file.startswith("widget/") or base == "RestTimerReceiver.kt" or "RestTimerReceiver" in base:
        return "RES-03 Widget / notifications", "in progress"
    if base in ("Entities.kt", "AppDatabase.kt", "Daos.kt", "ExerciseTranslation.kt"):
        return "RES-04 Exercise data layer", "in progress"
    if base in ("AiCoachScreen.kt", "AiFeedbackComponents.kt"):
        return "RES-05 AI workstream", "separate"
    return None


PREFIX = {
    "strings_home.xml": "home", "strings_plan.xml": "plan",
    "strings_workout.xml": "workout", "strings_progress.xml": "progress",
    "strings_settings.xml": "settings", "strings_ai.xml": "ai",
    "strings_common.xml": "common", "strings_widgets.xml": "widgets",
    "strings_onboarding.xml": "onboarding", "strings_profile.xml": "profile",
}
KIND_SUFFIX = {
    "user_facing": "", "accessibility": "a11y", "data_label": "data",
    "non_translatable": "raw", "dynamic": "fmt", "needs_review": "review",
}


def slug(text, maxlen=52):
    s = re.sub(r"[^0-9a-zA-Z]+", "_", text).strip("_").lower()
    if not s:
        s = "text"
    if len(s) > maxlen:
        s = s[:maxlen].rstrip("_")
    return s


def length_risk(kind, text, feature_file, ctx, extra):
    if kind not in ("user_facing", "accessibility", "data_label", "dynamic"):
        return False
    t = text.replace("\\n", " ")
    if len(t) >= 26:
        return True
    if len(t) >= 6 and t.isupper():
        return True
    if feature_file == "strings_widgets.xml" or "WIDGET_9SP" in extra:
        return True
    if ctx in ("ui_button", "ui_title", "ui_hint") and len(t) >= 18:
        return True
    return False


# ---------------------------------------------------------------------------
# Build entries
# ---------------------------------------------------------------------------

def build():
    rows = load_rows()
    occs = []
    for r in rows:
        text, triple, quoted = parse_source_expression(r["source_expression"])
        norm = normalize_for_dedupe(text)
        kind, ctx_key, ctx_desc, extra = classify(r, text)
        feature = feature_for(r, kind, ctx_key, norm)
        toks = placeholder_tokens(text)
        occs.append({
            "file": r["file"], "line": int(r["line"]), "text": text,
            "norm": norm, "kind": kind, "ctx_key": ctx_key,
            "ctx_desc": ctx_desc, "extra": extra, "feature": feature,
            "tokens": toks, "note_cat": note_cat(r), "audit_kind": r["kind"],
            "fragment": is_fragment(r),
        })

    buckets = collections.defaultdict(list)
    for o in occs:
        buckets[(o["norm"], o["kind"], o["ctx_key"])].append(o)

    entries = []
    for (norm, kind, ctx_key), group in buckets.items():
        # Representative: prefer a complete (non-fragment), longest literal.
        rep = sorted(group, key=lambda o: (o["fragment"], -len(o["text"]), o["file"], o["line"]))[0]
        feat_counts = collections.Counter(o["feature"] for o in group)
        feature = feat_counts.most_common(1)[0][0]
        extra = sorted({e for o in group for e in o["extra"]})
        toks = []
        seen = set()
        for o in group:
            for t in o["tokens"]:
                k = (t[0], t[1])
                if k not in seen:
                    seen.add(k); toks.append(t)
        notes = sorted({o["note_cat"] for o in group if o["note_cat"]})
        risk = length_risk(kind, rep["text"], feature, ctx_key, extra)
        base = PREFIX[feature] + "_" + slug(norm)
        suffix = KIND_SUFFIX[kind]
        if suffix:
            base += "_" + suffix
        entries.append({
            "norm": norm,
            "kind": kind, "context_key": ctx_key, "context": rep["ctx_desc"],
            "feature_file": feature, "sort_text": rep["text"],
            "entry": {
                "key": base,
                "en": rep["text"],
                "context": rep["ctx_desc"],
                "kind": kind,
                "placeholders": [{"type": t[0], "token": t[1]} for t in toks],
                "feature_file": feature,
                "source_occurrences": sorted({"%s:%d" % (o["file"], o["line"]) for o in group}),
                "max_length_risk_de_fr": risk,
                "notes": notes + extra + (["MAX_LENGTH_RISK_DE_FR"] if risk else []),
            },
        })

    # Ensure key uniqueness by appending numeric suffixes (deterministic order).
    entries.sort(key=lambda e: (e["feature_file"], e["entry"]["key"], e["norm"]))
    used = collections.Counter()
    for e in entries:
        key = e["entry"]["key"]
        used[key] += 1
        if used[key] > 1:
            e["entry"]["key"] = "%s_%d" % (key, used[key])
    return rows, occs, entries


# ---------------------------------------------------------------------------
# Output writers
# ---------------------------------------------------------------------------

def write_json(entries):
    data = [e["entry"] for e in entries]
    path = os.path.join(OUT_DIR, "ui-catalog.json")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(data, fh, ensure_ascii=False, indent=2)
        fh.write("\n")
    return path


def write_csv(entries):
    path = os.path.join(OUT_DIR, "ui-catalog.csv")
    cols = ["key", "en", "context", "kind", "placeholders", "feature_file",
            "source_occurrences", "max_length_risk_de_fr", "notes"]
    with open(path, "w", encoding="utf-8", newline="") as fh:
        w = csv.writer(fh)
        w.writerow(cols)
        for e in entries:
            d = e["entry"]
            w.writerow([
                d["key"], d["en"], d["context"], d["kind"],
                "; ".join("%s:%s" % (p["type"], p["token"]) for p in d["placeholders"]),
                d["feature_file"], " | ".join(d["source_occurrences"]),
                "true" if d["max_length_risk_de_fr"] else "false",
                " | ".join(d["notes"]),
            ])
    return path


def write_summary(rows, occs, entries):
    kind_counts = collections.Counter(e["kind"] for e in entries)
    file_counts = collections.Counter(e["feature_file"] for e in entries)
    ctx_counts = collections.Counter(e["context_key"] for e in entries)
    dup = len(rows) - len({(o["norm"], o["kind"], o["ctx_key"]) for o in occs})
    kotlin_files = sorted({o["file"] for o in occs})
    long_risk = sum(1 for e in entries if e["entry"]["max_length_risk_de_fr"])
    dynamic_list = [e["entry"] for e in entries if e["kind"] in ("dynamic", "non_translatable")]

    lines = []
    a = lines.append
    a("# IronPulse UI String Catalog — Summary")
    a("")
    a("Generated from `docs/i18n/audit/ui-strings.csv` (the canonical audit of hardcoded UI text).")
    a("This catalog is the extraction/translation source of truth. No app source was modified and")
    a("no string was translated; English source text is preserved verbatim, including placeholders.")
    a("")
    a("## 1. Headline counts")
    a("")
    a("| Metric | Count |")
    a("| --- | --- |")
    a("| CSV occurrences parsed | %d |" % len(rows))
    a("| Unique entries after dedupe (text + semantic context) | **%d** |" % len(entries))
    a("| Duplicate occurrences collapsed | %d |" % dup)
    a("| Distinct Kotlin files referenced | %d |" % len(kotlin_files))
    a("| Entries flagged DE/FR max-length risk | %d |" % long_risk)
    a("")
    a("> Note: the mission brief quoted ~4,261 rows; a strict CSV parse of the current file yields "
      "%d data rows because some audit rows span multiple physical lines. All figures below use "
      "the parsed rows." % len(rows))
    a("")
    a("## 2. Counts by kind")
    a("")
    a("| Kind | Entries | Meaning |")
    a("| --- | --- | --- |")
    meanings = {
        "user_facing": "Visible UI chrome: buttons, titles, messages, hints, inline text",
        "accessibility": "Screen-reader content descriptions",
        "data_label": "Exercise/category/weekday/export labels shown to users but owned as data",
        "dynamic": "Interpolated/formatted messages; must retain placeholder order",
        "non_translatable": "IDs, enum/serialization keys, SQL, logs, AI/protocol constants, stored values",
        "needs_review": "Ambiguous context requiring a human decision before extraction",
    }
    for k in ("user_facing", "accessibility", "data_label", "dynamic", "non_translatable", "needs_review"):
        a("| `%s` | %d | %s |" % (k, kind_counts.get(k, 0), meanings[k]))
    a("")
    a("## 3. Counts by feature resource file")
    a("")
    a("| File | Entries | Owner area |")
    a("| --- | --- | --- |")
    owners = {
        "strings_home.xml": "Home dashboard + home widget cards",
        "strings_plan.xml": "Plan / routine creation / day schedule",
        "strings_workout.xml": "Log workout, active workout, exercise editor, rest timer, exercise data labels",
        "strings_progress.xml": "Progress / history / weigh-ins",
        "strings_settings.xml": "Settings, appearance, API/provider setup, preferences",
        "strings_ai.xml": "AI coach UI and AI prompt/protocol constants",
        "strings_common.xml": "Shared tokens, dialogs in MainActivity, generic data-layer errors",
        "strings_widgets.xml": "Home-screen widget display text",
        "strings_onboarding.xml": "Onboarding flow",
        "strings_profile.xml": "Profile screen and athlete profile card",
    }
    for f in sorted(file_counts):
        a("| `app/src/main/res/values/%s` | %d | %s |" % (f, file_counts[f], owners.get(f, "")))
    a("")
    a("## 4. Occurrence contexts")
    a("")
    a("| Semantic context | Entries |")
    a("| --- | --- |")
    for c, n in ctx_counts.most_common():
        a("| `%s` | %d |" % (c, n))
    a("")
    a("## 5. Key naming convention")
    a("")
    a("`<feature>_<english_slug>[_<kind_suffix>]` — lower_snake_case, ≤ 52-char slug, "
      "kind suffix `a11y` / `data` / `fmt` / `raw` / `review` added for non-default kinds. "
      "Numeric suffix `_2`, `_3` resolves any remaining collision. Each key is owned by exactly "
      "one `strings_*.xml` file in the table above; do not create a monolithic `strings.xml`.")
    a("")
    a("## 6. Borderline decisions (manual review)")
    a("")
    a("| English text | Decision | Rationale |")
    a("| --- | --- | --- |")
    borderline = [
        ("Back", "3 keys: `common_back_a11y` (accessibility), `workout_back_data` (body-part category), "
                 "`ai_back_raw` (AI prompt category example)", "Identical text in three unrelated semantic contexts."),
        ("Set", "1 key: `common_set_data` (export column header, noun)", "No verb usage as a standalone UI literal was found."),
        ("Rest", "2 keys: `common_rest_data` (export column header) and `common_rest` (rest-day label / legend)",
         "Noun column header vs user-facing rest-day status."),
        ("Start", "1 shared key, owned by `strings_common.xml`", "Identical button label across 5 screens; same semantic context."),
        ("Beginner / Intermediate / Advanced", "2 groups: user-facing `*_data` labels and non-translatable stored values",
         "Values are persisted as English keys; only the displayed labels are localized."),
        ("Weekday names", "data labels, shared across plan/settings/AI; AI prompt examples marked `raw`",
         "Same words are both UI labels and stable protocol examples."),
        ("Notification channel name", "user_facing with `NOTIFICATION_CHANNEL_IMMUTABLE` note",
         "Android channel names cannot be renamed after creation; locale-aware channel ids needed."),
        ("`YOUR WEEK`, `WORKOUT STREAK`, `WEIGHT`, `HEIGHT`", "user_facing with `MAX_LENGTH_RISK_DE_FR`",
         "All-caps 9sp widget text; German/French expansion and case-less scripts will clip."),
    ]
    for a1, b1, c1 in borderline:
        a("| `%s` | %s | %s |" % (a1, b1, c1))
    a("")
    a("## 7. Strings that must remain dynamic or untranslated")
    a("")
    a("The full machine-readable list is in `ui-catalog.json` / `ui-catalog.csv` filtered by "
      "`kind = dynamic | non_translatable`. Representative categories:")
    a("")
    a("- **Non-translatable IDs / keys:** model ids (`gemini-3.5-flash-lite`), provider ids (`openrouter`), "
      "route ids (`log_workout`, `nav_*`), enum constants, tool error codes (`unknown_tool`, `permission_denied`), "
      "API key/token strings.")
    a("- **SQL / persistence:** every `data/dao/` `@Query` literal, PRAGMA/SELECT/INSERT statements.")
    a("- **AI protocol:** system prompts, `IRONPULSE TOOL PROTOCOL`, `REQUEST FORMAT`, tool JSON schemas, "
      "tool descriptions and category/weekday examples embedded in prompts — these must stay in a fixed "
      "language for the model and are marked `AI_MODEL_STABLE`.")
    a("- **Logs / internal diagnostics:** `data/backup/` validation exceptions, checksum/update API errors "
      "that are never surfaced as UI text.")
    a("- **Stored values:** fitness-level and other preference defaults (`Beginner`, `Intermediate`, `Advanced`) "
      "marked `STORED_VALUE_STABLE`.")
    a("- **Dynamic:** every interpolated or concatenated user-facing message (e.g. `Best: ${n} workout days`, "
      "`Today: %1$s`, `Hello $name!`, `\"$count ex\"`) with `PLACEHOLDER_ORDER` note — implement as formatted "
      "resources / plurals, preserving token order per locale.")
    a("")
    a("Total dynamic: **%d**; non-translatable: **%d**." %
      (kind_counts.get("dynamic", 0), kind_counts.get("non_translatable", 0)))
    a("")
    a("## 8. Kotlin-file → extraction-workstream map")
    a("")
    a("Each Kotlin file maps to exactly one extraction workstream (feature file owner). Files with mixed "
      "content follow the dominant UI area; data-layer files are grouped with the feature whose data they "
      "describe. This map is the dependency input for `EXTRACTION_OWNERSHIP.md`.")
    a("")
    a("| Kotlin file (audit path) | Occurrences | Owning workstream | Status |")
    a("| --- | --- | --- | --- |")
    file_occ = collections.Counter(o["file"] for o in occs)
    file_to_ws = {}
    for o in occs:
        file_to_ws.setdefault(o["file"], collections.Counter())[o["feature"]] += 1
    for f in sorted(kotlin_files):
        reserved = reserved_owner(f)
        if reserved:
            ws, status = reserved
        else:
            ws, status = file_to_ws[f].most_common(1)[0][0], "general extraction"
        a("| `%s` | %d | %s | %s |" % (f, file_occ[f], ws, status))
    a("")
    a("## 9. Placeholder & risk reporting")
    a("")
    tok_counts = collections.Counter()
    for e in entries:
        for p in e["entry"]["placeholders"]:
            tok_counts[p["type"]] += 1
    a("| Token type | Entries containing |")
    a("| --- | --- |")
    for t, n in tok_counts.most_common():
        a("| `%s` | %d |" % (t, n))
    a("")
    a("Emoji present: %d entries; `\\n` escapes: %d entries." %
      (sum(1 for e in entries if any(p["type"] == "emoji" for p in e["entry"]["placeholders"])),
       sum(1 for e in entries if any(p["token"] == "\\n" for p in e["entry"]["placeholders"]))))
    a("")
    path = os.path.join(OUT_DIR, "ui-catalog-summary.md")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines) + "\n")
    return path


def write_ownership(entries, occs):
    """Reserved owners are fixed by the orchestrator; general agents get the rest."""
    # --- Reserved (do NOT assign to general extraction agents) -----------------
    reserved = [
        ("RES-01 Pilot", "done",
         ["AboutDialog.kt", "AppVersionFooter.kt", "app/src/main/res/values/strings_about.xml"],
         "Pilot extraction is complete; do not reassign."),
        ("RES-02 Locale core", "in progress",
         ["MainActivity.kt", "SettingsScreen.kt (language block)", "MainViewModel.kt (language state)",
          "UserPreferencesRepos.kt", "BackupPreferencesStore.kt", "app/build.gradle.kts",
          "AndroidManifest.xml"],
         "Owns language selector, locale persistence and build/manifest locale config. "
          "Non-language strings in these files stay with this owner (one writer per file)."),
        ("RES-03 Widget / notifications", "in progress",
         ["widget/** (all Kotlin widget sources)", "util/RestTimerReceiver.kt",
          "widget XML layouts/providers", "app/src/main/res/values/strings_widgets.xml",
          "app/src/main/res/values/strings_notifications.xml"],
         "Widget + notification workstream, including notification channel names/immutability."),
        ("RES-04 Exercise data layer", "in progress",
         ["data/model/Entities.kt", "data/db/AppDatabase.kt", "data/dao/Daos.kt",
          "ExerciseTranslation.kt"],
         "Exercise DB localization and migrations."),
        ("RES-05 AI workstream", "separate",
         ["AiCoachScreen.kt", "AiFeedbackComponents.kt", "app/src/main/res/values/strings_ai.xml"],
         "AI coach UI and prompts; prompt/protocol entries are non_translatable and must stay stable."),
    ]
    # --- General extraction groups (6-8) --------------------------------------
    general = {
        "GX-01 Home": ["strings_home.xml"],
        "GX-02 Plan & routines": ["strings_plan.xml"],
        "GX-03 Workout & exercise UI": ["strings_workout.xml"],
        "GX-04 Progress & history": ["strings_progress.xml"],
        "GX-05 Settings": ["strings_settings.xml"],
        "GX-06 Profile": ["strings_profile.xml"],
        "GX-07 Onboarding": ["strings_onboarding.xml"],
        "GX-08 Common / data-layer messages": ["strings_common.xml"],
    }
    file_to_ws = {}
    for o in occs:
        file_to_ws.setdefault(o["file"], collections.Counter())[o["feature"]] += 1
    general_files = collections.defaultdict(list)
    reserved_files = []
    for f in sorted(file_to_ws):
        if reserved_owner(f):
            reserved_files.append(f)
            continue
        ws_feat = file_to_ws[f].most_common(1)[0][0]
        for name, feats in general.items():
            if ws_feat in feats:
                general_files[name].append(f)
                break

    lines = []
    a = lines.append
    a("# Extraction Ownership — reserved workstreams + general agent split")
    a("")
    a("One writer per file at any time. Files and feature resource files marked **reserved** below "
      "are owned by the named specialist workstream and are **excluded** from the general extraction "
      "agents. The canonical key set is frozen in `ui-catalog.json`; no agent renames a key. "
      "The catalog itself is unchanged by these ownership decisions.")
    a("")
    a("## 1. Reserved — do not assign to general extraction agents")
    a("")
    a("| Owner | Status | Reserved files / feature resource files | Notes |")
    a("| --- | --- | --- | --- |")
    for owner, status, files, note in reserved:
        a("| **%s** | %s | %s | %s |" % (
            owner, status, ", ".join("`%s`" % x for x in files), note))
    a("")
    a("Consequence for the catalog: entries whose `feature_file` is `strings_about.xml`, "
      "`strings_widgets.xml`, `strings_notifications.xml` or `strings_ai.xml` are handled by their "
      "reserved workstream, not by a general agent. Reserved Kotlin files (`MainActivity.kt`, "
      "`SettingsScreen.kt`, `MainViewModel.kt`, `data/dao/Daos.kt`, `data/model/Entities.kt`, "
      "`widget/*`, `util/RestTimerReceiver.kt`, `AiCoachScreen.kt`, `AiFeedbackComponents.kt`, "
      "etc.) are likewise out of scope for the general groups. Coordination rule: a general agent "
      "that needs a shared key (e.g. in `strings_common.xml` or `strings_settings.xml`) requests it; "
      "the owning general agent or reserved workstream adds it — they never edit the same file.")
    a("")
    a("Reserved Kotlin files present in the audit (%d): %s" %
      (len(reserved_files), ", ".join("`%s`" % f for f in reserved_files)))
    a("")
    a("## 2. General extraction agents (8 groups)")
    a("")
    for name, feats in general.items():
        a("### %s" % name)
        a("")
        a("- Owns resource file(s): %s" % ", ".join(
            "`app/src/main/res/values/%s`" % f for f in feats))
        a("- Owns Kotlin files (%d):" % len(general_files[name]))
        for f in general_files[name]:
            a("  - `%s`" % f)
        if not general_files[name]:
            a("  - _(no files in current audit; resource file still reserved for this owner)_")
        a("")
    a("## 3. Dependency / conflict map")
    a("")
    a("| Resource file | Sole owner | Reserved? | Depends on |")
    a("| --- | --- | --- | --- |")
    owner_of = {}
    for name, feats in general.items():
        for f in feats:
            owner_of[f] = name
    dep = dict(owner_of)
    dep.update({
        "strings_about.xml": "RES-01 Pilot",
        "strings_widgets.xml": "RES-03 Widget / notifications",
        "strings_notifications.xml": "RES-03 Widget / notifications",
        "strings_ai.xml": "RES-05 AI workstream",
    })
    for f in sorted(dep):
        a("| `app/src/main/res/values/%s` | %s | %s | Catalog key freeze (`ui-catalog.json`) |" % (
            f, dep[f], "yes" if f in RESERVED_RESERVED_FEATURES else "no"))
    a("")
    a("**Files that must be owned by exactly one agent (no concurrent writers):**")
    a("")
    a("- `app/src/main/res/values/strings.xml` — no agent; legacy 17 keys untouched pending an "
      "orchestrated migration. Do not create a new monolithic `strings.xml`.")
    a("- `app/src/main/res/values/strings_common.xml` — GX-08 only; all other agents request keys.")
    a("- `app/src/main/res/values/strings_settings.xml` — GX-05 only; language-block keys inside "
      "`SettingsScreen.kt` come from RES-02 via request, not by editing the file.")
    a("- `app/src/main/res/values/strings_widgets.xml`, `strings_notifications.xml` — RES-03 only.")
    a("- `app/src/main/res/values/strings_ai.xml` — RES-05 only; AI protocol text stays `non_translatable`.")
    a("- `app/src/main/res/values/strings_about.xml` — RES-01 only (done).")
    a("- Widget XML / `widget/*` / `util/RestTimerReceiver.kt` — RES-03 only.")
    a("- `data/dao/Daos.kt`, `data/model/Entities.kt`, `data/db/AppDatabase.kt`, `ExerciseTranslation.kt` "
      "— RES-04 only.")
    a("- `app/build.gradle.kts`, `AndroidManifest.xml` — RES-02 only.")
    a("")
    a("## 4. Recommended execution order")
    a("")
    a("1. Freeze `ui-catalog.json` keys (catalog architect) — no agent renames a key.")
    a("2. RES-01 (done), RES-02 / RES-03 / RES-04 / RES-05 continue in their reserved lanes; "
      "their keys are treated as stable inputs to the general agents.")
    a("3. GX-08 Common + GX-07 Onboarding first among general agents (shared tokens).")
    a("4. GX-01 Home, GX-05 Settings, GX-06 Profile next.")
    a("5. GX-02 Plan, GX-03 Workout, GX-04 Progress in parallel — disjoint file sets.")
    a("6. Translation agents consume only frozen default keys after all extraction agents report done.")
    a("")
    path = os.path.join(OUT_DIR, "EXTRACTION_OWNERSHIP.md")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines) + "\n")
    return path


def main():
    rows, occs, entries = build()
    write_json(entries)
    write_csv(entries)
    write_summary(rows, occs, entries)
    write_ownership(entries, occs)
    kinds = collections.Counter(e["kind"] for e in entries)
    files = collections.Counter(e["feature_file"] for e in entries)
    print("rows=%d unique=%d" % (len(rows), len(entries)))
    print("kinds=" + str(dict(kinds)))
    print("files=" + str(dict(files)))
    print("kotlin_files=%d" % len({o["file"] for o in occs}))


if __name__ == "__main__":
    main()
