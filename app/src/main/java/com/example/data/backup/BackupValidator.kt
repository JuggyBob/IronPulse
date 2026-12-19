/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.backup

import com.example.R
import com.example.data.DisplayText
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiToolMode
import com.example.data.model.ChatMessageKind
import com.example.data.locale.AppLanguage
import com.example.data.model.ChatMessageStatus
import com.example.data.model.ExerciseFieldCatalog
import com.example.data.model.EffortDisplay
import com.example.data.model.ExerciseType
import com.example.data.model.Weekday
import com.example.ui.theme.AccentColors
import com.example.ui.theme.AppFont
import com.example.ui.theme.ThemeMode
import com.example.util.LauncherIconOption

/**
 * Validates a fully parsed snapshot before any destination data is modified.
 *
 * This is intentionally stricter than Room: the database has no declared foreign keys, so the
 * relationships the UI depends on are enforced here. Soft references (a workout's routine id, a
 * logged set's exercise row id, a summary's exercise name) are checked for shape but not required to
 * resolve, because the app deliberately keeps history readable after a routine or exercise is
 * deleted; history is keyed by exercise name.
 */
object BackupValidator {

    fun validate(snapshot: UserDataSnapshot, display: DisplayText = DisplayText.ForBackupTests) {
        validateProfile(snapshot, display)
        validatePreferences(snapshot, display)
        validateDashboard(snapshot, display)
        validateExercises(snapshot, display)
        validateWorkouts(snapshot, display)
        validateRoutines(snapshot, display)
        validateProgress(snapshot, display)
        validateAi(snapshot, display)
    }

    private fun validateProfile(snapshot: UserDataSnapshot, display: DisplayText) {
        val profile = snapshot.dataStoreProfile
        if (profile != null) {
            if (profile.isSaved == true && profile.name?.isBlank() == true) {
                invalid(display, R.string.data_err_saved_profile_no_name)
            }
            finiteNonNegative(R.string.data_label_profile_height, profile.heightCm, display)
            finiteNonNegative(R.string.data_label_profile_weight, profile.currentWeightKg, display)
            finiteNonNegative(R.string.data_label_profile_target_weight, profile.targetWeightKg, display)
            if (profile.age != null && profile.age !in 0..150) invalid(display, R.string.data_err_profile_age_invalid)
            if (profile.preferredUnit != null && profile.preferredUnit !in setOf("kg", "lb")) {
                invalid(display, R.string.data_err_profile_unit_invalid)
            }
        }
        val room = snapshot.roomProfile ?: return
        if (room.id != 1) invalid(display, R.string.data_err_stored_profile_id_invalid)
        if (room.name.isBlank()) invalid(display, R.string.data_err_stored_profile_no_name)
        finiteNonNegative(R.string.data_label_stored_profile_height, room.heightCm, display)
        finiteNonNegative(R.string.data_label_stored_profile_weight, room.currentWeightKg, display)
        finiteNonNegative(R.string.data_label_stored_profile_target_weight, room.targetWeightKg, display)
        if (room.age !in 0..150) invalid(display, R.string.data_err_stored_profile_age_invalid)
        if (room.preferredUnit !in setOf("kg", "lb")) invalid(display, R.string.data_err_stored_profile_unit_invalid)
    }

    private fun validatePreferences(snapshot: UserDataSnapshot, display: DisplayText) {
        val prefs = snapshot.preferences
        if (prefs.unit != null && prefs.unit !in setOf("kg", "lb")) invalid(display, R.string.data_err_weight_unit_invalid)
        if (prefs.themeMode != null && ThemeMode.values().none { it.storageKey == prefs.themeMode }) {
            invalid(display, R.string.data_err_unknown_theme)
        }
        if (prefs.effortDisplay != null &&
            EffortDisplay.entries.none { it.name == prefs.effortDisplay }
        ) {
            invalid(display, R.string.data_err_unknown_effort_display)
        }
        // Language and accent are canonicalized on apply/read-back, so only the exact canonical
        // form survives verification; reject anything else here instead of failing after restore.
        if (prefs.languageTag != null &&
            AppLanguage.entries.none { it.tag == prefs.languageTag }
        ) {
            invalid(display, R.string.data_err_malformed_data)
        }
        if (prefs.accentColor != null &&
            AccentColors.normalizeHex(prefs.accentColor) != prefs.accentColor
        ) {
            invalid(display, R.string.data_err_malformed_data)
        }
        // 19-011/35-005 fields are canonicalized on apply/read-back exactly like accentColor.
        if (prefs.font != null && AppFont.fromKey(prefs.font).storageKey != prefs.font) {
            invalid(display, R.string.data_err_malformed_data)
        }
        if (prefs.launcherIcon != null && LauncherIconOption.fromKey(prefs.launcherIcon).key != prefs.launcherIcon) {
            invalid(display, R.string.data_err_malformed_data)
        }
        prefs.savedCustomAccents?.let { raw ->
            val entries = runCatching {
                val array = org.json.JSONArray(raw)
                (0 until array.length()).map { array.optString(it) }
            }.getOrNull()
            if (entries == null || entries.any { AccentColors.normalizeHex(it) != it }) {
                invalid(display, R.string.data_err_malformed_data)
            }
        }
        prefs.exerciseDefaultRestsJson?.let { raw ->
            val valid = runCatching {
                val obj = org.json.JSONObject(raw)
                obj.keys().asSequence().all { key ->
                    key.toLongOrNull() != null &&
                        (obj.opt(key) as? Number)?.let { it.toDouble() > 0 && it.toDouble() % 1.0 == 0.0 } == true
                }
            }.getOrDefault(false)
            if (!valid) invalid(display, R.string.data_err_malformed_data)
        }
        if (prefs.autoSaveIntervalSeconds != null && prefs.autoSaveIntervalSeconds !in 5..300) {
            invalid(display, R.string.data_err_autosave_range)
        }
        if (prefs.activeRoutineId != null && prefs.activeRoutineId < 0L) {
            invalid(display, R.string.data_err_active_routine_id_invalid)
        }
        if (prefs.activeScheduleId != null && prefs.activeScheduleId < 0L) {
            invalid(display, R.string.data_err_active_schedule_id_invalid)
        }
        prefs.activeWorkoutDraft?.let { draft ->
            if (draft.isBlank()) invalid(display, R.string.data_err_workout_draft_empty)
            try {
                val node = JsonNode.parse(draft.toByteArray(Charsets.UTF_8))
                if (node !is JsonNode.Obj) invalid(display, R.string.data_err_workout_draft_not_object)
            } catch (e: BackupException) {
                invalid(display, R.string.data_err_workout_draft_invalid_json, cause = e)
            } catch (e: Exception) {
                invalid(display, R.string.data_err_workout_draft_invalid_json, cause = e)
            }
        }
        prefs.restTimers?.forEach { timer ->
            if (timer.id.isBlank()) invalid(display, R.string.data_err_rest_timer_no_id)
            if (timer.name.isBlank()) invalid(display, R.string.data_err_rest_timer_no_name)
            if (timer.totalSeconds <= 0) invalid(display, R.string.data_err_rest_timer_duration_invalid)
        }
        if (prefs.restTimers != null) {
            val ids = prefs.restTimers.map { it.id }
            if (ids.size != ids.toSet().size) invalid(display, R.string.data_err_rest_timer_duplicate_id)
        }
        prefs.benchmark?.let { benchmark ->
            listOf(
                R.string.data_label_bench_push_up_record to benchmark.pushUps,
                R.string.data_label_bench_push_up_added_weight to benchmark.pushUpsAddedKg,
                R.string.data_label_bench_pull_up_record to benchmark.pullUps,
                R.string.data_label_bench_pull_up_added_weight to benchmark.pullUpsAddedKg,
                R.string.data_label_bench_split_squat_record to benchmark.bulgarianSplitSquat,
                R.string.data_label_bench_split_squat_added_weight to benchmark.bulgarianSplitSquatAddedKg
            ).forEach { (label, value) ->
                if (value != null && value < 0) invalid(display, R.string.data_err_named_value_negative, display(label))
            }
        }
        prefs.ai?.let { ai ->
            if (ai.activeProvider != null && AiProviderId.entries.none { it.storageKey == ai.activeProvider }) {
                invalid(display, R.string.data_err_unknown_ai_provider)
            }
            for ((provider, model) in ai.modelsByProvider) {
                if (AiProviderId.entries.none { it.storageKey == provider }) {
                    invalid(display, R.string.data_err_ai_model_unknown_provider)
                }
                if (model.isBlank()) invalid(display, R.string.data_err_ai_model_empty_name)
            }
            for ((provider, mode) in ai.toolModesByProvider) {
                if (AiProviderId.entries.none { it.storageKey == provider }) {
                    invalid(display, R.string.data_err_ai_tool_mode_unknown_provider)
                }
                if (AiToolMode.entries.none { it.name == mode }) {
                    invalid(display, R.string.data_err_unknown_ai_tool_mode)
                }
            }
            ai.customBaseUrl?.let { url ->
                if (url.isBlank()) invalid(display, R.string.data_err_custom_endpoint_empty)
                if (containsEmbeddedCredentials(url)) {
                    invalid(display, R.string.data_err_custom_endpoint_credentials)
                }
            }
            if (ai.customAcknowledgedEndpoint != null && ai.customBaseUrl == null) {
                invalid(display, R.string.data_err_endpoint_ack_without_endpoint)
            }
        }
        prefs.widgetThemes?.let { themes ->
            for ((label, raw) in listOf(
                R.string.data_label_widget_streak to themes.streak,
                R.string.data_label_widget_weekly to themes.weekly,
                R.string.data_label_widget_profile to themes.profile
            )) {
                if (raw != null && ThemeMode.values().none { it.storageKey == raw }) {
                    invalid(display, R.string.data_err_unknown_widget_theme, display(label))
                }
            }
        }
    }

    private fun validateDashboard(snapshot: UserDataSnapshot, display: DisplayText) {
        val dashboard = snapshot.dashboard
        validateWidgetIds(dashboard.widgetOrder, display)
        validateWidgetIds(dashboard.hiddenWidgetIds, display)
        dashboard.weeklyGoal?.let {
            if (it !in 1..7) invalid(display, R.string.data_err_home_goal_range)
        }
        if (dashboard.photoPresent) {
            val photo = snapshot.widgetPhoto
                ?: invalid(display, R.string.data_err_home_photo_missing)
            if (photo.bytes.isEmpty()) invalid(display, R.string.data_err_home_photo_empty)
            if (photo.mediaType !in setOf("image/jpeg", "image/png", "image/webp")) {
                invalid(display, R.string.data_err_home_photo_type)
            }
            val hasExpectedSignature = when (photo.mediaType) {
                "image/jpeg" -> photo.bytes.size >= 3 &&
                    photo.bytes[0] == 0xFF.toByte() &&
                    photo.bytes[1] == 0xD8.toByte() &&
                    photo.bytes[2] == 0xFF.toByte()
                "image/png" -> photo.bytes.size >= 8 &&
                    photo.bytes[0] == 0x89.toByte() &&
                    photo.bytes[1] == 0x50.toByte() &&
                    photo.bytes[2] == 0x4E.toByte() &&
                    photo.bytes[3] == 0x47.toByte()
                "image/webp" -> photo.bytes.size >= 12 &&
                    photo.bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII) == "RIFF" &&
                    photo.bytes.copyOfRange(8, 12).toString(Charsets.US_ASCII) == "WEBP"
                else -> false
            }
            if (!hasExpectedSignature) invalid(display, R.string.data_err_home_photo_signature)
        } else if (snapshot.widgetPhoto != null) {
            invalid(display, R.string.data_err_home_photo_undeclared)
        }
    }

    private fun validateWidgetIds(ids: List<String>?, display: DisplayText) {
        if (ids == null) return
        // Apply joins ids with "," and read-back splits/trims/filters them, so accepted ids must
        // survive that round trip unchanged.
        if (ids.any { it.isBlank() || it != it.trim() || it.contains(',') }) {
            invalid(display, R.string.data_err_malformed_data)
        }
        if (ids.size != ids.toSet().size) {
            invalid(display, R.string.data_err_malformed_data)
        }
    }

    private fun validateExercises(snapshot: UserDataSnapshot, display: DisplayText) {
        val exercises = snapshot.exercises
        val ids = exercises.map { it.id }
        if (ids.any { it <= 0L }) invalid(display, R.string.data_err_exercise_id_invalid)
        if (ids.size != ids.toSet().size) invalid(display, R.string.data_err_exercise_duplicate_id)
        val names = exercises.map { it.name.trim().lowercase() }
        if (names.any { it.isBlank() }) invalid(display, R.string.data_err_exercise_no_name)
        if (names.size != names.toSet().size) invalid(display, R.string.data_err_exercise_duplicate_name)

        val edited = snapshot.editedLibraryExerciseIds
        for (id in edited) {
            if (id <= 0L) invalid(display, R.string.data_err_edited_exercise_id_invalid)
            val exercise = exercises.firstOrNull { it.id == id }
                ?: invalid(display, R.string.data_err_edited_exercise_not_included)
            if (exercise.isCustom || exercise.isAiGenerated) {
                invalid(display, R.string.data_err_edited_exercise_user_owned)
            }
        }
        for (exercise in exercises) {
            if (exercise.name.isBlank()) invalid(display, R.string.data_err_exercise_no_name)
            if (exercise.category.isBlank()) invalid(display, R.string.data_err_exercise_no_category)
            if (exercise.exerciseType !in ExerciseType.ALL) invalid(display, R.string.data_err_exercise_unknown_type)
            if (exercise.supportedFields.isNotBlank()) {
                val tokens = exercise.supportedFields.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (tokens.isEmpty()) invalid(display, R.string.data_err_exercise_empty_fields)
                if (tokens.size != tokens.toSet().size) invalid(display, R.string.data_err_exercise_duplicate_field)
                val fields = tokens.map { token ->
                    com.example.data.model.ExerciseField.fromId(token)
                        ?: invalid(display, R.string.data_err_exercise_unknown_field)
                }
                if (fields.any { it == com.example.data.model.ExerciseField.WEIGHT } &&
                    fields.any { it == com.example.data.model.ExerciseField.ADDED_WEIGHT }
                ) {
                    invalid(display, R.string.data_err_exercise_weight_combo)
                }
                if (fields.any { it == com.example.data.model.ExerciseField.HOLD_SECONDS } &&
                    fields.any { it == com.example.data.model.ExerciseField.TIME_SECONDS }
                ) {
                    invalid(display, R.string.data_err_exercise_hold_time_combo)
                }
            }
            if ((exercise.isCustom || exercise.isAiGenerated) && exercise.mediaPath.isNotBlank()) {
                invalid(display, R.string.data_err_custom_exercise_media_ref)
            }
            if (exercise.mediaPath.contains('\\') ||
                exercise.mediaPath.startsWith('/') ||
                exercise.mediaPath.contains(':') ||
                exercise.mediaPath.split('/').any { it == ".." }
            ) {
                invalid(display, R.string.data_err_exercise_unsafe_media_path)
            }
            if (exercise.id in edited && (exercise.isCustom || exercise.isAiGenerated)) {
                invalid(display, R.string.data_err_edited_exercise_user_owned)
            }
            if (!exercise.isCustom && !exercise.isAiGenerated && exercise.id !in edited) {
                invalid(display, R.string.data_err_library_exercise_in_backup)
            }
        }
    }

    private fun validateWorkouts(snapshot: UserDataSnapshot, display: DisplayText) {
        val sessions = snapshot.sessions
        val sessionIds = sessions.map { it.id }
        if (sessionIds.any { it <= 0L }) invalid(display, R.string.data_err_session_id_invalid)
        if (sessionIds.size != sessionIds.toSet().size) invalid(display, R.string.data_err_session_duplicate_id)
        for (session in sessions) {
            if (session.title.isBlank()) invalid(display, R.string.data_err_session_no_title)
            if (session.startTime < 0L || session.endTime < 0L) invalid(display, R.string.data_err_session_timestamp_invalid)
            if (session.routineId < 0L) invalid(display, R.string.data_err_session_routine_ref_invalid)
            if (session.routineWeekday !in 0..Weekday.COUNT) invalid(display, R.string.data_err_session_weekday_invalid)
            if (session.plannedDate < 0L) invalid(display, R.string.data_err_session_planned_date_invalid)
            if (session.plannedDateKey < 0L) invalid(display, R.string.data_err_session_planned_date_key_invalid)
        }

        val setIds = snapshot.sets.map { it.id }
        if (setIds.any { it <= 0L }) invalid(display, R.string.data_err_set_id_invalid)
        if (setIds.size != setIds.toSet().size) invalid(display, R.string.data_err_set_duplicate_id)
        val knownSessions = sessionIds.toSet()
        for (set in snapshot.sets) {
            if (set.sessionId !in knownSessions) {
                invalid(display, R.string.data_err_set_orphan, code = BackupErrorCode.RELATIONSHIP_ERROR)
            }
            if (set.exerciseId < 0L) invalid(display, R.string.data_err_set_exercise_ref_invalid)
            if (set.exerciseName.isBlank()) invalid(display, R.string.data_err_set_no_exercise_name)
            if (set.exerciseType !in ExerciseType.ALL) invalid(display, R.string.data_err_set_unknown_exercise_type)
            if (set.setNumber <= 0) invalid(display, R.string.data_err_set_number_invalid)
            finiteNonNegative(R.string.data_label_set_weight, set.weight, display)
            finiteNonNegative(R.string.data_label_set_added_weight, set.addedWeight, display)
            finiteNonNegative(R.string.data_label_set_distance, set.distanceKm, display)
            finiteNonNegative(R.string.data_label_set_body_weight, set.bodyWeightKg, display)
            if (set.reps < 0 || set.holdDurationSeconds < 0) invalid(display, R.string.data_err_set_negative_measurement)
            if (set.timestamp < 0L) invalid(display, R.string.data_err_set_timestamp_invalid)
            if (set.effortRpe != null &&
                (!set.effortRpe.isFinite() || set.effortRpe !in 6.0..10.0)
            ) {
                invalid(display, R.string.data_err_set_effort_invalid)
            }
            if (!set.supersetGroupId.isNullOrBlank() &&
                !supersetIdPattern.matches(set.supersetGroupId)
            ) {
                invalid(display, R.string.data_err_set_superset_id_invalid)
            }
        }
        // Drop-set identity uses the post-derivation UIDs BackupMapper persists: a blank DTO uid
        // becomes "legacy-<id>", which can collide with an explicit uid of the same form.
        val effectiveUids = snapshot.sets.map { set ->
            set.setUid.ifBlank { if (set.id > 0L) "legacy-${set.id}" else "legacy-${set.sessionId}-${set.timestamp}-${set.exerciseId}-${set.setNumber}-${set.dropIndex}" }
        }
        if (effectiveUids.any { it.isBlank() }) invalid(display, R.string.data_err_set_id_invalid)
        if (effectiveUids.size != effectiveUids.toSet().size) {
            invalid(display, R.string.data_err_set_duplicate_id)
        }
        val setsByEffectiveUid = effectiveUids.zip(snapshot.sets).toMap()
        for ((index, set) in snapshot.sets.withIndex()) {
            val effectiveParentUid = set.parentSetUid?.takeIf { it.isNotBlank() }
            if (set.restSecondsOverride != null && set.restSecondsOverride !in 0..3600) {
                invalid(display, R.string.data_err_malformed_data)
            }
            if (effectiveParentUid == null) {
                if (set.dropIndex != 0) invalid(display, R.string.data_err_set_number_invalid)
            } else {
                if (set.dropIndex < 1) invalid(display, R.string.data_err_set_number_invalid)
                if (effectiveParentUid == effectiveUids[index]) {
                    invalid(display, R.string.data_err_set_orphan, code = BackupErrorCode.RELATIONSHIP_ERROR)
                }
                val parent = setsByEffectiveUid[effectiveParentUid]
                    ?: invalid(display, R.string.data_err_set_orphan, code = BackupErrorCode.RELATIONSHIP_ERROR)
                if (!parent.parentSetUid.isNullOrBlank() ||
                    parent.sessionId != set.sessionId ||
                    parent.exerciseId != set.exerciseId
                ) {
                    invalid(display, R.string.data_err_set_orphan, code = BackupErrorCode.RELATIONSHIP_ERROR)
                }
            }
        }
        val groups = snapshot.sets
            .filter { !it.supersetGroupId.isNullOrBlank() }
            .groupBy { it.supersetGroupId!! }
        for ((_, rows) in groups) {
            if (rows.map { it.sessionId }.distinct().size != 1 ||
                rows.map { it.exerciseId }.distinct().size != 2
            ) {
                invalid(display, R.string.data_err_superset_pair)
            }
        }
    }

    private fun validateRoutines(snapshot: UserDataSnapshot, display: DisplayText) {
        val routines = snapshot.routines
        val ids = routines.map { it.id }
        if (ids.any { it <= 0L }) invalid(display, R.string.data_err_routine_id_invalid)
        if (ids.size != ids.toSet().size) invalid(display, R.string.data_err_routine_duplicate_id)
        for (routine in routines) {
            if (routine.name.isBlank()) invalid(display, R.string.data_err_routine_no_name)
            if (routine.daysPerWeek !in 0..Weekday.COUNT) invalid(display, R.string.data_err_routine_day_count_invalid)
            if (routine.createdAt < 0L) invalid(display, R.string.data_err_routine_timestamp_invalid)
            if (routine.exercisesJson.isNotBlank()) {
                try {
                    val node = JsonNode.parse(routine.exercisesJson.toByteArray(Charsets.UTF_8))
                    if (node !is JsonNode.Obj && node !is JsonNode.Arr) {
                        invalid(display, R.string.data_err_routine_exercises_shape)
                    }
                    validateRoutineNumericTargets(node, display)
                } catch (e: BackupException) {
                    invalid(display, R.string.data_err_routine_exercises_invalid_json, cause = e)
                } catch (e: Exception) {
                    invalid(display, R.string.data_err_routine_exercises_invalid_json, cause = e)
                }
            }
        }

        val scheduleDates = snapshot.scheduleDays.map { it.dateStart }
        if (scheduleDates.any { it <= 0L }) invalid(display, R.string.data_err_scheduled_day_date_invalid)
        if (scheduleDates.size != scheduleDates.toSet().size) invalid(display, R.string.data_err_scheduled_day_duplicate_date)
        for (day in snapshot.scheduleDays) {
            if (day.routineId < 0L) invalid(display, R.string.data_err_scheduled_day_routine_ref_invalid)
            if (day.weekday !in 1..Weekday.COUNT) invalid(display, R.string.data_err_scheduled_day_weekday_invalid)
            if (day.exerciseCount < 0) invalid(display, R.string.data_err_scheduled_day_count_negative)
            if (day.capturedAt < 0L) invalid(display, R.string.data_err_scheduled_day_timestamp_invalid)
        }

        val scheduleIds = snapshot.schedules.map { it.id }
        if (scheduleIds.any { it <= 0L }) invalid(display, R.string.data_err_schedule_id_invalid)
        if (scheduleIds.size != scheduleIds.toSet().size) invalid(display, R.string.data_err_schedule_duplicate_id)
        for (schedule in snapshot.schedules) {
            if (schedule.name.isBlank()) invalid(display, R.string.data_err_schedule_no_name)
            if (schedule.createdAt < 0L) invalid(display, R.string.data_err_schedule_timestamp_invalid)
        }
        val routineIds = ids.toSet()
        val knownSchedules = scheduleIds.toSet()
        val slotsBySchedule = snapshot.scheduleSlots.groupBy { it.scheduleId }
        for ((scheduleId, slots) in slotsBySchedule) {
            if (scheduleId !in knownSchedules) invalid(display, R.string.data_err_schedule_day_missing_schedule)
            if (slots.size != Weekday.COUNT || slots.map { it.weekday }.toSet().size != Weekday.COUNT) {
                invalid(display, R.string.data_err_schedule_seven_slots)
            }
            for (slot in slots) {
                if (slot.weekday !in 1..Weekday.COUNT) invalid(display, R.string.data_err_schedule_day_weekday_invalid)
                val routineId = slot.routineId
                if (routineId != null && routineId <= 0L) invalid(display, R.string.data_err_schedule_day_routine_ref_invalid)
                if (routineId != null && routineId !in routineIds) {
                    invalid(display, R.string.data_err_schedule_day_routine_missing)
                }
            }
        }
        // New Schedules must have their seven slots present. Legacy backups have no Schedules yet.
        for (schedule in snapshot.schedules) {
            if (slotsBySchedule[schedule.id] == null) {
                invalid(display, R.string.data_err_schedule_no_slots)
            }
        }
    }

    private fun validateProgress(snapshot: UserDataSnapshot, display: DisplayText) {
        val logs = snapshot.bodyWeightLogs
        val ids = logs.map { it.id }
        if (ids.any { it <= 0L }) invalid(display, R.string.data_err_weigh_in_id_invalid)
        if (ids.size != ids.toSet().size) invalid(display, R.string.data_err_weigh_in_duplicate_id)
        for (log in logs) {
            if (!log.weightKg.isFinite() || log.weightKg <= 0.0) invalid(display, R.string.data_err_weigh_in_weight_invalid)
            if (log.timestamp < 0L) invalid(display, R.string.data_err_weigh_in_timestamp_invalid)
        }
    }

    private fun validateAi(snapshot: UserDataSnapshot, display: DisplayText) {
        val chatSessionIds = snapshot.chatSessions.map { it.id }
        if (chatSessionIds.any { it.isBlank() }) invalid(display, R.string.data_err_conversation_no_id)
        if (chatSessionIds.size != chatSessionIds.toSet().size) invalid(display, R.string.data_err_conversation_duplicate_id)
        for (session in snapshot.chatSessions) {
            if (session.createdAt < 0L || session.lastUpdatedAt < 0L) {
                invalid(display, R.string.data_err_conversation_timestamp_invalid)
            }
        }

        val messageIds = snapshot.chatMessages.map { it.id }
        if (messageIds.any { it.isBlank() }) invalid(display, R.string.data_err_ai_message_no_id)
        if (messageIds.size != messageIds.toSet().size) invalid(display, R.string.data_err_ai_message_duplicate_id)
        val knownSessions = chatSessionIds.toSet()
        for (message in snapshot.chatMessages) {
            if (message.sessionId !in knownSessions) {
                invalid(display, R.string.data_err_ai_message_orphan, code = BackupErrorCode.RELATIONSHIP_ERROR)
            }
            if (message.sender !in setOf("USER", "AI")) invalid(display, R.string.data_err_ai_message_unknown_sender)
            if (message.timestamp < 0L) invalid(display, R.string.data_err_ai_message_timestamp_invalid)
            if (message.kind !in setOf(
                    ChatMessageKind.TEXT,
                    ChatMessageKind.ROUTINE_PROPOSAL,
                    ChatMessageKind.NEW_ROUTINE_PROPOSAL
                )
            ) {
                invalid(display, R.string.data_err_ai_message_unknown_kind)
            }
            if (message.status !in setOf(
                    ChatMessageStatus.NONE,
                    ChatMessageStatus.PENDING,
                    ChatMessageStatus.APPROVED,
                    ChatMessageStatus.REJECTED,
                    ChatMessageStatus.EXPIRED
                )
            ) {
                invalid(display, R.string.data_err_ai_message_unknown_status)
            }
            if (message.kind == ChatMessageKind.ROUTINE_PROPOSAL &&
                message.status == ChatMessageStatus.NONE
            ) {
                invalid(display, R.string.data_err_routine_proposal_no_status)
            }
        }

        val geminiSummaryIds = snapshot.geminiSummaries.map { it.id }
        if (geminiSummaryIds.any { it <= 0L }) invalid(display, R.string.data_err_ai_summary_id_invalid)
        if (geminiSummaryIds.size != geminiSummaryIds.toSet().size) invalid(display, R.string.data_err_ai_summary_duplicate_id)
        for (summary in snapshot.geminiSummaries) {
            if (summary.exerciseName.isBlank()) invalid(display, R.string.data_err_ai_summary_no_exercise)
            if (summary.windowDays <= 0) invalid(display, R.string.data_err_ai_summary_window_invalid)
            if (summary.daysLogged < 0 || summary.setCount < 0) invalid(display, R.string.data_err_ai_summary_negative_counts)
            finiteNonNegative(R.string.data_label_saved_ai_summary_estimate, summary.bestOneRm, display)
            if (!summary.trendPercent.isFinite()) invalid(display, R.string.data_err_ai_summary_trend_invalid)
            if (summary.createdAt < 0L) invalid(display, R.string.data_err_ai_summary_timestamp_invalid)
        }

        val workoutSessionIds = snapshot.sessions.map { it.id }.toSet()
        val workoutSummaryIds = snapshot.workoutSummaries.map { it.id }
        if (workoutSummaryIds.any { it <= 0L }) invalid(display, R.string.data_err_workout_summary_id_invalid)
        if (workoutSummaryIds.size != workoutSummaryIds.toSet().size) {
            invalid(display, R.string.data_err_workout_summary_duplicate_id)
        }
        val summaryWorkouts = snapshot.workoutSummaries.map { it.workoutId }
        if (summaryWorkouts.size != summaryWorkouts.toSet().size) {
            invalid(display, R.string.data_err_workout_summary_duplicate_workout)
        }
        for (summary in snapshot.workoutSummaries) {
            if (summary.workoutId !in workoutSessionIds) {
                invalid(
                    display, R.string.data_err_workout_summary_orphan,
                    code = BackupErrorCode.RELATIONSHIP_ERROR
                )
            }
            if (summary.summaryMarkdown.isBlank()) invalid(display, R.string.data_err_workout_summary_no_text)
            if (summary.previousWorkoutId != 0L && summary.previousWorkoutId !in workoutSessionIds) {
                invalid(
                    display, R.string.data_err_workout_summary_missing_comparison,
                    code = BackupErrorCode.RELATIONSHIP_ERROR
                )
            }
            if (summary.createdAt < 0L) invalid(display, R.string.data_err_workout_summary_timestamp_invalid)
        }
    }

    fun containsEmbeddedCredentials(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val withoutScheme = trimmed.substringAfter("://", trimmed)
        val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if ('@' in authority) return true
        if ('?' in trimmed || '#' in trimmed) return true
        val lower = trimmed.lowercase()
        return lower.contains("api_key=") ||
            lower.contains("apikey=") ||
            lower.contains("access_token=") ||
            lower.contains("token=") ||
            lower.contains("key=")
    }

    // Routine targets are re-parsed by RoutineParser on load, which coerces numeric strings and
    // overflowing literals like "1e999" to non-finite doubles. Reject those at the backup boundary.
    private fun validateRoutineNumericTargets(node: JsonNode, display: DisplayText, numericKey: Boolean = false) {
        when (node) {
            is JsonNode.Obj -> node.values.forEach { (key, value) ->
                validateRoutineNumericTargets(value, display, key in routineNumericKeys)
            }
            is JsonNode.Arr -> node.values.forEach {
                validateRoutineNumericTargets(it, display, numericKey)
            }
            is JsonNode.Num -> {
                val parsed = node.literal.toDoubleOrNull()
                if (parsed == null || !parsed.isFinite()) {
                    invalid(display, R.string.data_err_malformed_data)
                }
            }
            is JsonNode.Str -> {
                if (numericKey) {
                    val parsed = node.value.trim().toDoubleOrNull()
                    if (parsed != null && !parsed.isFinite()) {
                        invalid(display, R.string.data_err_malformed_data)
                    }
                }
            }
            else -> Unit
        }
    }

    private val routineNumericKeys = setOf(
        "sets", "targetSets", "reps", "targetReps", "weight", "targetWeight",
        "addedWeight", "targetAddedWeight", "targetAddedWeightKg",
        "holdSeconds", "targetHoldSeconds", "distanceKm", "distance", "targetDistanceKm",
        "restSeconds", "targetRestSeconds", "targetEffortRpe", "effortRpe"
    )

    private val supersetIdPattern = Regex("[A-Za-z0-9_-]{1,80}")

    private fun finiteNonNegative(labelResId: Int, value: Double?, display: DisplayText) {
        if (value == null) return
        if (!value.isFinite() || value < 0.0) {
            invalid(display, R.string.data_err_named_value_invalid, display(labelResId))
        }
    }

    private fun invalid(
        display: DisplayText,
        resId: Int,
        vararg args: Any?,
        cause: Throwable? = null,
        code: BackupErrorCode = BackupErrorCode.INVALID_DATA
    ): Nothing {
        throw BackupException(display(resId, *args), code, cause)
    }
}
