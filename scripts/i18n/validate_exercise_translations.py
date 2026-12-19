#!/usr/bin/env python3
"""Validate IronPulse exercise translations against the split English source units.

Source of truth: ``docs/i18n/translations/exercise-batches/split/*.json`` (the
``batch-NN-a.json`` / ``batch-NN-b.json`` units) plus ``split-manifest.json``.
Targets: ``docs/i18n/translations/exercises/<locale>/batch-NN-a.json`` etc., plus the merged
shipped assets ``app/src/main/assets/exercise-translations/<locale>.json`` when that directory
exists under ``--root`` (override with ``--assets-dir``; a missing per-locale asset is an error).

Validation happens at three levels:

  * **source unit** (66-70 ids per ``batch-NN-[ab].json``): schema, batch_id, record_count,
    source SHA-256, duplicate/missing ids;
  * **source batch union** (132-139 ids for ``batch-NN`` = its ``a`` + ``b`` units): both
    split units present, no id overlap, union size within range;
  * **locale output**: one translated file per source unit (matched by filename or by the
    document's ``batch_id``), exact id-set parity per unit, complete batch union coverage
    of all 1,334 ids, required document/record fields, empty fields, schema/locale/batch/
    source-hash correctness, and ``untranslated`` entries.

Translations identical to English are reported as warnings; use ``--allowlist`` / ``--allow``
to extend the built-in brand/token allowlist.
Unsplit ``batch-NN.json`` source units are also accepted; they form a one-unit batch.

Usage:

    python scripts/i18n/validate_exercise_translations.py
    python scripts/i18n/validate_exercise_translations.py --locale de --json
    python scripts/i18n/validate_exercise_translations.py --root /path/to/repo --strict

Exit codes: 0 = no errors, 1 = errors found, 2 = bad invocation / unreadable input.
``--strict`` promotes warnings to errors. Standard library only, Python 3.8+.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
from pathlib import Path

DEFAULT_ROOT = Path(__file__).resolve().parents[2]
SPLIT_REL = "docs/i18n/translations/exercise-batches/split"
TARGET_REL = "docs/i18n/translations/exercises"
ASSET_REL = "app/src/main/assets/exercise-translations"
EXPECTED_ID_COUNT = 1334
EXPECTED_LOCALES = ("de", "fr", "it", "zh-CN", "ja", "pt-BR", "es")
SOURCE_SCHEMA = "ironpulse.exercise-source-batch/v1"
MANIFEST_SCHEMA = "ironpulse.exercise-batch-split-manifest/v1"
TRANSLATION_SCHEMA = "ironpulse.exercise-translations/v1"
TRANSLATABLE_FIELDS = ("name", "category", "equipment", "target", "secondaryMuscles", "instructions")
DOC_REQUIRED = ("schema", "locale", "batch_id", "source_sha256", "translation_version",
                "record_count", "records")

# Size bands measured from the split manifest: 66-70 ids per unit, 132-139 per batch union.
UNIT_MIN_IDS, UNIT_MAX_IDS = 66, 70
BATCH_MIN_IDS, BATCH_MAX_IDS = 132, 139
SPLIT_NAME_RE = re.compile(r"^(batch-\d+)-([A-Za-z0-9]+)$")

DEFAULT_ALLOW = frozenset({
    "IronPulse", "Gemini", "AI", "API", "URL", "BMI", "1RM", "kg", "lb", "km", "mi",
    "s", "min", "h", "%", "OK", "IP", "GPS", "PDF", "XLSX", "PR", "RPE", "RIR",
    "AMRAP", "EMOM", "HIIT", "TUT", "BPM", "kg/lb", "km/mi", "kg / lb", "km / mi",
})


def as_ascii(value):
    return str(value).encode("ascii", "backslashreplace").decode("ascii")


class Report:
    def __init__(self, strict: bool = False):
        self.issues: list[dict] = []
        self.strict = strict

    def add(self, severity: str, code: str, message: str, **fields) -> None:
        if self.strict and severity == "warning":
            severity = "error"
        item = {"severity": severity, "code": code, "message": as_ascii(message)}
        item.update({k: as_ascii(v) if isinstance(v, (str, Path)) else v for k, v in fields.items()})
        self.issues.append(item)

    def error(self, code: str, message: str, **fields) -> None:
        self.add("error", code, message, **fields)

    def warn(self, code: str, message: str, **fields) -> None:
        self.add("warning", code, message, **fields)

    @property
    def errors(self) -> int:
        return sum(i["severity"] == "error" for i in self.issues)

    @property
    def warnings(self) -> int:
        return sum(i["severity"] == "warning" for i in self.issues)


def load_json(path: Path, report: Report, label: str) -> dict | None:
    try:
        raw = path.read_bytes()
    except OSError as exc:
        report.error("UNREADABLE_FILE", f"{label}: cannot read: {exc}", file=label)
        return None
    try:
        text = raw.decode("utf-8-sig")
    except UnicodeDecodeError as exc:
        report.error("INVALID_UTF8", f"{label}: invalid UTF-8: {exc}", file=label)
        return None
    try:
        doc = json.loads(text)
    except json.JSONDecodeError as exc:
        report.error("INVALID_JSON", f"{label}: invalid JSON: {exc}", file=label)
        return None
    if not isinstance(doc, dict):
        report.error("NOT_AN_OBJECT", f"{label}: top-level JSON value must be an object", file=label)
        return None
    return doc


def is_allowed_unchanged(value: str, allow: frozenset, patterns: tuple) -> bool:
    stripped = value.strip()
    if stripped in allow:
        return True
    if any(pattern.search(stripped) for pattern in patterns):
        return True
    return not re.search(r"[A-Za-z]", stripped)


def load_allowlist(path: Path | None, report: Report) -> tuple[frozenset, tuple]:
    values = set(DEFAULT_ALLOW)
    patterns: list = []
    if path is None:
        return frozenset(values), tuple(patterns)
    try:
        raw = path.read_text(encoding="utf-8")
    except (OSError, UnicodeDecodeError) as exc:
        report.error("ALLOWLIST_UNREADABLE", f"cannot read allowlist {path}: {exc}")
        return frozenset(values), tuple(patterns)
    try:
        doc = json.loads(raw)
    except json.JSONDecodeError:
        doc = None
    if isinstance(doc, dict):
        values.update(str(v) for v in doc.get("values", []))
        values.update(str(v) for v in doc.get("allow", []))
        for pattern in doc.get("patterns", []):
            try:
                patterns.append(re.compile(str(pattern)))
            except re.error as exc:
                report.error("ALLOWLIST_BAD_REGEX", f"bad regex {pattern!r}: {exc}")
    elif isinstance(doc, list):
        values.update(str(v) for v in doc)
    else:
        values.update(line.strip() for line in raw.splitlines()
                      if line.strip() and not line.lstrip().startswith("#"))
    return frozenset(values), tuple(patterns)


def batch_base(filename: str) -> str:
    """'batch-08-b.json' -> 'batch-08'; 'batch-08.json' -> 'batch-08'."""
    match = SPLIT_NAME_RE.match(Path(filename).stem)
    return match.group(1) if match else Path(filename).stem


def load_sources(split_dir: Path, report: Report, stats: dict):
    """Return (by_id, hashes, unit_ids, batch_ids, unit_names).

    by_id     : {id: source record} for all split units
    hashes    : {filename: sha256} expected for each source unit
    unit_ids  : {filename: [ids in source order]}
    batch_ids : {batch-NN: set(ids)} union of that batch's split units
    unit_names: set of all discovered source unit filenames
    """
    by_id: dict = {}
    hashes: dict = {}
    unit_ids: dict = {}
    batch_ids: dict = {}

    manifest_path = split_dir / "split-manifest.json"
    if not manifest_path.is_file():
        report.warn("MISSING_SPLIT_MANIFEST",
                    f"split manifest not found at {manifest_path}; source hashes taken from files")
    else:
        manifest = load_json(manifest_path, report, "exercise-batches/split/split-manifest.json")
        if manifest:
            if manifest.get("schema") != MANIFEST_SCHEMA:
                report.error("MANIFEST_SCHEMA", "split-manifest.json: wrong schema")
            for entry in manifest.get("splits", []):
                name = entry.get("split_file", "")
                if name in hashes:
                    report.error("MANIFEST_DUPLICATE_SPLIT", f"split-manifest.json: duplicate '{name}'")
                hashes[name] = entry.get("sha256", "")
            if manifest.get("total_records") != EXPECTED_ID_COUNT:
                report.error("MANIFEST_TOTAL_RECORDS",
                             f"split-manifest.json: total_records={manifest.get('total_records')}, "
                             f"expected {EXPECTED_ID_COUNT}")
            split_count = manifest.get("split_count")
            if split_count is not None and split_count != len(manifest.get("splits", [])):
                report.error("MANIFEST_SPLIT_COUNT",
                             f"split-manifest.json: split_count={split_count}, "
                             f"entries={len(manifest.get('splits', []))}")

    files = sorted(split_dir.glob("batch-*.json"))
    if not files:
        report.error("NO_SOURCE_BATCHES", f"no split source units under {split_dir}")
        return by_id, hashes, unit_ids, batch_ids, set()

    stats["source_units"] = len(files)
    declared_unit_counts = {}
    if manifest_path.is_file():
        manifest = load_json(manifest_path, report, "exercise-batches/split/split-manifest.json")
        if manifest:
            declared_unit_counts = {e.get("split_file"): e.get("record_count")
                                    for e in manifest.get("splits", [])}

    for path in files:
        label = f"exercise-batches/split/{path.name}"
        doc = load_json(path, report, label)
        if doc is None:
            continue
        if doc.get("schema") != SOURCE_SCHEMA:
            report.error("SOURCE_SCHEMA", f"{label}: wrong schema {doc.get('schema')!r}", file=label)
        if doc.get("batch_id") != path.stem:
            report.error("SOURCE_BATCH_ID", f"{label}: batch_id={doc.get('batch_id')!r}, "
                         f"expected {path.stem!r}", file=label)
        records = doc.get("records")
        if not isinstance(records, list):
            report.error("SOURCE_RECORDS_TYPE", f"{label}: records must be a list", file=label)
            continue
        if doc.get("record_count") != len(records):
            report.error("SOURCE_RECORD_COUNT", f"{label}: record_count={doc.get('record_count')}, "
                         f"actual {len(records)}", file=label)
        declared = declared_unit_counts.get(path.name)
        if declared is not None and declared != len(records):
            report.error("SOURCE_UNIT_COUNT_MISMATCH",
                         f"{label}: {len(records)} records, split manifest declares {declared}",
                         file=label)
        if not UNIT_MIN_IDS <= len(records) <= UNIT_MAX_IDS:
            report.error("UNIT_SIZE_OUT_OF_RANGE",
                         f"{label}: {len(records)} ids, expected {UNIT_MIN_IDS}-{UNIT_MAX_IDS}",
                         file=label)
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        if path.name in hashes:
            if hashes[path.name] != digest:
                report.error("SOURCE_HASH_MISMATCH",
                             f"{label}: sha256 {digest} != manifest {hashes[path.name]}", file=label)
        else:
            report.warn("SOURCE_HASH_UNDECLARED", f"{label}: no sha256 in split manifest", file=label)
            hashes[path.name] = digest

        unit_ids[path.name] = []
        base = batch_base(path.name)
        batch_set = batch_ids.setdefault(base, set())
        for record in records:
            if not isinstance(record, dict):
                report.error("SOURCE_RECORD_TYPE", f"{label}: record is not an object", file=label)
                continue
            rid = record.get("id")
            if not isinstance(rid, str) or not rid.strip():
                report.error("SOURCE_ID_MISSING", f"{label}: record without an id", file=label)
                continue
            unit_ids[path.name].append(rid)
            for field in TRANSLATABLE_FIELDS:
                if field not in record:
                    report.warn("SOURCE_FIELD_MISSING",
                                f"{label}/{rid}: source field '{field}' missing",
                                file=label, id=rid, field=field)
            if rid in by_id:
                report.error("SOURCE_DUPLICATE_ID",
                             f"{label}: duplicate id '{rid}' (also in {by_id[rid]['file']})",
                             file=label, id=rid)
                continue
            if rid in batch_set:
                report.error("BATCH_DUPLICATE_ID",
                             f"{label}: id '{rid}' already present in batch {base}",
                             file=label, id=rid, batch=base)
            batch_set.add(rid)
            by_id[rid] = {**record, "file": label}

    # Batch-union checks: a complete batch has its expected split units and 132-139 ids.
    units_by_batch: dict = {}
    for name in sorted(unit_ids):
        units_by_batch.setdefault(batch_base(name), []).append(name)
    for base, names in sorted(units_by_batch.items()):
        suffix_match = [SPLIT_NAME_RE.match(n) for n in names]
        suffixes = {m.group(2) for m in suffix_match if m}
        if suffixes and "a" in suffixes and "b" not in suffixes:
            report.error("BATCH_MISSING_SPLIT",
                         f"batch {base}: only the 'a' split unit is present", batch=base)
        elif suffixes and "b" in suffixes and "a" not in suffixes:
            report.error("BATCH_MISSING_SPLIT",
                         f"batch {base}: only the 'b' split unit is present", batch=base)
        size = len(batch_ids.get(base, set()))
        if not BATCH_MIN_IDS <= size <= BATCH_MAX_IDS:
            report.error("BATCH_UNION_SIZE_OUT_OF_RANGE",
                         f"batch {base}: union has {size} ids, expected "
                         f"{BATCH_MIN_IDS}-{BATCH_MAX_IDS}", batch=base)
        stats.setdefault("batch_unions", {})[base] = size

    stats["source_ids"] = len(by_id)
    if len(by_id) != EXPECTED_ID_COUNT:
        report.error("SOURCE_COVERAGE",
                     f"split sources contain {len(by_id)} unique ids, expected {EXPECTED_ID_COUNT}")
    return by_id, hashes, unit_ids, batch_ids, set(unit_ids)


def source_field_empty(field: str, source: dict) -> bool:
    """Whether the English source field itself has no translatable content.

    Mirrors the shipped-asset merger: an absent/null field, an empty/whitespace string, or an
    empty secondaryMuscles list counts as empty. A waiver is only legitimate for such a field.
    """
    if not isinstance(source, dict) or field not in source or source[field] is None:
        return True
    src_value = source[field]
    if field == "secondaryMuscles":
        return isinstance(src_value, list) and not src_value
    return isinstance(src_value, str) and not src_value.strip()


def check_record(record: dict, source: dict, label: str, rid: str,
                 report: Report, stats: dict, allow: frozenset, patterns: tuple,
                 excuse_source_empty: bool = False) -> None:
    if "notes" in record:
        report.error("NOTES_TRANSLATED", f"{label}/{rid}: 'notes' must not be translated",
                     file=label, id=rid)
    waived = record.get("untranslated", [])
    if not isinstance(waived, list):
        report.error("UNTRANSLATED_TYPE", f"{label}/{rid}: 'untranslated' must be a list",
                     file=label, id=rid)
        waived = []
    else:
        if len(waived) != len(set(waived)):
            report.error("UNTRANSLATED_DUPLICATE",
                         f"{label}/{rid}: duplicate entries in 'untranslated'", file=label, id=rid)
        for field in waived:
            if field not in TRANSLATABLE_FIELDS:
                report.error("UNTRANSLATED_UNKNOWN_FIELD",
                             f"{label}/{rid}: unknown field '{field}' in 'untranslated'",
                             file=label, id=rid, field=str(field))
            elif field not in source:
                report.error("UNTRANSLATED_MISSING_SOURCE",
                             f"{label}/{rid}: waived field '{field}' missing from source",
                             file=label, id=rid, field=field)
            elif not source_field_empty(field, source):
                report.warn("WAIVED_SOURCE_NONEMPTY",
                            f"{label}/{rid}: waived field '{field}' has English source content; "
                            f"a waiver only excuses a missing translation when the source field "
                            f"itself is empty",
                            file=label, id=rid, field=field)
    stats["untranslated_entries"] += len(waived)

    for field in TRANSLATABLE_FIELDS:
        if (field in waived or excuse_source_empty) and source_field_empty(field, source):
            # A waiver (or the merged-asset check) excuses a missing/empty translation only
            # when the English source field itself has no content. A present value must still
            # be correctly typed, and a waived field whose source is non-empty falls through
            # to the full presence/type/emptiness/parity checks below instead of skipping them.
            if field in record:
                value = record[field]
                if field == "secondaryMuscles":
                    if not isinstance(value, list) or any(not isinstance(i, str) for i in value):
                        report.error("FIELD_TYPE", f"{label}/{rid}: '{field}' must be a list of strings",
                                     file=label, id=rid, field=field)
                elif not isinstance(value, str):
                    report.error("FIELD_TYPE", f"{label}/{rid}: '{field}' must be a string",
                                 file=label, id=rid, field=field)
            continue
        if field not in record:
            report.error("MISSING_FIELD", f"{label}/{rid}: missing field '{field}'",
                         file=label, id=rid, field=field)
            continue
        value = record[field]
        if field == "secondaryMuscles":
            if not isinstance(value, list):
                report.error("FIELD_TYPE", f"{label}/{rid}: '{field}' must be a list",
                             file=label, id=rid, field=field)
                continue
            src_value = source.get(field, [])
            if isinstance(src_value, list) and len(value) != len(src_value):
                report.error("MUSCLE_COUNT_MISMATCH",
                             f"{label}/{rid}: {len(value)} secondaryMuscles, source has {len(src_value)}",
                             file=label, id=rid, field=field)
            for index, item in enumerate(value):
                if not isinstance(item, str) or not item.strip():
                    report.error("EMPTY_FIELD", f"{label}/{rid}: empty secondaryMuscles[{index}]",
                                 file=label, id=rid, field=field)
                elif isinstance(src_value, list) and index < len(src_value) \
                        and item == src_value[index] \
                        and not is_allowed_unchanged(item, allow, patterns):
                    report.warn("UNTRANSLATED_IDENTICAL",
                                f"{label}/{rid}/{field}[{index}]: identical to English {item!r}",
                                file=label, id=rid, field=field)
            continue
        if not isinstance(value, str):
            report.error("FIELD_TYPE", f"{label}/{rid}: '{field}' must be a string",
                         file=label, id=rid, field=field)
            continue
        if not value.strip():
            report.error("EMPTY_FIELD", f"{label}/{rid}: empty '{field}'",
                         file=label, id=rid, field=field)
            continue
        src_value = source.get(field)
        if isinstance(src_value, str) and value == src_value \
                and not is_allowed_unchanged(value, allow, patterns):
            report.warn("UNTRANSLATED_IDENTICAL",
                        f"{label}/{rid}/{field}: identical to English {value!r}",
                        file=label, id=rid, field=field)


def validate_locale(locale: str, target_dir: Path, by_id: dict, hashes: dict,
                    unit_ids: dict, batch_ids: dict, unit_names: set, report: Report,
                    stats: dict, allow: frozenset, patterns: tuple,
                    missing_is_error: bool = False) -> None:
    key = f"exercises/{locale}"
    if not target_dir.is_dir():
        emit = report.error if missing_is_error else report.warn
        emit("MISSING_LOCALE_DIR", f"{key}: locale directory not found ({target_dir})", locale=locale)
        return
    paths = sorted(target_dir.glob("*.json"))
    if not paths:
        report.warn("EMPTY_LOCALE_DIR", f"{key}: no JSON files", locale=locale)
        return

    seen: dict[str, str] = {}          # id -> translated file
    seen_by_unit: dict[str, set] = {}  # source unit filename -> ids in translated file
    versions: set = set()
    files_checked = 0
    records_checked = 0

    for path in paths:
        label = f"{key}/{path.name}"
        doc = load_json(path, report, label)
        if doc is None:
            continue
        files_checked += 1
        for field in DOC_REQUIRED:
            if field not in doc:
                report.error("MISSING_DOC_FIELD", f"{label}: missing document field '{field}'",
                             file=label, locale=locale, field=field)

        if doc.get("schema") != TRANSLATION_SCHEMA:
            report.error("SCHEMA", f"{label}: wrong schema {doc.get('schema')!r}",
                         file=label, locale=locale)
        if doc.get("locale") != locale:
            report.error("LOCALE_MISMATCH",
                         f"{label}: locale={doc.get('locale')!r}, expected {locale!r}",
                         file=label, locale=locale)
        batch_id = doc.get("batch_id")
        versions.add(str(doc.get("translation_version")))

        # Match a translated file to its English split unit: filename first, then batch_id.
        source_name = None
        if path.name in unit_names:
            source_name = path.name
        elif isinstance(batch_id, str) and f"{batch_id}.json" in unit_names:
            source_name = f"{batch_id}.json"
        if source_name is None:
            report.error("NO_SOURCE_UNIT", f"{label}: no split source unit matches this file",
                         file=label, locale=locale)
            continue
        if source_name in seen_by_unit:
            report.error("DUPLICATE_SOURCE_UNIT",
                         f"{label}: source unit '{source_name}' is already covered by another file",
                         file=label, locale=locale, unit=source_name)
            continue
        if batch_id != Path(source_name).stem:
            report.error("BATCH_ID_MISMATCH",
                         f"{label}: batch_id={batch_id!r}, expected {Path(source_name).stem!r}",
                         file=label, locale=locale)
        expected_hash = hashes.get(source_name, "")
        if doc.get("source_sha256") != expected_hash:
            report.error("SOURCE_HASH_MISMATCH",
                         f"{label}: source_sha256={doc.get('source_sha256')!r}, "
                         f"expected {expected_hash!r}", file=label, locale=locale)
        expected_source_file = f"{SPLIT_REL}/{source_name}"
        if "source_file" in doc and doc["source_file"] != expected_source_file:
            report.warn("SOURCE_FILE_MISMATCH",
                        f"{label}: source_file={doc['source_file']!r}, "
                        f"expected {expected_source_file!r}", file=label, locale=locale)

        records = doc.get("records")
        if not isinstance(records, list):
            report.error("RECORDS_TYPE", f"{label}: records must be a list", file=label, locale=locale)
            continue
        if doc.get("record_count") != len(records):
            report.error("RECORD_COUNT", f"{label}: record_count={doc.get('record_count')}, "
                         f"actual {len(records)}", file=label, locale=locale)
        expected_count = len(unit_ids.get(source_name, []))
        if expected_count and len(records) != expected_count:
            report.error("UNIT_RECORD_COUNT_MISMATCH",
                         f"{label}: {len(records)} records, source unit has {expected_count}",
                         file=label, locale=locale, unit=source_name)

        unit_seen: set = set()
        for record in records:
            if not isinstance(record, dict):
                report.error("RECORD_TYPE", f"{label}: record is not an object", file=label, locale=locale)
                continue
            rid = record.get("id")
            if not isinstance(rid, str) or not rid.strip():
                report.error("ID_MISSING", f"{label}: record without an id", file=label, locale=locale)
                continue
            records_checked += 1
            unit_seen.add(rid)
            if rid in seen:
                report.error("DUPLICATE_ID", f"{label}: duplicate id '{rid}' (also in {seen[rid]})",
                             file=label, locale=locale, id=rid)
                continue
            seen[rid] = label
            if rid not in by_id:
                report.error("EXTRA_ID", f"{label}: id '{rid}' is not in the English sources",
                             file=label, locale=locale, id=rid)
                continue
            check_record(record, by_id[rid], label, rid, report, stats, allow, patterns)
        seen_by_unit[source_name] = unit_seen

        # Per-split-unit id-set parity: a unit must mirror exactly its English counterpart.
        expected_ids = set(unit_ids.get(source_name, []))
        if expected_ids:
            unit_missing = sorted(expected_ids - unit_seen)
            unit_extra = sorted(unit_seen - expected_ids)
            if unit_missing or unit_extra:
                report.error("UNIT_ID_SET_MISMATCH",
                             f"{label}: ids differ from source unit '{source_name}' "
                             f"(missing {unit_missing[:8]}, extra {unit_extra[:8]})",
                             file=label, locale=locale, unit=source_name)

    if len(versions) > 1:
        report.error("VERSION_INCONSISTENT",
                     f"{key}: translation_version differs between units: {sorted(versions)}",
                     locale=locale)

    # Per-split-unit coverage: every English source unit needs a translated counterpart.
    missing_units = sorted(set(unit_names) - set(seen_by_unit))
    if missing_units:
        report.error("MISSING_SPLIT_UNITS",
                     f"{key}: {len(missing_units)} of {len(unit_names)} source units have no "
                     f"translation (e.g. {missing_units[:8]})",
                     locale=locale, count=len(missing_units))

    # Per-batch-union coverage: a + b together must cover the full English batch id set.
    locale_batches: dict = {}
    for source_name, ids in seen_by_unit.items():
        locale_batches.setdefault(batch_base(source_name), set()).update(ids)
    for base, expected_ids in sorted(batch_ids.items()):
        # A batch with no translated unit at all is already reported by MISSING_SPLIT_UNITS
        # / MISSING_IDS; only check unions that actually have a translated unit present.
        if base not in locale_batches:
            continue
        actual_ids = locale_batches[base]
        if actual_ids != expected_ids:
            batch_missing = sorted(expected_ids - actual_ids)
            batch_extra = sorted(actual_ids - expected_ids)
            report.error("BATCH_UNION_MISMATCH",
                         f"{key}/batch {base}: ids differ from English union "
                         f"({len(batch_missing)} missing, {len(batch_extra)} extra)",
                         locale=locale, batch=base)

    missing = sorted(set(by_id) - set(seen))
    if missing:
        report.error("MISSING_IDS",
                     f"{key}: {len(missing)} of {len(by_id)} source ids missing "
                     f"(e.g. {missing[:8]})", locale=locale, count=len(missing))

    stats["locales"][locale] = {
        "files": files_checked,
        "records": records_checked,
        "units_covered": len(set(unit_names) & set(seen_by_unit)),
        "units_expected": len(unit_names),
        "batches_covered": sum(1 for b, ids in batch_ids.items()
                               if locale_batches.get(b, set()) == ids),
        "batches_expected": len(batch_ids),
        "ids_covered": len(set(seen) & set(by_id)),
        "ids_expected": len(by_id),
        "missing_ids": len(missing),
    }


def validate_asset_locale(locale: str, asset_path: Path, by_id: dict, report: Report,
                          stats: dict, allow: frozenset, patterns: tuple,
                          canonical_ids: set | None = None) -> None:
    """Validate one merged shipped asset (app/src/main/assets/exercise-translations/<locale>.json).

    The merged file is what actually ships, so id parity against the split English sources and
    per-field completeness (source-empty fields excused, as the merger allows) are checked here,
    not only in the per-batch intermediates the merger reads.
    """
    key = f"assets/{locale}"
    doc = load_json(asset_path, report, key)
    if doc is None:
        return
    if doc.get("schema") != TRANSLATION_SCHEMA:
        report.error("ASSET_SCHEMA", f"{key}: wrong schema {doc.get('schema')!r}",
                     file=key, locale=locale)
    if doc.get("locale") != locale:
        report.error("ASSET_LOCALE_MISMATCH",
                     f"{key}: locale={doc.get('locale')!r}, expected {locale!r}",
                     file=key, locale=locale)
    records = doc.get("records")
    if not isinstance(records, list):
        report.error("ASSET_RECORDS_TYPE", f"{key}: records must be a list",
                     file=key, locale=locale)
        return
    if doc.get("record_count") != len(records):
        report.error("ASSET_RECORD_COUNT",
                     f"{key}: record_count={doc.get('record_count')}, actual {len(records)}",
                     file=key, locale=locale)
    seen: set = set()
    for record in records:
        if not isinstance(record, dict):
            report.error("RECORD_TYPE", f"{key}: record is not an object",
                         file=key, locale=locale)
            continue
        rid = record.get("id")
        if not isinstance(rid, str) or not rid.strip():
            report.error("ID_MISSING", f"{key}: record without an id",
                         file=key, locale=locale)
            continue
        if rid in seen:
            report.error("DUPLICATE_ID", f"{key}: duplicate id '{rid}'",
                         file=key, locale=locale, id=rid)
            continue
        seen.add(rid)
        # Parity is against the canonical shipped exercises.json when available: the split
        # sources can legitimately hold ids the canonical catalog (and hence the merged
        # assets) does not carry.
        expected_ids = canonical_ids if canonical_ids is not None else set(by_id)
        if rid not in expected_ids:
            report.error("EXTRA_ID", f"{key}: id '{rid}' is not in the canonical exercises",
                         file=key, locale=locale, id=rid)
            continue
        if rid not in by_id:
            report.error("ASSET_SOURCE_MISSING",
                         f"{key}: id '{rid}' has no split English source to check fields against",
                         file=key, locale=locale, id=rid)
            continue
        check_record(record, by_id[rid], key, rid, report, stats, allow, patterns,
                     excuse_source_empty=True)
    expected_ids = canonical_ids if canonical_ids is not None else set(by_id)
    missing = sorted(expected_ids - seen)
    if missing:
        report.error("ASSET_MISSING_IDS",
                     f"{key}: {len(missing)} of {len(by_id)} source ids missing "
                     f"(e.g. {missing[:8]})",
                     locale=locale, count=len(missing))
    stats.setdefault("assets", {})[locale] = {
        "records": len(records),
        "ids_covered": len(seen & expected_ids),
        "ids_expected": len(expected_ids),
    }

def main() -> int:
    def configure_stdout():
        try:
            sys.stdout.reconfigure(encoding="utf-8", errors="backslashreplace")
            sys.stderr.reconfigure(encoding="utf-8", errors="backslashreplace")
        except AttributeError:
            pass

    configure_stdout()
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--root", type=Path, default=DEFAULT_ROOT,
                        help="repository root (default: inferred from this script)")
    parser.add_argument("--split-dir", type=Path, help="directory with split source units")
    parser.add_argument("--exercises-root", type=Path, help="directory with per-locale translations")
    parser.add_argument("--assets-dir", type=Path,
                        help="directory with merged shipped assets (default: "
                             "app/src/main/assets/exercise-translations under --root; "
                             "skipped when that directory does not exist)")
    parser.add_argument("--locale", action="append", dest="locales",
                        help="validate only this locale (repeatable)")
    parser.add_argument("--allowlist", type=Path,
                        help="JSON list/object or plain-text allowlist of unchanged values")
    parser.add_argument("--allow", action="append", default=[], metavar="VALUE",
                        help="additional value allowed to stay identical to English (repeatable)")
    parser.add_argument("--require-all-locales", action="store_true",
                        help="fail when an expected locale directory is missing")
    parser.add_argument("--json", action="store_true", help="emit a single JSON document")
    parser.add_argument("--strict", action="store_true", help="treat warnings as errors")
    args = parser.parse_args()

    report = Report(strict=args.strict)
    stats: dict = {"locales": {}, "untranslated_entries": 0}
    root = args.root.resolve()
    try:
        split_dir = (args.split_dir or root / SPLIT_REL).resolve()
        target_root = (args.exercises_root or root / TARGET_REL).resolve()
        by_id, hashes, unit_ids, batch_ids, unit_names = load_sources(split_dir, report, stats)
        allow, patterns = load_allowlist(args.allowlist, report)
        allow = frozenset(set(allow) | set(args.allow))
        if args.locales:
            locales = list(dict.fromkeys(args.locales))
        else:
            present = [d.name for d in sorted(target_root.iterdir()) if d.is_dir()] \
                if target_root.is_dir() else []
            locales = list(dict.fromkeys(list(EXPECTED_LOCALES) + present))
        for locale in locales:
            validate_locale(locale, target_root / locale, by_id, hashes, unit_ids, batch_ids,
                            unit_names, report, stats, allow, patterns,
                            missing_is_error=args.require_all_locales)
        # Also validate the merged shipped assets when present: they are what the app reads,
        # and the intermediates passing does not prove the merge output is complete.
        asset_root = (args.assets_dir or root / ASSET_REL).resolve()
        canonical_ids = None
        canonical_path = root / "app/src/main/assets/exercises.json"
        if canonical_path.is_file():
            try:
                canonical_doc = json.loads(canonical_path.read_text(encoding="utf-8-sig"))
                canonical_records = canonical_doc if isinstance(canonical_doc, list) \
                    else canonical_doc.get("records", [])
                canonical_ids = {str(r["id"]) for r in canonical_records
                                 if isinstance(r, dict) and r.get("id") is not None}
            except (OSError, UnicodeError, json.JSONDecodeError) as exc:
                report.error("CANONICAL_UNREADABLE",
                             f"assets/exercises.json: cannot read canonical ids: {exc}",
                             file="assets/exercises.json")
        if asset_root.is_dir():
            for locale in locales:
                asset_path = asset_root / f"{locale}.json"
                if not asset_path.is_file():
                    report.error("MISSING_ASSET",
                                 f"assets/{locale}: shipped asset not found ({asset_path})",
                                 locale=locale)
                    continue
                validate_asset_locale(locale, asset_path, by_id, report, stats,
                                      allow, patterns, canonical_ids=canonical_ids)
        stats["assets_checked"] = sorted(stats.get("assets", {}))
        stats["locales_validated"] = list(locales)
    except OSError as exc:
        report.error("UNREADABLE_INPUT", f"unreadable input: {exc}")
    except UnicodeError as exc:
        report.error("ENCODING_ERROR", f"encoding error: {exc}")

    ok = report.errors == 0
    if args.json:
        payload = {
            "tool": "validate_exercise_translations",
            "root": str(root),
            "ok": ok,
            "summary": {"errors": report.errors, "warnings": report.warnings,
                        "issues": len(report.issues)},
            "stats": stats,
            "issues": report.issues,
        }
        print(json.dumps(payload, ensure_ascii=True, indent=2, sort_keys=False))
    else:
        for issue in report.issues:
            print(f"{issue['severity'].upper():7} {issue['code']:26} {issue['message']}")
        print(f"\n{report.errors} errors, {report.warnings} warnings "
              f"({len(report.issues)} issues total)")
        print(f"Source: {stats.get('source_units', 0)} units / "
              f"{len(stats.get('batch_unions', {}))} batches / {stats.get('source_ids', 0)} ids")
        for locale, data in stats.get("locales", {}).items():
            print(f"  {locale}: units {data['units_covered']}/{data['units_expected']}, "
                  f"batches {data['batches_covered']}/{data['batches_expected']}, "
                  f"ids {data['ids_covered']}/{data['ids_expected']}")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
