#!/usr/bin/env python3
"""Validate the seven IronPulse ``glossary-327.json`` files against the English source.

Source: ``docs/i18n/translations/glossary-terms.json`` (12 sections, 327 terms).
Targets: ``docs/i18n/translations/<locale>/glossary-327.json`` for
``de, fr, it, zh-CN, ja, pt-BR, es``.

Checks:

  * source integrity: schema, declared counts, unique section ids, 327 unique
    ``(section, term)`` keys, non-empty source terms;
  * locale file presence (all 7), schema, ``locale`` field and ``source`` pointer;
  * exact section ids and exact ``(section, term)`` identity-key multiset vs the source
    (missing / extra / duplicate keys, including terms that repeat in other sections);
  * exactly 327 terms per file, non-empty translation strings;
  * required term-object keys (``term`` and ``translation``); optional translator metadata
    (``abbreviation``, ``notes``, ``short_label``, ...) is accepted, unknown keys warn;
  * translations identical to the English term (warn, brand/token allowlist) and
    duplicate translation values (warn).

Usage:

    python scripts/i18n/validate_glossaries.py
    python scripts/i18n/validate_glossaries.py --locale de --json
    python scripts/i18n/validate_glossaries.py --allow-extra-keys --strict

Exit codes: 0 = no errors, 1 = errors found, 2 = bad invocation / unreadable input.
``--strict`` promotes warnings to errors. Standard library only, Python 3.8+.
"""

from __future__ import annotations

import argparse
import collections
import json
import re
import sys
from pathlib import Path

DEFAULT_ROOT = Path(__file__).resolve().parents[2]
TRANS_REL = "docs/i18n/translations"
SOURCE_NAME = "glossary-terms.json"
TARGET_NAME = "glossary-327.json"
EXPECTED_TERMS = 327
EXPECTED_LOCALES = ("de", "fr", "it", "zh-CN", "ja", "pt-BR", "es")
SCHEMA = "ironpulse.glossary/v1"
SOURCE_POINTER = f"{TRANS_REL}/{SOURCE_NAME}"
# Source terms always carry term/context/constraints; some sections add metadata.
SOURCE_ALLOWED_TERM_KEYS = {"term", "context", "constraints", "raw_key", "maps_to",
                            "abbreviation", "id", "key", "short_label", "kind"}
# Locale term objects must identify the source term and provide a translation; the
# remaining keys are optional translator metadata. "Exact keys" means the
# (section, source term) identity keys, not an exact JSON object shape.
TARGET_REQUIRED_TERM_KEYS = {"term", "translation"}
TARGET_OPTIONAL_TERM_KEYS = {"abbreviation", "notes", "short_label", "context",
                             "constraints", "maps_to", "key", "id", "kind", "raw_key"}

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


def source_profile(doc: dict, report: Report, label: str) -> dict:
    """Build {section_id: [term, ...]} and validate the English source itself."""
    if doc.get("schema") != SCHEMA:
        report.error("SOURCE_SCHEMA", f"{label}: wrong schema {doc.get('schema')!r}", file=label)
    sections = doc.get("sections")
    if not isinstance(sections, list):
        report.error("SOURCE_SECTIONS_TYPE", f"{label}: sections must be a list", file=label)
        return {}
    if doc.get("section_count") != len(sections):
        report.error("SOURCE_SECTION_COUNT",
                     f"{label}: section_count={doc.get('section_count')}, actual {len(sections)}",
                     file=label)
    profile: dict = {}
    for section in sections:
        if not isinstance(section, dict):
            report.error("SOURCE_SECTION_TYPE", f"{label}: section is not an object", file=label)
            continue
        sid = section.get("id")
        if not isinstance(sid, str) or not sid:
            report.error("SOURCE_SECTION_ID", f"{label}: section without id", file=label)
            continue
        if sid in profile:
            report.error("SOURCE_DUPLICATE_SECTION", f"{label}: duplicate section id '{sid}'",
                         file=label, section=sid)
            continue
        terms = section.get("terms")
        if not isinstance(terms, list):
            report.error("SOURCE_TERMS_TYPE", f"{label}/{sid}: terms must be a list",
                         file=label, section=sid)
            profile[sid] = []
            continue
        keys = []
        for item in terms:
            if not isinstance(item, dict):
                report.error("SOURCE_TERM_TYPE", f"{label}/{sid}: term is not an object",
                             file=label, section=sid)
                continue
            for key in item:
                if key not in SOURCE_ALLOWED_TERM_KEYS and not key.startswith("x_"):
                    report.error("SOURCE_UNKNOWN_TERM_KEY",
                                 f"{label}/{sid}: unknown source term key '{key}'",
                                 file=label, section=sid)
            term = item.get("term")
            if not isinstance(term, str) or not term.strip():
                report.error("SOURCE_EMPTY_TERM", f"{label}/{sid}: empty source term",
                             file=label, section=sid)
                continue
            keys.append(term)
        counts = collections.Counter(keys)
        for term, count in sorted(counts.items()):
            if count > 1:
                report.error("SOURCE_DUPLICATE_TERM",
                             f"{label}/{sid}: term '{term}' appears {count} times in the source",
                             file=label, section=sid, term=term)
        profile[sid] = keys

    total = sum(len(v) for v in profile.values())
    if doc.get("term_count") != EXPECTED_TERMS:
        report.error("SOURCE_TERM_COUNT",
                     f"{label}: term_count={doc.get('term_count')}, expected {EXPECTED_TERMS}",
                     file=label)
    if total != EXPECTED_TERMS:
        report.error("SOURCE_ACTUAL_TERM_COUNT",
                     f"{label}: {total} actual terms, expected {EXPECTED_TERMS}", file=label)
    return profile


def validate_locale(locale: str, path: Path, profile: dict, report: Report,
                    stats: dict, allow_extra_keys: bool) -> None:
    label = f"translations/{locale}/{TARGET_NAME}"
    if not path.is_file():
        report.error("MISSING_GLOSSARY", f"{label}: file not found", file=label, locale=locale)
        stats["locales"][locale] = {"present": False}
        return
    doc = load_json(path, report, label)
    if doc is None:
        stats["locales"][locale] = {"present": False}
        return
    stats["locales"][locale] = {"present": True}
    if doc.get("schema") != SCHEMA:
        report.error("SCHEMA", f"{label}: wrong schema {doc.get('schema')!r}",
                     file=label, locale=locale)
    if doc.get("locale") != locale:
        report.error("LOCALE_MISMATCH",
                     f"{label}: locale={doc.get('locale')!r}, expected {locale!r}",
                     file=label, locale=locale)
    if doc.get("source") != SOURCE_POINTER:
        report.warn("SOURCE_POINTER_MISMATCH",
                    f"{label}: source={doc.get('source')!r}, expected {SOURCE_POINTER!r}",
                    file=label, locale=locale)

    sections = doc.get("sections")
    if not isinstance(sections, list):
        report.error("SECTIONS_TYPE", f"{label}: sections must be a list", file=label, locale=locale)
        return
    source_sections = list(profile)
    locale_sections = []
    for section in sections:
        sid = section.get("id") if isinstance(section, dict) else None
        if not isinstance(sid, str) or not sid:
            report.error("SECTION_ID", f"{label}: section without id", file=label, locale=locale)
            continue
        if sid in locale_sections:
            report.error("DUPLICATE_SECTION", f"{label}: duplicate section id '{sid}'",
                         file=label, locale=locale, section=sid)
            continue
        locale_sections.append(sid)
    for sid in source_sections:
        if sid not in locale_sections:
            report.error("MISSING_SECTION", f"{label}: missing section '{sid}'",
                         file=label, locale=locale, section=sid)
    for sid in locale_sections:
        if sid not in source_sections:
            report.error("EXTRA_SECTION", f"{label}: extra section '{sid}'",
                         file=label, locale=locale, section=sid)
    if set(source_sections) == set(locale_sections) and source_sections != locale_sections:
        report.warn("SECTION_ORDER",
                    f"{label}: section order differs from the source", file=label, locale=locale)

    declared = doc.get("term_count")
    if declared != EXPECTED_TERMS:
        report.error("TERM_COUNT", f"{label}: term_count={declared!r}, expected {EXPECTED_TERMS}",
                     file=label, locale=locale)

    total = 0
    for section in sections:
        if not isinstance(section, dict):
            continue
        sid = section.get("id", "")
        terms = section.get("terms")
        if not isinstance(terms, list):
            report.error("TERMS_TYPE", f"{label}/{sid}: terms must be a list",
                         file=label, locale=locale, section=str(sid))
            continue
        total += len(terms)
        source_terms = profile.get(sid)
        if source_terms is None:
            continue  # section mismatch already reported
        expected_counter = collections.Counter(source_terms)
        actual_keys = []
        translations_seen: dict = {}
        for item in terms:
            if not isinstance(item, dict):
                report.error("TERM_TYPE", f"{label}/{sid}: term is not an object",
                             file=label, locale=locale, section=str(sid))
                continue
            keys = set(item)
            for key in sorted(keys - TARGET_REQUIRED_TERM_KEYS - TARGET_OPTIONAL_TERM_KEYS):
                if allow_extra_keys:
                    continue
                report.warn("UNKNOWN_TERM_KEY",
                            f"{label}/{sid}: unknown term key '{key}'",
                            file=label, locale=locale, section=str(sid))
            for key in sorted(TARGET_REQUIRED_TERM_KEYS - keys):
                report.error("MISSING_TERM_KEY", f"{label}/{sid}: term missing key '{key}'",
                             file=label, locale=locale, section=str(sid))
            source_term = item.get("term")
            if not isinstance(source_term, str) or not source_term.strip():
                report.error("EMPTY_TERM_KEY", f"{label}/{sid}: empty 'term' key",
                             file=label, locale=locale, section=str(sid))
                continue
            actual_keys.append(source_term)
            translation = item.get("translation")
            if not isinstance(translation, str) or not translation.strip():
                report.error("EMPTY_TRANSLATION",
                             f"{label}/{sid}: empty translation for '{source_term}'",
                             file=label, locale=locale, section=str(sid), term=source_term)
                continue
            if translation == source_term and not is_allowed_unchanged(translation):
                report.warn("UNTRANSLATED_IDENTICAL",
                            f"{label}/{sid}: '{source_term}' identical to English",
                            file=label, locale=locale, section=str(sid), term=source_term)
            if translation in translations_seen:
                report.warn("DUPLICATE_TRANSLATION",
                            f"{label}/{sid}: '{translation}' used for both "
                            f"'{translations_seen[translation]}' and '{source_term}'",
                            file=label, locale=locale, section=str(sid))
            translations_seen[translation] = source_term

        actual_counter = collections.Counter(actual_keys)
        for term, count in sorted((expected_counter - actual_counter).items()):
            report.error("MISSING_TERM_KEY_ENTRY",
                         f"{label}/{sid}: missing term '{term}' (x{count})",
                         file=label, locale=locale, section=str(sid), term=term)
        for term, count in sorted((actual_counter - expected_counter).items()):
            report.error("EXTRA_TERM_KEY_ENTRY",
                         f"{label}/{sid}: unexpected term '{term}' (x{count})",
                         file=label, locale=locale, section=str(sid), term=term)
        for term, count in sorted(actual_counter.items()):
            if count > 1 and expected_counter[term] == 1:
                report.error("DUPLICATE_KEY",
                             f"{label}/{sid}: duplicate term key '{term}' (x{count})",
                             file=label, locale=locale, section=str(sid), term=term)
        if actual_keys != source_terms and actual_counter == expected_counter:
            report.warn("TERM_ORDER",
                        f"{label}/{sid}: term order differs from the source",
                        file=label, locale=locale, section=str(sid))

    if total != EXPECTED_TERMS:
        report.error("ACTUAL_TERM_COUNT",
                     f"{label}: {total} actual terms, expected {EXPECTED_TERMS}",
                     file=label, locale=locale)
    stats["locales"][locale]["terms"] = total


def is_allowed_unchanged(value: str) -> bool:
    if value.strip() in DEFAULT_ALLOW:
        return True
    return not re.search(r"[A-Za-z]", value)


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
    parser.add_argument("--translations-root", type=Path,
                        help="translations directory (default: <root>/docs/i18n/translations)")
    parser.add_argument("--locale", action="append", dest="locales",
                        help="validate only this locale (repeatable)")
    parser.add_argument("--allow-extra-keys", action="store_true",
                        help="suppress warnings for unknown optional term-object keys")
    parser.add_argument("--json", action="store_true", help="emit a single JSON document")
    parser.add_argument("--strict", action="store_true", help="treat warnings as errors")
    args = parser.parse_args()

    report = Report(strict=args.strict)
    stats: dict = {"locales": {}}
    root = args.root.resolve()
    try:
        trans_root = (args.translations_root or root / TRANS_REL).resolve()
        source_path = trans_root / SOURCE_NAME
        source = load_json(source_path, report, f"translations/{SOURCE_NAME}")
        profile = source_profile(source, report, f"translations/{SOURCE_NAME}") if source else {}
        stats["source_sections"] = len(profile)
        stats["source_terms"] = sum(len(v) for v in profile.values())

        locales = list(dict.fromkeys(args.locales)) if args.locales else list(EXPECTED_LOCALES)
        for locale in locales:
            validate_locale(locale, trans_root / locale / TARGET_NAME, profile, report,
                            stats, args.allow_extra_keys)

        # Unexpected glossary-327.json files (wrong locale directory) are reported, never ignored.
        found = sorted(p.parent.name for p in trans_root.glob(f"*/{TARGET_NAME}"))
        stats["files_found"] = found
        for locale in found:
            if locale not in EXPECTED_LOCALES and locale not in locales:
                report.warn("UNEXPECTED_GLOSSARY_LOCALE",
                            f"translations/{locale}/{TARGET_NAME}: not one of the 7 target locales",
                            locale=locale)
    except OSError as exc:
        report.error("UNREADABLE_INPUT", f"unreadable input: {exc}")
    except UnicodeError as exc:
        report.error("ENCODING_ERROR", f"encoding error: {exc}")

    ok = report.errors == 0
    if args.json:
        payload = {
            "tool": "validate_glossaries",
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
        print(f"Source: {stats.get('source_sections', 0)} sections / "
              f"{stats.get('source_terms', 0)} terms")
        print("Locales: " + ", ".join(
            f"{k}={'ok' if v.get('present') else 'MISSING'}" for k, v in stats["locales"].items()))
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
