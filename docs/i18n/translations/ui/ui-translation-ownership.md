# UI translation batch ownership (proposal)

**Status:** proposal for the orchestrator. **No locale output file exists yet.** This document assigns read access to shared English sources and write access to disjoint locale namespaces so two language agents can never edit the same file.

## 1. Ground rules

1. **Sources are read-only.** `ui-en.json` and every `strings_<feature>.en.json` are shared English input. No agent edits them; only `build_ui_en.py` regenerates them.
2. **One locale, one owner.** The agent for locale `X` writes only under `docs/i18n/translations/ui/X/`. Never write into another locale's directory.
3. **One feature group per wave.** Within a wave each language agent owns exactly one feature group, so no two agents touch the same output file concurrently.
4. **Append-only locale outputs.** A locale output file contains only the keys of its assigned feature group. Never delete or rename a key owned by another wave.
5. **Terminology is coordinated through the glossary**, not by editing another agent's file. Where several keys share the same English value (see summary section 5), the locale glossary is the single source of the chosen equivalent.
6. **Skip non-translatable keys** (`translatable: false`); they stay English-only in `values/` and are absent from locale trees per README section 7.1.
7. **Preserve exactly:** placeholder order/type, `%%`, `\n`, `\'`, `\u0020`, XML escapes, emoji and plural quantities. `en` in the catalog is byte-faithful XML text.

## 2. Locale / agent map

| Locale | Owner | Write namespace |
|---|---|---|
| `de` | DE language agent | `docs/i18n/translations/ui/de/` |
| `fr` | FR language agent | `docs/i18n/translations/ui/fr/` |
| `it` | IT language agent | `docs/i18n/translations/ui/it/` |
| `es` | ES language agent | `docs/i18n/translations/ui/es/` |
| `pt-BR` | PT-BR language agent | `docs/i18n/translations/ui/pt-BR/` |
| `ja` | JA language agent | `docs/i18n/translations/ui/ja/` |
| `zh-CN` | ZH-CN language agent | `docs/i18n/translations/ui/zh-CN/` |

## 3. Feature groups (balanced by key count)

| Group | Feature files | Keys |
|---|---|---:|
| A | `strings_data.xml`, `strings_units.xml`, `strings_language.xml`, `strings_about.xml` | 212 |
| B | `strings_home.xml`, `strings_common.xml`, `strings_notifications.xml` | 226 |
| C | `strings_routine.xml`, `strings_weekday.xml`, `strings_widget_appearance.xml` | 243 |
| D | `strings_plan.xml`, `strings_export_ui.xml`, `strings_exercise_detail.xml`, `strings_widgets.xml` | 252 |
| E | `strings_workout.xml`, `strings_profile.xml`, `strings_backup_ui.xml` | 238 |
| F | `strings_exercise.xml`, `strings_progress.xml`, `strings_history.xml` | 249 |
| G | `strings_ai.xml`, `strings_onboarding.xml`, `strings_export_data.xml`, `strings_update.xml` | 241 |
| **Total** | 24 expected files | 1661 |

All feature files present in the snapshot are assigned. Pending files remain assigned by name, so a refresh after they land needs no ownership change.

## 4. Wave 1 - immediate ownership

| Locale / agent | Owned group | Feature files to translate in wave 1 | Keys |
|---|---|---|---:|
| `de` - DE language agent | A | `strings_data.xml`, `strings_units.xml`, `strings_language.xml`, `strings_about.xml` | 212 |
| `fr` - FR language agent | B | `strings_home.xml`, `strings_common.xml`, `strings_notifications.xml` | 226 |
| `it` - IT language agent | C | `strings_routine.xml`, `strings_weekday.xml`, `strings_widget_appearance.xml` | 243 |
| `es` - ES language agent | D | `strings_plan.xml`, `strings_export_ui.xml`, `strings_exercise_detail.xml`, `strings_widgets.xml` | 252 |
| `pt-BR` - PT-BR language agent | E | `strings_workout.xml`, `strings_profile.xml`, `strings_backup_ui.xml` | 238 |
| `ja` - JA language agent | F | `strings_exercise.xml`, `strings_progress.xml`, `strings_history.xml` | 249 |
| `zh-CN` - ZH-CN language agent | G | `strings_ai.xml`, `strings_onboarding.xml`, `strings_export_data.xml`, `strings_update.xml` | 241 |

## 5. Completion rotation

Rotate the group assignment by one for each subsequent wave (`group = (wave + locale_index) mod 7`). After seven waves every locale has translated all feature groups, and in every wave the seven agents still own seven disjoint groups.

| Wave | de | fr | it | es | pt-BR | ja | zh-CN |
|---:|---|---|---|---|---|---|---|
| 1 | A | B | C | D | E | F | G |
| 2 | B | C | D | E | F | G | A |
| 3 | C | D | E | F | G | A | B |
| 4 | D | E | F | G | A | B | C |
| 5 | E | F | G | A | B | C | D |
| 6 | F | G | A | B | C | D | E |
| 7 | G | A | B | C | D | E | F |

## 6. Definition of done for a batch

- Every key in the assigned group is present in the locale output; zero extras or omissions.
- Placeholders match the source as an ordered multiset; plural categories follow README section 4.2 (`one` + `other` for de/fr/it/es/pt-BR/en, `other` only for ja/zh-CN).
- No source English survives verbatim except an approved non-translatable token.
- Glossary terms used consistently with the locale glossary produced by the glossary agent.
- Validator gate exits zero; bilingual reviewer sets `status: approved`; evidence is recorded in `INTERNATIONALIZATION_PROGRESS.md`.

Catalog snapshot: 2026-11-29, 1661 keys across 24 feature files.
