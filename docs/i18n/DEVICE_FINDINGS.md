# IronPulse — device findings and tooling issues (incremental)

This file is append-only. Every subagent that uses AndroidForge MCP tools on the POCO X4 GT
(`DM9X8LFQYHSSQKIN`) or the shared build/test pipeline must append a short section here for every
issue encountered, even if it was worked around. Do not rewrite earlier entries.

Format:

```
## YYYY-MM-DD HH:mm — <agent/task>
- Tool: <androidforge tool or gradle/adb command>
- Symptom: <what happened>
- Evidence: <path/run id/log line>
- Workaround: <what unblocked it, or "none">
- Follow-up: <owner or "report upstream">
```

## 2026-11-29 — orchestrator
- Tool: `androidforge_build`
- Symptom: hung for > 11 minutes on `:app:compileDebugKotlin`; had to be aborted. The same command
  completes in ~1 minute via `gradlew.bat` in the shell.
- Evidence: user interruption at 2026-11-29; `.artifacts/build/compile/` logs from earlier runs.
- Workaround: use the normal shell + `gradlew.bat`; AndroidForge build is now considered bugged.
- Follow-up: report upstream; do not use for this project.
## 2026-11-29 14:15 - device QA / fonts + 2.0 font-scale audit
- Tool: `androidforge ui scroll --region "100,600,980,2200"`
- Symptom: Region selector matched 20 UI nodes and the command failed with `E_SELECTOR_AMBIGUOUS` instead of scrolling the page.
- Evidence: run `20261129-135051-a03a9184_ui-scroll`; diagnostics captured in `.artifacts/runs/20261129-135051-a03a9184_ui-scroll/`.
- Workaround: used `androidforge ui scroll --scrollable --direction down` (or `adb shell input swipe`) for page scrolling.
- Follow-up: report upstream; `--region` should scroll the gesture area, not act as a node selector.

## 2026-11-29 14:15 - device QA / relaunch after force-stop
- Tool: `adb shell am start -n com.aistudio.fitness.ironpulse/com.example.MainActivity`
- Symptom: `SecurityException: Permission Denial ... not exported from uid 10343`; the launcher activity cannot be started directly from the shell.
- Evidence: shell output at 2026-11-29 13:47 UTC during font persistence check.
- Workaround: `adb shell monkey -p com.aistudio.fitness.ironpulse -c android.intent.category.LAUNCHER 1`.
- Follow-up: report upstream / document in QA runbook; no app fix needed.

## 2026-11-29 14:15 - device QA / large-font audit (font_scale 2.0)
- Tool: `capture_screenshot` + `ui_observe` on POCO X4 GT
- Symptom: Bottom navigation labels are truncated at 2.0: "Exercises" shows "Exerc", "Progress" shows "Progr", "AI Coach" shows "AI". Icons still tappable; labels unreadable.
- Evidence: `.artifacts/phase2/fonts/11-home-2.0.png`, `.artifacts/phase2/fonts/15-appearance-2.0.png`, `.artifacts/phase2/fonts/30-support-2.0.png` (all screens).
- Workaround: none; rely on icons or reset font scale to 1.0.
- Follow-up: app fix needed; allow nav labels to wrap/shrink or use shorter labels at large scale.

## 2026-11-29 14:15 - device QA / large-font audit (Home)
- Tool: `capture_screenshot`
- Symptom: Home "Saved Routines" quick-action pill truncates its label to "Saved R..." at 2.0. Button remains tappable but the destination is ambiguous.
- Evidence: `.artifacts/phase2/fonts/12-home-stats-2.0.png`, `.artifacts/phase2/fonts/14-home-statcards-2.0.png`.
- Workaround: none; the Progress pill is unaffected.
- Follow-up: app fix needed; let the pill label wrap to two lines or widen it.

## 2026-11-29 14:15 - device QA / large-font audit (Home streak badge)
- Tool: `capture_screenshot`
- Symptom: The red "BROKEN" streak badge wraps one character per line vertically (B/R/O/K/E/N) at 2.0, making the badge tall and awkward; text is still readable but layout is broken.
- Evidence: `.artifacts/phase2/fonts/12-home-stats-2.0.png`.
- Workaround: none.
- Follow-up: app fix needed; set `maxLines=1` / horizontal scaling or non-wrapping badge text.

## 2026-11-29 14:15 - device QA / large-font audit (User Preferences)
- Tool: `capture_screenshot` + `ui_observe`
- Symptom: Effort display selector unselected option "Perceived exertion (RPE)" is clipped mid-word as "Perceive d exertio..." at 2.0; the label cannot be read fully. Selected "Reps in reserve (RIR)" wraps to 3 lines but fits.
- Evidence: `.artifacts/phase2/fonts/21-user-prefs-effort-2.0.png`.
- Workaround: none; user must already know the option.
- Follow-up: app fix needed; allow segmented-button labels to wrap or shrink font inside the segment.

## 2026-11-29 14:15 - device QA / large-font audit (Plan schedule card)
- Tool: `capture_screenshot`
- Symptom: Schedule card metadata is truncated at 2.0: "AI Coach routine • 14 exercises • 4 traini..." and "AI Parsed Program • 21 exercises • 4 tra...". Card title wraps normally; Start/Set buttons wrap but stay tappable.
- Evidence: `.artifacts/phase2/fonts/22-plan-2.0.png`, `.artifacts/phase2/fonts/23-plan-schedules-2.0.png`.
- Workaround: none; details are only fully visible at font scale 1.0.
- Follow-up: app fix needed; let metadata wrap to a third line instead of ellipsizing.

## 2026-11-29 14:15 - device QA / large-font audit (Create Schedule / goal dialog)
- Tool: `capture_screenshot` + `ui_observe`
- Symptom: Goal Strategy dropdown value is truncated to "Strength & Mus..." and dropdown options to "Strength & Muscl..." / "Hypertrophy & Mu..." at 2.0. Cancel/Save row starts below the visible dialog area and requires an inner scroll before Save is reachable.
- Evidence: `.artifacts/phase2/fonts/24-plan-goal-dialog-2.0.png` (Save hidden), `.artifacts/phase2/fonts/25-plan-goal-dialog-scrolled-2.0.png` (Save visible after scroll), `.artifacts/phase2/fonts/26-goal-dropdown-2.0.png` (clipped options).
- Workaround: scroll inside the dialog with `ui scroll --scrollable`; tap the truncated option by position.
- Follow-up: app fix needed; wrap dropdown labels and keep action buttons pinned/visible.

## 2026-11-29 14:15 - device QA / large-font audit (Edit Routine header + details)
- Tool: `capture_screenshot` + `ui_observe`
- Symptom: At 2.0 the Edit Routine title truncates to "Edit Rou...", the section header breaks mid-word into "WORKOUT / EXERCISE / S (3)", and the floating TextField labels ("Routine Name *", "Description (optional)") overlap the top borders of their inputs.
- Evidence: `.artifacts/phase2/fonts/27-edit-routine-2.0.png`.
- Workaround: none; fields remain editable by tapping the input body.
- Follow-up: app fix needed; widen header space, allow section label to wrap cleanly, and give floating labels enough top padding.

## 2026-11-29 14:15 - device QA / large-font audit (Edit Routine exercise row)
- Tool: `capture_screenshot` + `ui_observe`
- Symptom: Exercise name in the workout exercise row truncates to "B..." at 2.0, so the exercise cannot be identified; the "90s rest" badge and Sets/Reps +/- controls are readable and tappable. "SET DEFAULTS & DROP SETS" wraps cleanly.
- Evidence: `.artifacts/phase2/fonts/29-edit-routine-effort-2.0.png`.
- Workaround: none; identify the exercise via the underlying routine at font scale 1.0.
- Follow-up: high-priority app fix; wrap the exercise name or move the rest badge so the name gets the full row width.

## 2026-11-29 14:15 - device QA / large-font audit (Appearance font row)
- Tool: `capture_screenshot`
- Symptom: At 2.0 the Appearance subtitle wraps to four lines and the font row's "Current: JetBrains Mono" line sits under the bottom navigation bar until the page is scrolled; the font dialog itself remains usable (options wrap, previews and Cancel visible, checkmark shown, scrollable).
- Evidence: `.artifacts/phase2/fonts/15-appearance-2.0.png`, `.artifacts/phase2/fonts/16-font-dialog-2.0.png`, `.artifacts/phase2/fonts/17-font-dialog-2.0-scrolled.png`, `.artifacts/phase2/fonts/18-font-dialog-2.0-bottom.png`.
- Workaround: scroll the page slightly to reveal the selected-font subtext.
- Follow-up: low-priority app fix; add bottom padding to scroll content behind the navigation bar.

## 2026-11-29 14:40 - device QA / localization pass (de + it, font scale 1.0)
- Tool: `androidforge ui tap --content-desc "Routine bearbeiten"` (CLI)
- Symptom: `E_SELECTOR_AMBIGUOUS` — four identical "Routine bearbeiten" icons matched; no tap performed.
- Evidence: run `20261129-142602-6e680e73_ui-tap`; run artefacts list refs el-e273a6ba1a09 / el-8df5bb71404f / el-d4a91e0f0c60 / el-9f9074e184eb.
- Workaround: added `--index 0` (and `--index 1` earlier for "Plan bearbeiten").
- Follow-up: report upstream; CLI should offer nearest-visible match instead of failing on repeated content descriptions.

- Tool: `androidforge ui scroll --scrollable` (CLI, routine editor)
- Symptom: `E_SELECTOR_AMBIGUOUS` — two scrollable nodes (top bar and main content), so page scroll was refused.
- Evidence: run `20261129-143001-da0d06f9_ui-scroll`.
- Workaround: `ui scroll --scrollable --index 1` targets the main content.
- Follow-up: report upstream; same class of issue already logged for `--region`.

- Tool: `androidforge capture_screenshot --region "70,720,1010,965"` (MCP)
- Symptom: `region` is silently ignored for cropping; output hash is byte-identical to the full-screen capture, so no close-up is produced.
- Evidence: `.artifacts/phase2/localization/02-user-prefs-de-effort-scrolled.png` and `03-effort-de-closeup.png`, both sha256 `441aee8d6c5aea700742950511080d79665286fe535ad478496f1693a8f3a0ef`.
- Workaround: crop locally with `System.Drawing.Bitmap.Clone(Rectangle)` → `.artifacts/phase2/localization/08-effort-controls-closeup.png`.
- Follow-up: report upstream; implement crop or reject `region` explicitly.

- Tool: `androidforge capture_assert_color --region ... --majority` (MCP)
- Symptom: returned `#101010` for four different screen regions whose true pixel colours are `#101010`, `#2C2C2C`, `#9BA1A6`, `#36936F`/`#F2F2F2`; region sampling appears to hit the wrong coordinates.
- Evidence: run group at 2026-11-29 14:27 UTC; direct pixel scan of `.artifacts/phase2/localization/07-routine-editor-de.png` produced the differing colours.
- Workaround: inspect saved PNG pixels with PowerShell `System.Drawing` instead of the MCP colour assertion.
- Follow-up: report upstream; verify region coordinate interpretation (x,y,w,h vs x1,y1,x2,y2).

- Tool: `androidforge capture_launch` (MCP) / CLI `ui tap`
- Symptom: physical-device mutation gate blocks app launch and taps (`E_PHYSICAL_DEVICE_MUTATION_BLOCKED`); `adb` is also not on PATH in the shell.
- Evidence: run at 2026-11-29 14:33 UTC (`capture.launch` exit 4); `adb` command not recognized.
- Workaround: CLI taps with `--allow-physical-mutation`; relaunch with full SDK path `C:\Users\Ivan\AppData\Local\Android\Sdk\platform-tools\adb.exe -s DM9X8LFQYHSSQKIN shell monkey -p com.aistudio.fitness.ironpulse -c android.intent.category.LAUNCHER 1`.
- Follow-up: document in QA runbook; no app fix needed.

- Tool: `androidforge ui back` after tapping GitHub button
- Symptom: GitHub app back did not return to IronPulse; one further `ui back` exited IronPulse to the launcher instead of returning to Settings.
- Evidence: runs `20261129-143354-88bb3585_ui-back` and `20261129-143944-73028f90_ui-back`; context showed `com.github.android` still foreground after the first.
- Workaround: relaunch IronPulse with adb monkey and re-open Settings manually.
- Follow-up: report upstream / runbook; cross-app back semantics need care.

- Tool: `androidforge ui tap --text "Support"` / `--text "Supporto"` on Settings root
- Symptom: `E_SELECTOR_NOT_FOUND`; the row title is not in the hierarchy until the page is scrolled (only its subtitle is visible at the bottom edge).
- Evidence: runs `20261129-143144-4db16ea8_ui-tap` and `20261129-143845-ecaa68b7_ui-tap`.
- Workaround: `ui scroll --scrollable --direction down` once, then tap the title.
- Follow-up: low-priority app fix; add bottom padding so the last settings row title is rendered with its subtitle.

- Tool: `capture_screenshot` + `ui_observe` (app defect) — routine editor exercise names
- Symptom: Exercise names are NOT localized in Create/Edit Routine. German and Italian editors show raw stored names "Band Squat Row", "Band Single Leg Split Squat", "Lunge with Jump" and category "Band • Legs" / "Bodyweight • Legs". A catalog exercise added from the fully localized German picker ("3/4-Sit-up", "Eigengewicht • Core") appears in the editor as "3/4 Sit-Up" / "Bodyweight • Core". The exercise detail screen for the same id DOES localize ("Band-Kniebeuge mit Rudern", "Band • Beine").
- Evidence: `.artifacts/phase2/localization/07-routine-editor-de.png`, `10-exercise-catalog-de.png`, `12-routine-editor-catalog-row-de.png`, `15-routine-editor-it.png`; run `20261129-142923-bb503375_ui-tap` added the catalog exercise.
- Workaround: identify catalog exercises via the detail sheet or the catalog picker; no display workaround in the editor.
- Follow-up: HIGH-priority app fix: resolve exercise names/categories through the localized catalog at render time in the routine editor rows (display-only; keep stored canonical values).

- Tool: `ui_observe` (app defect) — effort value "None"
- Symptom: Zielanstrengung / Visualizzazione dello sforzo shows hardcoded English "None" in both German and Italian, although `routine_editor_none_value` = "keine" exists.
- Evidence: screenshots 07, 12, 15; source `app/src/main/java/com/example/data/model/EffortScale.kt:113` returns `"None"`.
- Workaround: none; value is purely display.
- Follow-up: medium-priority app fix: return a localized string resource / display the translated label while keeping the canonical token.

- Tool: `capture_screenshot` (app defect) — bottom navigation at font scale 1.0, German
- Symptom: German bottom-nav label "Fortschritt" is truncated to "Fortschrit"; Italian "Progressi" and English "Progress" fit. Icons remain tappable.
- Evidence: `.artifacts/phase2/localization/02-user-prefs-de-effort-scrolled.png`, `04-plan-de.png`, `07-routine-editor-de.png`, `15-routine-editor-it.png`.
- Workaround: none; use the icon.
- Follow-up: medium-priority app fix: allow nav labels to shrink/wrap or use a shorter German label at 1.0 (regression from the large-font pass).

- Tool: `capture_screenshot` + `ui_observe` (app defect) — header truncation in German
- Symptom: "Routine bearbeiten" title truncates to "Routine bearb..." at 1.0 when the "Aktualisieren" button is shown.
- Evidence: `.artifacts/phase2/localization/07-routine-editor-de.png`, `12-routine-editor-catalog-row-de.png`, `15-routine-editor-it.png`.
- Workaround: none; title still identifiable by context.
- Follow-up: low-priority app fix: give the title more room or shorten the update-button label.

- Tool: `ui_observe` (app defect) — untranslated "Intermediate"
- Symptom: Settings profile line reads "Intermediate • 16 Jahre • 166 cm" (de) and "Intermediate • 16 anni • 166 cm" (it); fitness level is English in every locale.
- Evidence: observations 2026-11-29 14:22 / 14:35 UTC; `values/strings_profile.xml:58` and `values/strings_onboarding.xml:82` have no locale overrides (de has only Anfänger/Experte).
- Workaround: none.
- Follow-up: low-priority app fix: add "Mittelstufe"/"Intermedio" translations.

- Tool: `ui_observe` (app defect) — untranslated weekday in Home sentence
- Symptom: German Home says "Sunday ist ein geplanter Ruhetag in Full Weekly Workout..."; Italian says "Sunday è un giorno di riposo previsto in Full Weekly Workout...". Weekday should be "Sonntag"/"domenica".
- Evidence: observations 2026-11-29 14:30 and 14:38 UTC.
- Workaround: none.
- Follow-up: low-priority app fix: use the localized weekday string in the sentence template.

- Tool: `ui_observe` (expected, not a failure) — alias goal strings
- Symptom: schedule cards and Edit Plan still show "Strength & Hypertrophy", "Hypertrophy with Bands and 9kg Dumbbells" and stored metadata "AI Coach routine • 14 exercises • 4 training days" in English; selecting that alias also shows English goal description "Low-rep compound work with enough volume to add muscle." The five canonical dropdown options and their descriptions are German.
- Evidence: `.artifacts/phase2/localization/04-plan-de.png`, `05-goal-dropdown-de.png`, `06-goal-selected-de.png`; installed build is 5.1.3/18, which predates the alias additions.
- Workaround: none needed; treat as known build limitation, not a localization regression.
- Follow-up: re-test aliases after the alias-addition build is installed.

- Tool: `ui_observe` + `capture_screenshot` (verified OK) — effort controls and GitHub card
- Symptom: No defect. Target-effort minus/plus boxes keep the dark surface (#101010 on #2C2C2C border); enabled plus glyph is accent green (#3DA97F), disabled minus glyph is muted grey (#9BA1A6) — no inverse light/dark block. RIR/RPE segments are equal height (110 px) with centred labels in de ("Wiederholungen in Reserve (RIR)" / "Wahrgenommene Anstrengung (RPE)") and it ("Ripetizioni in riserva (RIR)" / "Sforzo percepito (RPE)"). GitHub card icon/title/description/button are localized in de and it; button opened the GitHub app on JuggyBob/IronPulse.
- Evidence: `.artifacts/phase2/localization/08-effort-controls-closeup.png`, `02-user-prefs-de-effort-scrolled.png`, `14-user-prefs-it-effort.png`, `13-support-de-top.png`, `16-support-it.png`, context after run `20261129-143325-9db3139d_ui-tap`.
- Workaround: n/a.
- Follow-up: keep as regression baseline; no action.

- Tool: `androidforge ui tap --text "Upper Pull & Shoulders"` (CLI, German Routines list)
- Symptom: `E_UI_ASSERTION_FAILED` — matched clickable ancestor `android.view.View` node 42 was disabled; name `TextView` itself is not clickable. Export/share icon on the same card was enabled.
- Evidence: run `20261129-144547-2b6480c6_ui-tap`; diagnostics bundle at `.artifacts/runs/20261129-144547-2b6480c6_ui-tap/`.
- Workaround: tap the card's `Routine exportieren` content-desc icon directly (`ui tap --content-desc "Routine exportieren" --index 0`).
- Follow-up: investigate why routine-card root is exposed as disabled while its child actions are usable; low priority.

- Tool: PDF export preview (app defect) - German routine PDF title/format sheet
- Symptom: Export format sheet title is English "Export Routine" although all choices are German ("PDF", "CSV", "Excel", "Dokument mit festen Seiten", ...).
- Evidence: `.artifacts/phase2/exports/01-routine-format-sheet-de.png` (ui observation 2026-11-29 14:46 UTC).
- Workaround: none; strings are identifiable from context.
- Follow-up: low-priority app fix: localize the export-sheet title.

- Tool: PDF export (app defect) - untranslated goal alias and metadata in German routine PDF
- Symptom: PDF header and "Ziel:" line show literal English goal alias "Hypertrophy with Bands and 9kg Dumbbells"; metadata line reads "AI Coach routine • 14 exercises • 4 training days" in English. Labels ("Gespeicherte Routine", "Ziel:", "Übungen", "ANLEITUNG", "SÄTZE", "Wiederholungen") and all three exercise names/instructions are correctly German.
- Evidence: `.artifacts/phase2/exports/02-routine-pdf-preview-de.png`, `02b-routine-pdf-preview-de-zoom.png`, and pulled PDF `.artifacts/phase2/exports/IronPulse_Routine_13_2026-11-29.pdf` (page 1 text: "Gespeicherte Routine • Hypertrophy with Bands and 9kg Dumbbells", "Ziel: Hypertrophy with Bands and 9kg Dumbbells", "AI Coach routine • 14 exercises • 4 training days").
- Workaround: none in app; alias/metadata strings stored in English are emitted verbatim.
- Follow-up: HIGH-priority app fix: resolve goal aliases and metadata labels through current locale strings in the PDF exporter (expected e.g. "Kraft & Hypertrophie" for the `Strength & Hypertrophy` alias).

- Tool: PDF export (verified OK) - German routine PDF layout
- Symptom: No defect. Preview showed 1 page, A4 (595x842 pt), text bounds x=42..552.5, y=46.4..823.8; two-column table (left x 42..290, right x 304..540) with no text drawn outside margins or columns, no clipping/overlap, no missing page. Footer "IronPulse | 1" present.
- Evidence: pulled PDF `.artifacts/phase2/exports/IronPulse_Routine_13_2026-11-29.pdf`; zoom screenshot `.artifacts/phase2/exports/02b-routine-pdf-preview-de-zoom.png`.
- Workaround: n/a.
- Follow-up: keep as regression baseline.

- Tool: `ui tap --content-desc "Sitzungsoptionen"` / history and workout detail screens (app/build limitation)
- Symptom: Installed 5.1.3/18 exposes no export control for a completed workout. `Trainingsverlauf` cards offer only KI summary and delete; workout detail has no share icon; full UI hierarchy contains no `Sitzungsoptionen` / `Training exportieren`. Current source has `SessionHistoryDayCard` 3-dot menu calling `ExportTarget.Workout`, so the export entry point appears newer than the installed build.
- Evidence: screenshots `.artifacts/phase2/exports/05-workout-detail-de.png`, `06-history-list-de.png`; `ui.find` runs `20261129-145206`, `20261129-145242`, `20261129-145354`; hierarchy dump run `20261129-145537-09f8c076_ui-dump`.
- Workaround: used the Exercise-history share icon (`Übungsverlauf exportieren`) as a proxy PDF for completed-set table/date/effort checks.
- Follow-up: install a build that includes the workout export menu and re-run task 4; do not treat proxy as full workout export.

- Tool: PDF export preview (app defect) - lazy final page
- Symptom: German schedule PDF preview initially showed only `PDF-Seite 1` and `PDF-Seite 2`; the saved PDF has 3 pages. Page 3 only appeared in the preview after scrolling the preview list.
- Evidence: observations `20261129-144926` and `20261129-145006` (2 pages) vs pulled PDF `.artifacts/phase2/exports/IronPulse_Schedule_1_2026-11-29.pdf` (3 pages) and screenshot `04-schedule-pdf-preview-de-page2.png` after scroll (3 pages).
- Workaround: scroll the preview before concluding page count; verify page count on pulled PDF.
- Follow-up: medium-priority app fix: render all page placeholders up front (or show a loading/total-page indicator).

- Tool: PDF export (app defect) - German schedule table overlaps rows and breaks words
- Symptom: In the weekly-plan table, wrapped `Routine` cells ("Lower Body & Core", "(Skill & Dynamic Control)") collide with the following row's text; long exercise names are broken mid-word ("Kurzhantel-S / plit-Squat", "Kurzhantel-S / eitheben", "Wadenhebe / n", "Band-Sitzrud / ern mit"). Column headers also break mid-word ("Wiederholung / en", "Zielanstrengu / ng"). Text stays inside page margins but rows are unreadable.
- Evidence: `.artifacts/phase2/exports/04b-schedule-pdf-page2-de-zoom.png`; pulled PDF pages 1-3, e.g. page 2 span `(Lower Body` at y=96.9 overlapping next row's `(Skill &` at y=101.8; `Kurzhantel-S` / `plit-Squat` split across lines at x=158.6.
- Workaround: none in app; use the weekly bullet list (page 1) for exercise names.
- Follow-up: HIGH-priority app fix: compute row height from wrapped cell line count and widen/wrap headers without mid-word splits.

- Tool: PDF export (app defect) - English strings in German schedule PDF
- Symptom: Goal alias `Kraft & Hypertrophie` and weekday headings are correctly German, column headers are German, but metadata line reads "AI Parsed Program • 21 exercises • 4 training days" and several exercise names in the weekly bullet list remain canonical English ("Wall Cuban Rotation", "Decline Push-ups", "Pause Pull-ups", "Elevated Pike Push-ups", "Candlestick Raises", "Hollow Body Hold", "Bentover Rear Delt Fly", "Deficit Push-ups", "Explosive Pull-ups", "Planche Lean Push-ups"). Routine names "(Heavy, Push, Strength)" also remain English.
- Evidence: `.artifacts/phase2/exports/03-schedule-pdf-preview-de.png`, `04b-schedule-pdf-page2-de-zoom.png`, pulled PDF `.artifacts/phase2/exports/IronPulse_Schedule_1_2026-11-29.pdf` page 1 text.
- Workaround: none.
- Follow-up: medium/high app fix: localize metadata labels and resolve all exercise names through `ExportLocalization`; add missing catalog translations for the listed exercises.

- Tool: PDF export (app defect) - exercise-history (completed-set proxy) table overlap and title
- Symptom: Date format is localized (`06.11.2026`, `15:32`); headers `Datum/Einheit/Satz/Typ/Wiederholungen/Last/Distanz/Tatsächliche Anstrengung/Supersatz` and set labels `Hauptsatz`, `Satz 1` are German. But row continuation text "Full Weekly Workout (Lower Body & Core)" overlaps the next row, and title/subtitle are "Band Good Morning" (canonical English name) and the awkward German template "12 protokollierte(r) Satz/Sätze in 4 Einheit(en)."
- Evidence: `.artifacts/phase2/exports/07-exercise-history-pdf-preview-de.png`; pulled PDF `.artifacts/phase2/exports/IronPulse_Band_Good_Morning_2026-11-29.pdf` (page 1, e.g. y=221.4 vs y=224.4 overlap).
- Workaround: none.
- Follow-up: HIGH priority row-height fix (same root cause as schedule PDF); medium priority title localization and German plural template cleanup.

- Tool: `ui observe` (app defect) - untranslated timestamps in history/detail
- Symptom: `Trainingsverlauf` card timestamp is "Nov. 7, 2026, 9:06 AM" and workout detail header "Samstag, November 7, 2026, 9:06 AM": weekday is German but month and AM/PM remain English, unlike the PDF's `07.11.2026`.
- Evidence: observation `20261129-145126` and screenshot `.artifacts/phase2/exports/05-workout-detail-de.png`, `06-history-list-de.png`.
- Workaround: use PDF export for localized date.
- Follow-up: medium app fix: format history timestamps with the active locale.

- Tool: PDF export (verified OK) - Japanese routine PDF CJK rendering and layout
- Symptom: No tofu/blank boxes. Section labels "エクササイズ", "⼿順", "セット", "⽬標", "保存済みルーチン" and exercise names "バンド‧スクワットロー", "ランジ＆ジャンプ", "バンド‧⽚脚スプリットスクワット" render; paragraphs wrap inside the two columns, text bounds x=42..552.5, y=46.6..823.8 on A4, 1 page, no overflow. Some Japanese lines wrap with a trailing single character ("ます。") but no clipping.
- Evidence: `.artifacts/phase2/exports/09-routine-pdf-preview-ja.png`, `09b-routine-pdf-preview-ja-zoom.png`, pulled PDF `.artifacts/phase2/exports/IronPulse_Routine_13_2026-11-29_ja.pdf`.
- Workaround: n/a.
- Follow-up: keep as CJK regression baseline.

- Tool: PDF export (app defect) - CJK compatibility radicals in Japanese/Chinese translations
- Symptom: PDF text layer contains Kangxi radical codepoints instead of normal unified ideographs: Japanese 14 distinct chars (`⼀⼊⼤⼩⼿⽌⽚⽬⽴⾏⾜⾸⾻⾼`, e.g. `⽬標` instead of `目标`/`目標`, `⼿順` instead of `手順`); Simplified Chinese 17 (`⻣⼀⼒⼤⼩⼸⼼⼿⽅⽤⽬⽴⾄⾏⾝⾯⾼`, e.g. `弹⼒` instead of `弹力`, `⽅案` instead of `方案`). Glyphs look correct on screen but copy/search/normalization is broken.
- Evidence: pulled PDFs `.artifacts/phase2/exports/IronPulse_Routine_13_2026-11-29_ja.pdf` and `_zh.pdf`; PyMuPDF text extraction; codepoint scan with Python.
- Workaround: none at runtime.
- Follow-up: MEDIUM-priority translation-data fix: normalize ja/zh-CN strings to CJK Unified Ideographs in source catalog/glossaries and exported text.

- Tool: PDF export (app defect) - English alias/metadata recur in Japanese and Chinese
- Symptom: Japanese `保存済みルーチン • Hypertrophy with Bands and 9kg Dumbbells`, `⽬標：Hypertrophy with Bands and 9kg Dumbbells`, `AI Coach routine • 14 exercises • 4 training days`; Chinese `已保存的训练⽅案 • Hypertrophy with Bands and 9kg Dumbbells`, `⽬标：...` plus the same English metadata. Goal alias `Strength & Hypertrophy` is correctly localized in plan cards/PDF schedule as `筋力 & 筋肥大` (ja) / `力量 & 肌肥大` (zh).
- Evidence: `.artifacts/phase2/exports/09b-routine-pdf-preview-ja-zoom.png`, `12b-routine-pdf-preview-zh-zoom.png`, pulled `_ja.pdf` / `_zh.pdf`; plan cards observed at 15:01 / 15:08 UTC.
- Workaround: none.
- Follow-up: same HIGH-priority exporter fix as German alias/metadata issue.

- Tool: PDF export (verified OK) - Simplified Chinese routine PDF
- Symptom: No tofu. "动作", "动作说明", "组", "弹力带深蹲划船", "弹力带单腿分腿蹲", "跳跃弓步" render and wrap within columns; 1 page, text bounds x=42..552.5, y=46.6..823.8, footer present.
- Evidence: `.artifacts/phase2/exports/12-routine-pdf-preview-zh.png`, `12b-routine-pdf-preview-zh-zoom.png`, pulled `.artifacts/phase2/exports/IronPulse_Routine_13_2026-11-29_zh.pdf`.
- Workaround: n/a.
- Follow-up: baseline.

- Tool: PDF export (app defect) - table row overlap is locale-independent
- Symptom: The same wrapped-cell collision seen in German schedule/exercise-history PDFs also occurs in Japanese and Chinese schedule PDFs: "Lower Body & Core" / "(Skill & Dynamic Control)" cells overlap adjacent rows; CJK exercise names wrap into neighboring rows. Weekday headers are localized (月曜日..日曜日 / 星期一..星期日) and table headers are localized, but readability is degraded in all locales.
- Evidence: `.artifacts/phase2/exports/16b-schedule-pdf-page2-ja-zoom.png`, `14b-schedule-pdf-page2-zh-zoom.png`, plus German `04b-schedule-pdf-page2-de-zoom.png`.
- Workaround: none.
- Follow-up: HIGH priority: fix row-height calculation in the shared PDF table renderer.

- Tool: XLSX/CSV export (verified OK) - Japanese routine export files
- Symptom: XLSX (`IronPulse_Routine_13_2026-11-29.xlsx`, 2493 bytes) uses inline strings (no `xl/sharedStrings.xml`); sheet1 has 4 rows with Japanese headers `エクササイズ/セット数/レップ/ウエイト/休憩/目標強度/スーパーセット` and rows `バンド・スクワットロー`, `バンド・片脚スプリットスクワット`, `ランジ＆ジャンプ`, values `3/12/90s/なし`. No U+FFFD. CSV (367 bytes) decodes as UTF-8, CRLF, fields `Lower Accessory` / `保存済みルーチン • Hypertrophy with Bands and 9kg Dumbbells` / `ルーチン` / localized header row and same three localized rows; comma separation correct, no quoting errors or mojibake.
- Evidence: pulled files `.artifacts/phase2/exports/IronPulse_Routine_13_2026-11-29_ja.xlsx`, `_ja.csv`; previews `10-xlsx-preview-ja.png`, `11-csv-preview-ja.png`; inspection script `.artifacts/phase2/exports/inspect_xlsx_csv.py`.
- Workaround: n/a.
- Follow-up: baseline; note CSV subtitle still carries the English goal alias (same exporter defect).

- Tool: `ui tap --text "Sprache"` (app/tool quirk)
- Symptom: Tapping the "Sprache" label alone appeared to do nothing; the language sheet was actually opening, and a subsequent observation was stale. Only tapping the current-language value ("Deutsch"/"日本語"/"简体中文") reliably opened the sheet.
- Evidence: runs `20261129-145921` followed by stale observation `20261129-145937`, then `20261129-150026` opened the sheet.
- Workaround: tap the current language value rather than the field label; re-observe after a short delay.
- Follow-up: low-priority accessibility/observability issue; no app fix required.
## 2026-11-29 16:58 - final UI regression (de, JetBrains Mono, font_scale 1.0 + 2.0)
- Tool: CLI `ui tap --content-desc` / `ui tap --text` (MCP `ui.find`, `ui.bounds`)
- Symptom: Repeated Compose content descriptions ("Schließen", "Plan bearbeiten", "Ausklappen") are ambiguous and the CLI refuses them until `--index N` is given. At font_scale 2.0 a tap on `--text "Benutzereinstellungen"` landed on the bottom nav because the row title was rendered underneath the nav; a short scroll was needed before it registered. Shell `am start` remains blocked (not exported), so relaunch used `adb shell monkey`.
- Evidence: runs `20261129-153100-b2311cd5_ui-tap`, `20261129-154159-b75eff4d_ui-tap`, `20261129-154342-7d9becaf_ui-tap`; `.artifacts/phase2/final-ui/B2-user-prefs-effort-2.0.png`.
- Workaround: `--index` for repeated selectors; scroll before tapping low rows; adb monkey for relaunch.
- Follow-up: report upstream for ambiguous selectors; MEDIUM app fix: add bottom padding to settings scroll content at 2.0.

- Tool: capture_screenshot + ui_bounds (app defect) - Home quick actions at font_scale 2.0
- Symptom: "Gespeicherte Routinen" is still truncated to "Gespeicherte Ro...", and "Fortschritt" is broken mid-word into "Fortschr"/"itt". At 1.0 both pills are fully readable. The earlier English "Saved R..." string is gone (now German), but the truncation remains.
- Evidence: `.artifacts/phase2/final-ui/B2-home-stats-2.0.png`, `B2-streak-badge-2.0-close.png`; ui.find bounds left pill 149..493, right pill 659..1003, both height 176 at 2.0.
- Workaround: none; use the icon or reset to 1.0.
- Follow-up: MEDIUM app fix: let the pill labels wrap on word boundaries / widen them at large text.

- Tool: capture_screenshot (app defect) - Home stat cards at font_scale 2.0
- Symptom: "Trainingstage" breaks mid-word into "Trainingssta"/"ge"; "kg Wiederholungen diese Woche" ellipsizes to "kg Wiederholu...". "Zeit diese Woche" and "Trainings diese Woche" wrap cleanly.
- Evidence: `.artifacts/phase2/final-ui/B2-home-stats-2.0.png`, `B2-streak-badge-2.0-close.png`.
- Workaround: none.
- Follow-up: MEDIUM app fix: wrap stat-card labels on word boundaries and give them enough height.

- Tool: capture_screenshot + ui_bounds (app defect) - exercise picker long name at 1.0
- Symptom: Catalog result "Quadrizeps-Dehnung im Vierfußlerstand" wraps mid-word and ellipsizes as "Quadrizeps-Dehnu"/"ng im Vierfußle...". Other result names/subtitles, the tap note and all "Hinzufügen" buttons are readable; "Alle Übungen (1346)" is horizontal (bounds 903x44).
- Evidence: `.artifacts/phase2/final-ui/A3-exercise-picker-normal.png`.
- Workaround: none; identify the exercise from the detail sheet.
- Follow-up: LOW/MEDIUM app fix: allow catalog names to wrap within the row without mid-word ellipsis.

- Tool: capture_screenshot (app defect) - routine editor header/fields at both scales
- Symptom: Edit Routine title truncates to "Routine bearb..." at 1.0 and "Rou..." at 2.0. At 2.0 the subtitle "3 Übungen hinzugefügt", the section label "TRAININGSÜBUNGEN (3)" and the helper text beside "+ Übung hinzufügen" are squeezed into one-fragment-per-line columns; "Wiederhol..." is truncated and "Zielanstrengung" wraps mid-word. At 1.0 names/category/effort/header are all readable, "Keine" is localized, and "SATZ-STANDARDWERTE & DROPSÄTZE" no longer collides with "Hauptsätze".
- Evidence: `.artifacts/phase2/final-ui/A2-edit-routine-normal.png`, `A2-edit-routine-scrolled-normal.png`, `B2-edit-routine-2.0.png`, `B2-edit-routine-scrolled-2.0.png`, `B2-edit-routine-exercise-2.0.png`, `B2-edit-routine-name-2.0.png`.
- Workaround: edit fields by tapping their body.
- Follow-up: MEDIUM/HIGH app fix: reserve title space and let large-text headers/helpers wrap on word boundaries.

- Tool: ui_observe (remaining app defect) - plan goal alias and metadata
- Symptom: FIXED for the checked item: "Full Weekly Workout" card and its Edit dialog now show "Kraft & Hypertrophie" plus German description at both scales. Still English: the other card alias "Hypertrophy with Bands and 9kg Dumbbells" and metadata lines "AI Coach routine • 14 exercises • 4 training days" / "AI Parsed Program • 21 exercises • 4 training days" in cards and the Edit dialog description field.
- Evidence: `.artifacts/phase2/final-ui/A1-plan-normal.png`, `A5-edit-schedule-normal.png`, `B2-plan-schedules-2.0.png`.
- Workaround: none.
- Follow-up: MEDIUM app fix: localize stored metadata labels and the remaining goal alias.

- Tool: capture_screenshot + ui_find (verified OK) - large-text fixes and Support card
- Symptom: No defect. At 2.0 the bottom nav is icon-only with no overlapping labels; streak badge "UNTERBROCHEN" is horizontal; Plan Start buttons are full-width and readable; routine exercise names span the full width (2 lines) with badges/controls below, "Keine" localized and the drop header stacked; Settings RPE/RIR labels are complete ("Wahrgenommene Anstrengung (RPE)" / "Wiederholungen in Reserve (RIR)", wrapped mid-word but not ellipsized); Appearance "Aktuell: JetBrains Mono" is reachable after a short scroll. Support GitHub card at 2.0: title "IronPulse auf GitHub mit einem Stern markieren", description and button "Auf GitHub mit Stern markieren" (label differs from the short form in the task) all wrap fully with no clipping, ellipsis or overlap. At 1.0 the GitHub button opens JuggyBob/IronPulse and all Support text is German.
- Evidence: `.artifacts/phase2/final-ui/B2-home-2.0.png`, `B2-streak-badge-2.0-close.png`, `B2-plan-schedules-2.0.png`, `B2-routinen-2.0.png`, `B2-edit-routine-name-2.0.png`, `B2-goal-dropdown-2.0.png`, `B2-goal-options-2.0.png`, `B2-effort-labels-2.0-full.png`, `B2-appearance-font-2.0.png`, `B2-support-github-button-2.0.png`, `A6-support-normal.png`, `A6-github-repo-normal.png`.
- Workaround: n/a.
- Follow-up: keep as baselines.

- Tool: adb settings + monkey (verified OK) - final state
- Symptom: No defect. font_scale reset 2.0 -> 1.0, app force-stopped and relaunched; full nav labels ("Übungen Fortschritt Startseite Plan KI-Coach"), German UI and JetBrains Mono returned. `settings get system font_scale` = 1.0.
- Evidence: `.artifacts/phase2/final-ui/B4-home-reset-1.0.png`.
- Workaround: n/a.
- Follow-up: baseline; app left German / JetBrains Mono / 1.0.

## 2026-11-29 17:39 - targeted fix verification (build 5.1.3/18 SHA256 B66545EF..., de, JetBrains Mono)
- Tool: CLI `ui tap`/`ui scroll` + MCP `capture_screenshot`, `ui_find`, `ui_bounds`
- Symptom: Known selector/tool quirks recurred. `ui tap --content-desc "Einstellungen"` returned E_SELECTOR_NOT_FOUND while Home was scrolled down (gear off-screen); at font_scale 2.0 a tap on `--text "Benutzereinstellungen"` first hit the bottom nav because its Settings row title was rendered under the nav. Both succeeded after a short scroll. `am start` still not usable; relaunches used `adb shell monkey`.
- Evidence: runs `20261129-162155-baf6e386_ui-tap`, `20261129-154342-7d9becaf_ui-tap`; screenshots `.artifacts/phase2/final-ui/fix1-settings.png`, `fix2-settings.png`.
- Workaround: scroll before tapping low rows; adb monkey for relaunch.
- Follow-up: report upstream; MEDIUM app fix: add bottom padding to Settings scroll content.

- Tool: capture_screenshot + ui_find (residual app defect) - exercise picker long name at font_scale 2.0
- Symptom: `PlanExerciseSearchDialog` still slices/ellipsizes a long catalog name. Full hierarchy text is "Quadrizeps-Dehnung im Vierfußlerstand" (bounds 249..965, top 1636, bottom 1715), but the visible text renders as "ng im Vierfußle..." (mid-word slice plus ellipsis). All other checked picker aspects pass: "Alle Übungen (1346)" horizontal (903x88 bounds), subtitle "Körpergewicht • Beine" complete, "Hinzufügen" visible/reachable, "Übungssuche schließen" returns to the editor. At 1.0 the picker was not reopened in this pass; the same clipped string was observed on the pre-fix build at 1.0, so this is likely scale-independent.
- Evidence: `.artifacts/phase2/final-ui/fix2-exercise-picker.png`, `fix2-exercise-picker-longname.png`, `fix2-exercise-picker-name-full.png`.
- Workaround: none; identify via exercise detail sheet.
- Follow-up: MEDIUM app fix: allow picker result names to wrap on word boundaries instead of mid-word ellipsis.

- Tool: capture_screenshot (residual app defect) - routine editor title at 1.0
- Symptom: At font_scale 1.0 the Edit Routine header still truncates to "Routine bearb..." beside "Aktualisieren". At 2.0 this is fixed: "Routine bearbeiten" wraps over 2 lines with "Aktualisieren" on its own full-width row. Also residual: category line in exercise cards still reads "Band • Legs" (English "Legs") at both scales.
- Evidence: `.artifacts/phase2/final-ui/fix1-edit-routine.png`, `fix2-edit-header.png`, `fix2-edit-add-button.png`.
- Workaround: none; title is identifiable from context.
- Follow-up: LOW app fix: reserve more title space at 1.0; localize "Legs" -> "Beine".

- Tool: ui_observe (unchanged residual) - plan metadata / other alias
- Symptom: Not part of the fixed items, still present: cards show metadata "AI Coach routine • 14 exercises • 4 training days" / "AI Parsed Program • 21 exercises • 4 training days" and the "Band & DB Hypertrophy" goal alias "Hypertrophy with Bands and 9kg Dumbbells" in English. "Full Weekly Workout" goal remains correctly localized as "Kraft & Hypertrophie".
- Evidence: `.artifacts/phase2/final-ui/fix1-plan.png`, `fix1-reset-plan.png`.
- Workaround: none.
- Follow-up: MEDIUM app fix: localize metadata labels and remaining alias.

- Tool: capture_screenshot + ui_bounds (verified OK) - adaptive layout fixes
- Symptom: No defect. At 1.0 Home stats remain 2x2 with side-by-side quick actions; Plan tab titles/intros and select/add controls unchanged; routine editor keeps "Sätze"/"Wiederholungen" side by side and "Zielanstrengung" + "- Keine +" on one row; Settings profile metrics in one row and RIR/RPE side by side equal height. RIR->RPE selection switched and persisted across force-stop/relaunch, then restored to RIR. At 2.0 Home stats are one full-width tile per row with "Trainingstage" and "kg Wiederholungen diese Woche" complete; quick actions stacked full width with "Gespeicherte Routinen"/"Fortschritt" complete; Plan titles/intros wrap on word boundaries with controls below; routine editor title wraps over 2 lines, "Aktualisieren" full-width, exercise names localized ("Band-Kniebeuge mit Rudern", "Band-Split-Kniebeuge auf einem Bein"), "TRAININGSÜBUNGEN (3)" and note full width, "+ Übung hinzufügen" full-width, Sätze/Wiederholungen separate full-width rows, "Zielanstrengung" above "- Keine +", drop header intact; Settings profile string and 3 stacked metric boxes complete; RIR/RPE stacked equal height (both 309px) with word-boundary wraps and RPE selection works. Support GitHub card still fully wraps with no clipping. Reset to 1.0 restored nav labels and normal Home/Plan layout.
- Evidence: `.artifacts/phase2/final-ui/fix1-*.png` and `fix2-*.png` (29 screenshots).
- Workaround: n/a.
- Follow-up: keep as regression baselines. Final device state: German, JetBrains Mono, font_scale 1.0, RIR selected.

- Tool: shared device/session (tool issue) - unexpected sheet during targeted pass
- Symptom: After the C reset verification, the app was found on a "Full Weekly Workout" PDF preview sheet ("PDF-Vorschau", Export/Abbrechen) although no export tap was issued in this pass; likely concurrent use of the shared device session. Closed with "Abbrechen" and returned to Home; no app data changed.
- Evidence: `.artifacts/phase2/final-ui/zz-unexpected-state.png`, run `20261129-164116-c1ff2461_ui-tap`.
- Workaround: re-observe before each step; close stray sheets before leaving the device.
- Follow-up: coordinate shared-session use; no app fix needed.


## Revalidation on rebuilt 5.1.3/18 (SHA-256 b66545ef39362f69b0ee8dba8f954acc4f24f0e92039711fa1f75061a927fdeb), 2026-11-29 16:37–16:49 UTC

- Tool: `adb shell sha256sum` + `settings get system font_scale` + `androidforge context`
- Symptom: Verified installed base.apk SHA-256 is exactly `b66545ef39362f69b0ee8dba8f954acc4f24f0e92039711fa1f75061a927fdeb`, version_name 5.1.3 / version_code 18, foreground app German, font_scale `1.0`. No build, no data wipe.
- Evidence: run context `20261129-163743`; shell output `b66545ef...927fdeb  /data/app/.../base.apk` and `1.0`.
- Workaround: n/a.
- Follow-up: baseline for this revalidation.

- Tool: PDF export (verified OK, rebuilt build) - German routine `Lower Accessory`
- Symptom: No defect. PDF is 1 A4 page, text bounds x=42..552.5, y=46.4..823.8; no table. `Übungen`, `ANLEITUNG`, `SÄTZE`, `Ziel:` are German; all three exercise names and instructions are localized catalog strings: `Band-Kniebeuge mit Rudern`, `Band-Split-Kniebeuge auf einem Bein`, `Ausfallschritt mit Sprung`. Only authored goal alias/metadata remain English (`Hypertrophy with Bands and 9kg Dumbbells`, `AI Coach routine • 14 exercises • 4 training days`).
- Evidence: `.artifacts/phase2/exports2/01-routine-de.pdf`, `.artifacts/phase2/exports2/01-routine-pdf-preview-de.png`; localisation sources `docs/i18n/translations/exercises/de/batch-05-a.json`, `batch-05-b.json`.
- Workaround: n/a.
- Follow-up: PASS; keep as baseline.

- Tool: PDF export (verified OK, rebuilt build) - German schedule row overlap FIXED
- Symptom: No overlap remains. `Full Weekly Workout`, 3 A4 pages. The previously colliding wrapped rows now occupy separate vertical bands with clear gaps: page 2 blocks `73.9–106.7`, `114.4–147.2`, `154.9–187.7`, `195.4–251.2`, `258.9–291.7`, `299.4–343.7`, `351.4–372.7`, `380.4–424.7`, `432.4–453.7`, `461.4–482.7`, `490.4–500.2`, `507.9–552.2`, `558.0–604.2`, `611.9–656.2`, `663.9–708.2`, `715.9–760.2`; page 3 `73.9–118.2`, `125.9–147.2`, `154.9–199.2`, `206.9–228.2`, `235.9–257.2`, `264.9–274.7`, `282.4–292.2`. Block count fell from 53 (old build, overlapping) to 20 on page 2. Text still wraps mid-word inside cells (`Wiederholung/en`, `Zielanstrengu/ng`, `Band-Sitzrud/ern`, `Kurzhantel-S/plit-Squat`, `Wadenhebe/n`) but never crosses a row boundary. Goal is `Kraft & Hypertrophie`; weekdays and table headers German.
- Evidence: `.artifacts/phase2/exports2/02-schedule-de.pdf`, `02-schedule-de-blocks.txt`, `03-schedule-de-p2-table-zoom.png` (3x PyMuPDF render of page 2 table), previews `02-schedule-pdf-preview-de-p1.png`, `03-schedule-pdf-preview-de-p2.png`.
- Workaround: n/a.
- Follow-up: PASS; prior HIGH-priority row-spacing defect is resolved on this build.

- Tool: PDF export (expected, not a defect) - English names remaining in German schedule PDF
- Symptom: Catalog-backed names are German (`Kurzhantel-Split-Squat auf einem Bein`, `Kurzhantel-Wadenheben auf einem Bein`, `Band-Sitzrudern mit einem Arm und Drehung`, `Kurzhantel-Seitheben`, plus the three routine names). The following remain English and have NO entry in `docs/i18n/translations/exercises/de/*.json` or `app/src/main/assets/exercises.json`, so they are custom/AI-authored names with no catalog translation and are expected to stay authored: `Wall Cuban Rotation`, `Decline Push-ups`, `Pause Pull-ups`, `Elevated Pike Push-ups`, `Candlestick Raises`, `Hollow Body Hold`, `Bentover Rear Delt Fly`, `Deficit Push-ups`, `Explosive Pull-ups`, `Planche Lean Push-ups`, `Single Arm Band Curl`, `Band Good Morning`, `Upper Body (Heavy Strength)`, `Upper Body (Skill & Dynamic Control)`. Authored titles/metadata also stay English: `Lower Accessory`, `Full Weekly Workout`, `AI Parsed Program • 21 exercises • 4 training days`, `Ziel: Hypertrophy with Bands and 9kg Dumbbells`.
- Evidence: `.artifacts/phase2/exports2/02-schedule-de.pdf` page 1/2 text; grep of `docs/i18n/translations/exercises/de` and `app/src/main/assets/exercises.json` (no matches for the English names); German catalog matches in `batch-05-a.json`, `batch-05-b.json`, `batch-10-a.json`.
- Workaround: none needed.
- Follow-up: no action unless product wants authored names translated; not a catalog regression.

- Tool: PDF preview (unchanged minor issue, rebuilt build) - lazy final page
- Symptom: Initial preview exposed only `PDF-Seite 1` and `PDF-Seite 2`; `PDF-Seite 3` appeared only after scrolling the preview list. Saved PDF has 3 pages with footer `IronPulse | 1/2/3`.
- Evidence: observations `20261129-164055` (2 pages) and `20261129-164359` (3 pages); `.artifacts/phase2/exports2/02-schedule-de.pdf`.
- Workaround: scroll preview before judging page count; verify on pulled PDF.
- Follow-up: unchanged low/medium-priority preview issue.

- Tool: `ui scroll --scrollable` on PDF preview (CLI quirk, rebuilt build)
- Symptom: Unqualified `ui scroll --scrollable --direction down` dismissed the preview sheet and navigated back to Home instead of scrolling page thumbnails. Re-opening and using `ui scroll --ref <preview-scroll-ref> --expect-token <observation-token>` worked and scrolled within `[72,909][1008,2185]`.
- Evidence: run `20261129-164113` (sheet closed, Home visible), then `20261129-164338` (targeted scroll success).
- Workaround: always pair `--ref` with `--expect-token` when targeting a preview scroll container.
- Follow-up: CLI runbook note; not an app defect.

- Tool: Completed-workout export revalidation - NOT COMPLETED (scope stop)
- Symptom: Opened Progress → Trainingsverlauf and tapped the first session detail (`Quick Workout`, 7 Nov 2026); user requested wrap-up before locating/using the 3-dot `Training exportieren` entry. No rebuilt-build workout PDF was produced. Sessions are still present (21 of 21 Trainings), none deleted.
- Evidence: runs `20261129-164836`, `20261129-164910`; no workout PDF in `.artifacts/phase2/exports2/`.
- Workaround: n/a for this run; re-test in a follow-up.
- Follow-up: verify completed-workout PDF title/table/labels/row spacing on rebuilt build.

- Tool: Japanese/Chinese PDF + XLSX/CSV revalidation - NOT COMPLETED (scope stop)
- Symptom: The rebuilt build was not exercised for ja/zh-CN exports or spreadsheet/CSV smoke tests in `exports2`; earlier `exports/` results still stand for the previous build only.
- Evidence: `.artifacts/phase2/exports2/` contains only DE routine/schedule artifacts.
- Workaround: n/a.
- Follow-up: re-run language switch and ja/zh PDF + XLSX/CSV checks after rebuild when time permits.

- Tool: final rebuild + spot check (verified OK) - category labels and picker line cap
- Symptom: No defect in the localized routine category line. On the final APK (5.1.3/18, 42,557,408 bytes, SHA-256 812F2D75...C3EAE) at font_scale 2.0 the exercise card shows `Band • Beine`; `ui_find` returned two matches and no `Legs`. The exercise picker name Text now allows four lines at >=1.5f (the add button already stacks below), directly removing the two-line cap that produced the `...Vierfüßle...` slice. The exact long `Quadrizeps-Dehnung im Vierfüßlerstand` item was not re-located after the final install because the search returned only the exact `Quadrizeps` entry; this remaining visual confirmation is a follow-up, not a reported failure.
- Evidence: `.artifacts/phase2/final-ui/spot-routine-2.0.png`, `final-routine-category.png`, `spot-picker-longname-2.0.png`.
- Workaround: n/a.
- Follow-up: LOW: re-locate the long picker item on a future pass; final device state German, JetBrains Mono, font_scale 1.0.
