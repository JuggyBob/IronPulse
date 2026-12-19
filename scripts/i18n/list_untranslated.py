#!/usr/bin/env python3
"""List genuine untranslated-identical resource values from a validator JSON report.

Usage: python scripts/i18n/list_untranslated.py resource-validation.json

Filters out pure format strings, date patterns, symbols, numbers, brand tokens and
unit tokens so only values that still contain translatable words are printed.
"""

from __future__ import annotations

import collections
import json
import re
import sys

FORMAT_RE = re.compile(r"%(?:\d+\$)?[-+#0 ]*\d*(?:\.\d+)?[a-zA-Z]")
LETTER_RE = re.compile(r"[^\W\d_]", re.UNICODE)

TECH = {
    "cm", "mm", "kg", "lb", "km", "mi", "KB", "MB", "GB", "BW", "min", "sec",
    "s", "m", "h", "d", "ex", "rep", "reps", "set", "sets", "x", "A1", "A2",
    "RIR", "RPE", "1RM", "BMI", "BMR", "HEX", "RGB", "AI", "API", "URL", "ID",
    "OK", "PDF", "CSV", "JSON", "TLS", "HTTP", "HTTPS", "LLM", "BPM", "TUT",
    "AMRAP", "EMOM", "HIIT", "PR", "UI", "UX", "e", "g", "ml", "oz",
}

# Values that are legitimately identical to English in every locale.
ALLOW = {
    "IronPulse", "Gemini", "AI", "API", "URL", "BMI", "BMR", "1RM", "kg", "lb",
    "km", "mi", "s", "min", "h", "OK", "IP", "GPS", "PDF", "XLSX", "PR", "RPE",
    "RIR", "AMRAP", "EMOM", "HIIT", "TUT", "BPM", "HEX", "RGB", "GIF", "SQL",
    "JSON", "TLS", "HTTP", "HTTPS", "LLM", "CSV", "TSV", "MD", "ID", "UI", "UX",
    "Core", "Cardio", "Kettlebell", "Smith", "EZ", "Name", "Plan", "Start",
    "Export", "Routine", "Widget", "Home", "Coach", "Prompt", "Set", "Rep",
    "Reps", "Warm-up", "Rest", "Auto", "Liquid Glass", "Material Expressive 3",
    "Model", "Endpoint", "Error", "Backup", "Backups", "Streak", "Download",
    "Support", "Live", "Date", "Type", "Minutes", "Important", "Pause",
    "Biceps", "Triceps", "Quadriceps", "Obliques", "Soleus", "Tibialis",
    "Trapezius", "Calisthenics", "Google AI Studio", "IronPulse Coach",
    "MOTIVATION", "INSTRUCTIONS", "PHOTO", "VOLUME", "Volume", "WARM",
    "WARM-UP", "RIR 4+", "version %1$s",
}


def meaningful(value: str) -> str:
    text = FORMAT_RE.sub(" ", value)
    text = text.replace("\\u2022", " ").replace("\\u2014", " ").replace("\\u00b7", " ")
    text = re.sub(r"[^0-9A-Za-zÀ-ÿ\u00c0-\u024f\u0400-\u04ff\u3040-\u30ff\u4e00-\u9fff]+", " ", text)
    return " ".join(text.split())


def is_technical(value: str, words: str) -> bool:
    if any(token in value for token in ("MMM", "EEE", "yyyy", "HH", "h:mm")):
        return True
    if any(token in value for token in ("AIzaSy", "https://", "http://", "gemini-", "model-id", "fitpulse_")):
        return True
    if value.startswith("#") and re.fullmatch(r"#[0-9A-Fa-f]{6,8}", value.strip()):
        return True
    tokens = re.findall(r"[0-9A-Za-zÀ-ÿ\u00c0-\u024f\u0400-\u04ff]+", words)
    if not tokens:
        return True
    return all(token in TECH for token in tokens)


def main() -> int:
    if len(sys.argv) != 2:
        print("usage: list_untranslated.py <resource-validation.json>")
        return 2
    with open(sys.argv[1], "r", encoding="utf-8") as handle:
        payload = json.load(handle)

    by_locale: dict[str, list[tuple[str, str]]] = collections.defaultdict(list)
    for issue in payload.get("issues", []):
        if issue.get("severity") != "warning" or issue.get("code") != "UNTRANSLATED_IDENTICAL":
            continue
        message = issue.get("message", "")
        head, _, tail = message.partition(": identical to English: ")
        key = head.rsplit("/", 1)[-1] if head else "?"
        value = tail.strip()
        if value.startswith("'") and value.endswith("'"):
            value = value[1:-1]
        words = meaningful(value)
        if len(words) < 2 or not LETTER_RE.search(words):
            continue
        if value.strip() in ALLOW or words.strip() in ALLOW:
            continue
        if is_technical(value, words):
            continue
        by_locale[issue.get("locale", "?")].append((key, value))

    total = sum(len(items) for items in by_locale.values())
    print(f"genuine candidates: {total}")
    for locale in sorted(by_locale):
        items = sorted(set(by_locale[locale]))
        print(f"\n[{locale}] {len(items)}")
        for key, value in items:
            print(f"  {key} = {value}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
