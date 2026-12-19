"""
Builds app/src/main/assets/exercises.json from the hasaneyldrm/exercises-dataset.

The dataset is the source of truth for exercise media, targets and instructions. IronPulse adds
on top of it:
  * Title Case names, so the catalog matches the "Barbell Bench Press" casing the app shows.
  * A small set of curated additions with FIXED ids (13-003: ids never derive from the
    upstream maximum, so a larger upstream dataset cannot renumber them and break the
    translation join on sourceId). A curated row is skipped when upstream now carries the
    same movement (13-002).
  * exerciseType, which the dataset has no equivalent for, derived from the equipment plus the
    weighted-calisthenics name patterns.
  * The explicit per-exercise `fields` list (13-001), computed by the rules ported below
    from tools/audit_exercise_fields.py, so regeneration emits the full audited field
    matrix in one step and matches the shipped asset shape (indent=2 JSON).

Re-running it is safe and idempotent: the output is sorted by name and de-duplicated, so the asset
only changes when the input dataset or the rules below do. After regenerating the asset, bump
DatasetSeeder.DATASET_VERSION so installed apps actually reseed.

Usage:
    python scripts/build-exercises-asset.py <path-to-exercises-dataset/data/exercises.json>

Environment:
    IRONPULSE_EXERCISES_OUT   override the output path (defaults to app/src/main/assets/exercises.json
                              relative to the repository root)
"""
import json
import os
import re
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.environ.get(
    "IRONPULSE_EXERCISES_OUT",
    os.path.join(REPO_ROOT, "app", "src", "main", "assets", "exercises.json"),
)

# dataset body_part -> IronPulse muscle group chip
CATEGORY_MAP = {
    "chest": "Chest",
    "back": "Back",
    "shoulders": "Shoulders",
    "upper arms": "Arms",
    "lower arms": "Arms",
    "waist": "Core",
    "upper legs": "Legs",
    "lower legs": "Legs",
    "cardio": "Calisthenics",
    "neck": "Shoulders",
}

# dataset equipment -> IronPulse exerciseType
STANDARD_EQUIPMENT = {
    "dumbbell", "cable", "barbell", "leverage machine", "smith machine", "kettlebell",
    "stability ball", "ez barbell", "sled machine", "medicine ball", "rope", "roller",
    "bosu ball", "olympic barbell", "wheel roller", "upper body ergometer",
    "skierg machine", "hammer", "stationary bike", "tire", "trap bar", "elliptical machine",
    "stepmill machine", "band", "resistance band",
}

# Bodyweight movements that IronPulse logs with added load. The dataset marks all of them
# "body weight", but they are the whole point of the weighted calisthenics feature.
WEIGHTABLE_PATTERNS = [
    "push-up", "pushup", "pull-up", "pullup", "chin-up", "chinup", "dip",
    "planche", "lever", "pistol", "dragon flag", "hindu", "archer",
    "typewriter", "commando", "l-sit", "calisthenics", "squat", "lunge",
    "pike push", "inverted row", "australian pull",
]

# Curated additions and their FIXED ids (13-003). The ids are the ones the shipped asset
# already uses (5202-5217 in this order); they must never be renumbered, because sourceId
# is the translation join key. Tuple: (id, name, category, body_part, equipment, type).
# A row whose movement upstream now carries is skipped at build time (13-002): currently
# "Weighted Pull-up" (5202, upstream 0841) and "Weighted Muscle-up" (5210, upstream 3286
# "Weighted Muscle Up"). Media is empty on purpose, so the UI shows the placeholder
# instead of pretending a GIF exists.
CURATION_ONLY = [
    ("5202", "Weighted Pull-up", "Back", "back", "Dip Belt / Pull-up Bar", "STANDARD_WEIGHT"),
    ("5203", "Weighted Chin-up", "Back", "back", "Dip Belt / Pull-up Bar", "STANDARD_WEIGHT"),
    ("5204", "Weighted Wide-Grip Pull-up", "Back", "back", "Dip Belt / Pull-up Bar", "STANDARD_WEIGHT"),
    ("5205", "Weighted Dips", "Chest", "chest", "Dip Belt / Parallel Bars", "STANDARD_WEIGHT"),
    ("5206", "Weighted Chest Dips", "Chest", "chest", "Dip Belt / Parallel Bars", "STANDARD_WEIGHT"),
    ("5207", "Weighted Push-up", "Chest", "chest", "Weight Plate / Vest", "STANDARD_WEIGHT"),
    ("5208", "Weighted Ring Push-up", "Chest", "chest", "Gymnastic Rings & Vest", "STANDARD_WEIGHT"),
    ("5209", "Weighted Inverted Row", "Back", "back", "Bar & Vest", "STANDARD_WEIGHT"),
    ("5210", "Weighted Muscle-up", "Back", "back", "Dip Belt / Pull-up Bar", "STANDARD_WEIGHT"),
    ("5211", "Weighted Front Lever Row", "Back", "back", "Rings / Dip Belt", "STANDARD_WEIGHT"),
    ("5212", "Weighted Planche Lean", "Shoulders", "shoulders", "Weight Plate / Vest", "STANDARD_WEIGHT"),
    ("5213", "Weighted Pistol Squat", "Legs", "upper legs", "Dumbbell / Barbell", "STANDARD_WEIGHT"),
    ("5214", "Weighted Bulgarian Split Squat", "Legs", "upper legs", "Dumbbell", "STANDARD_WEIGHT"),
    ("5215", "Weighted Calf Raise", "Legs", "lower legs", "Weight Plate / Machine", "STANDARD_WEIGHT"),
    ("5216", "Weighted Plank", "Core", "waist", "Weight Plate / Vest", "STANDARD_WEIGHT"),
    ("5217", "Weighted Hanging Leg Raise", "Core", "waist", "Weight Plate", "STANDARD_WEIGHT"),
]

SMALL_WORDS = {"of", "and", "on", "in", "the", "a", "an", "to", "with", "at", "or", "for", "vs"}


def titleize(name):
    def cap(match):
        word = match.group(0)
        if word.lower() in SMALL_WORDS:
            return word.lower()
        return word[0].upper() + word[1:]
    return re.sub(r"[a-zA-Z']+", cap, name)


def titlecase_equipment(equipment):
    eq = (equipment or "").strip()
    if not eq:
        return "Bodyweight"
    if eq.lower() == "body weight":
        return "Bodyweight"
    return eq[0].upper() + eq[1:]


# Machine based equipment. The dataset files these under legs or cardio depending on the movement,
# but they can only be logged as distance work, which is what ExerciseType.CARDIO means.
CARDIO_EQUIPMENT = {
    "treadmill", "stepmill machine", "stationary bike", "elliptical machine",
    "skierg machine", "upper body ergometer",
}


def derive_exercise_type(equipment, name, body_part="", target=""):
    """Pick the logging type. Mirrors ExerciseType.isCardio on the Kotlin side."""
    eq = (equipment or "").strip().lower()
    if (body_part or "").strip().lower() == "cardio":
        return "CARDIO"
    if eq in CARDIO_EQUIPMENT:
        return "CARDIO"
    if (target or "").strip().lower() == "cardiovascular system":
        return "CARDIO"
    if eq == "weighted":
        return "ADDED_WEIGHT"
    if eq in ("body weight", "assisted"):
        lowered = (name or "").lower()
        if any(pattern in lowered for pattern in WEIGHTABLE_PATTERNS):
            return "ADDED_WEIGHT"
        return "PURE_BODYWEIGHT"
    if eq in STANDARD_EQUIPMENT:
        return "STANDARD_WEIGHT"
    return "STANDARD_WEIGHT"


# --- Explicit `fields` (13-001) ---------------------------------------------------
# Ported from tools/audit_exercise_fields.py, the canonical rule set: keep the two in
# sync. Runs on the built record (title-cased equipment, derived exerciseType), which
# is exactly the shape the audit tool consumes, so regeneration reproduces the shipped
# field matrix with no second step.
F_REPS = "reps"
F_WEIGHT = "weight"
F_ADDED = "addedWeight"
F_HOLD = "holdSeconds"
F_TIME = "timeSeconds"
F_DISTANCE = "distanceKm"

FIELD_WEIGHTED_EQUIPMENT = {
    "weighted", "weight plate", "weight plate / vest", "bar & vest",
    "gymnastic rings & vest", "dip belt / pull-up bar", "dip belt / parallel bars",
    "rings / dip belt",
}
FIELD_BODYWEIGHT_EQUIPMENT = FIELD_WEIGHTED_EQUIPMENT | {
    "bodyweight", "pull-up bar", "parallel bars", "gymnastic rings", "bar",
}
FIELD_ASSISTED_EQUIPMENT = {"assisted", "band", "resistance band"}
FIELD_NO_LOAD_PROP_EQUIPMENT = {
    "stability ball", "bosu ball", "roller", "wheel roller", "rope",
}
FIELD_CARDIO_EQUIPMENT = {
    "treadmill", "stepmill machine", "stationary bike", "elliptical machine",
    "skierg machine", "upper body ergometer", "rowing machine",
}
FIELD_STRETCH_WORDS = ("stretch", "mobility", "yoga", "foam roll", "pose", "flexibility")
FIELD_STATIC_WORDS = (
    "plank", "side bridge", "hold", "dead hang", "wall sit", "isometric", "l-sit",
    "l sit", "v-sit", "v sit", "hollow", "planche", "front lever", "back lever",
    "human flag", "maltese", "iron cross", "static", "pinch", "squeeze",
    "balance board", "handstand", "flag",
)
FIELD_DYNAMIC_WORDS = (
    "push-up", "push up", "pull-up", "pull up", "raise", "curl", "crunch", "row",
    "press", "squat", "lunge", "twist", "tap", "adduction", "abduction", "leg lift",
    "reach", "kick", "climb", "dip", "extension", "flexion", "rotation", "fly",
    "flye", "walk", "jump", "burpee", "sit-up", "sit up", "run", "cycle", "swing",
    "clean", "snatch", "thrust", "pullover", "shrug", "kickback", "pushdown",
    "good morning", "dynamic",
)
FIELD_WEIGHTABLE_TOKENS = (
    "push up", "pull up", "chin up", "chin", "muscle up", "dip", "pistol",
    "dragon flag", "hindu", "archer", "typewriter", "commando", "l sit", "l-sit",
    "planche", "lever", "row", "squat", "lunge", "plank", "bridge", "raise",
    "handstand", "maltese", "flag",
)
FIELD_CONDITIONING_TOKENS = (
    "battling rope", "battling ropes", "sprint", "sprints", "wind sprint",
    "wind sprints", "quick feet", "high knees", "bear crawl", "mountain climber",
    "burpee", "shuttle", "skater", "jumping jack",
)
FIELD_CARRY_TOKENS = (
    "farmer", "farmers", "carry", "suitcase", "yoke", "sled push", "sled drag",
    "prowler", "waiter walk", "rack walk",
)
FIELD_OVERRIDES = {
    "1297": [F_HOLD],
    "0020": [F_HOLD],
    "5212": [F_HOLD, F_ADDED],
    "5216": [F_HOLD, F_ADDED],
}


def _norm_text(text):
    return re.sub(r"[^a-z0-9]+", " ", text.lower()).strip()


def _has_phrase(text, phrase):
    return re.search(r"\b" + re.escape(phrase) + r"\b", text) is not None


def _field_load(equipment):
    if equipment in FIELD_NO_LOAD_PROP_EQUIPMENT or equipment in FIELD_ASSISTED_EQUIPMENT:
        return None
    if equipment in FIELD_BODYWEIGHT_EQUIPMENT:
        return F_ADDED
    return F_WEIGHT


def _is_static_hold(name):
    n = _norm_text(name)
    return any(_has_phrase(n, w) for w in FIELD_STATIC_WORDS) and not any(
        _has_phrase(n, w) for w in FIELD_DYNAMIC_WORDS
    )


def _stretch_kind(name):
    n = _norm_text(name)
    if not any(_has_phrase(n, w) for w in FIELD_STRETCH_WORDS):
        return None
    if any(_has_phrase(n, w) for w in FIELD_DYNAMIC_WORDS):
        return "dynamic"
    return "static"


def _is_conditioning(name):
    n = _norm_text(name)
    return any(_has_phrase(n, w) for w in FIELD_CONDITIONING_TOKENS)


def _is_carry(name):
    n = _norm_text(name)
    return any(_has_phrase(n, w) for w in FIELD_CARRY_TOKENS)


def _is_weightable(name, equipment):
    if equipment not in FIELD_BODYWEIGHT_EQUIPMENT:
        return False
    n = _norm_text(name)
    return any(_has_phrase(n, w) for w in FIELD_WEIGHTABLE_TOKENS)


def recommended_fields(rec):
    override = FIELD_OVERRIDES.get(str(rec["id"]))
    if override is not None:
        return list(override)
    name = rec["name"]
    equipment = rec.get("equipment", "Bodyweight").strip().lower()
    exercise_type = rec.get("exerciseType", "STANDARD_WEIGHT")
    body_part = rec.get("bodyPart", "")
    target = rec.get("target", "")
    normalized_name = _norm_text(name)
    if (
        exercise_type == "CARDIO"
        or body_part == "cardio"
        or target.strip().lower() == "cardiovascular system"
        or equipment in FIELD_CARDIO_EQUIPMENT
    ):
        return [F_TIME, F_DISTANCE]
    if _is_carry(name):
        load = _field_load(equipment)
        return ([load] if load else []) + [F_TIME, F_DISTANCE]
    if _is_conditioning(name):
        fields = [F_TIME]
        if any(
            _has_phrase(normalized_name, w)
            for w in ("sprint", "sprints", "wind sprint", "wind sprints", "shuttle", "skater")
        ):
            fields.append(F_DISTANCE)
        return fields
    stretch = _stretch_kind(name)
    if stretch == "static":
        return [F_HOLD]
    if stretch == "dynamic":
        if equipment in FIELD_WEIGHTED_EQUIPMENT or exercise_type == "ADDED_WEIGHT":
            return [F_REPS, F_ADDED]
        return [F_REPS]
    if _is_static_hold(name):
        load = _field_load(equipment)
        return [F_HOLD] + ([load] if load else [])
    if equipment in FIELD_NO_LOAD_PROP_EQUIPMENT:
        return [F_REPS]
    if _is_weightable(name, equipment):
        return [F_REPS, F_ADDED]
    if exercise_type == "PURE_BODYWEIGHT":
        return [F_REPS]
    if exercise_type == "ADDED_WEIGHT":
        return [F_ADDED, F_REPS]
    return [F_WEIGHT, F_REPS]


def validate_fields(fields):
    valid = {F_REPS, F_WEIGHT, F_ADDED, F_HOLD, F_TIME, F_DISTANCE}
    assert fields, "no fields"
    assert len(fields) == len(set(fields)), "duplicate field"
    assert all(f in valid for f in fields), "unknown field"
    assert not (F_WEIGHT in fields and F_ADDED in fields), "conflicting load fields"
    assert not (F_HOLD in fields and F_TIME in fields), "conflicting duration fields"


def with_fields(rec):
    fields = list(dict.fromkeys(recommended_fields(rec)))
    validate_fields(fields)
    rec["fields"] = fields
    return rec


def strong_key(name):
    """Punctuation-insensitive name key: catches hyphen/space variants (13-002)."""
    return re.sub(r"[^a-z0-9]+", " ", name.lower()).strip()


def main():
    src = sys.argv[1] if len(sys.argv) > 1 else None
    if not src:
        print("usage: build_asset.py <exercises.json>")
        return 1

    with open(src, encoding="utf-8") as handle:
        data = json.load(handle)

    records = []
    seen_names = set()
    seen_strong = set()
    upstream_ids = set()

    for row in data:
        instructions = row.get("instructions", {}) or {}
        english = re.sub(r"\s+", " ", instructions.get("en", "")).strip()
        secondary = row.get("secondary_muscles", []) or []
        equipment_raw = row.get("equipment", "")
        name = titleize(row["name"])

        # The dataset contains a few names that collide once Title Cased; keep the first.
        key = name.strip().lower()
        if key in seen_names:
            continue
        seen_names.add(key)
        seen_strong.add(strong_key(name))
        upstream_ids.add(str(row["id"]))

        body_part = row.get("body_part", row["category"])
        target = row.get("target", "")

        records.append(with_fields({
            "id": row["id"],
            "name": name,
            "category": CATEGORY_MAP.get(row["category"], "Calisthenics"),
            "bodyPart": body_part,
            "equipment": titlecase_equipment(equipment_raw),
            "target": target,
            "secondaryMuscles": [s[0].upper() + s[1:] if s else s for s in secondary],
            "instructions": english,
            "gifUrl": row.get("gif_url", ""),
            "exerciseType": derive_exercise_type(equipment_raw, name, body_part, target),
        }))

    # 13-003: curated ids are fixed (see CURATION_ONLY); an upstream record squatting on
    # one would duplicate a sourceId, so fail the build instead of renumbering silently.
    curated_ids = {cid for cid, *_ in CURATION_ONLY}
    clash = curated_ids & upstream_ids
    if clash:
        print("error: upstream ids collide with reserved curated ids:", sorted(clash))
        return 1

    for curated_id, name, category, body_part, equipment, exercise_type in CURATION_ONLY:
        # 13-002: curated rows go through the same de-duplication as upstream, including
        # punctuation variants ("Weighted Muscle-up" vs "Weighted Muscle Up").
        if name.strip().lower() in seen_names or strong_key(name) in seen_strong:
            print(f"warning: curated {curated_id} skipped, upstream already carries {name!r}", file=sys.stderr)
            continue
        seen_names.add(name.strip().lower())
        seen_strong.add(strong_key(name))
        records.append(with_fields({
            "id": curated_id,
            "name": name,
            "category": category,
            "bodyPart": body_part,
            "equipment": equipment,
            "target": category,
            "secondaryMuscles": [],
            "instructions": "",
            "gifUrl": "",
            "exerciseType": derive_exercise_type(equipment, name, body_part, category),
        }))

    records.sort(key=lambda r: r["name"].lower())

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as handle:
        # 13-001: indent=2 matches the shipped asset (the audit tool rewrote it that way),
        # so a field-emitting regeneration is byte-comparable instead of a format flip.
        json.dump(records, handle, ensure_ascii=False, indent=2)
        handle.write("\n")

    names = {r["name"] for r in records}
    print("wrote", len(records), "exercises")
    print("size:", os.path.getsize(OUT), "bytes")
    print("unique names:", len(names))
    print("has Barbell Bench Press:", "Barbell Bench Press" in names)
    print("has Weighted Pull-up:", any(n.lower() == "weighted pull-up" for n in names))
    print("records with fields:", sum(1 for r in records if r.get("fields")))

    import collections
    types = collections.Counter(r["exerciseType"] for r in records)
    print("exercise types:", dict(types))
    # A regression guard: running must never come out as a barbell movement.
    for probe in ("Run", "Jump Rope", "Walking Treadmill"):
        hit = next((r for r in records if r["name"] == probe), None)
        print(f"  {probe}: {hit['exerciseType'] if hit else 'not in dataset'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
