#!/usr/bin/env python3
"""Validate IronPulse Android string resources across the English default and all locales.

Reads every ``values/strings*.xml`` and ``values-*/strings*.xml`` file and checks:

  * well-formed XML (invalid XML is reported, the file is then skipped);
  * duplicate resource names, both within a file and across the files of one directory;
  * key parity against English for ``<string>``, ``<plurals>`` and ``<string-array>``
    (missing / extra keys, per locale);
  * format-placeholder parity (``%1$s``, ``%d``, ``%1$.2f``, ``%%`` escaping);
  * plural quantity sets (valid Android quantities, mandatory ``other``, language-specific
    required quantities, per-quantity placeholder parity);
  * empty values;
  * translations identical to English (suspected untranslated strings), with a configurable
    allowlist of brand names / technical tokens.

Usage (from the repository root):

    python scripts/i18n/validate_resources.py
    python scripts/i18n/validate_resources.py --json
    python scripts/i18n/validate_resources.py --allow IronPulse --allow AI
    python scripts/i18n/validate_resources.py --allowlist scripts/i18n/allowlist.json --strict

Exit codes: 0 = no errors, 1 = errors found, 2 = bad invocation / unreadable input.
``--strict`` promotes warnings to errors. Standard library only, Python 3.8+.
"""

from __future__ import annotations

import argparse
import collections
import json
import os
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

DEFAULT_ROOT = Path(__file__).resolve().parents[2]

# Android resource directory -> locale id. Any other values-* directory that contains
# strings*.xml is still parsed and reported, using its directory name as the label.
KNOWN_RES_DIRS = {
    "values": "en",
    "values-de": "de",
    "values-fr": "fr",
    "values-it": "it",
    "values-zh-rCN": "zh-CN",
    "values-ja": "ja",
    "values-pt-rBR": "pt-BR",
    "values-es": "es",
    # tolerated aliases; reported but never invented as new target locales
    "values-pt": "pt",
    "values-pt-rPT": "pt-PT",
    "values-zh-rTW": "zh-TW",
}
EXPECTED_LOCALES = ("de", "fr", "it", "zh-CN", "ja", "pt-BR", "es")

ANDROID_QUANTITIES = {"zero", "one", "two", "few", "many", "other"}
# Minimum quantities a well-formed translation must provide for these languages.
REQUIRED_QUANTITIES = {
    "en": {"one", "other"}, "de": {"one", "other"}, "fr": {"one", "other"},
    "it": {"one", "other"}, "es": {"one", "other"}, "pt-BR": {"one", "other"},
    "ja": {"other"}, "zh-CN": {"other"},
}

# Matches %1$s, %d, %1$.2f, %05d, %-8s and similar Android/java format tokens.
FORMAT_TOKEN_RE = re.compile(r"%(?:\d+\$)?[-+#0 ]*\d*(?:\.\d+)?[a-zA-Z]")

# Values that are legitimately identical in every language (brands, tokens, symbols).
DEFAULT_ALLOW = frozenset({
    "IronPulse", "Gemini", "AI", "API", "URL", "BMI", "1RM", "kg", "lb", "km", "mi",
    "s", "min", "h", "%", "OK", "IP", "GPS", "PDF", "XLSX", "PR", "RPE", "RIR",
    "AMRAP", "EMOM", "HIIT", "TUT", "BPM", "kg/lb", "km/mi", "kg / lb", "km / mi",
})


def as_ascii(value):
    """Keep human-readable output printable on Windows consoles (cp1252)."""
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


def format_tokens(value: str) -> collections.Counter:
    """Return a counter of format tokens, correctly skipping escaped ``%%``."""
    tokens: collections.Counter = collections.Counter()
    i = 0
    while i < len(value):
        if value[i] != "%":
            i += 1
            continue
        if i + 1 < len(value) and value[i + 1] == "%":
            i += 2
            continue
        match = FORMAT_TOKEN_RE.match(value, i)
        if match:
            tokens[match.group(0)[1:]] += 1  # strip the leading '%'
            i = match.end()
        else:
            i += 1
    return tokens


def is_allowed_unchanged(value: str, allow: frozenset, patterns: tuple) -> bool:
    """True when an identical-to-English value is legitimate (brand/token/symbol)."""
    stripped = value.strip()
    if stripped in allow:
        return True
    if any(pattern.search(stripped) for pattern in patterns):
        return True
    # No Latin letters -> symbols/digits/CJK text; not an English fallback.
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
        doc = None  # fall back to plain text: one value per line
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


def parse_strings_xml(path: Path, report: Report, rel: str, locale: str) -> dict | None:
    """Parse one strings*.xml into {strings, plurals, arrays, nontranslatable}."""
    try:
        tree = ET.parse(path)
    except ET.ParseError as exc:
        report.error("INVALID_XML", f"{rel}: invalid XML: {exc}", file=rel, locale=locale)
        return None
    except OSError as exc:
        report.error("UNREADABLE_XML", f"{rel}: cannot read: {exc}", file=rel, locale=locale)
        return None
    result = {
        "strings": collections.defaultdict(list),
        "plurals": collections.defaultdict(list),
        "arrays": collections.defaultdict(list),
        "nontranslatable": set(),
    }
    for child in tree.getroot():
        name = child.get("name")
        if not name:
            report.error("MISSING_NAME", f"{rel}: <{child.tag}> without a name attribute",
                         file=rel, locale=locale)
            continue
        value = "".join(child.itertext())
        if child.get("translatable") == "false":
            result["nontranslatable"].add(name)
        if child.tag == "string":
            result["strings"][name].append(value)
        elif child.tag == "plurals":
            forms = {}
            for item in child:
                quantity = item.get("quantity")
                if not quantity:
                    report.error("MISSING_QUANTITY", f"{rel}: plurals/{name} item without quantity",
                                 file=rel, locale=locale)
                    continue
                if quantity in forms:
                    report.error("DUPLICATE_QUANTITY",
                                 f"{rel}: duplicate quantity '{quantity}' in plurals/{name}",
                                 file=rel, locale=locale, key=name)
                forms[quantity] = "".join(item.itertext())
            result["plurals"][name].append(forms)
        elif child.tag == "string-array":
            result["arrays"][name].append(["".join(i.itertext()) for i in child if i.tag == "item"])
    return result


def merge_directory(files: list[dict], rel_dir: str, locale: str, report: Report) -> dict:
    """Merge all strings*.xml files of one directory and report duplicate names."""
    merged = {
        "strings": {}, "plurals": {}, "arrays": {}, "nontranslatable": set(),
        "files": [], "duplicates": 0,
    }
    for parsed in files:
        merged["files"].append(parsed["rel"])
        for kind in ("strings", "plurals", "arrays"):
            for name, occurrences in parsed[kind].items():
                target = merged[kind]
                if name in target:
                    report.error("DUPLICATE_KEY",
                                 f"{rel_dir}: duplicate {kind} key '{name}' in "
                                 f"{target[name]['file']} and {parsed['rel']}",
                                 file=rel_dir, locale=locale, kind=kind, key=name)
                    merged["duplicates"] += 1
                    continue
                target[name] = {"value": occurrences[0], "file": parsed["rel"]}
                if len(occurrences) > 1:
                    report.error("DUPLICATE_KEY",
                                 f"{parsed['rel']}: {kind} key '{name}' declared more than once",
                                 file=parsed["rel"], locale=locale, kind=kind, key=name)
                    merged["duplicates"] += 1
        merged["nontranslatable"].update(parsed["nontranslatable"])
    return merged


def check_empty(value: str, label: str, rel: str, locale: str, report: Report) -> bool:
    if not isinstance(value, str) or not value.strip():
        report.error("EMPTY_VALUE", f"{label}: empty value", file=rel, locale=locale)
        return False
    return True


def compare_tokens(en_value: str, value: str, label: str, rel: str, locale: str,
                   report: Report) -> None:
    expected = format_tokens(en_value)
    actual = format_tokens(value)
    if expected != actual:
        report.error("PLACEHOLDER_MISMATCH",
                     f"{label}: placeholders {dict(actual)} != English {dict(expected)}",
                     file=rel, locale=locale)


def check_identical(en_value: str, value: str, label: str, rel: str, locale: str,
                    report: Report, allow: frozenset, patterns: tuple) -> None:
    if en_value == value and not is_allowed_unchanged(value, allow, patterns):
        report.warn("UNTRANSLATED_IDENTICAL",
                    f"{label}: identical to English: {value!r}", file=rel, locale=locale)


def validate(res_root: Path, report: Report, allow: frozenset, patterns: tuple,
             stats: dict) -> None:
    if not res_root.is_dir():
        report.error("MISSING_RES_DIR", f"resource directory not found: {res_root}", file=str(res_root))
        return

    dirs = []
    for child in sorted(res_root.iterdir()):
        if not child.is_dir() or not child.name.startswith("values"):
            continue
        if child.name != "values" and not child.name.startswith("values-"):
            continue
        files = sorted(child.glob("strings*.xml"))
        if files:
            dirs.append((child, files))
    if not dirs:
        report.error("NO_STRINGS_FILES", f"no strings*.xml found under {res_root}", file=str(res_root))
        return

    parsed_dirs = {}
    for directory, files in dirs:
        locale = KNOWN_RES_DIRS.get(directory.name, directory.name)
        rel_dir = directory.relative_to(res_root.parent.parent).as_posix()
        parsed = []
        for path in files:
            rel = path.relative_to(res_root.parent.parent).as_posix()
            data = parse_strings_xml(path, report, rel, locale)
            if data:
                data["rel"] = rel
                parsed.append(data)
        merged = merge_directory(parsed, rel_dir, locale, report)
        if locale in parsed_dirs:
            report.error("DUPLICATE_LOCALE_DIR",
                         f"{rel_dir}: another directory maps to locale '{locale}'",
                         file=rel_dir, locale=locale)
        parsed_dirs[locale] = merged

    stats["resource_directories"] = len(parsed_dirs)
    stats["xml_files"] = sum(len(d["files"]) for d in parsed_dirs.values())
    if "en" not in parsed_dirs:
        report.error("MISSING_ENGLISH", "English default values/strings*.xml not found")
        return

    en = parsed_dirs["en"]
    stats["english_strings"] = len(en["strings"])
    stats["english_plurals"] = len(en["plurals"])
    stats["english_arrays"] = len(en["arrays"])
    translatable_strings = set(en["strings"]) - en["nontranslatable"]
    translatable_plurals = set(en["plurals"]) - en["nontranslatable"]

    for locale, data in parsed_dirs.items():
        if locale == "en":
            continue
        rel = data["files"][0]
        for name in sorted(data["nontranslatable"]):
            if name in data["strings"] or name in data["plurals"] or name in data["arrays"]:
                report.warn("NONTRANSLATABLE_IN_LOCALE",
                            f"{rel}: key '{name}' is marked translatable=false but present in locale",
                            file=rel, locale=locale, key=name)

        checks = (
            ("string", translatable_strings, set(en["strings"]), set(data["strings"])),
            ("plurals", translatable_plurals, set(en["plurals"]), set(data["plurals"])),
            ("arrays", set(en["arrays"]), set(en["arrays"]), set(data["arrays"])),
        )
        for kind, expected, all_en_keys, actual in checks:
            for key in sorted(expected - actual):
                report.error("MISSING_KEY", f"locale '{locale}': missing {kind} key '{key}'",
                             file=rel, locale=locale, kind=kind, key=key)
            # A non-translatable key copied into a locale file gets its own dedicated
            # warning above; do not report it a second time as an extra key.
            for key in sorted(actual - all_en_keys):
                report.error("EXTRA_KEY", f"locale '{locale}': extra {kind} key '{key}'",
                             file=rel, locale=locale, kind=kind, key=key)

        for name, entry in data["strings"].items():
            value = entry["value"]
            label = f"locale '{locale}'/{name}"
            file_label = entry["file"]
            if not check_empty(value, label, file_label, locale, report):
                continue
            en_value = en["strings"].get(name, {}).get("value", "")
            compare_tokens(en_value, value, label, file_label, locale, report)
            check_identical(en_value, value, label, file_label, locale, report, allow, patterns)

        for name, entry in data["plurals"].items():
            forms = entry["value"]
            file_label = entry["file"]
            label = f"locale '{locale}'/plurals/{name}"
            if "other" not in forms:
                report.error("PLURAL_MISSING_OTHER", f"{label}: mandatory quantity 'other' missing",
                             file=file_label, locale=locale, key=name)
            for quantity in sorted(forms):
                if quantity not in ANDROID_QUANTITIES:
                    report.error("PLURAL_INVALID_QUANTITY",
                                 f"{label}: invalid quantity '{quantity}'",
                                 file=file_label, locale=locale, key=name, quantity=quantity)
            required = REQUIRED_QUANTITIES.get(locale, {"other"})
            for quantity in sorted(required - set(forms)):
                report.error("PLURAL_MISSING_QUANTITY",
                             f"{label}: missing required quantity '{quantity}' for locale '{locale}'",
                             file=file_label, locale=locale, key=name, quantity=quantity)
            en_forms = en["plurals"].get(name, {}).get("value", {})
            for quantity in sorted(set(forms) - set(en_forms)):
                if quantity != "other" and quantity not in required:
                    report.warn("PLURAL_EXTRA_QUANTITY",
                                f"{label}: extra quantity '{quantity}' not present in English",
                                file=file_label, locale=locale, key=name, quantity=quantity)
            for quantity, value in sorted(forms.items()):
                if not check_empty(value, f"{label}/{quantity}", file_label, locale, report):
                    continue
                reference = en_forms.get(quantity, en_forms.get("other", ""))
                compare_tokens(reference, value, f"{label}/{quantity}", file_label, locale, report)
                check_identical(reference, value, f"{label}/{quantity}", file_label, locale,
                                report, allow, patterns)

        for name, entry in data["arrays"].items():
            items = entry["value"]
            file_label = entry["file"]
            en_items = en["arrays"].get(name, {}).get("value", [])
            if len(items) != len(en_items):
                report.error("ARRAY_LENGTH_MISMATCH",
                             f"locale '{locale}'/arrays/{name}: {len(items)} items, English has {len(en_items)}",
                             file=file_label, locale=locale, key=name)
            for index, item in enumerate(items):
                if not check_empty(item, f"locale '{locale}'/arrays/{name}[{index}]",
                                   file_label, locale, report):
                    continue
                if index < len(en_items):
                    compare_tokens(en_items[index], item,
                                   f"locale '{locale}'/arrays/{name}[{index}]",
                                   file_label, locale, report)
                    check_identical(en_items[index], item,
                                    f"locale '{locale}'/arrays/{name}[{index}]",
                                    file_label, locale, report, allow, patterns)

    present = {loc for loc in parsed_dirs if loc in EXPECTED_LOCALES}
    for locale in EXPECTED_LOCALES:
        if locale not in present:
            report.warn("MISSING_LOCALE", f"no resource directory with strings*.xml for locale '{locale}'",
                        locale=locale)
    stats["locales_present"] = sorted(present)
    stats["locales_expected"] = list(EXPECTED_LOCALES)

    # Sanity-check the English source itself (empty values are always an error).
    for name, entry in sorted(en["strings"].items()):
        check_empty(entry["value"], f"English/{name}", entry["file"], "en", report)
    for name, entry in sorted(en["plurals"].items()):
        for quantity, value in sorted(entry["value"].items()):
            check_empty(value, f"English/plurals/{name}/{quantity}", entry["file"], "en", report)
    for name, entry in sorted(en["arrays"].items()):
        for index, item in enumerate(entry["value"]):
            check_empty(item, f"English/arrays/{name}[{index}]", entry["file"], "en", report)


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
    parser.add_argument("--res-root", type=Path,
                        help="resource directory (default: <root>/app/src/main/res)")
    parser.add_argument("--allowlist", type=Path,
                        help="JSON list/object or plain-text allowlist of unchanged values")
    parser.add_argument("--allow", action="append", default=[], metavar="VALUE",
                        help="additional value allowed to stay identical to English (repeatable)")
    parser.add_argument("--json", action="store_true", help="emit a single JSON document")
    parser.add_argument("--strict", action="store_true", help="treat warnings as errors")
    args = parser.parse_args()

    report = Report(strict=args.strict)
    stats: dict = {}
    try:
        root = args.root.resolve()
        allow, patterns = load_allowlist(args.allowlist, report)
        allow = frozenset(set(allow) | set(args.allow))
        res_root = (args.res_root or root / "app" / "src" / "main" / "res").resolve()
        validate(res_root, report, allow, patterns, stats)
    except OSError as exc:
        report.error("UNREADABLE_INPUT", f"unreadable input: {exc}")
    except UnicodeError as exc:
        report.error("ENCODING_ERROR", f"encoding error: {exc}")

    ok = report.errors == 0
    if args.json:
        payload = {
            "tool": "validate_resources",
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
        if stats:
            print("Stats: " + ", ".join(f"{k}={v}" for k, v in stats.items()))
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
