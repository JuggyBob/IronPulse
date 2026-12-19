# IronPulse 4.8.3 — emulator evidence

These screenshots were captured from `emulator-5556` (1080 × 2400, 420 dpi) with the
**4.8.3 (25)** debug build.

| File | What it shows |
|---|---|
| `01-routine-text-load-restored.png` | Edit Routine with a synthetic backup generated from the athlete's 15:37 backup. The `Single Arm Band Curl` entry, whose load existed only in a text prescription (`3 sets x 8 reps @ 34 kg`), shows **34 kg** instead of 0. |
| `02-launcher-icon-safe-zone.png` | **Crimson Red** in the app drawer. The dumbbell sits fully inside the circular mask with clear margin, instead of being clipped by the adaptive-icon safe zone. |
| `03-recents-selected-icon.png` | The recent-tasks card for IronPulse shows the selected **Crimson Red** icon, not the default IronPulse icon. |

Runtime checks:

- The legacy text-to-routine migration test parses a 4.4-style program
  (`- Single Arm Band Curl: 3 x 8 @ 34 kg`), runs `RoutineScheduleMigration.migrate()`, and reads
  the load back as **34 kg** from the serialized routine.
- A JSON item with empty `weight`/`addedWeight` but a prescription containing `@ 34 kg` is read as
  **34 kg**.
- `+9 kg` in text becomes an added weight; a plain `9 kg` on an added-weight exercise is moved to
  added weight; a line without a unit stays 0.
- **904 unit tests passed**, across 119 suites.
- The default launcher icon is unchanged; the generated foreground and monochrome layers use a
  60dp centered item.
- Selecting a launcher icon updates the Recents task icon on the next task show; a newly started
  task always uses the selected icon.
