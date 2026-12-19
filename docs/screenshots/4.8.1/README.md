# IronPulse 4.8.1 — emulator evidence

These screenshots were captured from `emulator-5556` (1080 × 2400, 420 dpi) with the
**4.8.1 (21)** debug build installed over the existing 4.8.0 data. No app data was cleared.
The import check restored a backup exported from the same 4.8.1 build.

| File | What it shows |
|---|---|
| `01-exercise-card-four-fields.png` | A custom exercise with four configured fields. The field summary wraps, **Add Set** keeps its full width and height, and the card no longer has an overflow menu. |
| `02-exercise-detail-default-rest.png` | Exercise detail opened by tapping the card/name: the default-rest control sits directly under **Targets**, with the 90s value, a single horizontally scrollable preset row and 15-second steps. |
| `03-schedule-create-dialog.png` | Create Schedule wraps to its content instead of a fixed 82% height; the goal explanation is visible. |
| `04-schedule-edit-dialog.png` | Edit Schedule, including the saved goal and its explanation. |
| `05-cloud-backup-enabled.png` | The green automatic-backup enabled state. The old **ON** badge is gone and blank messages are hidden. |
| `06-cloud-backup-notice.png` | A cloud success notice above **Last cloud backup**, with the dismiss action integrated into the card. |
| `07-app-icon-picker.png` | Settings → Appearance → App Icon, with the four generated variants centered in two columns and the selected card larger. |
| `07b-app-icon-change-notice.png` | The bottom pop-up confirmation after selecting **Signal Amber**. It slides in from the bottom, sits above the navigation bar and dismisses itself after a few seconds. |
| `08-launcher-icon-cool-cyan.png` | The real Android app drawer after selecting **Cool Cyan**. Only the selected launcher alias is enabled. |
| `09-export-success-notice.png` | A real `.ironpulse` export, using the shared success card with an integrated dismiss icon. |
| `10-weigh-ins-collapsed.png` | Weigh-in logs collapsed. |
| `11-weigh-ins-expanded.png` | Weigh-in logs expanded, with only **Hide all** added to the header. |
| `12-import-success-notice.png` | A real import through the system document picker, restoring a 4.8.1 backup. The shared success card confirms the restore. |

The body-weight title-to-weigh-in-header distance measured **1024 px in both the collapsed and
expanded states**, so the expand/collapse transition no longer shifts the section.

Runtime checks also verified:

- The package reports `versionCode=21`, `versionName=4.8.1`, application id
  `com.aistudio.fitness.ironpulse`.
- `cmd package resolve-activity` and `dumpsys package` report exactly one selectable launcher alias
  enabled during the switch tests; the bootstrap alias is disabled after startup. Changing
  **Cool Cyan → Signal Amber → IronPulse** kept the same `MainActivity` task and process alive
  instead of closing the app.
- The App Icon page centers its two-column grid, animates the selected card with a spring scale and
  colour/border transition, and shows the confirmation as a bottom slide-in/fade-in pop-up that
  auto-dismisses. The launcher icon changes without restarting the task.
- Tapping the exercise card/name opened the detail dialog, and the default-rest control updated
  from 90s to 60s and back immediately. All six presets stayed on one horizontally scrollable row;
  scrolling right exposed 180s without a wrapped second row. The 90s value and the custom exercise
  survived the import. Per-exercise rest defaults and launcher-icon choice are device-local and are
  not part of `.ironpulse` backups.
- The rest-timer preset transition was screen-recorded at 30 fps. Selecting 60s went directly to
  01:00 in one digit transition; it no longer showed 01:01 after reaching the target.
