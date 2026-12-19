#!/usr/bin/env python3
"""Build the canonical English glossary source file for the seven glossary agents.

Reads the closed vocabularies from docs/i18n/audit/exercises.csv and combines them with
the canonical display vocabularies defined in the app model files. Writes only
docs/i18n/translations/glossary-terms.json. It never translates any term.

Run from the repository root:

    python docs/i18n/translations/tools/generate_glossary.py
"""

from __future__ import annotations

import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
CSV_PATH = ROOT / "docs" / "i18n" / "audit" / "exercises.csv"
OUT_PATH = ROOT / "docs" / "i18n" / "translations" / "glossary-terms.json"

# Canonical display vocabularies, transcribed from the read-only model sources:
# ExerciseSchema.kt (body parts, targets, aliases), MuscleCategory.kt (chips),
# ExerciseFields.kt (field labels), Entities.kt (exercise types), WeightConversion.kt / DistanceFormat.kt.
BODY_PARTS = [
    ("Chest", "chest"), ("Back", "back"), ("Shoulders", "shoulders"),
    ("Upper Arms", "upper arms"), ("Lower Arms", "lower arms"), ("Waist", "waist"),
    ("Upper Legs", "upper legs"), ("Lower Legs", "lower legs"),
    ("Cardio", "cardio"), ("Neck", "neck"),
]
CATEGORIES = ["Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Calisthenics"]
TARGET_MUSCLES = [
    "Pectorals", "Lats", "Upper Back", "Lower Back", "Trapezius", "Deltoids",
    "Rotator Cuff", "Biceps", "Triceps", "Forearms", "Abdominals", "Obliques",
    "Serratus Anterior", "Hip Flexors", "Adductors", "Abductors", "Glutes",
    "Hamstrings", "Quadriceps", "Calves", "Soleus", "Tibialis", "Ankles",
    "Neck", "Cardiovascular System", "Full Body",
]
TARGET_ALIASES = {
    "abs": "Abdominals", "abdominals": "Abdominals", "core": "Abdominals",
    "waist": "Abdominals", "pectorals": "Pectorals", "pecs": "Pectorals",
    "chest": "Pectorals", "lats": "Lats", "latissimus dorsi": "Lats",
    "upper back": "Upper Back", "back": "Lats", "lower back": "Lower Back",
    "spine": "Lower Back", "spinal erectors": "Lower Back", "traps": "Trapezius",
    "trapezius": "Trapezius", "delts": "Deltoids", "deltoids": "Deltoids",
    "shoulders": "Deltoids", "rotator cuff": "Rotator Cuff", "biceps": "Biceps",
    "triceps": "Triceps", "forearms": "Forearms", "obliques": "Obliques",
    "serratus anterior": "Serratus Anterior", "hip flexors": "Hip Flexors",
    "adductors": "Adductors", "abductors": "Abductors", "glutes": "Glutes",
    "hamstrings": "Hamstrings", "quads": "Quadriceps", "quadriceps": "Quadriceps",
    "legs": "Quadriceps", "calves": "Calves", "soleus": "Soleus",
    "tibialis": "Tibialis", "ankles": "Ankles", "neck": "Neck",
    "levator scapulae": "Neck", "cardiovascular system": "Cardiovascular System",
    "full body": "Full Body",
}
EXERCISE_TYPES = [
    ("STANDARD_WEIGHT", "Standard weight / Standard Wt", "Load is an external weight (barbell, dumbbell, machine)."),
    ("ADDED_WEIGHT", "Added weight / Added Wt", "Bodyweight movement performed with extra load (vest, belt, dumbbell)."),
    ("PURE_BODYWEIGHT", "Bodyweight", "No external load; the athlete's own mass is the resistance."),
    ("CARDIO", "Cardio", "Distance/duration work: running, cycling, rowing, stair and elliptical machines."),
]
FIELD_LABELS = [
    ("reps", "Reps", "Weight (${unit})", "Repetitions; whole number."),
    ("weight", "Weight", "Weight (${unit})", "External load; unit is kg or lb from user preferences."),
    ("addedWeight", "Added weight", "Added (${unit})", "Extra load on a bodyweight movement; never the athlete's body weight."),
    ("holdSeconds", "Hold (seconds)", "Hold (s)", "Isometric hold duration in seconds; whole number."),
    ("timeSeconds", "Time (minutes)", "Time (min)", "Exercise duration; stored in seconds, displayed as minutes."),
    ("distanceKm", "Distance", "Distance (${unit})", "Cardio distance; stored in km, displayed in km or mi."),
]
WEEKDAYS = [
    ("Monday", "Mon"), ("Tuesday", "Tue"), ("Wednesday", "Wed"), ("Thursday", "Thu"),
    ("Friday", "Fri"), ("Saturday", "Sat"), ("Sunday", "Sun"),
]
MONTHS = [
    ("January", "Jan"), ("February", "Feb"), ("March", "Mar"), ("April", "Apr"),
    ("May", "May"), ("June", "Jun"), ("July", "Jul"), ("August", "Aug"),
    ("September", "Sep"), ("October", "Oct"), ("November", "Nov"), ("December", "Dec"),
]
UNITS = [
    ("kg", "Kilograms; weight-unit preference token, kept lowercase."),
    ("lb", "Pounds; weight-unit preference token, kept lowercase."),
    ("km", "Kilometres; distance token used when the unit preference is kg."),
    ("mi", "Miles; distance token used when the unit preference is lb."),
    ("s", "Seconds; compact duration token (hold)."),
    ("min", "Minutes; compact duration token (time)."),
    ("second", "Singular duration word; use with the plural form 'seconds' in a <plurals> resource."),
    ("minute", "Singular duration word; use with the plural form 'minutes' in a <plurals> resource."),
    ("rep", "Singular count word; plural is 'reps'."),
    ("set", "Singular count word; plural is 'sets'."),
    ("1RM", "One-repetition maximum; keep the numeral and letter case unchanged."),
    ("BMI", "Body Mass Index abbreviation; do not translate."),
    ("%", "Percent sign; in Android resources escape as %% when formatted."),
    ("°", "Degree sign, e.g. 45-degree angle; preserve the symbol."),
]
UI_VERBS_NOUNS = [
    ("Start", "verb/button", "Begin a workout or timer."),
    ("Continue", "verb/button", "Resume an interrupted action."),
    ("Cancel", "verb/button", "Dismiss without saving."),
    ("Save", "verb/button", "Persist changes."),
    ("Discard", "verb/button", "Permanently drop unsaved changes."),
    ("Close", "verb/button", "Dismiss a dialog or sheet."),
    ("Back", "verb/button", "Navigate to the previous screen; also a content description."),
    ("Next", "verb/button", "Advance to the next step."),
    ("Skip", "verb/button", "Omit the current item."),
    ("Done", "verb/button", "Finish an action."),
    ("OK", "button", "Acknowledgement; keep short."),
    ("Got it", "button", "Acknowledgement with a conversational tone."),
    ("Edit", "verb/button", "Modify an existing item."),
    ("Delete", "verb/button", "Remove an item."),
    ("Add", "verb/button", "Create a new item."),
    ("Remove", "verb/button", "Detach an item."),
    ("Log", "verb", "Record a set or workout; noun form is 'log'."),
    ("Log workout", "action", "Open the workout logging screen."),
    ("Rest", "noun/verb", "Recovery interval between sets."),
    ("Rest timer", "noun", "Countdown between sets; notification and widget text."),
    ("Repeat", "verb", "Perform again; also used for recurring schedule entries."),
    ("Complete", "verb/adjective", "Mark a set, day or workout as finished."),
    ("Finish", "verb", "End the current workout."),
    ("Resume", "verb", "Continue a paused or restored session."),
    ("Pause", "verb", "Temporarily stop a timer."),
    ("Reset", "verb", "Return a value or timer to its initial state."),
    ("Settings", "noun/screen", "Application preferences screen."),
    ("Workout", "noun", "A training session."),
    ("Workout history", "noun", "List of previously logged sessions."),
    ("Exercise", "noun", "A single movement in the catalog."),
    ("Exercises", "noun/screen", "Exercise library screen title."),
    ("Routine", "noun", "A planned set of exercises for a training day."),
    ("Set", "noun", "One group of repetitions; distinguish from the verb 'set'."),
    ("Rep", "noun", "One repetition; plural 'reps' is the logged field label."),
    ("Weight", "noun", "External load logged for a set."),
    ("Duration", "noun", "Time spent on an exercise."),
    ("Distance", "noun", "Cardio distance."),
    ("Speed", "noun", "Pace metric on cardio exercises."),
    ("Streak", "noun", "Consecutive days with a workout."),
    ("Current streak", "noun", "Active consecutive-day count."),
    ("Best streak", "noun", "Longest consecutive-day count ever reached."),
    ("Profile", "noun/screen", "Athlete profile screen."),
    ("Progress", "noun/screen", "Charts and statistics screen."),
    ("Home", "noun/screen", "Main landing screen."),
    ("Plan", "noun/screen", "Weekly training schedule screen."),
    ("AI Coach", "noun/screen", "Assistant feature; 'AI' stays uppercase."),
    ("Today", "noun", "Current calendar day in widgets and plans."),
    ("Rest day", "noun", "Scheduled day with no training."),
    ("Week", "noun", "Seven-day planning unit."),
    ("Month", "noun", "Calendar month unit."),
    ("Day", "noun", "A single calendar day."),
    ("Calendar", "noun", "Date picker and schedule view."),
    ("Reminder", "noun", "Scheduled notification."),
    ("Notification", "noun", "System alert."),
    ("Widget", "noun", "Home-screen widget."),
    ("Appearance", "noun/section", "Theme and accent settings section."),
    ("Accent color", "noun/section", "Theme accent choice."),
    ("Theme", "noun", "Light/dark appearance mode."),
    ("Language", "noun/section", "App language selector."),
    ("Unit", "noun", "Weight/distance measurement system."),
    ("Kilograms (kg)", "option label", "Weight-unit option; keep the parenthesised token."),
    ("Pounds (lb)", "option label", "Weight-unit option; keep the parenthesised token."),
    ("Body weight", "noun", "Athlete's own mass; also a target-muscle-adjacent concept, do not confuse with 'Bodyweight' exercise type."),
    ("Target", "noun", "Primary muscle of an exercise."),
    ("Secondary muscles", "noun", "Synergist muscles of an exercise."),
    ("Fields you log", "section label", "Input controls configured for an exercise."),
    ("Instructions", "noun/section", " coaching paragraph shown for an exercise."),
    ("Default rest", "noun/section", "Suggested recovery interval for an exercise."),
    ("Muscle group", "noun", "Broad filter chip such as Chest or Legs."),
    ("Body map", "noun", "Anatomical illustration used for filtering."),
    ("Check for updates", "action", "Version-check action in settings."),
    ("Update available", "status", "Notification that a newer version exists."),
    ("API key", "noun", "Provider credential label; 'API' stays uppercase."),
    ("Endpoint URL", "noun", "Provider address label; 'URL' stays uppercase."),
    ("Model", "noun", "AI model selection label."),
    ("Hide", "verb/button", "Conceal a value, usually a credential."),
    ("Show", "verb/button", "Reveal a hidden value."),
    ("Invalid endpoint URL.", "error", "Validation error; keep the trailing period."),
    ("Unfinished workout", "status", "Prompt for a workout restored after an app close."),
    ("Continue?", "prompt", "Confirmation suffix; keep the question mark."),
]
AMBIGUOUS_TERMS = [
    ("Set", "A group of reps, not the verb 'to set'. Never translate as 'configuration'.", "Use the workout-noun sense everywhere."),
    ("Reps", "Repetitions per set.", "Plural countnoun; keep numeric association."),
    ("Bodyweight", "Exercise type with no external load.", "Do not translate as 'body weight' (the athlete's mass)."),
    ("Added weight", "Extra load on a bodyweight exercise.", "Must remain distinct from 'Weight'."),
    ("Calisthenics", "Category of bodyweight gymnastic movements.", "Do not substitute 'gymnastics' unless the locale convention requires it."),
    ("Cardio", "Distance/duration exercise type.", "Keep the widely used loanword where the locale convention allows."),
    ("Core", "Muscle-group chip for abdominal and trunk work.", "Distinct from dataset body-part 'Waist'."),
    ("Abs", "Colloquial synonym for Abdominals.", "Use the informal register; Anatomical 'Abdominals' is the canonical display target."),
    ("Waist", "Dataset body-part key; app-facing muscle label is Core/Abdominals.", "Keep as a body-part label, not a clothing measurement."),
    ("Full Body", "Target muscle label for total-body movements.", "Not the body-part 'Cardio'."),
    ("Band", "Resistance band equipment.", "Distinguish from 'Resistance band' and 'Dip Belt'."),
    ("Resistance band", "Elastic band used for resistance.", "Do not shorten to 'Band' in running text."),
    ("Trap bar", "Hexagonal barbell for deadlifts.", "Not the muscle 'Traps'."),
    ("EZ barbell", "Curved barbell.", "Keep 'EZ' as a product-style token."),
    ("Smith machine", "Guided barbell machine.", "Keep the proper-name 'Smith'."),
    ("Dip belt", "Belt used to add load to dips or pull-ups.", "Keep the slash-separated equipment variants intact."),
    ("Parallel bars", "Dip station equipment.", "Not a generic barbell."),
    ("Spotter", "Person assisting a lift.", "Do not translate as 'observer'."),
    ("Failure", "Training to the point of muscular failure.", "Use the training sense, not 'error'."),
    ("Tempo", "Speed of each repetition phase.", "Not the music sense."),
    ("Superset", "Two exercises performed back to back.", "Not 'set' in the database sense."),
    ("Drop set", "Set continued with reduced load.", "Keep the compound as a unit."),
    ("1RM", "One-repetition maximum.", "Keep the numeral and letter case."),
    ("PR", "Personal record.", "Keep the abbreviation where the locale uses it; otherwise spell out."),
    ("Warm-up", "Preparation before the main work.", "Keep the hyphen."),
    ("Cool-down", "Recovery after training.", "Keep the hyphen."),
    ("Form", "Exercise technique.", "Not a UI form."),
    ("Range of motion", "Extent of a movement.", "Abbreviation 'ROM' may be kept."),
    ("Neutral grip", "Hand position between pronated and supinated.", "Do not translate as 'default grip'."),
    ("Kipping", "Momentum-assisted repetition style.", "Distinct from 'strict'."),
    ("Strict", "Repetition performed without momentum.", "Training sense only."),
    ("Negative", "Eccentric phase of a repetition.", "Do not translate as 'negative number'."),
    ("Isometric", "Hold without movement.", "Distinct from 'plyometric'."),
    ("Plyometric", "Explosive jump-based movement.", "Distinct from 'isometric'."),
    ("Concentric", "Shortening phase of a muscle contraction.", "Anatomical register."),
    ("Eccentric", "Lengthening phase of a muscle contraction.", "Anatomical register."),
    ("AMRAP", "As many reps/rounds as possible.", "Keep the acronym; add a gloss on first use if the UI allows."),
    ("EMOM", "Every minute on the minute.", "Keep the acronym."),
    ("HIIT", "High-intensity interval training.", "Keep the acronym."),
    ("RPE", "Rate of perceived exertion.", "Keep the acronym."),
    ("RIR", "Reps in reserve.", "Keep the acronym."),
    ("TUT", "Time under tension.", "Keep the acronym."),
    ("BPM", "Beats per minute (tempo/cadence).", "Keep the acronym."),
]


def csv_values():
    with CSV_PATH.open("r", encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle))
    equipment = sorted({r["equipment"] for r in rows if r["equipment"]})
    secondary = sorted(
        {v.strip() for r in rows for v in r["secondary_muscles"].split(";") if v.strip()}
    )
    return equipment, secondary


def term(term_, context, constraints, **extra):
    result = {"term": term_, "context": context, "constraints": constraints}
    result.update(extra)
    return result


def build_sections():
    equipment, secondary = csv_values()
    sections = []

    sections.append({
        "id": "equipment",
        "title": "Equipment values",
        "scope": f"Closed dataset vocabulary: {len(equipment)} values from exercises.csv.",
        "rules": [
            "Translate the display label only; the stored equipment string is unchanged.",
            "Keep separators such as '/' and '&' visible; they separate distinct equipment options.",
            "Keep machine brand-style tokens (Bosu, Skierg, Smith, Trap) as proper nouns unless the locale has an established translation.",
        ],
        "terms": [term(
            value,
            "Equipment shown on exercise cards, detail tags and the editor dropdown.",
            ["Use title case where the locale has title case; avoid inventing abbreviations."],
        ) for value in equipment],
    })

    sections.append({
        "id": "bodyParts",
        "title": "Body parts",
        "scope": "Ten canonical body-part labels, each with the lower-case dataset key.",
        "rules": [
            "The raw_key is a machine key for the body map and must never be translated.",
            "The term is the user-visible label shown in the editor dropdown.",
        ],
        "terms": [term(
            label,
            "Body-map region and exercise editor dropdown label.",
            ["Translate the display label; never alter raw_key.", "Do not merge 'Waist' with 'Core'."],
            raw_key=raw,
        ) for label, raw in BODY_PARTS],
    })

    sections.append({
        "id": "categories",
        "title": "Categories / muscle-group chips",
        "scope": "Seven IronPulse categories from MuscleCategory.ALL.",
        "rules": ["Category values are also filter keys; translate the label only."],
        "terms": [term(
            value,
            "Filter chip and exercise card subtitle.",
            ["Keep the term short enough for a filter chip.", "Do not translate as an anatomical muscle name."],
        ) for value in CATEGORIES],
    })

    sections.append({
        "id": "exerciseTypes",
        "title": "Exercise types",
        "scope": "Four stable enum keys with two display-label variants in the current UI.",
        "rules": ["The key is never translated or rewritten.", "Both display variants must be translated consistently."],
        "terms": [term(
            label,
            context,
            ["Keep the key unchanged; translate display labels only.", "Badge labels must remain short."],
            key=key,
        ) for key, label, context in EXERCISE_TYPES],
    })

    sections.append({
        "id": "muscleGroupsTargets",
        "title": "Muscle groups / primary targets",
        "scope": f"{len(TARGET_MUSCLES)} canonical target labels from ExerciseSchema.TARGET_MUSCLES.",
        "rules": [
            "Use the anatomical register; these labels appear in the TARGETS section and editor dropdown.",
            "One canonical term per muscle; do not introduce synonyms into the display vocabulary.",
        ],
        "terms": [term(
            value,
            "Primary muscle display label for an exercise.",
            ["Use the anatomical singular where the locale has one.", "Keep term distinct from colloquial aliases."],
        ) for value in TARGET_MUSCLES],
    })

    sections.append({
        "id": "targetAliases",
        "title": "Dataset target aliases",
        "scope": f"{len(TARGET_ALIASES)} dataset synonyms resolved by ExerciseSchema.canonicalTarget().",
        "rules": [
            "These are source values, not display labels; they exist so translators can recognise raw data.",
            "Translate the meaning consistently with maps_to; do not translate the raw source value in the database.",
        ],
        "terms": [term(
            alias,
            "Raw dataset target value resolved to a canonical display muscle.",
            ["Keep case as stored (lower case).", "Ensure the translation matches the maps_to entry."],
            maps_to=canonical,
        ) for alias, canonical in sorted(TARGET_ALIASES.items())],
    })

    # Best-effort English mapping for the raw secondary-muscle vocabulary. A null value
    # means "reviewer decides"; the constraint records that explicitly.
    secondary_map = {
        "Abdominals": "Abdominals", "Ankle stabilizers": "Ankles", "Ankles": "Ankles",
        "Back": "Upper Back", "Biceps": "Biceps", "Brachialis": "Biceps",
        "Calves": "Calves", "Chest": "Pectorals", "Core": "Abdominals",
        "Deltoids": "Deltoids", "Feet": "Ankles", "Forearms": "Forearms",
        "Glutes": "Glutes", "Grip muscles": "Forearms", "Groin": "Adductors",
        "Hamstrings": "Hamstrings", "Hands": "Forearms", "Hip flexors": "Hip Flexors",
        "Inner thighs": "Adductors", "Latissimus dorsi": "Lats", "Lats": "Lats",
        "Lower abs": "Abdominals", "Lower back": "Lower Back", "Obliques": "Obliques",
        "Quadriceps": "Quadriceps", "Rear deltoids": "Deltoids", "Rhomboids": "Upper Back",
        "Rotator cuff": "Rotator Cuff", "Shins": "Tibialis", "Shoulders": "Deltoids",
        "Soleus": "Soleus", "Sternocleidomastoid": "Neck", "Trapezius": "Trapezius",
        "Traps": "Trapezius", "Triceps": "Triceps", "Upper back": "Upper Back",
        "Upper chest": "Pectorals", "Wrist extensors": "Forearms",
        "Wrist flexors": "Forearms", "Wrists": "Forearms",
    }
    sections.append({
        "id": "secondaryMuscleValues",
        "title": "Secondary muscle values",
        "scope": f"{len(secondary)} raw secondary-muscle strings present in exercises.csv.",
        "rules": [
            "These values are stored as a JSON array string in the canonical DB and are display-only after translation.",
            "Translate consistently with the mapped canonical target; where maps_to is null, the reviewer chooses the closest canonical term.",
        ],
        "terms": [term(
            value,
            "Synergist muscle shown in the TARGETS tag row and body map.",
            ["Never translate the stored array itself; only the display value is translated.",
             "Keep the same register as the canonical target entry."],
            maps_to=secondary_map.get(value),
        ) for value in secondary],
    })

    sections.append({
        "id": "fieldLabels",
        "title": "Field labels",
        "scope": "Six stable field ids with plain and short display labels from ExerciseFields.kt.",
        "rules": [
            "The id is a storage key and is never translated.",
            "${unit} in a display label is a placeholder for the unit token (kg/lb/km/mi); it becomes %1$s in Android resources.",
            "Never bake 'kg' or 'lb' into a translated label; the unit comes from user preferences.",
        ],
        "terms": [term(
            plain_label,
            context,
            ["Translate the label; keep the id unchanged.", "Keep the unit placeholder positional and reorderable."],
            id=field_id,
            short_label=short_label,
        ) for field_id, plain_label, short_label, context in FIELD_LABELS],
    })

    weekday_terms = [term(name, "Weekday label in the planner and widget.",
                          ["Full name for planning views; abbreviation for compact widget headers."],
                          abbreviation=abbr) for name, abbr in WEEKDAYS]
    month_terms = [term(name, "Month label in progress and history views.",
                        ["Full name for headings; abbreviation for compact headers."],
                        abbreviation=abbr) for name, abbr in MONTHS]
    sections.append({
        "id": "weekdaysMonths",
        "title": "Weekdays and months",
        "scope": f"{len(weekday_terms)} weekdays + {len(month_terms)} months, each with a compact abbreviation.",
        "rules": [
            "Weekday order in the source is Monday-first; locale first-day-of-week is handled by code, not by reordering strings.",
            "Abbreviations are what SimpleDateFormat 'EEE' / 'MMM' produce today; one-character truncation is unsafe for non-Latin scripts.",
        ],
        "terms": weekday_terms + month_terms,
    })

    sections.append({
        "id": "units",
        "title": "Units and numeric tokens",
        "scope": f"{len(UNITS)} measurement and count tokens.",
        "rules": [
            "Unit tokens (kg, lb, km, mi) are stable preference tokens; do not translate them.",
            "Translate the surrounding words in options such as 'Kilograms (kg)' but keep the token in parentheses.",
        ],
        "terms": [term(value, context,
                       ["Preserve case and symbol exactly where the term is a token."])
                  for value, context in UNITS],
    })

    sections.append({
        "id": "workoutUiVerbsNouns",
        "title": "Common workout and UI verbs / nouns",
        "scope": f"{len(UI_VERBS_NOUNS)} recurring screen, button and status expressions.",
        "rules": [
            "These are source expressions for the UI catalog, not final resource keys.",
            "Keep buttons short; preserve trailing punctuation such as the period in error messages and the question mark in prompts.",
            "Brand and technical tokens (AI, API, URL, BMI, 1RM) stay uppercase.",
        ],
        "terms": [term(value, context,
                       ["Use the same register in every screen that reuses this expression.",
                        "Keep punctuation and any embedded uppercase token."],
                       kind=kind)
                  for value, kind, context in UI_VERBS_NOUNS],
    })

    sections.append({
        "id": "ambiguousFitnessTerms",
        "title": "Ambiguous fitness terms",
        "scope": f"{len(AMBIGUOUS_TERMS)} terms with a high risk of wrong-sense translation.",
        "rules": [
            "The 'context' text disambiguates the intended meaning; the constraint is binding for all seven locale agents.",
            "Where an acronym has an established local equivalent, keep the acronym and add a gloss only if the UI allows it.",
        ],
        "terms": [term(value, context, [constraint]) for value, context, constraint in AMBIGUOUS_TERMS],
    })
    return sections


def main() -> None:
    sections = build_sections()
    document = {
        "schema": "ironpulse.glossary/v1",
        "version": "1.0.0",
        "generated": "2026-11-29",
        "source_locale": "en",
        "status": "source-only — no target-language translations; seven glossary agents translate this file",
        "usage": [
            "Read every term's context and constraints before translating.",
            "Translate the 'term' value only; keys, ids, raw_key, maps_to, kind and short_label placeholders are metadata.",
            "Return a file with the same schema and section ids, replacing 'term' with the locale equivalent.",
            "Flag any term that has no natural equivalent instead of borrowing an unrelated word.",
        ],
        "global_constraints": [
            "Do not translate brand names (IronPulse, Gemini) or technical tokens (AI, API, URL, BMI, 1RM, kg, lb, km, mi).",
            "Preserve placeholders and punctuation exactly; ${unit} is a placeholder in field labels.",
            "Use one consistent equivalent per term across all files; no synonyms per locale.",
            "Use the anatomical register for muscle names and the everyday register for buttons and status text.",
        ],
        "section_count": len(sections),
        "term_count": sum(len(s["terms"]) for s in sections),
        "sections": sections,
    }
    OUT_PATH.write_bytes((json.dumps(document, ensure_ascii=False, indent=2) + "\n").encode("utf-8"))
    print(f"wrote {OUT_PATH.relative_to(ROOT)}: {document['term_count']} terms in {document['section_count']} sections")
    for section in sections:
        print(f"  {section['id']}: {len(section['terms'])}")


if __name__ == "__main__":
    main()
