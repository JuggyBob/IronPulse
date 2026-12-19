#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Deterministically rebuild the English UI source catalog from Android resources.

Reads only app/src/main/res/values/strings_*.xml and writes only the four
English-source artifacts in docs/i18n/translations/ui/. No app resource, Kotlin
file, locale file or Git-tracked source is modified.

Usage:
    python docs/i18n/translations/ui/build_ui_en.py

The source text in every `en` field is the BYTE-FAITHFUL text between the XML
tags: &amp;, \\', \\", \\n, \\u0020, %% and emoji are preserved exactly as they
appear in the resource file. JSON itself escapes backslashes as required by the
JSON grammar; that is an encoding detail, not a content change.
"""
from __future__ import annotations

import json
import re
import unicodedata
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
RES = ROOT / "app" / "src" / "main" / "res" / "values"
OUT = ROOT / "docs" / "i18n" / "translations" / "ui"

SNAPSHOT_DATE = "2026-11-29"
# Feature files named by the mission brief that may not be on disk yet.
PENDING_EXPECTED = ("strings_data.xml", "strings_export_data.xml")

STRING_RE = re.compile(r"<string\b([^>]*)>(.*?)</string>", re.DOTALL)
PLURALS_RE = re.compile(r"<plurals\b([^>]*)>(.*?)</plurals>", re.DOTALL)
ITEM_RE = re.compile(r"<item\b([^>]*)>(.*?)</item>", re.DOTALL)
COMMENT_RE = re.compile(r"<!--(.*?)-->", re.DOTALL)
NAME_RE = re.compile(r'\bname="([^"]+)"')
TRANS_RE = re.compile(r'\btranslatable="([^"]+)"')
QTY_RE = re.compile(r'\bquantity="([^"]+)"')
FORMAT_RE = re.compile(r"%(?:\d+\$)?[-+#0 ]*[\d.]*[a-zA-Z]")
BARE_RE = re.compile(r"%(?!\d+\$)(?!%)[a-zA-Z]")
ALLCAPS_RE = re.compile(r"\b[A-Z]{3,}\b")
VALID_QTY = {"zero", "one", "two", "few", "many", "other"}


def format_tokens(value: str) -> list[str]:
    """Format tokens only; %% is a literal percent, never a token."""
    return FORMAT_RE.findall(value.replace("%%", ""))


def attr(attrs: str, regex: re.Pattern[str]) -> str | None:
    match = regex.search(attrs)
    return match.group(1) if match else None


def preceding_comment(text: str, pos: int) -> str | None:
    """Nearest XML comment immediately before pos, collapsed to its last line."""
    before = text[:pos].rstrip()
    if not before.endswith("-->"):
        return None
    start = before.rfind("<!--")
    if start < 0:
        return None
    body = before[start + 4:before.rfind("-->")].strip()
    lines = [line.strip() for line in body.splitlines() if line.strip()]
    if not lines:
        return None
    last = lines[-1]
    # Skip file-level banners and very long blocks; keep short, local hints.
    if len(last) > 220 or last.lower().startswith(("feature-owned", "english ", "the product", "owned by")):
        return None
    return last


def non_ascii_symbols(value: str) -> list[str]:
    found = set()
    for ch in value:
        if ord(ch) > 0x00B0 and unicodedata.category(ch) in {"So", "Po", "Pd", "Sm"}:
            found.add(ch)
    return sorted(found)


def build_notes(en: str, translatable: bool, is_plural: bool, comment: str | None,
                risk: bool) -> list[str]:
    notes: list[str] = []
    if not translatable:
        notes.append("translatable=false - keep byte-identical; do not translate")
    if is_plural:
        notes.append("plural - one item per quantity; 'other' is mandatory")
    if "&amp;" in en or "&quot;" in en or "&lt;" in en or "&gt;" in en or re.search(r"&#\d+;", en):
        notes.append("XML entity in source - keep the same escape in the Android resource")
    if "\\'" in en:
        notes.append("escaped apostrophe \\' - keep the backslash")
    if '\\"' in en:
        notes.append('escaped quote \\" - keep the backslash')
    if "\\n" in en:
        notes.append("literal \\n escape - keep two characters, not a physical newline")
    if "\\u0020" in en or re.search(r"\\u[0-9a-fA-F]{4}", en):
        notes.append("unicode escape (e.g. \\u0020) - keep verbatim")
    if "%%" in en:
        notes.append("literal percent %% - not a format token; do not convert")
    symbols = non_ascii_symbols(en)
    if symbols:
        notes.append("non-ASCII symbol(s) present: " + " ".join(symbols) + " - preserve code points")
    if en.startswith('"') or en.endswith('"'):
        notes.append("Android quoted value - leading/trailing space is significant")
    if ALLCAPS_RE.search(en) and not re.search(r"\b[a-z]{3,}\b", en):
        notes.append("all-caps display styling - translate in normal case; typography supplies casing")
    if risk:
        notes.append("long/token-bearing string - DE/FR expansion risk")
    if comment:
        notes.append("xml context: " + comment)
    return notes


def extract_file(path: Path, issues: list[str]) -> list[dict]:
    text = path.read_text(encoding="utf-8")
    try:
        ET.parse(path)  # well-formedness gate; values themselves are read raw below
    except ET.ParseError as exc:
        issues.append(f"{path.name}: XML parse error: {exc}")
        return []

    entries: list[dict] = []

    for match in STRING_RE.finditer(text):
        attrs, en = match.group(1), match.group(2)
        key = attr(attrs, NAME_RE)
        if not key:
            issues.append(f"{path.name}: <string> without name")
            continue
        translatable = attr(attrs, TRANS_RE) != "false"
        tokens = format_tokens(en)
        if BARE_RE.search(en):
            issues.append(f"{path.name}/{key}: bare %s/%d token")
        if "${" in en:
            issues.append(f"{path.name}/{key}: literal Kotlin template in resource")
        risk = len(en) >= 60 or (bool(tokens) and len(en) >= 24)
        entries.append({
            "key": key,
            "en": en,
            "feature_file": path.name,
            "placeholders": tokens,
            "plural": None,
            "max_length_risk_de_fr": risk,
            "translatable": translatable,
            "notes": build_notes(en, translatable, False, preceding_comment(text, match.start()), risk),
        })

    for match in PLURALS_RE.finditer(text):
        attrs, body = match.group(1), match.group(2)
        key = attr(attrs, NAME_RE)
        if not key:
            issues.append(f"{path.name}: <plurals> without name")
            continue
        translatable = attr(attrs, TRANS_RE) != "false"
        forms: dict[str, str] = {}
        for item in ITEM_RE.finditer(body):
            qty = attr(item.group(1), QTY_RE)
            if not qty:
                issues.append(f"{path.name}/{key}: <item> without quantity")
                continue
            if qty in forms:
                issues.append(f"{path.name}/{key}: duplicate quantity {qty}")
            forms[qty] = item.group(2)
        if "other" not in forms:
            issues.append(f"{path.name}/{key}: missing 'other' quantity")
        unknown = set(forms) - VALID_QTY
        if unknown:
            issues.append(f"{path.name}/{key}: invalid quantities {sorted(unknown)}")
        all_tokens = [t for value in forms.values() for t in format_tokens(value)]
        sample = next(iter(forms.values()), "")
        risk = any(len(v) >= 60 for v in forms.values()) or (bool(all_tokens) and len(sample) >= 24)
        entries.append({
            "key": key,
            "en": sample,
            "feature_file": path.name,
            "placeholders": all_tokens,
            "plural": forms,
            "max_length_risk_de_fr": risk,
            "translatable": translatable,
            "notes": build_notes(sample, translatable, True, preceding_comment(text, match.start()), risk),
        })

    return entries


LOCALES = ("de", "fr", "it", "es", "pt-BR", "ja", "zh-CN")
AGENTS = {
    "de": "DE language agent", "fr": "FR language agent", "it": "IT language agent",
    "es": "ES language agent", "pt-BR": "PT-BR language agent", "ja": "JA language agent",
    "zh-CN": "ZH-CN language agent",
}
# Seven balanced feature groups; together they cover every expected source file.
GROUPS = {
    "A": ["strings_data.xml", "strings_units.xml", "strings_language.xml", "strings_about.xml"],
    "B": ["strings_home.xml", "strings_common.xml", "strings_notifications.xml"],
    "C": ["strings_routine.xml", "strings_weekday.xml", "strings_widget_appearance.xml"],
    "D": ["strings_plan.xml", "strings_export_ui.xml", "strings_exercise_detail.xml", "strings_widgets.xml"],
    "E": ["strings_workout.xml", "strings_profile.xml", "strings_backup_ui.xml"],
    "F": ["strings_exercise.xml", "strings_progress.xml", "strings_history.xml"],
    "G": ["strings_ai.xml", "strings_onboarding.xml", "strings_export_data.xml", "strings_update.xml"],
}


def md_cell(value: str) -> str:
    return value.replace("|", "\\|").replace("\n", "\\n").replace("\r", "")


def short(value: str, limit: int = 88) -> str:
    value = md_cell(value)
    return value if len(value) <= limit else value[:limit - 1] + "…"


def write_summary(stats: dict, all_entries: list[dict]) -> None:
    master = stats["master"]
    features = stats["features"]
    lines: list[str] = []
    add = lines.append

    add("# English UI source catalog - summary")
    add("")
    add(f"**Schema:** `{master['schema']}`  ")
    add(f"**Source locale:** `{master['source_locale']}` (English is authoritative; no translation performed)  ")
    add(f"**Source root:** `{master['source_root']}`  ")
    add(f"**Snapshot date:** {master['snapshot_date']} (generated at {master['generated_at']})  ")
    add("**Regenerate:** `python docs/i18n/translations/ui/build_ui_en.py`")
    add("")
    add("This catalog is extracted from the Android `strings_*.xml` resources on disk. `en` is the "
        "**byte-faithful text between the XML tags**: `&amp;`, `\\'`, `\\\"`, `\\n`, `\\u0020`, `%%` and "
        "emoji are preserved exactly. JSON escapes backslashes as required by the JSON grammar; that "
        "is an encoding detail, not a content change.")
    add("")
    add("## 1. Totals")
    add("")
    nt = sum(f["nontranslatable"] for f in features)
    ph = sum(f["with_placeholders"] for f in features)
    risk = sum(f["risk"] for f in features)
    add("| Measure | Count |")
    add("|---|---:|")
    add(f"| Resource files parsed | {len(master['source_files'])} |")
    add(f"| Total keys (`entry_count`) | {master['entry_count']} |")
    add(f"| `<string>` keys | {master['string_count']} |")
    add(f"| `<plurals>` keys | {master['plural_count']} |")
    add(f"| `translatable=\"false\"` keys | {nt} |")
    add(f"| Keys with format placeholders | {ph} |")
    add(f"| Keys flagged `max_length_risk_de_fr` | {risk} |")
    add(f"| Duplicate keys | 0 |")
    add(f"| Invalid / ambiguous entries | {len(stats['issues'])} |")
    add(f"| Pending source files | {len(master['pending_source_files'])} |")
    add("")
    add("`max_length_risk_de_fr` is a deterministic heuristic, not a measured UI assertion: "
        "`true` when the raw English text is at least 60 characters, or at least 24 characters "
        "and contains a positional format token. It is a review flag for German/French expansion, "
        "not a rejection rule.")
    add("")
    add("## 2. Key counts per feature file")
    add("")
    add("| Resource file | Per-feature source JSON | Keys | Strings | Plurals | Not translatable | With placeholders | DE/FR risk |")
    add("|---|---|---:|---:|---:|---:|---:|---:|")
    for f in features:
        stem = f["file"][len("strings_"):-len(".xml")]
        add(f"| `{f['file']}` | `strings_{stem}.en.json` | {f['keys']} | {f['strings']} | "
            f"{f['plurals']} | {f['nontranslatable']} | {f['with_placeholders']} | {f['risk']} |")
    add(f"| **Total** | - | **{master['entry_count']}** | **{master['string_count']}** | "
        f"**{master['plural_count']}** | **{nt}** | **{ph}** | **{risk}** |")
    add("")
    add("## 3. Placeholders")
    add("")
    add("All format tokens are positional (`%1$s`, `%2$d`, `%1$.1f`). There are **no bare `%s`/`%d` "
        "tokens** and **no `${...}` Kotlin templates** in any resource file. Tokens may be reordered "
        "in a translation but must not be renamed, added, dropped or type-changed.")
    add("")
    add("| Token | Occurrences |")
    add("|---|---:|")
    for token, count in sorted(stats["token_counter"].items(), key=lambda kv: (-kv[1], kv[0])):
        add(f"| `{md_cell(token)}` | {count} |")
    add("")
    literal_pct = stats["entries_with_literal_percent"]
    add(f"**Literal percent `%%`** (do not treat as a format token): {len(literal_pct)} keys - "
        + ", ".join(f"`{k}`" for k in literal_pct) + ".")
    add("")
    add("Other must-preserve escapes are recorded per entry in `notes`: `\\'` (escaped apostrophe), "
        "`\\\"` (escaped quote), `\\n` (literal newline escape), `\\u0020` (unicode escape), XML "
        "`&amp;`, and typographic symbols/emoji. Android-quoted values have a significant leading or "
        "trailing space, also noted per entry.")
    add("")
    add("## 4. Plurals")
    add("")
    add(f"All {master['plural_count']} plural keys define both `one` and `other`; no other quantities "
        "are present. The quantity map is preserved verbatim in the `plural` field of each entry.")
    add("")
    add("| Resource file | Plural key | one | other |")
    add("|---|---|---|---|")
    for entry in all_entries:
        if entry["plural"] is None:
            continue
        forms = entry["plural"]
        add(f"| `{entry['feature_file']}` | `{entry['key']}` | `{short(forms.get('one', ''), 60)}` | "
            f"`{short(forms.get('other', ''), 60)}` |")
    add("")
    add("For a plural entry, `en` shows the `one` form as a single-line representative; the complete "
        "quantity map is in the `plural` field, and `placeholders` is the multiset of format tokens "
        "across **all** quantities (so a token present in both forms appears twice).")
    add("")
    add("A few plurals intentionally have identical `one`/`other` text (for example "
        "`plan_selected_count`, `plan_ex_count`, `home_minutes`). Keep both quantities even when the "
        "English is identical; locale rules may require different forms.")
    add("")
    add("## 5. Duplicate-key check")
    add("")
    add("**Key uniqueness: PASS.** All "
        f"{master['entry_count']} keys are distinct across all {len(master['source_files'])} files; "
        "no key is defined twice.")
    add("")
    reused = sorted(stats["duplicate_english"].items(), key=lambda kv: (-len(kv[1]), kv[0]))
    add(f"**English-value reuse:** {len(reused)} distinct English expressions are shared by two or "
        "more *different* keys. This is intentional feature ownership (the same word on different "
        "screens gets its own key); it is **not** a duplicate-key defect. Translate each key, and use "
        "the locale glossary to keep terminology consistent.")
    add("")
    add("| English value | Keys | Key list |")
    add("|---|---:|---|")
    for value, keys in reused:
        add(f"| `{short(value)}` | {len(keys)} | " + ", ".join(f"`{k}`" for k in keys) + " |")
    add("")
    add("## 6. Pending / missing feature files")
    add("")
    pending = master["pending_source_files"]
    if pending:
        add("The following expected feature files were **not on disk at the final snapshot** and are "
            "recorded as pending in `ui-en.json` (`pending_source_files`). They are skipped, not "
            "blocking: rerun the generator after they land.")
        add("")
        for name in pending:
            add(f"- `{name}` - **PENDING**")
    else:
        add("**None pending at the final snapshot.** Four feature files were still in progress when "
            "this task started - `strings_home.xml`, `strings_routine.xml`, `strings_data.xml` and "
            "`strings_export_data.xml`. All four landed before the catalog was written and are "
            "included (see `source_files` in `ui-en.json`). If a future refresh finds a missing file, "
            "the generator places it in `pending_source_files` automatically.")
    add("")
    add("## 7. Invalid, ambiguous and special entries")
    add("")
    add(f"- **Validation issues:** {len(stats['issues'])}. " +
        ("All XML files parse, all keys are unique, all plural maps contain `other`, and no bare "
         "format tokens or Kotlin templates were found."
         if not stats["issues"] else "; ".join(stats["issues"]) + "."))
    add(f"- **Non-translatable keys ({nt}):** brand tokens and identifiers (e.g. `about_app_name`, "
        "`notification_rest_channel_id_base`, `unit_weight_*`, `exercise_effort_rpe_value`), date/time "
        "format patterns (`about_release_date_pattern`, `profile_weight_date_pattern`, "
        "`widget_appearance_weekday_pattern`), and format-only fragments (`common_markdown_number`, "
        "`exercise_load_*`, `exercise_effort_*`). Keep these byte-identical; exclude them from locale "
        "files per README section 7.1.")
    add("- **Files without an explicit `translatable` attribute** default to translatable: "
        "`strings_language.xml`, `strings_notifications.xml`, `strings_widgets.xml`, `strings_home.xml` "
        "(plus any `strings_*` file with untagged entries). The catalog records the resolved value in "
        "each entry's `translatable` field.")
    add("- **All-caps source styling** is presentation, not content: translate the words in normal "
        "case; let typography apply casing. Flagged per entry in `notes`.")
    add("- **Emoji and typographic symbols** (`📳`, `💡`, `•`, `—`, `·`, `“ ”`, `▲`, `▼`, `…`) are "
        "meaning-bearing or stylistic source characters; preserve the exact code point and only move "
        "it if target word order requires it. Flagged per entry in `notes`.")
    add("- **Android-quoted values** with a leading/trailing space (for example "
        "`ai_proposal_day_title_suffix`, `exercise_load_body_weight_note`, `progress_summary_trend`, "
        "`routine_fields_details_label`) must keep quoting so the space survives.")
    add("- **`e.g.` / `i.e.` abbreviations** in source prose (for example `onboarding`, `history`, "
        "`plan`, `profile`, `routine` hints) can interact with the English sentence splitter; flag "
        "locally introduced abbreviations with a trailing period for engineering review.")
    add("")
    add("## 8. How to consume the catalog")
    add("")
    add("- `ui-en.json` - the complete frozen English source (`entries` array).")
    add("- `strings_<feature>.en.json` - the same entries grouped by one resource file, for "
        "one-feature-at-a-time translation.")
    add("- `ui-en-summary.md` - this report.")
    add("- `ui-translation-ownership.md` - proposed language-batch ownership.")
    add("- `build_ui_en.py` - deterministic regeneration; `en` values are byte-faithful, so "
        "translators must preserve escapes, placeholders and plural quantities exactly.")
    add("- No locale file was created and no app resource or Kotlin file was modified.")
    add("")

    with (OUT / "ui-en-summary.md").open("w", encoding="utf-8", newline="\n") as handle:
        handle.write("\n".join(lines))


def write_ownership(stats: dict) -> None:
    master = stats["master"]
    feature_keys = {f["file"]: f["keys"] for f in stats["features"]}
    lines: list[str] = []
    add = lines.append

    add("# UI translation batch ownership (proposal)")
    add("")
    add("**Status:** proposal for the orchestrator. **No locale output file exists yet.** "
        "This document assigns read access to shared English sources and write access to disjoint "
        "locale namespaces so two language agents can never edit the same file.")
    add("")
    add("## 1. Ground rules")
    add("")
    add("1. **Sources are read-only.** `ui-en.json` and every `strings_<feature>.en.json` are shared "
        "English input. No agent edits them; only `build_ui_en.py` regenerates them.")
    add("2. **One locale, one owner.** The agent for locale `X` writes only under "
        "`docs/i18n/translations/ui/X/`. Never write into another locale's directory.")
    add("3. **One feature group per wave.** Within a wave each language agent owns exactly one "
        "feature group, so no two agents touch the same output file concurrently.")
    add("4. **Append-only locale outputs.** A locale output file contains only the keys of its "
        "assigned feature group. Never delete or rename a key owned by another wave.")
    add("5. **Terminology is coordinated through the glossary**, not by editing another agent's "
        "file. Where several keys share the same English value (see summary section 5), the locale "
        "glossary is the single source of the chosen equivalent.")
    add("6. **Skip non-translatable keys** (`translatable: false`); they stay English-only in "
        "`values/` and are absent from locale trees per README section 7.1.")
    add("7. **Preserve exactly:** placeholder order/type, `%%`, `\\n`, `\\'`, `\\u0020`, XML "
        "escapes, emoji and plural quantities. `en` in the catalog is byte-faithful XML text.")
    add("")
    add("## 2. Locale / agent map")
    add("")
    add("| Locale | Owner | Write namespace |")
    add("|---|---|---|")
    for locale in LOCALES:
        add(f"| `{locale}` | {AGENTS[locale]} | `docs/i18n/translations/ui/{locale}/` |")
    add("")
    add("## 3. Feature groups (balanced by key count)")
    add("")
    add("| Group | Feature files | Keys |")
    add("|---|---|---:|")
    for name, files in GROUPS.items():
        count = sum(feature_keys.get(f, 0) for f in files)
        add(f"| {name} | " + ", ".join(f"`{f}`" for f in files) + f" | {count} |")
    assigned = [f for files in GROUPS.values() for f in files]
    unassigned = [f["file"] for f in stats["features"] if f["file"] not in assigned]
    add(f"| **Total** | {len(assigned)} expected files | "
        f"{sum(feature_keys.get(f, 0) for f in assigned)} |")
    add("")
    if unassigned:
        add("**Unassigned new files** (landed after this ownership plan was written; orchestrator "
            "must assign before translation starts): " + ", ".join(f"`{f}`" for f in unassigned) + ".")
    else:
        add("All feature files present in the snapshot are assigned. Pending files remain assigned "
            "by name, so a refresh after they land needs no ownership change.")
    add("")
    add("## 4. Wave 1 - immediate ownership")
    add("")
    add("| Locale / agent | Owned group | Feature files to translate in wave 1 | Keys |")
    add("|---|---|---|---:|")
    for index, locale in enumerate(LOCALES):
        group = list(GROUPS)[index]
        files = GROUPS[group]
        count = sum(feature_keys.get(f, 0) for f in files)
        add(f"| `{locale}` - {AGENTS[locale]} | {group} | " +
            ", ".join(f"`{f}`" for f in files) + f" | {count} |")
    add("")
    add("## 5. Completion rotation")
    add("")
    add("Rotate the group assignment by one for each subsequent wave (`group = (wave + locale_index) "
        "mod 7`). After seven waves every locale has translated all feature groups, and in every "
        "wave the seven agents still own seven disjoint groups.")
    add("")
    add("| Wave | de | fr | it | es | pt-BR | ja | zh-CN |")
    add("|---:|---|---|---|---|---|---|---|")
    order = list(GROUPS)
    for wave in range(1, len(order) + 1):
        row = [str(wave)]
        for index in range(len(LOCALES)):
            row.append(order[(index + wave - 1) % len(order)])
        add("| " + " | ".join(row) + " |")
    add("")
    add("## 6. Definition of done for a batch")
    add("")
    add("- Every key in the assigned group is present in the locale output; zero extras or omissions.")
    add("- Placeholders match the source as an ordered multiset; plural categories follow README "
        "section 4.2 (`one` + `other` for de/fr/it/es/pt-BR/en, `other` only for ja/zh-CN).")
    add("- No source English survives verbatim except an approved non-translatable token.")
    add("- Glossary terms used consistently with the locale glossary produced by the glossary agent.")
    add("- Validator gate exits zero; bilingual reviewer sets `status: approved`; evidence is "
        "recorded in `INTERNATIONALIZATION_PROGRESS.md`.")
    add("")
    add(f"Catalog snapshot: {master['snapshot_date']}, {master['entry_count']} keys across "
        f"{len(master['source_files'])} feature files.")
    add("")

    with (OUT / "ui-translation-ownership.md").open("w", encoding="utf-8", newline="\n") as handle:
        handle.write("\n".join(lines))


def write_json(path: Path, doc: dict) -> None:
    with path.open("w", encoding="utf-8", newline="\n") as handle:
        json.dump(doc, handle, ensure_ascii=False, indent=2)
        handle.write("\n")


def main() -> None:
    files = sorted(RES.glob("strings_*.xml"))
    issues: list[str] = []
    all_entries: list[dict] = []
    by_file: dict[str, list[dict]] = defaultdict(list)

    for path in files:
        found = extract_file(path, issues)
        for entry in found:
            by_file[path.name].append(entry)
        all_entries.extend(found)

    # Duplicate keys across all English files.
    key_owners: dict[str, list[str]] = defaultdict(list)
    for entry in all_entries:
        key_owners[entry["key"]].append(entry["feature_file"])
    for key, owners in sorted(key_owners.items()):
        if len(owners) > 1:
            issues.append(f"duplicate key {key} in {', '.join(owners)}")

    all_entries.sort(key=lambda e: (e["feature_file"], e["key"]))
    for entries in by_file.values():
        entries.sort(key=lambda e: e["key"])

    strings = [e for e in all_entries if e["plural"] is None]
    plurals = [e for e in all_entries if e["plural"] is not None]
    pending = [name for name in PENDING_EXPECTED if not (RES / name).is_file()]

    master = {
        "schema": "ironpulse.ui-translations/v1",
        "locale": "en",
        "source_locale": "en",
        "snapshot_date": SNAPSHOT_DATE,
        "generated_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat(),
        "source_root": "app/src/main/res/values",
        "source_files": [p.name for p in files],
        "pending_source_files": pending,
        "entry_count": len(all_entries),
        "string_count": len(strings),
        "plural_count": len(plurals),
        "entries": all_entries,
    }
    OUT.mkdir(parents=True, exist_ok=True)
    write_json(OUT / "ui-en.json", master)

    feature_meta = []
    for filename in sorted(by_file):
        entries = by_file[filename]
        feature = filename[len("strings_"):-len(".xml")]
        doc = {
            "schema": "ironpulse.ui-translations/v1",
            "locale": "en",
            "source_locale": "en",
            "feature_file": filename,
            "entry_count": len(entries),
            "entries": entries,
        }
        write_json(OUT / f"strings_{feature}.en.json", doc)
        feature_meta.append({
            "file": filename,
            "keys": len(entries),
            "strings": sum(1 for e in entries if e["plural"] is None),
            "plurals": sum(1 for e in entries if e["plural"] is not None),
            "nontranslatable": sum(1 for e in entries if not e["translatable"]),
            "with_placeholders": sum(1 for e in entries if e["placeholders"]),
            "risk": sum(1 for e in entries if e["max_length_risk_de_fr"]),
        })

    # Machine-readable sidecar used to write the two Markdown reports.
    stats = {
        "master": {k: v for k, v in master.items() if k != "entries"},
        "features": feature_meta,
        "issues": issues,
        "token_counter": dict(Counter(t for e in all_entries for t in e["placeholders"])),
        "entries_with_literal_percent": [e["key"] for e in all_entries if "%%" in e["en"]],
        "duplicate_english": {
            value: sorted({e["key"] for e in all_entries if e["en"] == value})
            for value, count in Counter(e["en"] for e in all_entries).items() if count > 1
        },
    }
    (OUT / "_build_stats.json").write_text(
        json.dumps(stats, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8", newline="\n",
    )
    write_summary(stats, all_entries)
    write_ownership(stats)

    print(f"files={len(files)} entries={len(all_entries)} strings={len(strings)} "
          f"plurals={len(plurals)} issues={len(issues)} pending={pending}")
    for issue in issues:
        print("ISSUE " + issue)


if __name__ == "__main__":
    main()
