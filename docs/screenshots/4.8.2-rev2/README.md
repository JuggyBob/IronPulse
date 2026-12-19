# IronPulse 4.8.2 Revision 2 — emulator evidence

These screenshots were captured from `emulator-5556` (1080 × 2400, 420 dpi) with the
**4.8.2 (23)** debug build installed over the existing app data. No app data was cleared.

| File | What it shows |
|---|---|
| `01-progress-weigh-in-spacing.png` | Progress: the Body Weight Timeline card and the Weigh-in Logs header/card with the reduced gap. |
| `02-heatmap-oldest-month.png` | Activity heat map scrolled to the oldest month (Nov → Mar) before the vertical scroll test. |
| `03-heatmap-after-vertical-scroll.png` | The same state after scrolling the Progress page fully down and back up. The month labels are unchanged and the screenshot is pixel-identical to `02`. |
| `04-routine-drop-sections-collapsed.png` | Edit Routine opened: **Set defaults & drop sets** is collapsed for the exercise. |
| `05-routine-connector-and-widths.png` | Main set and its drop set both expanded: the branch arm meets the D1 circle, and the main-set panel and drop-set card have identical outer widths (measured 148–1005 px in both). |
| `06-ai-drawer-composer-follows-dock.png` | Chat history drawer open: the dock is hidden and the composer has travelled down with it, leaving no empty strip beside the drawer. |
| `07-ai-provider-warning.png` | AI Data Access with no provider configured: the red warning card sits directly under **Post-workout AI summaries** with **Connect a provider**. |
| `08-rest-field-aligned-with-undo.png` | A set with a custom rest: the reset icon is visible and the rest stepper is vertically aligned with the **Set type** (warm-up) control. |

Runtime checks:

- The heat map was also tested at an intermediate position (Apr → Aug) with the same result.
- The routine editor kept the section closed, the main set open and the drop set closed after
  scrolling three exercises fully out of view and back.
- **Connect a provider** opened the API Key Setup page directly. Saving a key removed the warning;
  clearing it brought the warning back. The post-workout switch stayed usable throughout.
- Image loading, measured from the persistent Coil disk cache in `cache/exercise_media`:
  - 339 cache files at launch;
  - **+0** after opening the Exercises tab (no bulk download);
  - **+28 files** after scrolling four screens (progressive, visible rows only);
  - **+0** after five tab switches (cached images are reused);
  - **+2 files** (one image) after saving a routine containing Barbell Zercher Squat, with a single
    `ExerciseMediaWarmer` log line for `images/0127-LSTChY9.jpg`;
  - the same Zercher thumbnail rendered from cache with airplane mode enabled.
