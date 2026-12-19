#!/usr/bin/env python3
"""Regenerate the locale-independent exercise source batches and their manifest.

This script is documentation tooling for the i18n translation pipeline. It reads only
docs/i18n/audit/exercises.csv and writes only files under docs/i18n/translations/exercise-batches/.
It never touches app source, assets, XML or build files, and it never translates content.

Run from the repository root:

    python docs/i18n/translations/tools/generate_exercise_batches.py

Deterministic algorithm (see README.md, "Batch generation"):
  * CSV parsed with the stdlib csv module, UTF-8, newline="".
  * LPT (longest-processing-time-first) bin packing on instruction character count,
    with id ascending as the tie-break, into BATCH_COUNT = 10 bins.
  * Bin selection: smallest current instruction-character total, then fewest records,
    then lowest bin index.
  * Records inside a bin are sorted by id ascending; bins are sorted by minimum id and
    named batch-01 .. batch-10.
  * JSON is serialized with ensure_ascii=False, indent=2, LF line endings and a final
    newline. SHA-256 is computed over the exact bytes written.
"""

from __future__ import annotations

import csv
import hashlib
import json
from pathlib import Path

BATCH_COUNT = 10
ROOT = Path(__file__).resolve().parents[4]
CSV_PATH = ROOT / "docs" / "i18n" / "audit" / "exercises.csv"
OUT_DIR = ROOT / "docs" / "i18n" / "translations" / "exercise-batches"

BATCH_SCHEMA = "ironpulse.exercise-source-batch/v1"
MANIFEST_SCHEMA = "ironpulse.exercise-batch-manifest/v1"
TRANSLATABLE_FIELDS = ("name", "category", "equipment", "target", "secondaryMuscles", "instructions")


def parse_notes(raw: str) -> dict:
    """bodyPart=..; type=..; fields=..; gif=.. -> stable-key object."""
    parts = dict(chunk.strip().split("=", 1) for chunk in raw.split(";") if "=" in chunk)
    return {
        "bodyPart": parts.get("bodyPart", ""),
        "exerciseType": parts.get("type", ""),
        "fields": [v.strip() for v in parts.get("fields", "").split(",") if v.strip()],
        "gif": parts.get("gif", ""),
    }


def load_records() -> list[dict]:
    with CSV_PATH.open("r", encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle))
    records = []
    for row in rows:
        records.append(
            {
                "id": row["exercise_id"],
                "name": row["name"],
                "category": row["category"],
                "equipment": row["equipment"],
                "target": row["primary_muscles"],
                "secondaryMuscles": [
                    v.strip() for v in row["secondary_muscles"].split(";") if v.strip()
                ],
                "instructions": row["instructions"],
                "notes": parse_notes(row["notes"]),
            }
        )
    return records


def instruction_chars(record: dict) -> int:
    return len(record["instructions"])


def field_chars(record: dict) -> int:
    """All translatable characters in one source record (secondaryMuscles joined by '; ')."""
    return sum(
        len(record[field]) if isinstance(record[field], str) else len("; ".join(record[field]))
        for field in TRANSLATABLE_FIELDS
    )


def make_batches(records: list[dict]) -> list[list[dict]]:
    # LPT: longest instructions first, deterministic id tie-break.
    ordered = sorted(records, key=lambda r: (-instruction_chars(r), r["id"]))
    bins: list[list[dict]] = [[] for _ in range(BATCH_COUNT)]
    totals = [0] * BATCH_COUNT
    for record in ordered:
        index = min(
            range(BATCH_COUNT),
            key=lambda i: (totals[i], len(bins[i]), i),
        )
        bins[index].append(record)
        totals[index] += instruction_chars(record)
    for bin_ in bins:
        bin_.sort(key=lambda r: r["id"])
    bins.sort(key=lambda bin_: bin_[0]["id"])
    return bins


def dump_json(obj: dict) -> bytes:
    return (json.dumps(obj, ensure_ascii=False, indent=2) + "\n").encode("utf-8")


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    records = load_records()
    bins = make_batches(records)

    entries = []
    for number, bin_ in enumerate(bins, start=1):
        filename = f"batch-{number:02d}.json"
        payload = {
            "schema": BATCH_SCHEMA,
            "batch_id": f"batch-{number:02d}",
            "source_file": "docs/i18n/audit/exercises.csv",
            "record_count": len(bin_),
            "records": bin_,
        }
        data = dump_json(payload)
        (OUT_DIR / filename).write_bytes(data)
        entries.append(
            {
                "file": filename,
                "record_count": len(bin_),
                "characters": sum(field_chars(r) for r in bin_),
                "instruction_characters": sum(instruction_chars(r) for r in bin_),
                "file_bytes": len(data),
                "sha256": hashlib.sha256(data).hexdigest(),
            }
        )

    manifest = {
        "schema": MANIFEST_SCHEMA,
        "generated_for": "Seven-language i18n mission (source artifacts, not translated)",
        "source": {
            "csv": "docs/i18n/audit/exercises.csv",
            "origin_asset": "app/src/main/assets/exercises.json",
            "sha256": hashlib.sha256(CSV_PATH.read_bytes()).hexdigest(),
        },
        "algorithm": {
            "method": "LPT bin packing on instruction character count",
            "batch_count": BATCH_COUNT,
            "sort_key": "(-len(instructions), id ascending)",
            "bin_key": "(current instruction chars, record count, bin index)",
        },
        "definitions": {
            "characters": (
                "Sum of len() over all translatable source fields: name, category, equipment, "
                "target, secondaryMuscles (joined with '; '), instructions"
            ),
            "instruction_characters": "Sum of len(instructions) only",
            "sha256": "SHA-256 of the exact UTF-8 bytes of the batch JSON file",
        },
        "batch_count": len(entries),
        "total_records": sum(e["record_count"] for e in entries),
        "total_characters": sum(e["characters"] for e in entries),
        "total_instruction_characters": sum(e["instruction_characters"] for e in entries),
        "batches": entries,
    }
    (OUT_DIR / "manifest.json").write_bytes(dump_json(manifest))
    print(f"wrote {len(entries)} batches, {manifest['total_records']} records")
    for entry in entries:
        print(
            f"  {entry['file']}: {entry['record_count']} records, "
            f"{entry['characters']} chars, sha256={entry['sha256'][:12]}..."
        )


if __name__ == "__main__":
    main()
