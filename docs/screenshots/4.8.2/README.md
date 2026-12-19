# IronPulse 4.8.2 — emulator evidence

These screenshots were captured from `emulator-5556` (1080 × 2400, 420 dpi) with the
**4.8.2 (22)** debug build installed over the existing 4.8.1 data. No app data was cleared.

| File | What it shows |
|---|---|
| `01-active-workout-body-parts-spacing.png` | Full-screen quick workout. The body-parts button sits 4dp above the exercise card instead of the old 8dp band. |
| `02-active-workout-drop-set-spacing.png` | Native-resolution crop of the set card: **Add drop set** keeps 6dp of space from the card's bottom edge before the **Add Set** button. |
| `03-routine-editor-main-set-fields.png` | Edit Routine with **Set defaults & drop sets** already expanded. One tap on **Main set 1** opens Hold (s), Added (kg) and Rest. The exercise-level chevron is gone; only reorder and remove remain. |
| `04-routine-editor-branch-both-expanded.png` | The same card with both the main set and its drop set expanded. The branch gutter runs from the main-set number, through the field panel, to the drop-set row without a break. |
| `05-app-icon-picker-eight.png` | Settings → Appearance → App Icon with all eight variants and **Ocean Blue** selected. |
| `06-ai-drawer-hides-bottom-nav.png` | Chat history drawer open: the bottom navigation is hidden and the drawer reaches the **IronPulse 4.8.2** footer. |

Runtime checks also verified:

- The package reports `versionCode=22`, `versionName=4.8.2`, application id
  `com.aistudio.fitness.ironpulse`.
- The routine editor was opened from **Plan → Routines → Edit Routine**. Main-set fields opened on
  the first tap, the exercise-level chevron was absent, and the branch line stayed connected with
  both disclosures expanded.
- The AI drawer was checked with 20 temporary conversations. The dock hid on open, the last
  conversation and the version footer stayed reachable at maximum scroll, and the dock returned on
  close. The temporary rows were deleted from the chat database afterwards; the original single
  conversation was restored.
- Selecting **Ocean Blue** enabled `com.example.LauncherOcean`,
  `cmd package resolve-activity` reported that alias, and `MainActivity` kept the same task and
  process. All eight options were visible in the picker without clipping.
- Body-parts and drop-set spacing were measured from the running app and inspected at native
  resolution.
