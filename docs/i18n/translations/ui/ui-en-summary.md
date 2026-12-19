# English UI source catalog - summary

**Schema:** `ironpulse.ui-translations/v1`  
**Source locale:** `en` (English is authoritative; no translation performed)  
**Source root:** `app/src/main/res/values`  
**Snapshot date:** 2026-11-29 (generated at 2026-11-28T23:24:29+00:00)  
**Regenerate:** `python docs/i18n/translations/ui/build_ui_en.py`

This catalog is extracted from the Android `strings_*.xml` resources on disk. `en` is the **byte-faithful text between the XML tags**: `&amp;`, `\'`, `\"`, `\n`, `\u0020`, `%%` and emoji are preserved exactly. JSON escapes backslashes as required by the JSON grammar; that is an encoding detail, not a content change.

## 1. Totals

| Measure | Count |
|---|---:|
| Resource files parsed | 24 |
| Total keys (`entry_count`) | 1661 |
| `<string>` keys | 1620 |
| `<plurals>` keys | 41 |
| `translatable="false"` keys | 34 |
| Keys with format placeholders | 260 |
| Keys flagged `max_length_risk_de_fr` | 219 |
| Duplicate keys | 0 |
| Invalid / ambiguous entries | 0 |
| Pending source files | 0 |

`max_length_risk_de_fr` is a deterministic heuristic, not a measured UI assertion: `true` when the raw English text is at least 60 characters, or at least 24 characters and contains a positional format token. It is a review flag for German/French expansion, not a rejection rule.

## 2. Key counts per feature file

| Resource file | Per-feature source JSON | Keys | Strings | Plurals | Not translatable | With placeholders | DE/FR risk |
|---|---|---:|---:|---:|---:|---:|---:|
| `strings_about.xml` | `strings_about.en.json` | 14 | 14 | 0 | 2 | 3 | 1 |
| `strings_ai.xml` | `strings_ai.en.json` | 89 | 88 | 1 | 0 | 16 | 9 |
| `strings_backup_ui.xml` | `strings_backup_ui.en.json` | 26 | 26 | 0 | 0 | 0 | 8 |
| `strings_common.xml` | `strings_common.en.json` | 12 | 12 | 0 | 1 | 1 | 1 |
| `strings_data.xml` | `strings_data.en.json` | 188 | 188 | 0 | 0 | 6 | 24 |
| `strings_exercise.xml` | `strings_exercise.en.json` | 82 | 82 | 0 | 12 | 14 | 0 |
| `strings_exercise_detail.xml` | `strings_exercise_detail.en.json` | 29 | 29 | 0 | 0 | 4 | 3 |
| `strings_export_data.xml` | `strings_export_data.en.json` | 62 | 62 | 0 | 1 | 19 | 2 |
| `strings_export_ui.xml` | `strings_export_ui.en.json` | 16 | 16 | 0 | 0 | 4 | 1 |
| `strings_history.xml` | `strings_history.en.json` | 74 | 71 | 3 | 0 | 15 | 5 |
| `strings_home.xml` | `strings_home.en.json` | 208 | 203 | 5 | 0 | 29 | 26 |
| `strings_language.xml` | `strings_language.en.json` | 6 | 6 | 0 | 0 | 1 | 1 |
| `strings_notifications.xml` | `strings_notifications.en.json` | 6 | 6 | 0 | 1 | 1 | 1 |
| `strings_onboarding.xml` | `strings_onboarding.en.json` | 60 | 60 | 0 | 0 | 2 | 24 |
| `strings_plan.xml` | `strings_plan.en.json` | 181 | 164 | 17 | 0 | 38 | 36 |
| `strings_profile.xml` | `strings_profile.en.json` | 59 | 58 | 1 | 6 | 6 | 6 |
| `strings_progress.xml` | `strings_progress.en.json` | 93 | 90 | 3 | 0 | 30 | 16 |
| `strings_routine.xml` | `strings_routine.en.json` | 203 | 197 | 6 | 0 | 33 | 29 |
| `strings_units.xml` | `strings_units.en.json` | 4 | 4 | 0 | 4 | 0 | 0 |
| `strings_update.xml` | `strings_update.en.json` | 30 | 30 | 0 | 1 | 9 | 9 |
| `strings_weekday.xml` | `strings_weekday.en.json` | 16 | 16 | 0 | 1 | 1 | 0 |
| `strings_widget_appearance.xml` | `strings_widget_appearance.en.json` | 24 | 23 | 1 | 1 | 3 | 2 |
| `strings_widgets.xml` | `strings_widgets.en.json` | 26 | 24 | 2 | 4 | 3 | 0 |
| `strings_workout.xml` | `strings_workout.en.json` | 153 | 151 | 2 | 0 | 22 | 15 |
| **Total** | - | **1661** | **1620** | **41** | **34** | **260** | **219** |

## 3. Placeholders

All format tokens are positional (`%1$s`, `%2$d`, `%1$.1f`). There are **no bare `%s`/`%d` tokens** and **no `${...}` Kotlin templates** in any resource file. Tokens may be reordered in a translation but must not be renamed, added, dropped or type-changed.

| Token | Occurrences |
|---|---:|
| `%1$d` | 150 |
| `%1$s` | 145 |
| `%2$s` | 54 |
| `%2$d` | 28 |
| `%3$d` | 8 |
| `%3$s` | 7 |
| `%1$.1f` | 2 |
| `%1$.2f` | 1 |
| `%2$02d` | 1 |

**Literal percent `%%`** (do not treat as a format token): 3 keys - `progress_summary_trend`, `update_download_progress`, `update_startup_downloading`.

Other must-preserve escapes are recorded per entry in `notes`: `\'` (escaped apostrophe), `\"` (escaped quote), `\n` (literal newline escape), `\u0020` (unicode escape), XML `&amp;`, and typographic symbols/emoji. Android-quoted values have a significant leading or trailing space, also noted per entry.

## 4. Plurals

All 41 plural keys define both `one` and `other`; no other quantities are present. The quantity map is preserved verbatim in the `plural` field of each entry.

| Resource file | Plural key | one | other |
|---|---|---|---|
| `strings_ai.xml` | `ai_routine_training_days` | `%1$d training day` | `%1$d training days` |
| `strings_history.xml` | `history_drop_count` | `%1$d Drop` | `%1$d Drops` |
| `strings_history.xml` | `history_set_count` | `%1$d Set` | `%1$d Sets` |
| `strings_history.xml` | `history_workouts_count` | `%1$d of %2$d workout` | `%1$d of %2$d workouts` |
| `strings_home.xml` | `home_exercises` | `%1$d exercise` | `%1$d exercises` |
| `strings_home.xml` | `home_minutes` | `%1$d min` | `%1$d min` |
| `strings_home.xml` | `home_sets` | `%1$d set` | `%1$d sets` |
| `strings_home.xml` | `home_workout_days_word` | `workout day` | `workout days` |
| `strings_home.xml` | `home_workouts_word` | `workout` | `workouts` |
| `strings_plan.xml` | `plan_added_new_exercises` | `Added %1$d New Exercise to Local Database:` | `Added %1$d New Exercises to Local Database:` |
| `strings_plan.xml` | `plan_ex_count` | `%1$d ex` | `%1$d ex` |
| `strings_plan.xml` | `plan_exercise_count` | `%1$d exercise` | `%1$d exercises` |
| `strings_plan.xml` | `plan_parse_saved_message` | `Saved \'%1$s\' with %2$d exercise under Saved Routines.` | `Saved \'%1$s\' with %2$d exercises under Saved Routines.` |
| `strings_plan.xml` | `plan_predefined_days_count` | `%1$d day` | `%1$d days` |
| `strings_plan.xml` | `plan_predefined_days_per_week` | `%1$d day a week` | `%1$d days a week` |
| `strings_plan.xml` | `plan_predefined_missing_movements` | `%1$d movement is not in your catalog and will be added as c…` | `%1$d movements are not in your catalog and will be added as…` |
| `strings_plan.xml` | `plan_prompt_success_summary` | `\'%1$s\' • %2$d exercises • %3$d training day` | `\'%1$s\' • %2$d exercises • %3$d training days` |
| `strings_plan.xml` | `plan_routine_exercise_count` | `One workout • %1$d exercise` | `One workout • %1$d exercises` |
| `strings_plan.xml` | `plan_routine_exercises_added` | `%1$d exercise added` | `%1$d exercises added` |
| `strings_plan.xml` | `plan_routines_delete_multiple_title` | `Delete %1$d Routine?` | `Delete %1$d Routines?` |
| `strings_plan.xml` | `plan_schedule_training_days_goal` | `%1$d training day • %2$s` | `%1$d training days • %2$s` |
| `strings_plan.xml` | `plan_schedules_delete_multiple_title` | `Delete %1$d Schedule?` | `Delete %1$d Schedules?` |
| `strings_plan.xml` | `plan_search_result_count` | `%1$d result` | `%1$d results` |
| `strings_plan.xml` | `plan_selected_count` | `%1$d selected` | `%1$d selected` |
| `strings_plan.xml` | `plan_start_schedule_exercise_goal` | `%1$d exercise • %2$s` | `%1$d exercises • %2$s` |
| `strings_plan.xml` | `plan_template_days_goal` | `%1$d day • %2$s` | `%1$d days • %2$s` |
| `strings_profile.xml` | `profile_weigh_in_count` | `%1$d weigh-in recorded` | `%1$d weigh-ins recorded` |
| `strings_progress.xml` | `progress_coach_reports_stored` | `%1$d Coach Report Stored On This Device` | `%1$d Coach Reports Stored On This Device` |
| `strings_progress.xml` | `progress_logged_days` | `%1$d logged day` | `%1$d logged days` |
| `strings_progress.xml` | `progress_summary_meta` | `%1$s • %2$d sets • %3$d day` | `%1$s • %2$d sets • %3$d days` |
| `strings_routine.xml` | `routine_drop_set_count` | `%1$d drop set` | `%1$d drop sets` |
| `strings_routine.xml` | `routine_exercises_added` | `%1$d exercise added` | `%1$d exercises added` |
| `strings_routine.xml` | `routine_prescribed_exercises` | `%1$d prescribed exercise` | `%1$d prescribed exercises` |
| `strings_routine.xml` | `routine_prescribed_exercises_preview` | `%1$d prescribed exercise: %2$s` | `%1$d prescribed exercises: %2$s` |
| `strings_routine.xml` | `routine_select_training_day_message` | `This routine trains on %1$d day a week. Select which workou…` | `This routine trains on %1$d days a week. Select which worko…` |
| `strings_routine.xml` | `routine_workout_exercises_in_progress` | `%1$d exercise • In-Progress` | `%1$d exercises • In-Progress` |
| `strings_widget_appearance.xml` | `widget_appearance_best` | `Best: %1$d workout day` | `Best: %1$d workout days` |
| `strings_widgets.xml` | `widget_streak_best` | `Best: %1$d workout day` | `Best: %1$d workout days` |
| `strings_widgets.xml` | `widget_streak_days` | `workout day` | `workout days` |
| `strings_workout.xml` | `workout_ai_exercise_banner` | `Showing %1$d AI generated exercise - not made by you, but y…` | `Showing %1$d AI generated exercises - not made by you, but …` |
| `strings_workout.xml` | `workout_custom_exercise_banner` | `Showing your %1$d custom exercise - you can edit or delete …` | `Showing your %1$d custom exercises - you can edit or delete…` |

For a plural entry, `en` shows the `one` form as a single-line representative; the complete quantity map is in the `plural` field, and `placeholders` is the multiset of format tokens across **all** quantities (so a token present in both forms appears twice).

A few plurals intentionally have identical `one`/`other` text (for example `plan_selected_count`, `plan_ex_count`, `home_minutes`). Keep both quantities even when the English is identical; locale rules may require different forms.

## 5. Duplicate-key check

**Key uniqueness: PASS.** All 1661 keys are distinct across all 24 files; no key is defined twice.

**English-value reuse:** 157 distinct English expressions are shared by two or more *different* keys. This is intentional feature ownership (the same word on different screens gets its own key); it is **not** a duplicate-key defect. Translate each key, and use the locale glossary to keep terminology consistent.

| English value | Keys | Key list |
|---|---:|---|
| `Cancel` | 10 | `ai_cancel`, `export_ui_cancel`, `history_cancel`, `home_cancel`, `language_settings_dialog_cancel`, `plan_action_cancel`, `profile_cancel`, `progress_cancel`, `routine_cancel_button`, `workout_cancel` |
| `Close` | 10 | `about_close`, `export_ui_close`, `plan_action_close`, `profile_accent_close_content_desc`, `routine_close_button`, `routine_dropdown_close_content_desc`, `summary_close`, `summary_close_a11y`, `update_close`, `workout_close_a11y` |
| `%1$s • %2$s` | 7 | `exercise_detail_equipment_category`, `home_recent_meta`, `home_today_exercise_count`, `plan_predefined_day_focus`, `progress_chart_date_detail`, `routine_exercise_meta`, `workout_equipment_category` |
| `Back` | 6 | `exercise_body_part_back`, `exercise_category_back`, `exercise_muscle_back`, `history_back_a11y`, `plan_routine_back_a11y`, `widget_appearance_back_content_desc` |
| `Cardio` | 6 | `exercise_body_part_cardio`, `exercise_detail_cardio`, `routine_custom_type_cardio`, `routine_editor_type_cardio`, `workout_badge_cardio`, `workout_type_cardio` |
| `%1$s %2$s` | 5 | `exercise_load_value`, `progress_chart_value_unit`, `progress_value_with_unit`, `progress_weight_filter_logged`, `routine_weight_badge` |
| `Bodyweight` | 5 | `exercise_detail_bodyweight`, `routine_custom_type_bodyweight`, `routine_editor_type_bodyweight`, `workout_badge_bodyweight`, `workout_type_bodyweight` |
| `Clear` | 5 | `exercise_detail_clear`, `routine_clear_button`, `routine_clear_content_desc`, `workout_clear`, `workout_clear_a11y` |
| `Delete` | 5 | `ai_delete`, `history_delete`, `plan_action_delete`, `routine_delete_button`, `workout_delete_a11y` |
| `Save` | 5 | `ai_save`, `home_save`, `plan_action_save`, `routine_save_button`, `workout_save` |
| `Start` | 5 | `plan_action_start`, `routine_start_button`, `widget_action_start`, `widget_appearance_start`, `workout_start` |
| `%1$ds` | 4 | `exercise_detail_seconds_short`, `export_data_rest_seconds`, `export_data_seconds_suffix`, `routine_rest_seconds_value` |
| `Add` | 4 | `home_add`, `plan_search_add`, `routine_add_button`, `routine_media_add_button` |
| `Added weight` | 4 | `exercise_detail_added_weight`, `exercise_field_added_weight`, `routine_editor_type_added_weight`, `routine_field_added_weight_label` |
| `Athlete` | 4 | `home_athlete_placeholder`, `profile_name_fallback`, `widget_appearance_profile_fallback`, `widget_profile_name_fallback` |
| `Done` | 4 | `exercise_detail_done`, `home_done`, `plan_search_done`, `progress_done` |
| `OK` | 4 | `home_ok`, `profile_ok`, `routine_ok_button`, `workout_ok` |
| `Remove` | 4 | `exercise_detail_remove_media`, `home_remove`, `profile_remove`, `routine_media_remove_button` |
| `Rest` | 4 | `export_data_col_rest`, `home_rest`, `plan_day_rest`, `routine_rest_day_label` |
| `%1$d min` | 3 | `home_minutes`, `routine_value_minutes`, `workout_minutes_value` |
| `+%1$s %2$s` | 3 | `exercise_load_added`, `progress_weight_filter_added`, `routine_added_weight_badge` |
| `BMI` | 3 | `profile_metric_bmi`, `widget_appearance_bmi_label`, `widget_profile_bmi_label` |
| `Chest` | 3 | `exercise_body_part_chest`, `exercise_category_chest`, `exercise_muscle_chest` |
| `Clear search` | 3 | `history_clear_search_a11y`, `plan_search_clear_a11y`, `progress_cd_clear_search` |
| `Completed` | 3 | `data_phase_completed`, `history_completed_a11y`, `workout_completed_state` |
| `Create New Routine` | 3 | `ai_create_new_routine`, `plan_create_new_routine`, `routine_create_routine_title` |
| `D%1$d` | 3 | `history_drop_set_label`, `progress_drop_label`, `workout_drop_set_number` |
| `Distance` | 3 | `exercise_field_distance`, `export_data_col_distance`, `routine_field_distance_label` |
| `Edit Routine` | 3 | `plan_edit_routine`, `plan_routine_edit_a11y`, `routine_edit_routine_title` |
| `Exit Workout` | 3 | `routine_workout_exit_action`, `workout_exit_workout_a11y`, `workout_exit_workout_confirm` |
| `INSTRUCTIONS` | 3 | `exercise_detail_instructions_title`, `export_data_instructions_heading`, `routine_editor_instructions_section` |
| `Log Body Weight` | 3 | `history_log_body_weight`, `home_log_body_weight_title`, `profile_log_weight_title` |
| `Open` | 3 | `routine_dropdown_open_content_desc`, `widget_action_open`, `widget_appearance_open` |
| `Replace` | 3 | `exercise_detail_replace_media`, `home_photo_replace`, `routine_media_replace_button` |
| `Reps` | 3 | `exercise_field_reps`, `export_data_col_reps`, `routine_field_reps_label` |
| `Search` | 3 | `progress_cd_search`, `routine_search_content_desc`, `workout_search_a11y` |
| `Selected` | 3 | `language_settings_dialog_selected`, `progress_cd_selected`, `workout_selected_state` |
| `Sets` | 3 | `exercise_tracked_sets`, `export_data_col_sets`, `routine_sets_label` |
| `Shoulders` | 3 | `exercise_body_part_shoulders`, `exercise_category_shoulders`, `exercise_muscle_shoulders` |
| `Start Workout` | 3 | `ai_start_workout`, `home_start_workout`, `plan_start_workout` |
| `Superset` | 3 | `export_data_col_superset`, `plan_superset_title`, `workout_superset_title` |
| `Superset %1$s` | 3 | `export_data_superset_label`, `history_superset_a11y`, `home_superset_a11y` |
| `Try again` | 3 | `about_try_again`, `summary_try_again`, `update_try_again` |
| `e.g. 77.5` | 3 | `history_weight_example`, `home_weight_hint`, `profile_weight_example` |
| `%1$d / %2$d Sets Completed` | 2 | `routine_workout_sets_completed`, `workout_sets_completed` |
| `%1$d cm` | 2 | `widget_appearance_height_value`, `widget_profile_height_value` |
| `%1$d exercise` | 2 | `home_exercises`, `plan_exercise_count` |
| `%1$d exercise added` | 2 | `plan_routine_exercises_added`, `routine_exercises_added` |
| `%1$d reps` | 2 | `export_data_reps_count`, `progress_reps_value` |
| `%1$s-reps` | 2 | `history_volume_unit`, `progress_unit_total_volume` |
| `?` | 2 | `weekday_unknown`, `widget_weekly_day_initial_fallback` |
| `AI generated` | 2 | `exercise_detail_ai_generated`, `workout_ai_generated` |
| `Add Custom Exercise` | 2 | `routine_custom_add_title`, `workout_add_custom_exercise_a11y` |
| `Add Exercise` | 2 | `plan_add_exercise`, `routine_custom_add_button` |
| `Add Set` | 2 | `exercise_detail_add_set`, `workout_add_set` |
| `Add drop set` | 2 | `routine_add_drop_set_button`, `workout_add_drop_set` |
| `Advanced` | 2 | `onboarding_level_advanced`, `profile_fitness_advanced` |
| `Age` | 2 | `onboarding_field_age`, `profile_age_label` |
| `All` | 2 | `plan_search_all_category`, `workout_all_category` |
| `Arms` | 2 | `exercise_category_arms`, `exercise_muscle_arms` |
| `Beginner` | 2 | `onboarding_level_beginner`, `profile_fitness_beginner` |
| `Best: %1$d workout day` | 2 | `widget_appearance_best`, `widget_streak_best` |
| `Close Menu` | 2 | `ai_close_menu_content_desc`, `progress_cd_close_menu` |
| `Close superset dialog` | 2 | `plan_superset_close_a11y`, `workout_close_superset_a11y` |
| `Collapse` | 2 | `plan_action_collapse`, `progress_cd_collapse` |
| `Complete Workout` | 2 | `routine_workout_complete_dialog_title`, `workout_complete_workout` |
| `Continue Workout` | 2 | `routine_workout_continue_button`, `workout_continue_workout` |
| `Core` | 2 | `exercise_category_core`, `exercise_muscle_core` |
| `Could not add that media` | 2 | `routine_media_import_failed_title`, `workout_media_import_failed_title` |
| `Create Routine` | 2 | `ai_create_routine_content_desc`, `plan_create_routine` |
| `Created by you` | 2 | `exercise_detail_created_by_you`, `workout_created_by_you` |
| `Delete Routine?` | 2 | `ai_delete_routine_title`, `plan_routines_delete_title` |
| `Dismiss` | 2 | `common_dismiss`, `onboarding_dismiss` |
| `Edit Schedule` | 2 | `plan_edit_schedule`, `plan_schedule_edit_a11y` |
| `Elapsed: %1$s` | 2 | `routine_workout_elapsed`, `workout_elapsed` |
| `Enter morning weigh-in:` | 2 | `history_enter_morning_weigh_in`, `profile_enter_weigh_in` |
| `Exercises` | 2 | `export_data_heading_exercises`, `workout_exercises_title` |
| `Exit` | 2 | `routine_workout_exit_button`, `workout_exit` |
| `Exit Workout?` | 2 | `routine_workout_exit_dialog_title`, `workout_exit_workout_question` |
| `Expand` | 2 | `plan_action_expand`, `progress_cd_expand` |
| `Finish` | 2 | `routine_workout_finish_button`, `workout_finish` |
| `Forearms` | 2 | `exercise_muscle_forearms`, `exercise_target_forearms` |
| `Fri` | 2 | `home_weekday_fri`, `weekday_friday_short` |
| `Friday` | 2 | `export_data_weekday_friday`, `weekday_friday` |
| `Full Body` | 2 | `exercise_muscle_full_body`, `exercise_target_full_body` |
| `Glutes` | 2 | `exercise_muscle_glutes`, `exercise_target_glutes` |
| `Goal Strategy *` | 2 | `plan_goal_strategy_label`, `routine_goal_label` |
| `Goal: %1$s` | 2 | `ai_routine_goal`, `export_data_goal` |
| `Got it` | 2 | `ai_error_dialog_confirm`, `home_got_it` |
| `HEIGHT` | 2 | `widget_appearance_height_label`, `widget_profile_height_label` |
| `Height (cm)` | 2 | `onboarding_field_height`, `profile_height_label` |
| `Hold (s)` | 2 | `exercise_field_hold_short`, `routine_field_hold_seconds_label` |
| `Intermediate` | 2 | `onboarding_level_intermediate`, `profile_fitness_intermediate` |
| `IronPulse` | 2 | `about_app_name`, `export_data_brand` |
| `Legs` | 2 | `exercise_category_legs`, `exercise_muscle_legs` |
| `Link following` | 2 | `plan_superset_link_following`, `workout_link_following` |
| `Link previous` | 2 | `plan_superset_link_previous`, `workout_link_previous` |
| `Link superset` | 2 | `routine_link_superset_content_desc`, `workout_link_superset_a11y` |
| `Link this exercise with an adjacent exercise. Each keeps its own sets.` | 2 | `plan_superset_explanation`, `workout_superset_description` |
| `Manage superset` | 2 | `routine_manage_superset_content_desc`, `workout_manage_superset_a11y` |
| `Mon` | 2 | `home_weekday_mon`, `weekday_monday_short` |
| `Monday` | 2 | `export_data_weekday_monday`, `weekday_monday` |
| `Name` | 2 | `onboarding_field_name`, `routine_editor_name_label` |
| `Neck` | 2 | `exercise_body_part_neck`, `exercise_target_neck` |
| `No exercises added yet` | 2 | `plan_routine_no_exercises_added`, `routine_no_exercises_title` |
| `No sets are ticked, so finishing now will not save a workout.` | 2 | `routine_workout_no_sets_ticked`, `workout_no_sets_ticked` |
| `Normal set` | 2 | `workout_normal_set_a11y`, `workout_normal_set_label` |
| `Note (e.g. Fasted, post-workout)` | 2 | `history_note_hint`, `profile_weight_note_example` |
| `Off` | 2 | `exercise_detail_off`, `routine_off_label` |
| `Open the release page` | 2 | `about_open_release_page`, `update_open_release_page` |
| `Profile` | 2 | `widget_appearance_profile_label`, `widget_profile_subtitle_label` |
| `ROUTINE DETAILS` | 2 | `plan_routine_details_header`, `routine_details_section` |
| `Rest Finished! 📳` | 2 | `notification_rest_title`, `workout_rest_finished` |
| `Rest Timer` | 2 | `notification_rest_timer_default_name`, `workout_rest_timer_default_name` |
| `Rest day` | 2 | `export_data_rest_day`, `home_rest_day` |
| `Routine` | 2 | `export_data_col_routine`, `export_data_table_routine` |
| `Routine Name *` | 2 | `plan_routine_name_label`, `routine_name_label` |
| `SET` | 2 | `history_table_set_header`, `workout_set_column_header` |
| `Saturday` | 2 | `export_data_weekday_saturday`, `weekday_saturday` |
| `Save Changes` | 2 | `profile_save_changes`, `routine_custom_save_button` |
| `Save Weigh-in` | 2 | `history_save_weigh_in`, `profile_save_weigh_in` |
| `Saved` | 2 | `plan_action_saved`, `routine_editor_saved_label` |
| `Schedules` | 2 | `data_label_schedules`, `plan_tab_schedules` |
| `Set %1$d` | 2 | `export_data_set_number`, `progress_set_label` |
| `Standard Weight` | 2 | `routine_custom_type_standard_weight`, `workout_type_standard_weight` |
| `Standard weight` | 2 | `exercise_detail_standard_weight`, `routine_editor_type_standard_weight` |
| `Strength &amp; Power` | 2 | `ai_goal_strength_power`, `routine_goal_strength_power` |
| `Sunday` | 2 | `export_data_weekday_sunday`, `weekday_sunday` |
| `Target effort` | 2 | `export_data_col_target_effort`, `routine_target_effort_label` |
| `The file could not be read from your gallery, so no media was attached. Try picking it …` | 2 | `routine_media_import_failed_message`, `workout_media_import_failed_message` |
| `Thursday` | 2 | `export_data_weekday_thursday`, `weekday_thursday` |
| `Time (min)` | 2 | `exercise_field_time_short`, `routine_field_time_minutes_label` |
| `Today is a rest day` | 2 | `widget_appearance_today_rest`, `widget_today_rest` |
| `Today: %1$s` | 2 | `widget_appearance_today_workout`, `widget_today_workout` |
| `Tuesday` | 2 | `export_data_weekday_tuesday`, `weekday_tuesday` |
| `Unlink superset` | 2 | `plan_superset_unlink`, `workout_unlink_superset` |
| `Update` | 2 | `plan_action_update`, `routine_update_button` |
| `Update available` | 2 | `about_update_available`, `update_available_title` |
| `WEIGHT` | 2 | `widget_appearance_weight_label`, `widget_profile_weight_label` |
| `WHAT\'S NEW` | 2 | `about_whats_new`, `update_whats_new` |
| `WORKOUT STREAK` | 2 | `widget_appearance_streak_title`, `widget_streak_title` |
| `Warm-up` | 2 | `export_data_type_warmup`, `workout_warmup_state` |
| `Warm-up set` | 2 | `workout_warmup_set_a11y`, `workout_warmup_set_label` |
| `Wed` | 2 | `home_weekday_wed`, `weekday_wednesday_short` |
| `Wednesday` | 2 | `export_data_weekday_wednesday`, `weekday_wednesday` |
| `Weekly Goal` | 2 | `home_goal_dialog_title`, `home_widget_goal_title` |
| `Weight` | 2 | `exercise_field_weight`, `routine_field_weight_label` |
| `Workout History` | 2 | `history_title`, `progress_cd_workout_history` |
| `Workout Rest Timer` | 2 | `notification_rest_channel_name`, `workout_rest_timer_dialog_title` |
| `profile` | 2 | `data_label_profile`, `data_label_widget_profile` |
| `s` | 2 | `routine_seconds_unit`, `workout_rest_seconds_suffix` |
| `schedule` | 2 | `data_label_schedule`, `export_ui_target_schedule` |
| `streak broken` | 2 | `widget_appearance_streak_broken`, `widget_streak_broken` |
| `workout` | 2 | `export_ui_target_workout`, `home_workouts_word` |
| `workout day` | 2 | `home_workout_days_word`, `widget_streak_days` |
| `workout days` | 2 | `widget_appearance_workout_days`, `widget_streak_days_preview` |
| `—` | 2 | `exercise_bmi_unavailable`, `widget_value_unavailable` |

## 6. Pending / missing feature files

**None pending at the final snapshot.** Four feature files were still in progress when this task started - `strings_home.xml`, `strings_routine.xml`, `strings_data.xml` and `strings_export_data.xml`. All four landed before the catalog was written and are included (see `source_files` in `ui-en.json`). If a future refresh finds a missing file, the generator places it in `pending_source_files` automatically.

## 7. Invalid, ambiguous and special entries

- **Validation issues:** 0. All XML files parse, all keys are unique, all plural maps contain `other`, and no bare format tokens or Kotlin templates were found.
- **Non-translatable keys (34):** brand tokens and identifiers (e.g. `about_app_name`, `notification_rest_channel_id_base`, `unit_weight_*`, `exercise_effort_rpe_value`), date/time format patterns (`about_release_date_pattern`, `profile_weight_date_pattern`, `widget_appearance_weekday_pattern`), and format-only fragments (`common_markdown_number`, `exercise_load_*`, `exercise_effort_*`). Keep these byte-identical; exclude them from locale files per README section 7.1.
- **Files without an explicit `translatable` attribute** default to translatable: `strings_language.xml`, `strings_notifications.xml`, `strings_widgets.xml`, `strings_home.xml` (plus any `strings_*` file with untagged entries). The catalog records the resolved value in each entry's `translatable` field.
- **All-caps source styling** is presentation, not content: translate the words in normal case; let typography apply casing. Flagged per entry in `notes`.
- **Emoji and typographic symbols** (`📳`, `💡`, `•`, `—`, `·`, `“ ”`, `▲`, `▼`, `…`) are meaning-bearing or stylistic source characters; preserve the exact code point and only move it if target word order requires it. Flagged per entry in `notes`.
- **Android-quoted values** with a leading/trailing space (for example `ai_proposal_day_title_suffix`, `exercise_load_body_weight_note`, `progress_summary_trend`, `routine_fields_details_label`) must keep quoting so the space survives.
- **`e.g.` / `i.e.` abbreviations** in source prose (for example `onboarding`, `history`, `plan`, `profile`, `routine` hints) can interact with the English sentence splitter; flag locally introduced abbreviations with a trailing period for engineering review.

## 8. How to consume the catalog

- `ui-en.json` - the complete frozen English source (`entries` array).
- `strings_<feature>.en.json` - the same entries grouped by one resource file, for one-feature-at-a-time translation.
- `ui-en-summary.md` - this report.
- `ui-translation-ownership.md` - proposed language-batch ownership.
- `build_ui_en.py` - deterministic regeneration; `en` values are byte-faithful, so translators must preserve escapes, placeholders and plural quantities exactly.
- No locale file was created and no app resource or Kotlin file was modified.
