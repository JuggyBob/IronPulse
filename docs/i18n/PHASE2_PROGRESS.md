# IronPulse - Phase 2 (post-localization enhancements)

Started 2026-11-29. Implementation completed 2026-11-29. Public release **5.2.0** was published on
2026-11-29. All implementation and device verification was delegated to
`opencode-go/hy4-flash-free#high` subagents; this document records the delivered state and the
evidence.

## Public release

- **Version:** 5.2.0 (versionCode 19), tag `v5.2.0`.
- **Release:** https://github.com/JuggyBob/IronPulse/releases/tag/v5.2.0
- **Public commit:** `bc64dea` (`Fix plural lint errors in French and Portuguese`), built on public
  5.1.0 with no internal-only docs.
- **Release APK:** `IronPulse-5.2.0.apk`, 28,613,594 bytes, SHA-256
  `7CE9B5980DF726AD303859526D038341C092D575B1D7F96F62D7FB884FA64C7D`,
  signed by the production certificate
  `46893F8E6C463E01B7B849AEF18098331E4C162325E906D86762F16A6430BB2C`.
- Release checks also include the source and docs archives, their `.sha256` files, a secret scan
  with five independent subagents, CI, CodeQL and the repository Secret scan.


## Scope and status

| ID | Task | Status |
|---|---|---|
| F | 10-20 selectable app fonts in Appearance, including JetBrains Mono; persisted and app-wide | Delivered; device-verified at 1.0 and 2.0 |
| P | Localize Schedule objectives/descriptions in Plan | Delivered; device-verified (canonical + alias goals) |
| E | Localize PDF/XLSX/CSV exports of workouts, schedules and routines without changing layout | Delivered; German routine/schedule PDFs revalidated; table row collision fixed |
| R | Localize exercise names in Create/Edit Routine; keep effort +/- dark with accent glyphs | Delivered; device-verified in both routine editors |
| S | Center/equalize the RIR/RPE preference buttons | Delivered; device-verified at 1.0 and 2.0 |
| G | Localized GitHub-star card with GitHub icon and repository link | Delivered; device-verified, link opens `JuggyBob/IronPulse` |
| H | Large-font (accessibility 2.0) audit and clipping fixes | Delivered for the affected screens; device-verified |
| T | POCO X4 GT device verification using AndroidForge MCP/CLI | Completed; device reset to German / JetBrains Mono / 1.0 |

## Delivered behaviour

### Selectable fonts

- Eleven bundled OFL families plus **System default** in Settings > Appearance:
  JetBrains Mono, Inter, Lato, Open Sans, Montserrat, Poppins, Nunito Sans, Source Sans 3,
  Work Sans, Playfair Display and Fira Code.
- Each family ships static Regular (400) and Bold (700) TTFs only; variable masters are not used at
  runtime. The eleven verbatim OFL texts are in `app/src/main/assets/font-licenses/` and indexed in
  `docs/i18n/FONT_LICENSES.md`.
- Selection is stored as a stable string key (`app_font`), never an enum ordinal. Missing/unknown
  values fall back to `default`, preserving the platform font for existing installs.
- `appTypography(font)` applies the chosen family to all fifteen Material 3 text styles. Sizes,
  weights, line heights and `sp` scaling are untouched, so accessibility font scaling still works.
- Appearance contains a selector, preview and dialog; the list scrolls clear of the bottom dock.

### Localized Plan goals

- Stored goal values remain canonical English. Plan cards, the Schedule editor and the schedule/
  routine exports resolve them through `PlanGoals.label` / `PlanGoals.description`.
- Canonical goals and the aliases the app already stores (`Strength & Hypertrophy`,
  `Hypertrophy & Strength`, `Strength`, `Hypertrophy`, `Bodyweight Strength`) have labels and
  descriptions in all seven translated locales.
- Unknown/custom goals keep their authored text; no stored value is rewritten.

### Localized exports

- One `ExportLocalization` snapshot is resolved per export: persisted app language, the exercise
  catalog and the locale-keyed translation rows. The preview and the saved file are built from the
  same document.
- Routine and schedule tables, exercise blocks, superset partner labels and daily bullets use the
  localized display name. Names are resolved by catalog row (id, then case-insensitive name), then
  by the exact translation map, then by the stored snapshot text.
- Instructions/coaching steps, set/rep labels, target effort, weekdays, dates and goals use the app
  language. XLSX/CSV share the same localized table rows as PDF.
- Custom or AI-authored exercise names, routine/schedule titles, descriptions and custom goals have
  no catalog translation and remain authored text by design.
- PDF tables reserve `top padding + lines * lineHeight + bottom padding` per row and paginate
  mid-row with the same top gap. This fixes the wrapped-cell row collisions seen in German,
  Japanese and Chinese schedule/history PDFs. Unit tests cover line spacing, last-baseline bounds
  and page-reset offsets.

### Routine editor and effort controls

- Both editors (Plan's routine editor and the AI-Coach Create/Edit Routine screen) show localized
  exercise names while keeping canonical names in the routine JSON for matching and saving.
- The target-effort `- / None / +` control keeps the normal dark surface; only the glyphs are
  accent-coloured. `None` is localized (`Keine`, `Nessuno`, `なし`, etc.).
- At accessibility font scales the target rows stack: sets and reps each get a full-width row,
  and the effort label sits above its stepper.
- RIR/RPE preference options keep equal height and centered labels. At 2.0 they stack full-width so
  `Wiederholungen in Reserve (RIR)` and `Wahrgenommene Anstrengung (RPE)` wrap only at word
  boundaries.

### GitHub support card

- A GitHub mark (`ic_github.xml`), title, description and button are localized in all eight
  languages. The button opens `https://github.com/JuggyBob/IronPulse` with an external browser
  intent; the card wraps without clipping at 2.0.

### Large-font layouts

Threshold: `LocalDensity.current.fontScale >= 1.5f`, matching the existing bottom-nav rule.

- Bottom navigation hides text labels above the threshold and keeps icons, content descriptions,
  semantics and full tap targets.
- Home: stats become one full-width tile per row; quick actions stack full-width. Long labels are
  no longer ellipsized or broken mid-word.
- Plan: schedule/routine page headers use full-width titles/intros with select/add controls below;
  routine cards keep the Start action on its own row with icon actions beneath.
- Plan routine editor: title wraps over two lines, Save gets its own full-width row, the exercise
  heading/note and Add button stack, and all target/effort controls are full-width.
- Profile card: avatar/name stay in a row; the fitness/age/height line gets its own full-width line;
  the three metric boxes stack with complete labels.
- Settings: appearance font row remains reachable above the dock; RIR/RPE options stack as above.
- Workout streak status badge is horizontal at 2.0.

Normal-scale (1.0) branches are kept compositionally identical: the 2x2 Home stats, side-by-side
action buttons, single-row Plan headers/editor header, side-by-side routine fields and three-across
profile metrics.

## Verification

- `:app:testDebugUnitTest`: **1,043 tests, 0 failures, 1 skipped**.
- `:app:assembleDebug`: succeeds. Final APK: `app/build/outputs/apk/debug/app-debug.apk`,
  **42,557,408 bytes**, SHA-256
  `812F2D75177DB21CF4FFDE05C870BEDDA62998956B27FE9493C6C4B0E64C3EAE`,
  version **5.1.3 (18)**, application id `com.aistudio.fitness.ironpulse`.
- Resource validation: `scripts/i18n/validate_resources.py` → **0 errors**; remaining warnings are
  intentional identical strings and non-translatable locale entries.
- Device: POCO X4 GT `DM9X8LFQYHSSQKIN`, AndroidForge MCP for observation/screenshots and CLI for
  physical taps (MCP taps are gated). App data/profile/history preserved throughout.
- Device checks covered German, Japanese and Chinese PDFs without tofu; localized XLSX/CSV;
  Plan goal aliases; routine names; GitHub link; and all affected screens at 1.0 and 2.0. Final
  spot checks confirmed the localized `Band • Beine` category line and the picker name fix. Font
  scale was reset to **1.0** and the app left in **German + JetBrains Mono**.
- Export re-validation on the rebuilt APK: German routine PDF and the 3-page German schedule PDF
  pass. Schedule text blocks are now separate bands with clear gaps (20 blocks vs 53 colliding
  blocks before); catalog names are German. The completed-workout PDF, Japanese/Chinese PDFs and
  XLSX/CSV smoke were not re-run on the final UI-only build; earlier evidence for those paths
  stands and the export code is unchanged by the final UI fixes. Findings are in
  `docs/i18n/DEVICE_FINDINGS.md`.

## Known limitations / follow-ups

- Custom or AI-authored text stays in its authored language: routine/schedule titles and
  descriptions (`AI Coach routine • 14 exercises…`), custom goals such as
  `Hypertrophy with Bands and 9kg Dumbbells`, and the 13 AI-created exercises that have no catalog
  translation.
- CJK PDFs render correctly, but text extraction can report Kangxi-radical codepoints instead of
  unified ideographs. This is a PDF text-extraction artifact (visual output and wrapping are
  correct), not a rendering failure.
- German schedule-table cells and headers still wrap mid-word inside their (now non-overlapping)
  rows, for example `Wiederholung/en` and `Zielanstrengu/ng`. All text stays inside its row; this is
  a cosmetic column-width limitation of the existing table format.
- The compact 1.0 profile card clips `AKTUELLES GEWICHT` to `AKTUELLES` in the three-across metric
  row (pre-existing). The 2.0 layout stacks the metrics and shows the complete label.
- The 1.0 Plan routine editor keeps its compact one-line title (`Routine bearb…`); at 1.5+ it wraps
  over two lines. This preserves the existing normal-scale header height.
- The picker's long-name line cap is raised to four lines at 1.5+, but the exact longest item was
  not re-located after the final install for a visual confirmation; the two-line cap that caused
  the reported slice is removed in the shipped code.
- German export summary uses a slash form (`Satz/Sätze`); cosmetic only.
- No public release was made. `origin` remains at `5939490`; `GithubRelease` was not modified.

## Key files

- Fonts: `ui/theme/AppFont.kt`, `ui/theme/Type.kt`, `ui/theme/Theme.kt`, `res/font/`,
  `assets/font-licenses/`, `ui/screens/SettingsScreen.kt`.
- Plan goals: `data/model/PlanTemplates.kt`, `ui/screens/PlanScreen.kt`, `strings_plan.xml`.
- Exports: `data/export/ExportController.kt`, `data/export/PdfWriter.kt`,
  `app/src/test/java/com/example/data/export/`.
- Routine editor: `ui/screens/CreateRoutineScreen.kt`, `ui/screens/PlanScreen.kt`.
- Support: `ui/components/SupportProjectCard.kt`, `res/drawable/ic_github.xml`,
  `strings_common.xml`.
- Large font: `MainActivity.kt`, `ui/screens/HomeScreen.kt`,
  `ui/components/HomeComponents.kt`, `ui/components/WorkoutStreakCard.kt`,
  `ui/components/AthleteProfileCard.kt`.
- Evidence: `docs/i18n/DEVICE_FINDINGS.md`, `.artifacts/phase2/final-ui/`,
  `.artifacts/phase2/exports2/`.
