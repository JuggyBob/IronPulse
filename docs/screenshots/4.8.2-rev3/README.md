# IronPulse 4.8.2 Revision 3 — emulator evidence

These screenshots were captured from `emulator-5556` (1080 × 2400, 420 dpi) with the
**4.8.2 (24)** debug build, after importing the athlete's
`IronPulse_Cloud_Backup_2026-11-15_15-37-03.ironpulse` backup. That backup still stores the
Bentover Rear Delt Fly load as `"weight":0,"addedWeight":9`.

| File | What it shows |
|---|---|
| `01-routine-legacy-load-restored.png` | Edit Routine for **Upper Body (Skill & Dynamic Control)**: the card shows **9 kg**, and Main set 1 shows **Weight (kg) 9**, Reps 8. Before the fix both the card and the main set disagreed, and the main set read 0. |
| `02-routine-exercise-detail-readonly.png` | Tapping the exercise name opened the workout's detail sheet: tags, logged fields, instructions and body map, with **no edit pencil** and **no Add Set** button. |

Runtime checks:

- Pressing **Update** persisted the migrated value; the routine row in the database then contained
  `"weight":9,"addedWeight":0`.
- Starting the routine prefilled set 1 at **9 kg**, confirming the workout session reads the
  migrated load rather than only the editor.
- The exercise-level added-weight/rest defaults are still reachable from the small tune button for
  exercises that record an added weight; the routine row tests cover both affordances.
- Unit suite: **899 tests across 119 suites**, zero failures.
