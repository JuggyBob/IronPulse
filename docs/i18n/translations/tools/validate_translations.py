#!/usr/bin/env python3
"""Validate IronPulse translation source artifacts and (when present) locale outputs.

Checks: JSON schema/encoding, source batch + manifest integrity, glossary integrity and
parity, UI catalog integrity, UI translation parity, Android resource parity, placeholder
and plural completeness, exercise field completeness, accidental English fallback and
glossary consistency across 8 locales.

Usage: see docs/i18n/translations/validation-plan.md section 3.

    python docs/i18n/translations/tools/validate_translations.py --source-only

Exit 0 = pass, 1 = errors, 2 = bad invocation/unreadable input. --strict promotes warnings.
"""

from __future__ import annotations

import argparse
import collections
import csv
import hashlib
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
TRANS = ROOT / "docs" / "i18n" / "translations"
BATCH_DIR = TRANS / "exercise-batches"
EXERCISES_CSV = ROOT / "docs" / "i18n" / "audit" / "exercises.csv"
UI_CSV = ROOT / "docs" / "i18n" / "audit" / "ui-strings.csv"
SOURCE_GLOSSARY = TRANS / "glossary-terms.json"

LOCALES = ("de", "fr", "it", "zh-CN", "ja", "pt-BR", "es")
ALL_LOCALES = ("en",) + LOCALES
RES_DIRS = {
    "values": "en",
    "values-de": "de",
    "values-fr": "fr",
    "values-it": "it",
    "values-zh-rCN": "zh-CN",
    "values-ja": "ja",
    "values-pt-rBR": "pt-BR",
    "values-es": "es",
}
PLURAL_REQUIRED = {
    "en": {"one", "other"}, "de": {"one", "other"}, "fr": {"one", "other"},
    "it": {"one", "other"}, "es": {"one", "other"}, "pt-BR": {"one", "other"},
    "ja": {"other"}, "zh-CN": {"other"},
}
ANDROID_QUANTITIES = {"zero", "one", "two", "few", "many", "other"}

SCHEMAS = {
    "ironpulse.exercise-source-batch/v1",
    "ironpulse.exercise-batch-manifest/v1",
    "ironpulse.glossary/v1",
    "ironpulse.exercise-translations/v1",
    "ironpulse.ui-translations/v1",
}

FIELD_NAMES = ("name", "category", "equipment", "target", "secondaryMuscles", "instructions")
EQUIPMENT = {
    "Assisted", "Band", "Bar & Vest", "Barbell", "Bodyweight", "Bosu ball", "Cable",
    "Dip Belt / Parallel Bars", "Dip Belt / Pull-up Bar", "Dumbbell", "Dumbbell / Barbell",
    "Elliptical machine", "Ez barbell", "Gymnastic Rings & Vest", "Hammer", "Kettlebell",
    "Leverage machine", "Medicine ball", "Olympic barbell", "Resistance band",
    "Rings / Dip Belt", "Roller", "Rope", "Skierg machine", "Sled machine", "Smith machine",
    "Stability ball", "Stationary bike", "Stepmill machine", "Tire", "Trap bar",
    "Upper body ergometer", "Weight Plate", "Weight Plate / Machine", "Weight Plate / Vest",
    "Weighted", "Wheel roller",
}
BODY_PARTS = {"chest", "back", "shoulders", "upper arms", "lower arms", "waist",
              "upper legs", "lower legs", "cardio", "neck"}
EXERCISE_TYPES = {"STANDARD_WEIGHT", "ADDED_WEIGHT", "PURE_BODYWEIGHT", "CARDIO"}
FIELDS = {"reps", "weight", "addedWeight", "holdSeconds", "timeSeconds", "distanceKm"}
CATEGORIES = {"Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Calisthenics"}

ALLOW_UNCHANGED = {
    "IronPulse", "Gemini", "AI", "API", "URL", "BMI", "1RM", "kg", "lb", "km", "mi",
    "s", "min", "%", "degree", "OK", "IP", "GPS", "PDF", "XLSX", "PR", "RPE", "RIR",
    "AMRAP", "EMOM", "HIIT", "TUT", "BPM", "kg/lb", "km/mi", "kg / lb", "km / mi",
}
KEY_RE = re.compile(r"^[a-z][a-z0-9_]*$")
FORMAT_TOKEN_RE = re.compile(r"%(?:\d+\$)?[-+#0 ]*[\d.]*[a-zA-Z]")
BARE_TOKEN_RE = re.compile(r"%(?!\d+\$)(?!%)[a-zA-Z]")


class Report:
    def __init__(self, strict: bool = False):
        self.errors: list[str] = []
        self.warnings: list[str] = []
        self.notes: list[str] = []
        self.strict = strict

    def error(self, message: str) -> None:
        self.errors.append(message)

    def warn(self, message: str) -> None:
        if self.strict:
            self.errors.append("STRICT: " + message)
        else:
            self.warnings.append(message)

    def note(self, message: str) -> None:
        self.notes.append(message)

    def check(self, condition: bool, message: str) -> bool:
        if not condition:
            self.error(message)
        return condition

    def finish(self) -> int:
        for line in self.notes:
            print("NOTE  " + line)
        for line in self.warnings:
            print("WARN  " + line)
        for line in self.errors:
            print("ERROR " + line)
        print(f"\n{len(self.errors)} errors, {len(self.warnings)} warnings, {len(self.notes)} notes")
        return 1 if self.errors else 0


def read_bytes(path: Path, report: Report) -> bytes | None:
    try:
        return path.read_bytes()
    except OSError as exc:
        report.error(f"cannot read {path.relative_to(ROOT)}: {exc}")
        return None


def load_json(path: Path, report: Report) -> dict | None:
    raw = read_bytes(path, report)
    if raw is None:
        return None
    label = path.relative_to(ROOT).as_posix()
    if raw.startswith(b"\xef\xbb\xbf"):
        report.error(f"{label}: UTF-8 BOM is not allowed")
    if b"\r" in raw:
        report.error(f"{label}: CR byte found; LF line endings required")
    if not raw.endswith(b"\n"):
        report.error(f"{label}: missing final newline")
    try:
        text = raw.decode("utf-8")
    except UnicodeDecodeError as exc:
        report.error(f"{label}: invalid UTF-8: {exc}")
        return None
    if "\ufffd" in text:
        report.error(f"{label}: U+FFFD replacement character found")
    try:
        data = json.loads(text)
    except json.JSONDecodeError as exc:
        report.error(f"{label}: invalid JSON: {exc}")
        return None
    if not isinstance(data, dict):
        report.error(f"{label}: top-level JSON value must be an object")
        return None
    schema = data.get("schema")
    if schema is not None and schema not in SCHEMAS:
        report.error(f"{label}: unknown schema '{schema}'")
    for key in data:
        if key.startswith("x_"):
            continue
    return data


def file_sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def format_tokens(value: str, report: Report, label: str) -> collections.Counter:
    if BARE_TOKEN_RE.search(value):
        report.error(f"{label}: bare %s/%d/%f token; use positional %1$s etc.")
    if "${" in value:
        report.error(f"{label}: literal Kotlin ${{...}} template left in a translation")
    return collections.Counter(FORMAT_TOKEN_RE.findall(value.replace("%%", "")))


def is_unchanged_allowed(value: str) -> bool:
    if value in ALLOW_UNCHANGED:
        return True
    # No Latin letters -> numeric/symbol/emoji/CJK text; not an English fallback.
    return not re.search(r"[A-Za-z]", value)


def load_csv(path: Path, report: Report) -> list[dict] | None:
    try:
        with path.open("r", encoding="utf-8", newline="") as handle:
            return list(csv.DictReader(handle))
    except OSError as exc:
        report.error(f"cannot read {path.relative_to(ROOT)}: {exc}")
        return None


def term_map(glossary: dict) -> dict[tuple[str, str], str]:
    mapping: dict[tuple[str, str], str] = {}
    for section in glossary.get("sections", []):
        section_id = section.get("id", "")
        for item in section.get("terms", []):
            source = item.get("term")
            translated = source  # source glossary: identity; locale file overrides this
            if isinstance(source, str):
                mapping[(section_id, source)] = translated
    return mapping


def locale_glossary_map(path: Path, source: dict, report: Report) -> dict[tuple[str, str], str]:
    locale_doc = load_json(path, report)
    if locale_doc is None:
        return {}
    result: dict[tuple[str, str], str] = {}
    src_sections = {s["id"]: s for s in source.get("sections", [])}
    loc_sections = {s.get("id"): s for s in locale_doc.get("sections", [])}
    unchanged = 0
    if set(src_sections) != set(loc_sections):
        report.error(f"{path.name}: section ids differ from source glossary")
    for section_id, src_section in src_sections.items():
        loc_section = loc_sections.get(section_id)
        if loc_section is None:
            continue
        src_terms = [t.get("term") for t in src_section.get("terms", [])]
        loc_terms = [t.get("term") for t in loc_section.get("terms", [])]
        if len(src_terms) != len(loc_terms):
            report.error(f"{path.name}/{section_id}: term count differs from source")
            continue
        for source_term, translated_term in zip(src_terms, loc_terms):
            if not isinstance(translated_term, str) or not translated_term.strip():
                report.error(f"{path.name}/{section_id}: empty translated term for '{source_term}'")
                continue
            if source_term in ALLOW_UNCHANGED and translated_term == source_term:
                unchanged += 1
            result[(section_id, source_term)] = translated_term
    if unchanged:
        report.note(f"{path.name}: {unchanged} intentionally unchanged non-translatable terms")
    return result


# ---------------------------------------------------------------- source checks

def check_source_only(report: Report) -> None:
    manifest_path = BATCH_DIR / "manifest.json"
    manifest = load_json(manifest_path, report)
    if manifest is None:
        return
    report.check(manifest.get("schema") == "ironpulse.exercise-batch-manifest/v1",
                 "manifest.json: wrong schema")
    report.check(manifest.get("total_records") == 1334, "manifest.json: total_records != 1334")

    csv_rows = load_csv(EXERCISES_CSV, report)
    csv_ids = {row["exercise_id"] for row in csv_rows} if csv_rows else set()
    if csv_rows:
        report.check(len(csv_rows) == 1334, f"exercises.csv: {len(csv_rows)} rows, expected 1334")

    entries = manifest.get("batches", [])
    report.check(len(entries) == 10, f"manifest.json: {len(entries)} batches, expected 10")
    seen_ids: set[str] = set()
    total_chars = total_instr = 0
    empty_gifs = 0

    for entry in entries:
        filename = entry.get("file", "")
        path = BATCH_DIR / filename
        label = f"exercise-batches/{filename}"
        if not path.is_file():
            report.error(f"{label}: file listed in manifest is missing")
            continue
        data = load_json(path, report)
        if data is None:
            continue
        report.check(data.get("schema") == "ironpulse.exercise-source-batch/v1",
                     f"{label}: wrong schema")
        report.check(data.get("batch_id") == path.stem, f"{label}: batch_id mismatch")
        records = data.get("records", [])
        report.check(data.get("record_count") == len(records), f"{label}: record_count mismatch")

        instr_chars = sum(len(r.get("instructions", "")) for r in records)
        field_chars = 0
        for record in records:
            rid = record.get("id", "")
            if rid in seen_ids:
                report.error(f"{label}: duplicate id {rid}")
            seen_ids.add(rid)
            for key in ("id", "name", "category", "equipment", "target",
                        "secondaryMuscles", "instructions", "notes"):
                if key not in record:
                    report.error(f"{label}/{rid}: missing field {key}")
            notes = record.get("notes", {})
            if not isinstance(notes, dict):
                report.error(f"{label}/{rid}: notes must be an object")
                notes = {}
            bp = notes.get("bodyPart")
            et = notes.get("exerciseType")
            fields = notes.get("fields")
            gif = notes.get("gif", "")
            if bp not in BODY_PARTS:
                report.error(f"{label}/{rid}: unknown bodyPart {bp!r}")
            if et not in EXERCISE_TYPES:
                report.error(f"{label}/{rid}: unknown exerciseType {et!r}")
            if not isinstance(fields, list) or not fields or not set(fields) <= FIELDS:
                report.error(f"{label}/{rid}: invalid fields {fields!r}")
            if not isinstance(gif, str):
                report.error(f"{label}/{rid}: gif path must be a string")
            elif gif and not re.match(r"videos/" + re.escape(rid) + r"-.+\.gif$", gif):
                report.error(f"{label}/{rid}: invalid gif path {gif!r}")
            elif not gif:
                empty_gifs += 1
            sm = record.get("secondaryMuscles")
            if not isinstance(sm, list) or not (0 <= len(sm) <= 6) or any(not isinstance(x, str) or not x for x in sm):
                report.error(f"{label}/{rid}: invalid secondaryMuscles {sm!r}")
            if "\n" in record.get("instructions", "") or "\r" in record.get("instructions", ""):
                report.error(f"{label}/{rid}: instructions must be one paragraph")
            if record.get("category") not in CATEGORIES:
                report.error(f"{label}/{rid}: unknown category {record.get('category')!r}")
            field_chars += sum(
                len(record[k]) if isinstance(record.get(k), str) else len("; ".join(record[k]))
                for k in FIELD_NAMES if k in record
            )
        if csv_ids and seen_ids and not seen_ids <= csv_ids:
            report.error(f"{label}: ids not present in exercises.csv: {sorted(seen_ids - csv_ids)[:5]}")

        raw = path.read_bytes()
        actual = {
            "record_count": len(records),
            "characters": field_chars,
            "instruction_characters": instr_chars,
            "file_bytes": len(raw),
            "sha256": hashlib.sha256(raw).hexdigest(),
        }
        for key, value in actual.items():
            if key in entry and entry[key] != value:
                report.error(f"manifest.json/{filename}: {key} is {entry[key]!r}, recomputed {value!r}")
        total_chars += field_chars
        total_instr += instr_chars

    if csv_ids:
        report.check(seen_ids == csv_ids,
                     f"batches: id set differs from exercises.csv ({len(seen_ids)} vs {len(csv_ids)})")
    report.check(manifest.get("total_characters") == total_chars,
                 "manifest.json: total_characters mismatch")
    report.check(manifest.get("total_instruction_characters") == total_instr,
                 "manifest.json: total_instruction_characters mismatch")
    report.check(manifest.get("batch_count") == len(entries), "manifest.json: batch_count mismatch")
    source_hash = manifest.get("source", {}).get("sha256")
    if source_hash:
        report.check(source_hash == file_sha256(EXERCISES_CSV),
                     "manifest.json: source CSV sha256 mismatch")
    report.note(f"source batches: {len(entries)} files, {len(seen_ids)} ids, {total_instr} instruction chars")
    if empty_gifs:
        report.note(f"{empty_gifs} supplemental weighted exercises have an empty gif path (source value)")

    check_glossary_source(report)


def check_glossary_source(report: Report) -> None:
    doc = load_json(SOURCE_GLOSSARY, report)
    if doc is None:
        return
    report.check(doc.get("schema") == "ironpulse.glossary/v1", "glossary-terms.json: wrong schema")
    sections = doc.get("sections", [])
    report.check(doc.get("section_count") == len(sections), "glossary-terms.json: section_count mismatch")
    report.check(doc.get("term_count") == sum(len(s.get("terms", [])) for s in sections),
                 "glossary-terms.json: term_count mismatch")
    allowed_metadata = {"term", "context", "constraints", "raw_key", "maps_to",
                        "abbreviation", "id", "key", "short_label", "kind"}
    seen_sections = set()
    for section in sections:
        sid = section.get("id", "")
        if sid in seen_sections:
            report.error(f"glossary-terms.json: duplicate section id {sid}")
        seen_sections.add(sid)
        for item in section.get("terms", []):
            for key in item:
                if key not in allowed_metadata:
                    report.error(f"glossary-terms.json/{sid}: unknown term key {key}")
            for required in ("term", "context", "constraints"):
                if not item.get(required):
                    report.error(f"glossary-terms.json/{sid}: term missing {required}")
    if seen_sections:
        report.note(f"glossary: {len(sections)} sections, {doc.get('term_count')} terms")


def locale_of_path(path: Path, root: Path) -> str | None:
    """Accept both flat <locale>.json and per-locale <locale>/glossary*.json layouts."""
    try:
        relative = path.relative_to(root)
    except ValueError:
        return None
    for part in reversed(relative.parts[:-1]):
        if part in LOCALES:
            return part
    if path.stem in LOCALES:
        return path.stem
    return None


def check_glossary_translations(report: Report, directory: Path) -> None:
    source = load_json(SOURCE_GLOSSARY, report)
    if source is None or not directory.is_dir():
        return
    seen: dict[str, dict[str, str]] = {}
    for path in sorted(directory.rglob("*.json")):
        if path.resolve() == SOURCE_GLOSSARY.resolve():
            continue
        if "exercise-batches" in path.parts:
            continue
        locale = locale_of_path(path, directory)
        if locale not in LOCALES:
            continue
        if locale in seen:
            report.warn(f"glossary/{locale}: more than one file present; using {path.name}")
            continue
        translated = locale_glossary_map(path, source, report)
        seen[locale] = translated
        # one source term -> one target term, no unintended collisions
        reverse: dict[str, str] = {}
        for (section, sterm), tterm in translated.items():
            if tterm in reverse and reverse[tterm] != sterm:
                report.error(f"glossary/{locale}: '{reverse[tterm]}' and '{sterm}' both map to '{tterm}'")
            reverse[tterm] = sterm
    report.note(f"glossary translations checked for {len(seen)} locales")


# ------------------------------------------------------------------ UI catalog

def check_ui_catalog(report: Report, path: Path) -> dict | None:
    doc = load_json(path, report)
    if doc is None:
        return None
    entries = doc if isinstance(doc, list) else doc.get("keys", doc.get("entries", []))
    if not isinstance(entries, list):
        report.error("UI catalog: expected a list of key entries")
        return None
    keys = set()
    occurrence_to_key: dict[tuple[str, str], str] = {}
    expression_to_key: dict[str, str] = {}
    for index, item in enumerate(entries):
        key = item.get("key", "")
        if not KEY_RE.match(key) or "__" in key or key.endswith("_"):
            report.error(f"UI catalog[{index}]: invalid key {key!r}")
        if key in keys:
            report.error(f"UI catalog: duplicate key {key!r}")
        keys.add(key)
        expression = item.get("source_expression", "")
        if "${" in expression and not item.get("placeholders"):
            report.error(f"UI catalog/{key}: ${{...}} without placeholders mapping")
        for occurrence in item.get("occurrences", []):
            parts = occurrence.rsplit(":", 1)
            if len(parts) != 2 or not parts[1].isdigit():
                report.error(f"UI catalog/{key}: malformed occurrence {occurrence!r}")
                continue
            pair = (parts[0], parts[1])
            if pair in occurrence_to_key:
                report.error(f"UI catalog: occurrence {occurrence} mapped to both "
                             f"{occurrence_to_key[pair]} and {key}")
            occurrence_to_key[pair] = key
        normalised = item.get("normalised_expression", expression.casefold())
        if normalised in expression_to_key and expression_to_key[normalised] != key:
            report.error(f"UI catalog: expression {normalised!r} mapped to two keys")
        expression_to_key[normalised] = key

    rows = load_csv(UI_CSV, report)
    if rows:
        csv_occurrences = {(r["file"], r["line"]) for r in rows}
        missing = csv_occurrences - set(occurrence_to_key)
        extra = set(occurrence_to_key) - csv_occurrences
        if missing:
            report.error(f"UI catalog: {len(missing)} audit occurrences unmapped "
                         f"(e.g. {sorted(missing)[:3]})")
        if extra:
            report.error(f"UI catalog: {len(extra)} occurrences not in ui-strings.csv "
                         f"(e.g. {sorted(extra)[:3]})")
        report.note(f"UI catalog: {len(keys)} keys, {len(occurrence_to_key)} mapped occurrences")
    return {"entries": entries, "keys": keys, "by_key": {e["key"]: e for e in entries}}


def check_glossary_consistency_field(report: Report, label: str, source: str, translated: str,
                                     section_ids: tuple[str, ...],
                                     gmaps: dict[str, dict[tuple[str, str], str]]) -> None:
    if not gmaps:
        return
    for locale, mapping in gmaps.items():
        for sid in section_ids:
            if (sid, source) in mapping:
                expected = mapping[(sid, source)]
                if translated != expected:
                    report.error(f"{label}/{locale}: '{translated}' should be '{expected}' "
                                 f"for glossary term '{source}'")
                return


def check_ui_translations(report: Report, root: Path, catalog: dict | None,
                          glossary_root: Path | None) -> None:
    if not root.is_dir():
        report.warn(f"UI translations directory {root} not present; skipping")
        return
    gmaps: dict[str, dict[tuple[str, str], str]] = {}
    if glossary_root and glossary_root.is_dir():
        source = load_json(SOURCE_GLOSSARY, report)
        if source:
            for locale in LOCALES:
                path = glossary_root / f"{locale}.json"
                if path.is_file():
                    gmaps[locale] = locale_glossary_map(path, source, report)

    for locale in LOCALES:
        path = root / f"{locale}.json"
        if not path.is_file():
            report.warn(f"UI translations: missing {locale}.json")
            continue
        doc = load_json(path, report)
        if doc is None:
            continue
        label = f"ui/{locale}.json"
        report.check(doc.get("schema") == "ironpulse.ui-translations/v1", f"{label}: wrong schema")
        report.check(doc.get("locale") == locale, f"{label}: locale mismatch")
        strings = doc.get("strings", {})
        plurals = doc.get("plurals", {})
        arrays = doc.get("arrays", {})
        if not isinstance(strings, dict) or not isinstance(plurals, dict) or not isinstance(arrays, dict):
            report.error(f"{label}: strings/plurals/arrays must be objects")
            continue
        if catalog:
            expected = catalog["keys"]
            report.check(set(strings) == expected,
                         f"{label}: string keys differ from catalog "
                         f"(missing {sorted(expected - set(strings))[:3]}, "
                         f"extra {sorted(set(strings) - expected)[:3]})")
            if catalog.get("by_key"):
                report.check(set(plurals) == {k for k, e in catalog["by_key"].items()
                                              if e.get("role") == "plural"},
                             f"{label}: plural keys differ from catalog")
        for key, entry in strings.items():
            if not isinstance(entry, dict):
                report.error(f"{label}/{key}: entry must be an object")
                continue
            value = entry.get("value", "")
            if not isinstance(value, str) or not value.strip():
                report.error(f"{label}/{key}: empty value")
                continue
            tokens = format_tokens(value, report, f"{label}/{key}")
            if catalog and key in catalog.get("by_key", {}):
                expected_tokens = collections.Counter(catalog["by_key"][key].get("placeholders", []))
                if tokens != expected_tokens:
                    report.error(f"{label}/{key}: placeholder mismatch {dict(tokens)} vs {dict(expected_tokens)}")
                source_expression = catalog["by_key"][key].get("source_expression", "")
                plain = source_expression.strip('"')
                if value == plain and not is_unchanged_allowed(plain):
                    report.error(f"{label}/{key}: accidental English fallback '{value}'")
                check_glossary_consistency_field(
                    report, f"ui/{key}", plain, value,
                    ("workoutUiVerbsNouns", "units", "equipment", "categories"),
                    gmaps,
                )
            if entry.get("status") != "approved":
                report.warn(f"{label}/{key}: status is {entry.get('status')!r}, not approved")
        for key, forms in plurals.items():
            if not isinstance(forms, dict):
                report.error(f"{label}/plurals/{key}: must be an object")
                continue
            required = PLURAL_REQUIRED[locale]
            missing = required - set(forms)
            if missing:
                report.error(f"{label}/plurals/{key}: missing categories {sorted(missing)}")
            if "other" not in forms:
                report.error(f"{label}/plurals/{key}: 'other' is mandatory")
            for quantity, value in forms.items():
                if quantity not in ANDROID_QUANTITIES:
                    report.error(f"{label}/plurals/{key}: invalid quantity {quantity!r}")
                if not isinstance(value, str) or not value.strip():
                    report.error(f"{label}/plurals/{key}/{quantity}: empty value")
            for quantity in set(forms) - required - {"other"}:
                if locale in ("ja", "zh-CN"):
                    report.warn(f"{label}/plurals/{key}: extra category {quantity} for {locale}")
        for key, items in arrays.items():
            if not isinstance(items, list) or not items:
                report.error(f"{label}/arrays/{key}: must be a non-empty array")
        report.note(f"UI translations: checked {locale} ({len(strings)} strings, {len(plurals)} plurals)")


# -------------------------------------------------------------- Android resources

def parse_strings_xml(path: Path, report: Report) -> tuple[dict, dict, dict, set] | None:
    label = path.relative_to(ROOT).as_posix()
    try:
        tree = ET.parse(path)
    except ET.ParseError as exc:
        report.error(f"{label}: invalid XML: {exc}")
        return None
    strings: dict[str, str] = {}
    plurals: dict[str, dict[str, str]] = {}
    arrays: dict[str, list[str]] = {}
    nontranslatable: set[str] = set()
    root = tree.getroot()
    for child in root:
        name = child.get("name")
        if not name:
            continue
        tag = child.tag
        if tag == "string":
            strings[name] = "".join(child.itertext())
            if child.get("translatable") == "false":
                nontranslatable.add(name)
        elif tag == "plurals":
            forms = {}
            for item in child:
                quantity = item.get("quantity")
                if quantity:
                    forms[quantity] = "".join(item.itertext())
            plurals[name] = forms
        elif tag == "string-array":
            arrays[name] = ["".join(item.itertext()) for item in child if item.tag == "item"]
    return strings, plurals, arrays, nontranslatable


def check_resources(report: Report, res_root: Path, catalog: dict | None,
                    glossary_root: Path | None) -> None:
    parsed: dict[str, tuple[dict, dict, dict, set]] = {}
    for dirname, locale in RES_DIRS.items():
        path = res_root / dirname / "strings.xml"
        if not path.is_file():
            report.error(f"resources: missing {path.relative_to(ROOT)}")
            continue
        data = parse_strings_xml(path, report)
        if data:
            parsed[locale] = data
    if "en" not in parsed:
        return
    en_strings, en_plurals, en_arrays, en_nontrans = parsed["en"]
    if catalog:
        expected = catalog["keys"] - en_nontrans
        report.check(set(en_strings) == expected,
                     f"resources/values: default strings differ from catalog "
                     f"(missing {sorted(expected - set(en_strings))[:3]}, "
                     f"extra {sorted(set(en_strings) - expected)[:3]})")
    for locale in LOCALES:
        if locale not in parsed:
            continue
        strings, plurals, arrays, nontrans = parsed[locale]
        label = f"resources/values-{locale}"
        for name in sorted(en_nontrans):
            if name in strings or name in plurals or name in arrays:
                report.error(f"{label}: non-translatable key {name} must not appear in locale files")
        missing = (set(en_strings) - en_nontrans) - set(strings)
        extra = set(strings) - (set(en_strings) - en_nontrans)
        if missing:
            report.error(f"{label}: {len(missing)} missing string keys, e.g. {sorted(missing)[:5]}")
        if extra:
            report.error(f"{label}: {len(extra)} extra string keys, e.g. {sorted(extra)[:5]}")
        if set(en_plurals) != set(plurals):
            report.error(f"{label}: plural key sets differ from default")
        if set(en_arrays) != set(arrays):
            report.error(f"{label}: array key sets differ from default")
        for name, value in strings.items():
            default = en_strings.get(name, "")
            expected_tokens = format_tokens(default, report, f"values/{name}")
            actual_tokens = format_tokens(value, report, f"{label}/{name}")
            if expected_tokens != actual_tokens:
                report.error(f"{label}/{name}: placeholder mismatch "
                             f"{dict(actual_tokens)} vs {dict(expected_tokens)}")
            if default == value and not is_unchanged_allowed(value):
                report.error(f"{label}/{name}: accidental English fallback '{value}'")
        for name, forms in plurals.items():
            required = PLURAL_REQUIRED[locale]
            if required - set(forms):
                report.error(f"{label}/plurals/{name}: missing {sorted(required - set(forms))}")
            if "other" not in forms:
                report.error(f"{label}/plurals/{name}: 'other' is mandatory")
            for quantity, value in forms.items():
                default_forms = en_plurals.get(name, {})
                reference = default_forms.get(quantity, default_forms.get("other", ""))
                if format_tokens(reference, report, f"values/plurals/{name}") != format_tokens(
                        value, report, f"{label}/plurals/{name}"):
                    report.error(f"{label}/plurals/{name}/{quantity}: placeholder mismatch")
        for name, items in arrays.items():
            if len(items) != len(en_arrays.get(name, [])):
                report.error(f"{label}/arrays/{name}: item count differs from default")
        if nontrans:
            report.warn(f"{label}: {len(nontrans)} non-translatable attributes in locale file")
        report.note(f"resources: checked {locale} ({len(strings)} strings)")


# ------------------------------------------------------- exercise translations

def check_exercise_translations(report: Report, root: Path, glossary_root: Path | None) -> None:
    manifest = load_json(BATCH_DIR / "manifest.json", report)
    if manifest is None or not root.is_dir():
        return
    source_batches: dict[str, dict[str, dict]] = {}
    hashes: dict[str, str] = {}
    for entry in manifest.get("batches", []):
        filename = entry["file"]
        hashes[filename] = entry["sha256"]
        data = load_json(BATCH_DIR / filename, report)
        if data:
            source_batches[filename] = {r["id"]: r for r in data.get("records", [])}

    gmaps: dict[str, dict[tuple[str, str], str]] = {}
    if glossary_root and glossary_root.is_dir():
        source = load_json(SOURCE_GLOSSARY, report)
        if source:
            for locale in LOCALES:
                path = glossary_root / f"{locale}.json"
                if path.is_file():
                    gmaps[locale] = locale_glossary_map(path, source, report)

    aliases: dict[str, str] = {}
    secondary_map: dict[str, str] = {}
    source_glossary = load_json(SOURCE_GLOSSARY, report)
    if source_glossary:
        for section in source_glossary.get("sections", []):
            if section.get("id") == "targetAliases":
                aliases = {t["term"]: t.get("maps_to") for t in section.get("terms", [])}
            if section.get("id") == "secondaryMuscleValues":
                secondary_map = {t["term"]: t.get("maps_to") for t in section.get("terms", [])}

    versions: dict[str, set] = {}
    for locale in LOCALES:
        locale_dir = root / locale
        if not locale_dir.is_dir():
            report.warn(f"exercises: missing locale directory {locale}")
            continue
        versions[locale] = set()
        for filename in sorted(source_batches):
            path = locale_dir / filename
            label = f"exercises/{locale}/{filename}"
            if not path.is_file():
                report.error(f"{label}: missing translation file")
                continue
            doc = load_json(path, report)
            if doc is None:
                continue
            report.check(doc.get("schema") == "ironpulse.exercise-translations/v1",
                         f"{label}: wrong schema")
            report.check(doc.get("locale") == locale, f"{label}: locale mismatch")
            report.check(doc.get("batch_id") == path.stem, f"{label}: batch_id mismatch")
            report.check(doc.get("source_sha256") == hashes[filename],
                         f"{label}: source_sha256 mismatch")
            versions[locale].add(doc.get("translation_version"))
            source = source_batches[filename]
            records = doc.get("records", [])
            report.check(doc.get("record_count") == len(records), f"{label}: record_count mismatch")
            if {r.get("id") for r in records} != set(source):
                report.error(f"{label}: id set differs from source batch")
            for record in records:
                rid = record.get("id", "")
                src = source.get(rid)
                if src is None:
                    continue
                waived = record.get("untranslated", [])
                if not isinstance(waived, list) or not set(waived) <= set(FIELD_NAMES):
                    report.error(f"{label}/{rid}: invalid untranslated list {waived!r}")
                if "notes" in record:
                    report.error(f"{label}/{rid}: notes must not be translated")
                for field in FIELD_NAMES:
                    if field == "secondaryMuscles":
                        value = record.get(field)
                        if field in waived:
                            continue
                        if not isinstance(value, list) or len(value) != len(src[field]):
                            report.error(f"{label}/{rid}: secondaryMuscles length mismatch")
                            continue
                        for source_value, translated_value in zip(src[field], value):
                            if not isinstance(translated_value, str) or not translated_value.strip():
                                report.error(f"{label}/{rid}: empty translated muscle")
                                continue
                            if translated_value == source_value and not is_unchanged_allowed(source_value):
                                report.error(f"{label}/{rid}: accidental English fallback "
                                             f"'{translated_value}'")
                            canonical = secondary_map.get(source_value) or source_value
                            check_glossary_consistency_field(
                                report, f"exercises/{locale}/{rid}/{field}", canonical,
                                translated_value, ("muscleGroupsTargets",), gmaps,
                            )
                        continue
                    if field in waived:
                        continue
                    value = record.get(field)
                    if not isinstance(value, str) or not value.strip():
                        report.error(f"{label}/{rid}: empty or missing {field}")
                        continue
                    if value == src[field] and not is_unchanged_allowed(src[field]):
                        report.error(f"{label}/{rid}: accidental English fallback in {field}: '{value}'")
                    if field in ("category", "equipment"):
                        check_glossary_consistency_field(
                            report, f"exercises/{locale}/{rid}/{field}", src[field], value,
                            (field + "s" if field == "category" else "equipment",), gmaps,
                        )
                    elif field == "target":
                        canonical = aliases.get(src[field]) or src[field]
                        check_glossary_consistency_field(
                            report, f"exercises/{locale}/{rid}/target", canonical, value,
                            ("muscleGroupsTargets",), gmaps,
                        )
            report.note(f"exercise translations: checked {label} ({len(records)} records)")
        if len(versions.get(locale, set())) > 1:
            report.error(f"exercises/{locale}: translation_version differs between batches")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--source-only", action="store_true", help="validate source batches, manifest and glossary")
    parser.add_argument("--glossary-translations", type=Path, help="directory of translated glossaries")
    parser.add_argument("--ui-catalog", type=Path, help="path to ui-catalog/keys.json")
    parser.add_argument("--ui-root", type=Path, help="directory of ui/<locale>.json files")
    parser.add_argument("--exercises-root", type=Path, help="directory of per-locale exercise translations")
    parser.add_argument("--resources-root", type=Path, help="app/src/main/res directory")
    parser.add_argument("--strict", action="store_true", help="treat warnings as errors")
    args = parser.parse_args()

    if not any((args.source_only, args.glossary_translations, args.ui_catalog, args.ui_root,
                args.exercises_root, args.resources_root)):
        args.source_only = True
        print("No options given: running --source-only. Other modes:")
        print("  --glossary-translations --ui-catalog --ui-root --exercises-root --resources-root")

    def absolute(value: Path | None) -> Path | None:
        if value is None:
            return None
        return (ROOT / value).resolve() if not value.is_absolute() else value.resolve()

    args.glossary_translations = absolute(args.glossary_translations)
    args.ui_catalog = absolute(args.ui_catalog)
    args.ui_root = absolute(args.ui_root)
    args.exercises_root = absolute(args.exercises_root)
    args.resources_root = absolute(args.resources_root)

    report = Report(strict=args.strict)
    try:
        if args.source_only:
            check_source_only(report)
        if args.glossary_translations:
            check_glossary_translations(report, args.glossary_translations)
        catalog = None
        if args.ui_catalog:
            catalog = check_ui_catalog(report, args.ui_catalog)
        if args.ui_root:
            check_ui_translations(report, args.ui_root, catalog, args.glossary_translations)
        if args.exercises_root:
            check_exercise_translations(report, args.exercises_root, args.glossary_translations)
        if args.resources_root:
            check_resources(report, args.resources_root, catalog, args.glossary_translations)
    except OSError as exc:
        print(f"ERROR unreadable input: {exc}", file=sys.stderr)
        return 2
    return report.finish()


if __name__ == "__main__":
    sys.exit(main())
