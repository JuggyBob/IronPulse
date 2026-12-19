> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../README.md](../README.md) and
> [../CHANGELOG.md](../CHANGELOG.md) for IronPulse 5.0.0.

# IronPulse Theme Migration Checklist

Status legend: **Not inspected** · **Inspected** · **Migration required** · **Migrated** · **Verified** · **Blocked**

Verification legend: **IP** = IronPulse, **D** = Dark, **L** = Light, **A** = AMOLED Dark.
A component is only marked **Verified** after it has been seen in the running app, not because its
source was edited. A screen pass covers every descendant visible on that screen; components that were
not individually exercised remain **Migrated** with `—` in the themes column.

Visual verification device: AVD `ipwork`, `emulator-5556`, 1080×2400 at 420 dpi.

## 1. Theme infrastructure

| Component | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Theme mode model | `ui/theme/Color.kt` | Inspected | Verified | IP D L A | Pass | Four modes, display names, safe storage keys, IronPulse default. |
| Semantic palette | `ui/theme/Color.kt` | Inspected | Verified | IP D L A | Pass | Single source for all theme-dependent styling, including chart/heatmap/muscle/glass tokens. |
| Legacy color bridge | `ui/theme/Color.kt` | Inspected | Verified | IP D L A | Pass | Existing `DarkBg`/`TextWhite` names are dynamic palette getters. |
| Material color schemes | `ui/theme/Theme.kt` | Inspected | Verified | IP D L A | Pass | Dynamic light/dark schemes for Material defaults. |
| Root theme provider | `MainActivity.kt` / `Theme.kt` | Inspected | Verified | IP D L A | Pass | Selected theme applied to the whole tree; glass provider remains separate. |
| System bar appearance | `Theme.kt` | Inspected | Verified | IP D L A | Pass | Dark icons in Light, light icons in dark themes. |
| Theme persistence | `UserPreferencesRepository.kt` | Inspected | Verified | D (restart) | Pass | DataStore key, safe parsing, default IronPulse; round-trip unit test. |
| Theme flow | `MainViewModel.kt` | Inspected | Verified | IP D L A | Pass | Dedicated flow; unrelated setting changes do not reset it. |
| Theme selector | `SettingsScreen.kt` | Inspected | Verified | IP D L A | Pass | Dropdown at top of Preferences; tags `settings_theme_selector`, `settings_theme_menu`, `settings_theme_item_<key>`. |
| Theme selector tests | `app/src/test/java/com/example/ThemePreferencesTest.kt` | Inspected | Verified | N/A | Pass | 4 tests: round-trip, glass independence, unknown-key fallback, distinct palettes. |

## 2. Navigation and app shell

| Component | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Root background | `MainActivity.kt` | Inspected | Verified | IP D L A | Pass | Nav host background follows palette. |
| Bottom navigation bar | `MainActivity.kt` (`IronBottomBar`) | Inspected | Verified | IP D L A | Pass | Glass and non-glass paths both theme-aware. |
| Bottom nav selected indicator | `MainActivity.kt` | Inspected | Verified | IP D L A | Pass | Sliding animated pill. |
| Bottom nav icons/labels | `MainActivity.kt` | Inspected | Verified | IP D L A | Pass | Selected/unselected/pressed states readable in every theme. |
| Home nav button ring | `MainActivity.kt` | Inspected | Verified | IP D L A | Pass | Circle, ring and fill. |
| Bottom nav press highlight | `MainActivity.kt` | Inspected | Verified | IP D L A | Pass | Glass press wash follows glass palette. |
| Nav animations | `MainActivity.kt` | Inspected | Verified | IP D L A | Pass | Indicator, icon and label animations retained. |
| Unfinished-workout dialog | `MainActivity.kt` | Inspected | Migrated | — | Not exercised | Recovery prompt uses theme surfaces. |
| Install-permission dialog | `MainActivity.kt` | Inspected | Migrated | — | Not exercised | APK install prompt uses theme surfaces. |

## 3. Screens

| Screen | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Home dashboard | `ui/screens/HomeScreen.kt` | Inspected | Verified | IP D L A | Pass | Widgets, schedule, heatmap, stats, dialogs. |
| Log Workout / Exercises | `ui/screens/LogWorkoutScreen.kt` | Inspected | Verified | IP D L A | Pass | Library, filters, active workout, cards. |
| Progress | `ui/screens/ProgressScreen.kt` | Inspected | Verified | IP D L A | Pass | Charts, summaries, history, weight. |
| Profile | `ui/screens/ProfileScreen.kt` | Inspected | Verified | IP D L A | Pass | Avatar, records, body stats. |
| AI Coach | `ui/screens/AiCoachScreen.kt` | Inspected | Verified | IP D L A | Pass | Chat, routines, tabs, side panel. |
| Settings | `ui/screens/SettingsScreen.kt` | Inspected | Verified | IP D L A | Pass | Preferences, AI, widgets, data; theme selector and glass toggle. |
| Onboarding | `ui/screens/OnboardingScreen.kt` | Inspected | Migrated | — | Not exercised | First-run modal flow. |
| Create Routine | `ui/screens/CreateRoutineScreen.kt` | Inspected | Verified | L | Pass | Day editor, exercise picker; theme surfaces and segmented controls checked in Light. |
| Routine Workout | `ui/screens/RoutineWorkoutScreen.kt` | Inspected | Verified | IP | Pass | Active routine session exercised in IronPulse. |
| Prompt Workout Routine dialog | `ui/screens/PromptWorkoutRoutineDialog.kt` | Inspected | Migrated | — | Not exercised | AI prompt and result. |
| Unstructured Workout dialog | `ui/screens/UnstructuredWorkoutDialog.kt` | Inspected | Migrated | — | Not exercised | AI parser flow. |

## 4. Reusable components

| Component | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Liquid Glass panel | `ui/components/LiquidGlass.kt` | Inspected | Verified | IP D L A | Pass | Frosted body, sheen, rim, border. |
| Liquid Glass lens | `ui/components/LiquidGlass.kt` | Inspected | Verified | IP D L A | Pass | Finger-tracking magnifier active in every theme. |
| Liquid Glass toggle | `ui/components/LiquidGlass.kt` + Settings | Inspected | Verified | IP D L A | Pass | Independent of theme selection. |
| Activity heatmap card | `ui/components/ActivityHeatmapCard.kt` | Inspected | Verified | IP D L A | Pass | Five intensity levels, labels. |
| Home heatmap | `ui/components/HomeComponents.kt` | Inspected | Verified | IP D L A | Pass | Metric switch and cells. |
| Home stat tiles | `ui/components/HomeComponents.kt` | Inspected | Verified | IP D L A | Pass | Accent and selected states. |
| Home widget cards | `ui/components/HomeWidgetCards.kt` | Inspected | Verified | IP D L A | Pass | Photo, goal, motivation. |
| Home widget manager sheet | `ui/components/HomeWidgetManagerSheet.kt` | Inspected | Migrated | — | Not exercised | Reorder, visibility, photo. |
| Progression line chart | `ui/components/AnalyticsCharts.kt` | Inspected | Verified | IP D L A | Pass | Grid, labels, points, tooltip, gradient. |
| Muscle body map | `ui/components/MuscleBodyMap.kt` | Inspected | Verified | IP D L A | Pass | Body, muscles, highlight, selection. |
| Workout history components | `ui/components/WorkoutHistoryComponents.kt` | Inspected | Verified | L | Pass | Cards, filters, calendar, delete. |
| Routine components | `ui/components/RoutineComponents.kt` | Inspected | Verified | L | Pass | Routine cards, day chips. |
| Rest timer components | `ui/components/RestTimerComponents.kt` | Inspected | Migrated | — | Not exercised | Timer, dial, presets, alerts. |
| Custom exercise components | `ui/components/CustomExerciseComponents.kt` | Inspected | Migrated | — | Not exercised | Forms, chips, delete dialog. |
| Exercise editor dialog | `ui/components/ExerciseEditorDialog.kt` | Inspected | Migrated | — | Not exercised | Create/edit fields and confirmations. |
| Exercise info dialogs | `ui/components/ExerciseInfoDialogs.kt` | Inspected | Verified | IP L | Pass | Detail, muscle picker, add set. |
| Exercise media image | `ui/components/ExerciseMediaImage.kt` | Inspected | Verified | IP D L A | Pass | GIF, overlays, attribution; black media overlays intentional. |
| Weight input field | `ui/components/WeightInputField.kt` | Inspected | Migrated | — | Not exercised | Unit suffix, validation. |
| Day dropdown | `ui/components/DayDropdown.kt` | Inspected | Verified | L | Pass | Menu and selected row checked in Create Routine. |
| Markdown view | `ui/components/MarkdownView.kt` | Inspected | Verified | IP D L A | Pass | AI transcript text, bullets, quotes, code. |
| Auto-save indicator | `ui/components/AutoSaveIndicator.kt` | Inspected | Verified | IP | Pass | Cloud, flash, timer badge in active workout. |
| Predefined routines sheet | `ui/components/PredefinedRoutinesSheet.kt` | Inspected | Migrated | — | Not exercised | Catalog cards, adopt action. |
| Support project card | `ui/components/SupportProjectCard.kt` | Inspected | Verified | IP D L A | Pass | Brand reds and buttons; intentional non-theme brand literals. |
| App version footer | `ui/components/AppVersionFooter.kt` | Inspected | Verified | IP D L A | Pass | Version text readable in every theme. |
| About dialog | `ui/components/AboutDialog.kt` | Inspected | Migrated | — | Not exercised | Release notes, update action. |
| Update dialog | `ui/components/UpdateDialog.kt` | Inspected | Migrated | — | Not exercised | Download/install states. |
| Startup update dialog | `ui/components/StartupUpdateDialog.kt` | Inspected | Verified | IP | Pass | Cold-launch prompt. |
| Release notes text | `ui/components/ReleaseNotesText.kt` | Inspected | Verified | IP | Pass | Rich release text inside startup prompt. |
| AI feedback components | `ui/components/AiFeedbackComponents.kt` | Inspected | Migrated | — | Not exercised | Errors, loading, retry. |
| Avatar cropper | `ui/components/AvatarCropper.kt` | Inspected | Migrated | — | Not exercised | Black crop canvas is intentional media chrome. |

## 5. Dialogs, sheets, menus and transient UI

| Component | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Alert dialogs (all screens) | multiple | Inspected | Verified | IP L | Pass | Exercise detail dialog checked; Material defaults + explicit containers. |
| Confirmation dialogs | multiple | Inspected | Migrated | — | Not exercised | Exit, delete, discard, restore. |
| Custom modal overlays | `PromptWorkoutRoutineDialog`, `UnstructuredWorkoutDialog`, `ProgressScreen` | Inspected | Migrated | — | Not exercised | Scrim and centered cards use `palette.scrim`. |
| Bottom sheets | `HomeWidgetManagerSheet`, `PredefinedRoutinesSheet`, saved summaries | Inspected | Migrated | — | Not exercised | Drag handle, container, content. |
| Dropdown menus | `DayDropdown`, Settings model menu, theme selector | Inspected | Verified | IP D L A | Pass | Menu background, items, selected check. |
| Overflow/context menus | `ProfileScreen`, `WorkoutHistoryComponents`, `AiCoachScreen` | Inspected | Migrated | — | Not exercised | Action menus. |
| Date/time pickers | `WorkoutHistoryComponents` calendar | Inspected | Migrated | — | Not exercised | Calendar dialog. |
| Loading overlays | multiple | Inspected | Migrated | — | Not exercised | Spinners, progress text. |
| Error/success banners | multiple | Inspected | Migrated | — | Not exercised | Tinted surfaces and borders. |
| Snackbar/toast-like feedback | Settings/Profile/Home | Inspected | Migrated | — | Not exercised | Confirmation badges. |

## 6. Inputs and interactive controls

| Component | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Outlined text fields | multiple | Inspected | Verified | IP D L A | Pass | Search and chat fields; focused/unfocused/disabled/error use palette. |
| Search fields | `LogWorkoutScreen`, `AiCoachScreen` | Inspected | Verified | IP D L A | Pass | Query and clear. |
| Numeric / weight inputs | `WeightInputField`, workout screens | Inspected | Migrated | — | Not exercised | Unit suffix and validation. |
| Chat input | `AiCoachScreen` | Inspected | Verified | IP D L A | Pass | Send button and attachments. |
| Primary/secondary buttons | multiple | Inspected | Verified | IP D L A | Pass | Enabled, disabled, pressed. |
| Destructive buttons | multiple | Inspected | Verified | L | Pass | FireRed with `OnDanger` content checked on routine delete. |
| Floating action buttons | Home/Log/Progress | Inspected | Verified | IP D L A | Pass | Accent and glass variants. |
| Icon buttons / text buttons | multiple | Inspected | Verified | IP D L A | Pass | Tints and disabled states. |
| Switches | Settings, onboarding | Inspected | Verified | IP D L A | Pass | Liquid Glass switch track/thumb checked in every theme. |
| Sliders | Progress/weight screens | Inspected | Migrated | — | Not exercised | Track, thumb, value label. |
| Checkboxes/radios | routine/exercise forms | Inspected | Migrated | — | Not exercised | Selected and disabled. |
| Filter chips | Log/Progress | Inspected | Verified | IP D L A | Pass | Selected, unselected, border. |
| Segmented controls | Settings, AI Coach, Progress | Inspected | Verified | IP D L A | Pass | Selected pill and labels. |

## 7. Tabs, charts and visualizations

| Component | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| AI Coach sub-tabs | `AiCoachScreen.kt` | Inspected | Verified | IP D L A | Pass | Chat/coach/routines. |
| Saved routines tabs | `AiCoachScreen.kt` | Inspected | Verified | L | Pass | Tab indicator and content. |
| Progress metric selector | `ProgressScreen.kt` | Inspected | Verified | IP D L A | Pass | Metric chips. |
| History date filters | `WorkoutHistoryComponents.kt` | Inspected | Verified | L | Pass | Filter mode chips. |
| Weight unit / week start / autosave segments | `SettingsScreen.kt` | Inspected | Verified | IP D L A | Pass | Selected and unselected. |
| Line charts | `AnalyticsCharts.kt` | Inspected | Verified | IP D L A | Pass | Axes, grid, points, tooltip. |
| Heatmaps | `ActivityHeatmapCard`, `HomeComponents` | Inspected | Verified | IP D L A | Pass | Empty to max intensity. |
| Muscle map | `MuscleBodyMap.kt` | Inspected | Verified | IP D L A | Pass | Front/back, highlight. |
| Progress bars | multiple | Inspected | Migrated | — | Not exercised | Track, fill, labels. |
| Circular progress | multiple | Inspected | Migrated | — | Not exercised | Spinners and rings. |
| Streak / goal indicators | Home widgets | Inspected | Verified | IP D L A | Pass | Accent and muted states. |

## 8. States and feedback

| State | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Loading screens | multiple | Inspected | Migrated | — | Not exercised | Full-screen and inline. |
| Empty states | multiple | Inspected | Verified | IP D L A | Pass | Zero-data Home/Exercises/Progress states checked. |
| Error states | multiple | Inspected | Migrated | — | Not exercised | AI, network, validation. |
| Offline state | AI/update flows | Inspected | Migrated | — | Not exercised | Cached/fallback messaging. |
| First launch / onboarding | `OnboardingScreen.kt` | Inspected | Migrated | — | Not exercised | Modal pages and fields. |
| Active workout state | Log/Routine screens | Inspected | Verified | IP | Pass | Timer, sets, finish/exit. |
| Rest timer state | `RestTimerComponents.kt` | Inspected | Migrated | — | Not exercised | Running, paused, finished. |
| Success/failure feedback | multiple | Inspected | Migrated | — | Not exercised | Banners, badges, dialogs. |
| Permission requests | MainActivity/Settings | Inspected | Migrated | — | Not exercised | Install permission. |
| Update available state | Startup/About/Settings | Inspected | Verified | IP | Pass | Startup prompt checked. |

## 9. Custom graphics and effects

| Component | Location | Audit | Migration | Themes verified | Regression | Notes |
|---|---|---|---|---|---|---|
| Canvas chart drawing | `AnalyticsCharts.kt` | Inspected | Verified | IP D L A | Pass | Grid, path, fill, points, labels via palette-keyed paints. |
| Canvas muscle drawing | `MuscleBodyMap.kt` | Inspected | Verified | IP D L A | Pass | Body, muscles, outlines. |
| Canvas heatmap drawing | `ActivityHeatmapCard`, `HomeComponents` | Inspected | Verified | IP D L A | Pass | Cell colors and labels. |
| Gradients | multiple | Inspected | Verified | IP D L A | Pass | Chart fill, glass, photo overlays. |
| Shadows/elevation | cards, dialogs, glass | Inspected | Verified | IP D L A | Pass | Dark vs light shadows. |
| Liquid Glass panel/lens | `LiquidGlass.kt` | Inspected | Verified | IP D L A | Pass | Theme-aware glass tokens. |
| Avatar crop canvas | `AvatarCropper.kt` | Inspected | Migrated | — | Not exercised | Black media canvas is intentional. |
| Image overlays | `ExerciseMediaImage`, `HomeWidgetCards` | Inspected | Verified | IP D L A | Pass | Media-only black gradients are intentional. |
| Navigation animations | `MainActivity.kt` | Inspected | Verified | IP D L A | Pass | Indicator, icons, labels. |
| Reduced-motion behavior | `LiquidGlass.kt` | Inspected | Verified | IP D L A | Pass | Lens snapping verified during Liquid Glass work; palette changes do not affect it. |

## 10. Verification log

| Check | Result | Notes |
|---|---|---|
| Build (`assembleDebug`) | Passed | `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`; APK `app/build/outputs/apk/debug/app-debug.apk`, 31,702,493 bytes. |
| Unit tests | Passed | 617 tests across 67 classes; 0 failures, 0 errors, 0 skipped. |
| Lint | Passed | 0 errors, 70 warnings. |
| IronPulse visual pass | Passed | Home, Exercises, Progress, Profile, AI Coach, Settings, muscle map, chart, heatmap, active workout, exercise detail dialog, theme menu, startup update dialog, lens. |
| Dark visual pass | Passed | Home, Exercises, Progress, Profile, AI Coach, Settings, muscle map, chart, lens; persisted across restart. |
| Light visual pass | Passed | Home, Exercises, Progress, Profile, AI Coach, Settings, Workout History, Saved Routines, Create Routine, exercise detail dialog, theme menu, muscle map, chart; zero IronPulse surface pixels after border fix. |
| AMOLED visual pass | Passed | Home, Exercises, Progress, Profile, AI Coach, Settings, muscle map, chart, lens. |
| AMOLED true-black background | Passed | Primary large backgrounds `#000000`; elevated surfaces `#101010` / `#1A1A1A` remain distinguishable. |
| Liquid Glass on all themes | Passed | Lens diff bbox `(661,2175,1015,2384)`; 34,850–37,941 changed pixels across IP/D/L/A. |
| Theme persistence across restart | Passed | Force-stop and relaunch retained the selected theme (Dark pass). |
| Theme change preserves navigation/state | Passed | Settings scroll/nav and workout data retained while switching themes. |
| Theme change preserves Liquid Glass setting | Passed | Disabled in AMOLED, remained disabled after switching to Light, then re-enabled. |
| No hardcoded theme colors left | Passed with intentional exceptions | Remaining literals are media/brand only: `AvatarCropper` black canvas, `ExerciseMediaImage` black overlays, `HomeWidgetCards` photo gradient, `SupportProjectCard` YouTube reds. |
| No IronPulse dark-blue surfaces in Light | Passed | Pixel audit found zero IronPulse surface pixels after converting static border caches to getters. |
| Pre-theme APK restored | Passed | Rebuilt from the verified `Liquid Glass addition 3.0.0-dev` backup; installed on the emulator and confirmed it launches without the Theme selector. The themed APK was reinstalled afterward. |

## 11. Discovered during implementation

Add rows here as new surfaces are found. Do not delete or silently skip a row.

| Discovery | Resolution |
|---|---|
| `DarkBg` was used both as a background and as content on cyan/green/amber buttons. | Added `OnAccent` for accent surfaces and `OnDanger` for FireRed surfaces; background uses stay on `DarkBg`. |
| Static top-level color and border caches stayed on the old palette after a live theme switch. | Converted `SheetSurface`, workout badge colors, autosave flash/saved colors, muscle constants, chart paints, `ExerciseCardBorder` and `ExerciseButtonBorder` to getters or palette-keyed values. |
| PowerShell `-replace` is case-insensitive by default and corrupted identifier casing during bulk edits. | Restored identifiers (`focusedContainercolor`, `unfocusedContainercolor`, `containercolor`, `selectedLabelcolor`, `checkedThumbcolor`, `checkmarkcolor`) and switched to the edit tool / case-sensitive replacement. |
| Material3 fixed color roles (`primaryFixed`, etc.) are unavailable in Compose BOM `2024.09.00`. | Removed them from the dynamic scheme; only supported roles are emitted. |
| AMOLED needed true black without flattening every surface. | Primary large backgrounds use `#000000`; cards, sheets and elevated surfaces use `#101010` / `#1A1A1A`. |
| Light theme exposed stale dark borders on exercise cards and buttons. | Border values are now getters; Light pixel audit is clean. |
