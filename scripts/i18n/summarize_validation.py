#!/usr/bin/env python3
"""Summarize a validate_resources.py --json report.

Usage: python scripts/i18n/summarize_validation.py resource-validation.json

Prints grouped counts instead of the full issue list so the report stays readable
in a host build log. Standard library only.
"""

from __future__ import annotations

import collections
import json
import sys


def main() -> int:
    if len(sys.argv) != 2:
        print("usage: summarize_validation.py <resource-validation.json>")
        return 2
    with open(sys.argv[1], "r", encoding="utf-8") as handle:
        payload = json.load(handle)

    issues = payload.get("issues", [])
    summary = payload.get("summary", {})
    print("tool:", payload.get("tool"), "ok:", payload.get("ok"))
    print("summary:", summary)
    stats = payload.get("stats", {})
    print("stats:", {k: v for k, v in stats.items() if k not in {"locales_present", "locales_expected"}})

    errors = [i for i in issues if i.get("severity") == "error"]
    warnings = [i for i in issues if i.get("severity") == "warning"]

    print("\nERRORS BY CODE")
    for code, count in collections.Counter(i.get("code") for i in errors).most_common():
        print(f"  {code}: {count}")

    print("\nWARNINGS BY CODE")
    for code, count in collections.Counter(i.get("code") for i in warnings).most_common():
        print(f"  {code}: {count}")

    missing = [i for i in errors if i.get("code") == "MISSING_KEY"]
    if missing:
        print("\nMISSING KEYS BY LOCALE")
        by_locale: dict[str, list[str]] = collections.defaultdict(list)
        for item in missing:
            by_locale[item.get("locale", "?")].append(item.get("key", "?"))
        for locale in sorted(by_locale):
            keys = sorted(set(by_locale[locale]))
            print(f"  {locale}: {len(keys)}")
            print("    " + ", ".join(keys[:80]))
            if len(keys) > 80:
                print(f"    ... and {len(keys) - 80} more")

    other_errors = [i for i in errors if i.get("code") != "MISSING_KEY"]
    if other_errors:
        print("\nNON-MISSING ERRORS (first 60)")
        for item in other_errors[:60]:
            print(f"  {item.get('code')} {item.get('message')}")

    identical = collections.Counter(
        i.get("locale", "?") for i in warnings if i.get("code") == "UNTRANSLATED_IDENTICAL"
    )
    if identical:
        print("\nIDENTICAL-TO-ENGLISH WARNINGS BY LOCALE")
        for locale, count in sorted(identical.items()):
            print(f"  {locale}: {count}")

    return 0


if __name__ == "__main__":
    sys.exit(main())
