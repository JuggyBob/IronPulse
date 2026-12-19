# -*- coding: utf-8 -*-
"""Exploratory analysis only; prints statistics that inform build_catalog.py."""
import collections
from catalog_lib import (
    load_rows, parse_source_expression, normalize_for_dedupe,
    placeholder_tokens, english_preview,
)

rows = load_rows()
print("TOTAL ROWS", len(rows))

parsed = []
for r in rows:
    text, triple, quoted = parse_source_expression(r["source_expression"])
    parsed.append((r, text, normalize_for_dedupe(text)))

groups = collections.defaultdict(list)
for r, text, norm in parsed:
    groups[norm].append((r, text))
print("UNIQUE normalized texts", len(groups))
print("duplicate occurrences", len(rows) - len(groups))

# top duplicated texts
print("\n--- top 25 most frequent texts ---")
for norm, occ in sorted(groups.items(), key=lambda kv: -len(kv[1]))[:25]:
    print(f"{len(occ):4d}  {english_preview(norm, 70)!r}")

# texts appearing under multiple kinds
print("\n--- texts with multiple audit kinds (first 40) ---")
multi_kind = 0
for norm, occ in groups.items():
    kinds = set(x[0]["kind"] for x in occ)
    if len(kinds) > 1:
        multi_kind += 1
        if multi_kind <= 40:
            print(f"{len(occ):3d} kinds={sorted(kinds)} :: {english_preview(norm,60)!r}")
print("total multi-kind groups", multi_kind)

# texts appearing in multiple files
multi_file = sum(1 for occ in groups.values() if len(set(x[0]["file"] for x in occ)) > 1)
print("\ntexts in multiple files", multi_file)

# where is 'Back', 'Set', 'Rest'
for probe in ["Back", "Set", "Rest", "Start", "Home", "Workout", "Cancel", "OK"]:
    hits = [ (norm,occ) for norm,occ in groups.items() if norm == probe ]
    if hits:
        norm, occ = hits[0]
        files = collections.Counter(x[0]["file"] for x in occ)
        kinds = collections.Counter(x[0]["kind"] for x in occ)
        notes = collections.Counter(x[0]["notes"].split("|")[0].strip() for x in occ)
        print(f"\nPROBE {probe!r}: {len(occ)} occ; files={dict(files)}; kinds={dict(kinds)}; notes={dict(notes)}")

# placeholder/emoji frequency
print("\n--- token stats ---")
tokc = collections.Counter()
for r, text, norm in parsed:
    for kind, tok in placeholder_tokens(text):
        tokc[(kind, tok)] += 1
for (kind, tok), c in tokc.most_common(30):
    print(f"{c:4d} {kind:7s} {tok!r}")

# directory distribution
print("\n--- directory distribution ---")
def topdir(f):
    parts = f.split("/")
    return "/".join(parts[:2]) if len(parts) > 2 else parts[0]
for d, c in collections.Counter(topdir(r["file"]) for r in rows).most_common(40):
    print(f"{c:4d} {d}")
