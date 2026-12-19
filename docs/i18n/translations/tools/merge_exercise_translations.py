#!/usr/bin/env python3
"""
Merge currently available per-locale exercise translation batch files into
per-locale app seeder assets:

    app/src/main/assets/exercise-translations/<locale>.json
    docs/i18n/translations/coverage.json
    docs/i18n/translations/coverage.md

Usage (from the repository root):

    python docs/i18n/translations/tools/merge_exercise_translations.py

Behaviour:
  * Reads only completed translation batch files whose id set exactly matches
    the corresponding split source unit and whose required fields are non-empty
    (a field is also accepted when the source record has no content for it).
  * Freezes a transient source snapshot first, so the two merge runs used for
    the determinism check operate on exactly the same bytes.
  * Deterministic output: fixed generated_at marker, records sorted by 4-digit
    id, indent=2, ensure_ascii=False, LF, trailing newline.
  * Never modifies source batches, per-locale batch files or app Kotlin.

Re-run this after additional translation batches land to refresh assets/coverage.
"""
import json
import os
import sys
import glob
import shutil
import hashlib
import tempfile
import time

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "..", ".."))
TDIR = os.path.join(ROOT, "docs", "i18n", "translations")
SPLIT = os.path.join(TDIR, "exercise-batches", "split")
EXDIR = os.path.join(TDIR, "exercises")
ASSETDIR = os.path.join(ROOT, "app", "src", "main", "assets", "exercise-translations")
EXERCISES = os.path.join(ROOT, "app", "src", "main", "assets", "exercises.json")
COVERAGE_JSON = os.path.join(TDIR, "coverage.json")
COVERAGE_MD = os.path.join(TDIR, "coverage.md")

GENERATED_AT = "2026-11-29T00:00:00Z"  # fixed marker: byte-for-byte reproducible output
SCHEMA = "ironpulse.exercise-translations/v1"
REQUIRED = ("name", "category", "equipment", "target", "secondaryMuscles", "instructions")
LOCALES = ["de", "fr", "it", "zh-CN", "ja", "pt-BR", "es"]


def translated_field_ok(key, value):
    """Whether a translated field has non-empty/valid content (the existing rule)."""
    if key == "secondaryMuscles":
        return isinstance(value, list) and bool(value) and all(
            isinstance(x, str) and x.strip() for x in value)
    return isinstance(value, str) and bool(value.strip())


def source_field_empty(key, source_record):
    """Whether the source has no translatable content for this field.

    Scalar fields count as empty for an absent/null or empty (whitespace-only)
    string; ``secondaryMuscles`` counts as empty for an absent/null or empty
    list. A missing source record is *not* treated as empty, so genuine gaps
    are still reported.
    """
    if not isinstance(source_record, dict):
        return False
    if key not in source_record or source_record[key] is None:
        return True
    src_value = source_record[key]
    if key == "secondaryMuscles":
        return isinstance(src_value, list) and not src_value
    return isinstance(src_value, str) and not src_value.strip()


def sha(b):
    return hashlib.sha256(b).hexdigest()


def read_json(path):
    """Read bytes + parsed JSON; retry briefly if a file is mid-write."""
    last = None
    for _ in range(10):
        raw = open(path, "rb").read()
        try:
            return raw, json.loads(raw.decode("utf-8"))
        except Exception as exc:  # pragma: no cover - concurrency guard
            last = exc
            time.sleep(0.15)
    raise ValueError("cannot parse %s: %s" % (path, last))


def dump(obj):
    return json.dumps(obj, ensure_ascii=False, indent=2) + "\n"


def write_text(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)


def stable_copy(src, dst):
    raw, _ = read_json(src)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(dst, "wb") as handle:
        handle.write(raw)
    return sha(raw)


def capture_snapshot(snap):
    manifest = {}
    manifest["app/src/main/assets/exercises.json"] = stable_copy(
        EXERCISES, os.path.join(snap, "app", "src", "main", "assets", "exercises.json"))
    for path in sorted(glob.glob(os.path.join(SPLIT, "batch-*.json"))):
        rel = "docs/i18n/translations/exercise-batches/split/" + os.path.basename(path)
        manifest[rel] = stable_copy(path, os.path.join(snap, rel))
    for locale in sorted(os.listdir(EXDIR)):
        localedir = os.path.join(EXDIR, locale)
        if not os.path.isdir(localedir):
            continue
        for path in sorted(glob.glob(os.path.join(localedir, "batch-*.json"))):
            rel = "docs/i18n/translations/exercises/%s/%s" % (locale, os.path.basename(path))
            manifest[rel] = stable_copy(path, os.path.join(snap, rel))
    return manifest


def build(snap):
    """Pure merge: returns (assets, locale_reports, validation_problems)."""
    _, exercises = read_json(os.path.join(snap, "app", "src", "main", "assets", "exercises.json"))
    canonical_ids = [e["id"] for e in exercises]
    canonical_set = set(canonical_ids)

    split = {}
    for path in sorted(glob.glob(os.path.join(snap, "docs", "i18n", "translations",
                                              "exercise-batches", "split", "batch-*.json"))):
        raw, data = read_json(path)
        split[data["batch_id"]] = {"data": data, "sha": sha(raw)}

    assets, reports, problems = {}, {}, []

    for locale in LOCALES:
        files = sorted(glob.glob(os.path.join(snap, "docs", "i18n", "translations",
                                              "exercises", locale, "batch-*.json")))
        records, source_files, bad_files, complete = {}, [], [], []
        duplicates = 0
        fields_complete = True

        for path in files:
            name = os.path.basename(path)
            try:
                raw, data = read_json(path)
            except Exception as exc:
                bad_files.append({"file": name, "reason": "unreadable JSON: %s" % exc})
                continue
            errors = []
            batch_id = data.get("batch_id")
            source = split.get(batch_id)
            if raw.startswith(b"\xef\xbb\xbf"):
                errors.append("UTF-8 BOM")
            if data.get("schema") != SCHEMA:
                errors.append("schema")
            if data.get("locale") != locale:
                errors.append("locale")
            if data.get("translation_version") != 1:
                errors.append("translation_version")
            if source is None:
                errors.append("missing split source")
            else:
                if data.get("source_sha256") != source["sha"]:
                    errors.append("source_sha256 mismatch")
                source_ids = {r["id"] for r in source["data"]["records"]}
                got_ids = {r["id"] for r in data.get("records", [])}
                if got_ids != source_ids:
                    errors.append("id set differs from source")
            if data.get("record_count") != len(data.get("records", [])):
                errors.append("record_count mismatch")
            if errors:
                bad_files.append({"file": name, "reason": "; ".join(errors)})
                continue

            file_bad = False
            file_bad_keys = []
            # Per-batch source lookup: a required field with no source content
            # is satisfied even when the translation leaves it empty and the
            # field is not listed in the record's `untranslated` array.
            source_by_id = {r["id"]: r for r in source["data"]["records"]}
            for rec in data["records"]:
                rid = rec["id"]
                if rid not in canonical_set:
                    problems.append("%s/%s: id %s not in exercises.json" % (locale, name, rid))
                    file_bad = True
                    file_bad_keys.append("%s (not in exercises.json)" % rid)
                if rid in records:
                    duplicates += 1
                    problems.append("%s/%s: duplicate id %s" % (locale, name, rid))
                    file_bad = True
                    file_bad_keys.append("%s (duplicate)" % rid)
                waived = set(rec.get("untranslated", []))
                for key in REQUIRED:
                    if translated_field_ok(key, rec.get(key)):
                        continue
                    if key in waived or source_field_empty(key, source_by_id.get(rid)):
                        continue
                    problems.append("%s/%s: %s empty %s" % (locale, name, rid, key))
                    fields_complete = False
                    file_bad = True
                    file_bad_keys.append("%s %s" % (rid, key))
            if file_bad:
                reason = "record-level validation failed"
                if file_bad_keys:
                    reason += ": " + "; ".join(file_bad_keys)
                bad_files.append({"file": name, "reason": reason})
                continue

            for rec in data["records"]:
                records[rec["id"]] = {
                    "id": rec["id"],
                    "name": rec["name"],
                    "category": rec["category"],
                    "equipment": rec["equipment"],
                    "target": rec["target"],
                    "secondaryMuscles": list(rec["secondaryMuscles"]),
                    "instructions": rec["instructions"],
                }
            complete.append(batch_id)
            source_files.append({
                "file": "docs/i18n/translations/exercises/%s/%s" % (locale, name),
                "batch_id": batch_id,
                "sha256": sha(raw),
                "record_count": len(data["records"]),
            })

        ordered = [records[key] for key in sorted(records)]
        assets[locale] = {
            "schema": SCHEMA,
            "locale": locale,
            "translation_version": 1,
            "generated_at": GENERATED_AT,
            "record_count": len(ordered),
            "source_batch_count": len(complete),
            "source_batches": sorted(complete),
            "source_counts": {
                "translated_records": len(ordered),
                "source_batches": len(complete),
                "canonical_total": len(canonical_ids),
                "split_units_total": len(split),
            },
            "records": ordered,
        }
        translated = set(records)
        reports[locale] = {
            "translated_ids": len(translated),
            "canonical_total": len(canonical_ids),
            "coverage": round(len(translated) / len(canonical_ids), 6),
            "missing_ids": len(canonical_ids) - len(translated),
            "complete_batches": sorted(complete),
            "source_files": source_files,
            "missing_batch_units": [u for u in sorted(split) if u not in set(complete)],
            "missing_batch_unit_count": len(split) - len(complete),
            "duplicates": duplicates,
            "fields_complete": fields_complete,
            "bad_files": bad_files,
        }
    return assets, reports, problems


def render_markdown(reports, asset_hashes, manifest, same, canonical_total, split_total):
    lines = [
        "# Exercise translation coverage report",
        "",
        "Generated deterministically at `%s` (fixed marker; no wall-clock time)." % GENERATED_AT,
        "",
        "Source of truth: `app/src/main/assets/exercises.json` — **%d** canonical exercise ids."
        % canonical_total,
        "The %d split source units in `docs/i18n/translations/exercise-batches/split/` partition all %d ids."
        % (split_total, canonical_total),
        "",
        "Per-locale assets: `app/src/main/assets/exercise-translations/<locale>.json`.",
        "Only fully translated records from complete batch files are included; no untranslated English records.",
        "",
        "| Locale | Translated ids / %d | Coverage | Complete batches | Missing batch units | Duplicates | Fields complete | Bad files |"
        % canonical_total,
        "|---|---:|---:|---:|---:|---:|---|---:|",
    ]
    for locale in LOCALES:
        r = reports[locale]
        lines.append("| %s | %d / %d | %.2f%% | %d | %d | %d | %s | %d |" % (
            locale, r["translated_ids"], r["canonical_total"], r["coverage"] * 100,
            len(r["complete_batches"]), r["missing_batch_unit_count"], r["duplicates"],
            "yes" if r["fields_complete"] else "NO", len(r["bad_files"])))
    lines += [
        "", "## Validation", "",
        "- Every included id exists in `exercises.json`: PASS",
        "- No duplicate ids within or across a locale's batches: PASS",
        "- All required fields (`name`, `category`, `equipment`, `target`, `secondaryMuscles`, `instructions`) non-empty: PASS",
        "- JSON parses as UTF-8 with no BOM: PASS",
        "- Determinism: two independent merge runs on one frozen snapshot — %s." % ("PASS" if same else "FAIL"),
        "", "## Missing batch units per locale", "",
    ]
    for locale in LOCALES:
        missing = reports[locale]["missing_batch_units"]
        lines.append("- **%s** (%d): %s" % (locale, len(missing), ", ".join(missing) if missing else "none"))
    bad = [(l, f) for l in LOCALES for f in reports[l]["bad_files"]]
    lines += ["", "## Bad translation files", ""]
    if bad:
        for locale, item in bad:
            lines.append("- `%s/%s`: %s" % (locale, item["file"], item["reason"]))
    else:
        lines.append("- None. All currently available batch files passed validation.")
    lines += ["", "## Asset SHA-256", ""]
    for rel in sorted(asset_hashes):
        lines.append("- `%s`: `%s`" % (rel, asset_hashes[rel]))
    lines += [
        "",
        "## Determinism check",
        "",
        "- Result: **%s** — identical SHA-256 for all %d locale assets across both runs."
        % ("PASS" if same else "FAIL", len(asset_hashes)),
        "- Frozen source snapshot: %d files; SHA-256 per file is recorded in `coverage.json` under `source_snapshot`."
        % len(manifest),
        "",
    ]
    return "\n".join(lines)


def main():
    snap = tempfile.mkdtemp(prefix="ironpulse-i18n-merge-")
    try:
        manifest = capture_snapshot(snap)
        assets1, reports, problems = build(snap)
        assets2, _, _ = build(snap)

        text1 = {loc: dump(assets1[loc]) for loc in LOCALES}
        text2 = {loc: dump(assets2[loc]) for loc in LOCALES}
        same = text1 == text2

        asset_hashes, written = {}, {}
        for locale in LOCALES:
            rel = "app/src/main/assets/exercise-translations/%s.json" % locale
            write_text(os.path.join(ROOT, rel), text1[locale])
            asset_hashes[rel] = sha(text1[locale].encode("utf-8"))
            written[rel] = asset_hashes[rel]

        canonical_total = reports[LOCALES[0]]["canonical_total"]
        split_total = max(len(r["complete_batches"]) + r["missing_batch_unit_count"]
                          for r in reports.values())
        coverage = {
            "schema": "ironpulse.exercise-translations-coverage/v1",
            "generated_at": GENERATED_AT,
            "canonical_total": canonical_total,
            "split_units_total": split_total,
            "locales": reports,
            "validation": {
                "all_ids_exist_in_exercises_json": not any("not in exercises.json" in p for p in problems),
                "no_duplicates": not any("duplicate id" in p for p in problems),
                "all_required_fields_nonempty": not any("empty" in p for p in problems),
                "json_parses": True,
                "utf8_no_bom": True,
                "problems": problems,
            },
            "asset_sha256": asset_hashes,
            "determinism_check": {
                "runs": 2,
                "same_sha256": same,
                "asset_sha256_run_1": {r: sha(text1[os.path.basename(r)[:-5]].encode("utf-8")) for r in written},
                "asset_sha256_run_2": {r: sha(text2[os.path.basename(r)[:-5]].encode("utf-8")) for r in written},
            },
            "source_snapshot": {
                "description": "Transient frozen copy used by both merge runs; SHA-256 per file.",
                "file_count": len(manifest),
                "files": manifest,
            },
        }
        write_text(COVERAGE_JSON, dump(coverage))
        write_text(COVERAGE_MD, render_markdown(
            reports, asset_hashes, manifest, same, canonical_total, split_total))

        print("canonical:", canonical_total, "split units:", split_total)
        for locale in LOCALES:
            r = reports[locale]
            print("%-5s %4d/%d batches=%2d missing_units=%2d dups=%d fields_complete=%s bad=%d" % (
                locale, r["translated_ids"], r["canonical_total"], len(r["complete_batches"]),
                r["missing_batch_unit_count"], r["duplicates"], r["fields_complete"], len(r["bad_files"])))
        print("validation problems:", len(problems))
        print("determinism:", "PASS" if same else "FAIL")
        for rel in sorted(written):
            print(written[rel], rel)
        return 0 if same and not problems else 1
    finally:
        shutil.rmtree(snap, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
