package com.example.data.preferences

import com.example.data.ai.ApiKeyCipher
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EffortDisplay
import com.example.data.model.UserProfile
import com.example.ui.theme.AccentColors
import com.example.ui.theme.AppFont
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

/**
 * Everything that decides which Home widgets are shown and how they are personalized.
 *
 * [hiddenIds] is null until the athlete customizes the page for the first time. That distinction
 * matters: a fresh install keeps the optional photo and goal widgets off Home, while an athlete
 * who has explicitly turned everything on has an empty set and sees every widget.
 */
data class HomeWidgetConfig(
    val order: List<String> = emptyList(),
    val hiddenIds: Set<String>? = null
)

private fun parseWidgetIds(raw: String?): List<String> =
    raw
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()

private fun parseWidgetIdSet(raw: String): Set<String> =
    parseWidgetIds(raw).toSet()

class UserPreferencesRepository(private val context: Context) {
    companion object {
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL_NAME = stringPreferencesKey("gemini_model_name")

        /**
         * The explicit permission boundary for personal workout data in the AI Coach.
         *
         * False by default: no personal retrieval tool is registered and no athlete context is
         * injected. The tool dispatcher checks this at execution time as well as the UI.
         */
        val AI_WORKOUT_DATA_ACCESS = booleanPreferencesKey("ai_workout_data_access")

        /** Optional automatic AI comparison after a completed workout. */
        val POST_WORKOUT_AI_SUMMARIES = booleanPreferencesKey("post_workout_ai_summaries")

        /** Independent appearance for each native launcher widget. */
        val ANDROID_WIDGET_THEME_STREAK = stringPreferencesKey("android_widget_theme_streak")
        val ANDROID_WIDGET_THEME_WEEKLY = stringPreferencesKey("android_widget_theme_weekly")
        val ANDROID_WIDGET_THEME_PROFILE = stringPreferencesKey("android_widget_theme_profile")
        val PROFILE_IS_SAVED = booleanPreferencesKey("profile_is_saved")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_HEIGHT_CM = doublePreferencesKey("profile_height_cm")
        val PROFILE_CURRENT_WEIGHT_KG = doublePreferencesKey("profile_current_weight_kg")
        val PROFILE_TARGET_WEIGHT_KG = doublePreferencesKey("profile_target_weight_kg")
        val PROFILE_AGE = intPreferencesKey("profile_age")
        val PROFILE_PREFERRED_UNIT = stringPreferencesKey("profile_preferred_unit")
        val PROFILE_FITNESS_LEVEL = stringPreferencesKey("profile_fitness_level")

        /**
         * The path of the athlete's profile picture inside the app's own storage.
         *
         * A path and not a `content://` uri on purpose: the picker's grant is revoked as soon as the
         * picker closes, so only a copy the app owns keeps working, and keeps working even after
         * the athlete deletes the picture from their gallery.
         */
        val PROFILE_AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val SAVED_REST_TIMERS_JSON = stringPreferencesKey("saved_rest_timers_json")

        /** Per-exercise default rest, as a JSON object keyed by exercise id. */
        val EXERCISE_DEFAULT_RESTS_JSON = stringPreferencesKey("exercise_default_rests_json")

        /**
         * Body weight benchmark personal records (max reps).
         *
         * Stored separately from the workouts on purpose: a PR the athlete achieved must stay on
         * their profile even if they later delete the workout that contains it.
         */
        val PR_PUSH_UPS = intPreferencesKey("pr_push_ups")
        val PR_PULL_UPS = intPreferencesKey("pr_pull_ups")
        val PR_BULGARIAN_SPLIT_SQUAT = intPreferencesKey("pr_bulgarian_split_squat")
        // The load each of the three records was done at, in kilograms. 0 means bodyweight. Read
        // together with the matching key above, so the AI is told "X reps with +Y kg" rather than a
        // rep count that could describe two completely different efforts.
        val PR_PUSH_UPS_ADDED = intPreferencesKey("pr_push_ups_added_kg")
        val PR_PULL_UPS_ADDED = intPreferencesKey("pr_pull_ups_added_kg")
        val PR_BULGARIAN_SPLIT_SQUAT_ADDED = intPreferencesKey("pr_bulgarian_split_squat_added_kg")

        /** Rest timer alerts, switchable from the settings page. */
        val REST_TIMER_VIBRATION_ENABLED = booleanPreferencesKey("rest_timer_vibration_enabled")
        val REST_TIMER_SOUND_ENABLED = booleanPreferencesKey("rest_timer_sound_enabled")

        /** Whether the athlete profile may be sent to Gemini with the AI prompts. */
        val SHARE_ATHLETE_DATA_WITH_AI = booleanPreferencesKey("share_athlete_data_with_ai")

        /**
         * The app language as a stable BCP-47 tag, written by Settings > User Preferences.
         *
         * "en" is the default and is also what an absent key resolves to. The value is applied to
         * the platform locale APIs and to the process display locale in [com.example.data.locale.AppLocale],
         * but it never changes [WEIGHT_UNIT] or any stored kilogram value.
         */
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")

        /** Body weight unit used across the app: "kg" or "lb". */
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")

        /** Whether effort is presented as RIR or RPE. The stored value is always canonical RPE. */
        val EFFORT_DISPLAY = stringPreferencesKey("effort_display")

        /**
         * Whether exercise animations play by themselves.
         *
         * Default on, because that is the normal reason someone opens an exercise. Turning it off is
         * for athletes on metered data or a low battery, where a list of looping GIFs is a real cost.
         */
        val AUTOPLAY_EXERCISE_DEMOS = booleanPreferencesKey("autoplay_exercise_demos")

        /**
         * Whether the Liquid Glass treatment is applied to the bottom bar and the selected controls.
         *
         * On by default so a fresh install shows the finished look. Turning it off restores the
         * plain surfaces and removes the bottom bar magnification lens entirely.
         */
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")

        /**
         * Whether the app hides the system status and navigation bars.
         *
         * On by default: the app was designed as an immersive training surface. It is optional
         * because punch-hole cameras, notches and conventional navigation bars need breathing room
         * on some phones.
         */
        val FULLSCREEN_MODE = booleanPreferencesKey("fullscreen_mode")

        /**
         * The look the athlete picked: IronPulse, Dark, Light or AMOLED.
         *
         * Stored as the stable [ThemeMode.storageKey] rather than the enum ordinal, so reordering
         * or renaming the modes later cannot silently change an existing athlete's theme.
         */
        val THEME_MODE = stringPreferencesKey("theme_mode")

        /**
         * The athlete's accent override as a `#RRGGBB` string.
         *
         * Absent means the original per-theme IronPulse blue, which is what keeps existing
         * installations looking exactly as they did before accent customization existed.
         */
        val ACCENT_COLOR = stringPreferencesKey("accent_color")

        /**
         * The app typeface as a stable storage key rather than an enum ordinal.
         *
         * Absent or unknown values resolve to [AppFont.DEFAULT], so adding, renaming or reordering
         * families can never turn an existing athlete's font into a random one, and an install that
         * predates this setting keeps the platform typography exactly as before.
         */
        val APP_FONT = stringPreferencesKey("app_font")

        /** Custom accent colours the athlete saved, as a JSON array of #RRGGBB. */
        val SAVED_CUSTOM_ACCENTS = stringPreferencesKey("saved_custom_accents")

        /** Whether the optional accent-coloured settings preview animations are shown. */
        val MATERIAL_EXPRESSIVE_3 = booleanPreferencesKey("material_expressive_3")

        /** Stable key of the selected launcher icon variant. */
        val LAUNCHER_ICON = stringPreferencesKey("launcher_icon")

        /**
         * Set once the athlete has finished the first run onboarding, so the landing pages are shown
         * to a new install and never again.
         */
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        /**
         * The workout in progress, as a JSON blob.
         *
         * One key, overwritten on every auto save. A log of saves would grow without bound for a
         * workout that can run for hours, and only the latest state is ever worth restoring.
         */
        val ACTIVE_WORKOUT_DRAFT = stringPreferencesKey("active_workout_draft")

        /**
         * Whether the week starts on Monday.
         *
         * True means Monday, false means Sunday. The setting decides where a seven day week
         * *starts* when it is displayed and where an unspecified sequence of workouts begins. It
         * never moves a workout that already sits on a weekday: Monday stays Monday either way.
         */
        val WEEK_STARTS_ON_MONDAY = booleanPreferencesKey("week_starts_on_monday")

        /**
         * How often the workout in progress is written to disk, in seconds.
         *
         * The athlete owns this because the right answer depends on the phone and the workout: ten
         * seconds is almost free, but someone logging a four hour session may prefer a quieter
         * cadence, and someone interrupted often may want every five.
         */
        val AUTO_SAVE_INTERVAL_SECONDS = intPreferencesKey("auto_save_interval_seconds")

        /** Whether the workout timer freezes automatically when the app is closed/backgrounded. */
        val AUTO_PAUSE_WORKOUT_ON_CLOSE = booleanPreferencesKey("auto_pause_workout_on_close")

        /** Whether the workout timer pauses after a chosen span without interaction. */
        val AUTO_PAUSE_WORKOUT_INACTIVITY_ENABLED = booleanPreferencesKey("auto_pause_workout_inactivity_enabled")

        /** Inactivity span after which the workout timer auto-pauses, in seconds. */
        val WORKOUT_INACTIVITY_TIMEOUT_SECONDS = intPreferencesKey("workout_inactivity_timeout_seconds")

        /**
         * Whether the app looks for a newer release when it starts.
         *
         * On by default, because the update dialog is the only way the athlete learns a fix is
         * available. The manual "Check for updates" entry always works either way.
         */
        val AUTO_CHECK_UPDATES_ON_START = booleanPreferencesKey("auto_check_updates_on_start")

        /**
         * The app version for which the startup update prompt was dismissed with "Do not show
         * again".
         *
         * Stored against the *installed* version rather than the newer one, so updating the app
         * makes the suppression stop matching by itself: the athlete asked to stop being reminded
         * for that release, not forever.
         */
        val DISMISSED_UPDATE_PROMPT_VERSION = stringPreferencesKey("dismissed_update_prompt_version")

        /**
         * The athlete's Home widget order, as a comma separated list of stable widget ids.
         *
         * Kept as text rather than nine keys because the order is one thing, and a list that
         * changes as widgets are added or removed can be merged with the known ids on read.
         */
        val HOME_WIDGET_ORDER = stringPreferencesKey("home_widget_order")

        /**
         * The widgets the athlete removed from Home, as a comma separated list of stable ids.
         *
         * Absent means "never customized" and lets the optional widgets stay hidden by default;
         * an empty string means "customized, nothing is hidden". Keeping removals separate from the
         * order is what lets a removed card be added back where it belongs.
         */
        val HOME_WIDGET_HIDDEN = stringPreferencesKey("home_widget_hidden")

        /**
         * The app-private copy of the motivation photo, or absent when no photo is selected.
         *
         * Only the path is stored here. The bytes live in [com.example.util.WidgetPhotoStore], so
         * clearing app data removes them with the rest of the app's files.
         */
        val HOME_WIDGET_PHOTO_PATH = stringPreferencesKey("home_widget_photo_path")

        /** The athlete's target number of workouts per week, shown by the goal widget. */
        val HOME_WIDGET_WEEKLY_GOAL = intPreferencesKey("home_widget_weekly_goal")

        /** The goal a fresh install starts with, and the value a reset restores. */
        const val DEFAULT_HOME_WIDGET_WEEKLY_GOAL = 3

        /** The intervals the settings page offers, in seconds. */
        val AUTO_SAVE_INTERVAL_OPTIONS = listOf(5, 10, 15, 30, 60)
        const val DEFAULT_AUTO_SAVE_INTERVAL_SECONDS = 10

        /** Inactivity timeout choices for the workout auto-pause setting, in seconds. */
        val WORKOUT_INACTIVITY_TIMEOUT_OPTIONS = listOf(60, 120, 300, 600)
        const val DEFAULT_WORKOUT_INACTIVITY_TIMEOUT_SECONDS = 300

        /**
         * The routine the athlete has scheduled their week with.
         *
         * A saved routine is not automatically the athlete's plan: they may keep several, and
         * only one of them is the week they are actually following. The Home dashboard shows the
         * plan of this routine, and nothing is scheduled until the athlete picks one.
         */
        val ACTIVE_ROUTINE_ID = longPreferencesKey("active_routine_id")

        /** The one Schedule that drives the recurring week, or 0 when none is active. */
        val ACTIVE_SCHEDULE_ID = longPreferencesKey("active_schedule_id")

        /**
         * The last release information read from GitHub, kept so the About screen has something
         * to say when there is no network.
         *
         * It is public release information, not a secret, and it is only ever a copy of what the
         * releases page already shows.
         */
        val CACHED_GITHUB_RELEASE = stringPreferencesKey("cached_github_release")
    }

    // === APP SETTINGS (settings page) ===

    data class AppSettings(
        /** Canonical app-language tag; "en" when the athlete has never chosen one. */
        val languageTag: String = com.example.data.locale.AppLanguage.DEFAULT_TAG,
        val unit: String = "kg",
        /** Presentation only; historical values are never rewritten when this changes. */
        val effortDisplay: EffortDisplay = EffortDisplay.RIR,
        val restTimerVibration: Boolean = true,
        val restTimerSound: Boolean = true,
        // Off by default, matching what the onboarding and the settings page say. The previous
        // default (true) made the claim plain wrong: nothing was opt-in about data sharing, and an
        // athlete who never opened Settings had their profile sent with every AI request.
        val shareAthleteDataWithAi: Boolean = false,
        val autoplayExerciseDemos: Boolean = true,
        /** Whether translucent glass surfaces and the bottom bar lens are shown. */
        val liquidGlassEnabled: Boolean = true,
        /**
         * Whether the system status and navigation bars are hidden. Enabled by default, but the
         * athlete can restore them on a phone whose cutout or navigation mode needs the space.
         */
        val fullscreenEnabled: Boolean = true,
        /**
         * The look the athlete picked. IronPulse is the original identity and the default, so an
         * install that never touches Settings looks exactly as it did before the theme system.
         */
        val themeMode: ThemeMode = ThemeMode.IRONPULSE,
        /**
         * The selected accent as `#RRGGBB`, or blank for the original per-theme IronPulse blue.
         */
        val accentColorHex: String = "",
        /** The selected app typeface; [AppFont.DEFAULT] keeps the platform font behaviour. */
        val font: AppFont = AppFont.DEFAULT,
        /**
         * Whether a week is displayed starting on Monday. False means it starts on Sunday.
         *
         * Monday is the default because it is the convention most training plans are written in,
         * and it is the one the seven day schedules are seeded from.
         */
        val weekStartsOnMonday: Boolean = true,
        /** How often the in-progress workout is auto saved, in seconds. */
        val autoSaveIntervalSeconds: Int = DEFAULT_AUTO_SAVE_INTERVAL_SECONDS,
        /** Whether the workout timer freezes automatically when the app is closed/backgrounded. */
        val autoPauseWorkoutOnClose: Boolean = false,
        /** Whether the workout timer pauses after a chosen span without interaction. */
        val autoPauseWorkoutInactivityEnabled: Boolean = false,
        /** Inactivity span after which the workout timer auto-pauses, in seconds. */
        val workoutInactivityTimeoutSeconds: Int = DEFAULT_WORKOUT_INACTIVITY_TIMEOUT_SECONDS,
        /** Whether a newer release is looked up automatically when the app starts. */
        val autoCheckUpdatesOnStart: Boolean = true,
        /** Explicit permission for the AI Coach to retrieve personal workout data. */
        val aiWorkoutDataAccess: Boolean = false,
        /** Whether a completed workout automatically receives an AI comparison. */
        val postWorkoutAiSummaries: Boolean = false,
        /** Whether Material Expressive 3 animations are enabled. */
        val materialExpressive3: Boolean = false
    )

    // A corrupt or unreadable preferences file must degrade to defaults, never crash-loop launch.
    private val safePreferencesFlow: Flow<Preferences> = context.userDataStore.data.catch { throwable ->
        if (throwable is IOException) emit(emptyPreferences()) else throw throwable
    }

    val appSettingsFlow: Flow<AppSettings> = safePreferencesFlow.map { prefs ->
        AppSettings(
            languageTag = com.example.data.locale.AppLanguage.fromTag(prefs[LANGUAGE_TAG]).tag,
            unit = prefs[WEIGHT_UNIT] ?: "kg",
            effortDisplay = EffortDisplay.fromStorage(prefs[EFFORT_DISPLAY]),
            restTimerVibration = prefs[REST_TIMER_VIBRATION_ENABLED] ?: true,
            restTimerSound = prefs[REST_TIMER_SOUND_ENABLED] ?: true,
            shareAthleteDataWithAi = prefs[SHARE_ATHLETE_DATA_WITH_AI] ?: false,
            autoplayExerciseDemos = prefs[AUTOPLAY_EXERCISE_DEMOS] ?: true,
            liquidGlassEnabled = prefs[LIQUID_GLASS_ENABLED] ?: true,
            fullscreenEnabled = prefs[FULLSCREEN_MODE] ?: true,
            themeMode = ThemeMode.fromStorageKey(prefs[THEME_MODE]),
            accentColorHex = AccentColors.normalizeHex(prefs[ACCENT_COLOR]).orEmpty(),
            font = AppFont.fromKey(prefs[APP_FONT]),
            weekStartsOnMonday = prefs[WEEK_STARTS_ON_MONDAY] ?: true,
            autoSaveIntervalSeconds = (prefs[AUTO_SAVE_INTERVAL_SECONDS]
                ?: DEFAULT_AUTO_SAVE_INTERVAL_SECONDS).coerceIn(5, 300),
            autoPauseWorkoutOnClose = prefs[AUTO_PAUSE_WORKOUT_ON_CLOSE] ?: false,
            autoPauseWorkoutInactivityEnabled = prefs[AUTO_PAUSE_WORKOUT_INACTIVITY_ENABLED] ?: false,
            workoutInactivityTimeoutSeconds = (prefs[WORKOUT_INACTIVITY_TIMEOUT_SECONDS]
                ?: DEFAULT_WORKOUT_INACTIVITY_TIMEOUT_SECONDS).coerceIn(60, 600),
            autoCheckUpdatesOnStart = prefs[AUTO_CHECK_UPDATES_ON_START] ?: true,
            aiWorkoutDataAccess = prefs[AI_WORKOUT_DATA_ACCESS] ?: false,
            postWorkoutAiSummaries = prefs[POST_WORKOUT_AI_SUMMARIES] ?: false,
            materialExpressive3 = prefs[MATERIAL_EXPRESSIVE_3] ?: false
        )
    }

    val aiWorkoutDataAccessFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[AI_WORKOUT_DATA_ACCESS] ?: false
    }

    suspend fun setEffortDisplay(display: EffortDisplay) {
        context.userDataStore.edit { it[EFFORT_DISPLAY] = display.name }
    }

    suspend fun setAiWorkoutDataAccess(enabled: Boolean) {
        context.userDataStore.edit { it[AI_WORKOUT_DATA_ACCESS] = enabled }
    }

    val postWorkoutAiSummariesFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[POST_WORKOUT_AI_SUMMARIES] ?: false
    }

    suspend fun setPostWorkoutAiSummaries(enabled: Boolean) {
        context.userDataStore.edit { it[POST_WORKOUT_AI_SUMMARIES] = enabled }
    }

    val androidWidgetThemesFlow: Flow<com.example.data.model.AndroidWidgetThemes> =
        safePreferencesFlow.map { prefs ->
            com.example.data.model.AndroidWidgetThemes(
                streak = widgetTheme(prefs[ANDROID_WIDGET_THEME_STREAK]),
                weekly = widgetTheme(prefs[ANDROID_WIDGET_THEME_WEEKLY]),
                profile = widgetTheme(prefs[ANDROID_WIDGET_THEME_PROFILE])
            )
        }

    private fun widgetTheme(raw: String?): ThemeMode =
        ThemeMode.values().firstOrNull { it.storageKey == raw } ?: ThemeMode.IRONPULSE

    suspend fun setAndroidWidgetTheme(kind: com.example.data.model.AndroidWidgetKind, mode: ThemeMode) {
        val key = when (kind) {
            com.example.data.model.AndroidWidgetKind.STREAK -> ANDROID_WIDGET_THEME_STREAK
            com.example.data.model.AndroidWidgetKind.WEEKLY -> ANDROID_WIDGET_THEME_WEEKLY
            com.example.data.model.AndroidWidgetKind.PROFILE -> ANDROID_WIDGET_THEME_PROFILE
        }
        context.userDataStore.edit { it[key] = mode.storageKey }
    }

    /**
     * The language tag on its own, for surfaces that must observe a language change without
     * recomposing every other setting.
     */
    val languageTagFlow: Flow<String> = safePreferencesFlow.map { prefs ->
        com.example.data.locale.AppLanguage.fromTag(prefs[LANGUAGE_TAG]).tag
    }

    /** Writes only a canonical tag. Unknown values collapse to English, never to a bad resource. */
    suspend fun setLanguageTag(tag: String) {
        val canonical = com.example.data.locale.AppLanguage.fromTag(tag).tag
        context.userDataStore.edit { it[LANGUAGE_TAG] = canonical }
    }

    suspend fun setWeightUnit(unit: String) {
        context.userDataStore.edit { it[WEIGHT_UNIT] = unit }
    }

    suspend fun setRestTimerVibration(enabled: Boolean) {
        context.userDataStore.edit { it[REST_TIMER_VIBRATION_ENABLED] = enabled }
    }

    suspend fun setRestTimerSound(enabled: Boolean) {
        context.userDataStore.edit { it[REST_TIMER_SOUND_ENABLED] = enabled }
    }

    /** Whether the athlete profile may be sent to Gemini together with the AI prompts. */
    val shareAthleteDataFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[SHARE_ATHLETE_DATA_WITH_AI] ?: false
    }

    suspend fun setShareAthleteDataWithAi(enabled: Boolean) {
        context.userDataStore.edit { it[SHARE_ATHLETE_DATA_WITH_AI] = enabled }
    }

    /**
     * Whether exercise animations loop on their own. When false the athlete taps to start them,
     * which is the setting to use on metered data or a low battery.
     */
    val autoplayExerciseDemosFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[AUTOPLAY_EXERCISE_DEMOS] ?: true
    }

    suspend fun setAutoplayExerciseDemos(enabled: Boolean) {
        context.userDataStore.edit { it[AUTOPLAY_EXERCISE_DEMOS] = enabled }
    }

    /**
     * Whether the Liquid Glass treatment is on.
     *
     * Exposed as its own flow as well as through [AppSettings] so the app root can subscribe to the
     * single boolean instead of recomposing the whole tree whenever another preference changes.
     */
    val liquidGlassEnabledFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[LIQUID_GLASS_ENABLED] ?: true
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.userDataStore.edit { it[LIQUID_GLASS_ENABLED] = enabled }
    }

    /**
     * Whether the system bars are hidden.
     *
     * Its own flow so the activity can apply the window policy immediately, without waiting for the
     * rest of the settings snapshot.
     */
    val fullscreenEnabledFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[FULLSCREEN_MODE] ?: true
    }

    suspend fun setFullscreenEnabled(enabled: Boolean) {
        context.userDataStore.edit { it[FULLSCREEN_MODE] = enabled }
    }

    /**
     * The selected theme, exposed on its own.
     *
     * The app root subscribes to this instead of [appSettingsFlow] so changing the weight unit or
     * the autosave interval never re-applies the theme, and changing the theme never touches the
     * Liquid Glass toggle. An unknown or missing value falls back to IronPulse.
     */
    val themeModeFlow: Flow<ThemeMode> = safePreferencesFlow.map { prefs ->
        ThemeMode.fromStorageKey(prefs[THEME_MODE])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userDataStore.edit { it[THEME_MODE] = mode.storageKey }
    }

    /**
     * The selected accent override, exposed on its own like the theme.
     *
     * Blank means the original per-theme IronPulse blue. Invalid stored values fall back to the
     * default instead of making the app render an unpredictable colour.
     */
    val accentColorHexFlow: Flow<String> = safePreferencesFlow.map { prefs ->
        AccentColors.normalizeHex(prefs[ACCENT_COLOR]).orEmpty()
    }

    /**
     * Persists a preset or custom accent. Null/blank clears the override and restores the original
     * per-theme blue; an invalid value is ignored so it can never overwrite a valid saved accent.
     */
    suspend fun setAccentColorHex(hex: String?) {
        context.userDataStore.edit { prefs ->
            if (hex.isNullOrBlank()) {
                prefs.remove(ACCENT_COLOR)
                return@edit
            }
            val normalized = AccentColors.normalizeHex(hex) ?: return@edit
            prefs[ACCENT_COLOR] = normalized
        }
    }

    /**
     * The selected app typeface, exposed on its own like the theme and the accent.
     *
     * A corrupt or obsolete key reads back as [AppFont.DEFAULT] instead of crashing the app root.
     */
    val fontFlow: Flow<AppFont> = safePreferencesFlow.map { prefs ->
        AppFont.fromKey(prefs[APP_FONT])
    }

    /** Persists the stable key of a bundled family, or "default" for the platform font. */
    suspend fun setFont(font: AppFont) {
        context.userDataStore.edit { it[APP_FONT] = font.storageKey }
    }

    /** The selected launcher icon key; absent means the original icon. */
    val launcherIconFlow: Flow<String> = safePreferencesFlow.map { prefs ->
        prefs[LAUNCHER_ICON]?.takeIf { it.isNotBlank() } ?: "default"
    }

    suspend fun setLauncherIcon(key: String) {
        context.userDataStore.edit { prefs ->
            prefs[LAUNCHER_ICON] = key
        }
    }

    /** Custom accents saved by the athlete, oldest first and de-duplicated. */
    val savedCustomAccentsFlow: Flow<List<String>> = safePreferencesFlow.map { prefs ->
        val raw = prefs[SAVED_CUSTOM_ACCENTS].orEmpty()
        if (raw.isBlank()) return@map emptyList()
        runCatching {
            val array = org.json.JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                AccentColors.normalizeHex(array.optString(index))
            }.distinct()
        }.getOrElse { emptyList() }
    }

    suspend fun saveCustomAccent(hex: String) {
        val normalized = AccentColors.normalizeHex(hex) ?: return
        context.userDataStore.edit { prefs ->
            val current = runCatching {
                val array = org.json.JSONArray(prefs[SAVED_CUSTOM_ACCENTS].orEmpty())
                (0 until array.length()).mapNotNull { index ->
                    AccentColors.normalizeHex(array.optString(index))
                }
            }.getOrElse { emptyList() }
            val updated = (current + normalized).distinct().takeLast(8)
            prefs[SAVED_CUSTOM_ACCENTS] = org.json.JSONArray(updated).toString()
        }
    }

    suspend fun removeCustomAccent(hex: String) {
        val normalized = AccentColors.normalizeHex(hex) ?: return
        context.userDataStore.edit { prefs ->
            val current = runCatching {
                val array = org.json.JSONArray(prefs[SAVED_CUSTOM_ACCENTS].orEmpty())
                (0 until array.length()).mapNotNull { index ->
                    AccentColors.normalizeHex(array.optString(index))
                }
            }.getOrElse { emptyList() }
            prefs[SAVED_CUSTOM_ACCENTS] =
                org.json.JSONArray(current.filterNot { it == normalized }).toString()
        }
    }

    suspend fun setMaterialExpressive3(enabled: Boolean) {
        context.userDataStore.edit { it[MATERIAL_EXPRESSIVE_3] = enabled }
    }

    /**
     * Whether the week starts on Monday. False means it starts on Sunday.
     */
    suspend fun setWeekStartsOnMonday(enabled: Boolean) {
        context.userDataStore.edit { it[WEEK_STARTS_ON_MONDAY] = enabled }
    }

    /** How often the workout in progress is written to disk, in seconds. */
    val autoSaveIntervalSecondsFlow: Flow<Int> = safePreferencesFlow.map { prefs ->
        (prefs[AUTO_SAVE_INTERVAL_SECONDS] ?: DEFAULT_AUTO_SAVE_INTERVAL_SECONDS).coerceIn(5, 300)
    }

    suspend fun setAutoSaveIntervalSeconds(seconds: Int) {
        context.userDataStore.edit {
            it[AUTO_SAVE_INTERVAL_SECONDS] = seconds.coerceIn(5, 300)
        }
    }

    suspend fun setAutoPauseWorkoutOnClose(enabled: Boolean) {
        context.userDataStore.edit { it[AUTO_PAUSE_WORKOUT_ON_CLOSE] = enabled }
    }

    suspend fun setAutoPauseWorkoutInactivityEnabled(enabled: Boolean) {
        context.userDataStore.edit { it[AUTO_PAUSE_WORKOUT_INACTIVITY_ENABLED] = enabled }
    }

    suspend fun setWorkoutInactivityTimeoutSeconds(seconds: Int) {
        context.userDataStore.edit {
            it[WORKOUT_INACTIVITY_TIMEOUT_SECONDS] = seconds.coerceIn(60, 600)
        }
    }

    /** Whether a newer release is looked up automatically when the app starts. */
    val autoCheckUpdatesOnStartFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[AUTO_CHECK_UPDATES_ON_START] ?: true
    }

    suspend fun setAutoCheckUpdatesOnStart(enabled: Boolean) {
        context.userDataStore.edit { it[AUTO_CHECK_UPDATES_ON_START] = enabled }
    }

    /**
     * The installed app version the athlete asked not to be reminded for, or null.
     *
     * The UI compares it with the running version: once the app is updated the stored version is
     * older and the reminder is allowed again.
     */
    val dismissedUpdatePromptVersionFlow: Flow<String?> = safePreferencesFlow.map { prefs ->
        prefs[DISMISSED_UPDATE_PROMPT_VERSION]?.takeIf { it.isNotBlank() }
    }

    suspend fun dismissUpdatePromptForVersion(version: String) {
        context.userDataStore.edit { it[DISMISSED_UPDATE_PROMPT_VERSION] = version }
    }

    /**
     * The Home widget configuration, read as one value so the order and the hidden set can never
     * be observed half-updated by the Home screen.
     */
    val homeWidgetConfigFlow: Flow<HomeWidgetConfig> = safePreferencesFlow.map { prefs ->
        HomeWidgetConfig(
            order = parseWidgetIds(prefs[HOME_WIDGET_ORDER]),
            hiddenIds = prefs[HOME_WIDGET_HIDDEN]?.let { parseWidgetIdSet(it) }
        )
    }

    /** The Home widget order last saved by the athlete, empty before the first reorder. */
    val homeWidgetOrderFlow: Flow<List<String>> = homeWidgetConfigFlow.map { it.order }

    /** The widgets removed from Home, or null when the athlete has never customized the page. */
    val homeWidgetHiddenFlow: Flow<Set<String>?> = homeWidgetConfigFlow.map { it.hiddenIds }

    /** The app-private motivation photo path, or blank when none is selected. */
    val homeWidgetPhotoPathFlow: Flow<String> = safePreferencesFlow.map { prefs ->
        prefs[HOME_WIDGET_PHOTO_PATH].orEmpty()
    }

    /** The athlete's weekly workout target, clamped to the range the manager offers. */
    val homeWidgetWeeklyGoalFlow: Flow<Int> = safePreferencesFlow.map { prefs ->
        (prefs[HOME_WIDGET_WEEKLY_GOAL] ?: DEFAULT_HOME_WIDGET_WEEKLY_GOAL).coerceIn(1, 7)
    }

    /** Keeps the order for the drag gesture, which never changes which widgets are visible. */
    suspend fun setHomeWidgetOrder(order: List<String>) {
        context.userDataStore.edit { it[HOME_WIDGET_ORDER] = order.joinToString(",") }
    }

    /**
     * Writes the visible order and the hidden set in one DataStore edit.
     *
     * Adding or removing a widget changes both values. Writing them separately would let a process
     * death between the two writes leave a widget both removed and visible on the next launch.
     */
    suspend fun setHomeWidgetConfig(order: List<String>, hiddenIds: Set<String>) {
        context.userDataStore.edit { prefs ->
            prefs[HOME_WIDGET_ORDER] = order.joinToString(",")
            prefs[HOME_WIDGET_HIDDEN] = hiddenIds.sorted().joinToString(",")
        }
    }

    /** Records the widget photo, or clears it when [path] is blank. */
    suspend fun setHomeWidgetPhotoPath(path: String) {
        context.userDataStore.edit { prefs ->
            if (path.isBlank()) {
                prefs.remove(HOME_WIDGET_PHOTO_PATH)
            } else {
                prefs[HOME_WIDGET_PHOTO_PATH] = path
            }
        }
    }

    suspend fun setHomeWidgetWeeklyGoal(goal: Int) {
        context.userDataStore.edit {
            it[HOME_WIDGET_WEEKLY_GOAL] = goal.coerceIn(1, 7)
        }
    }

    /**
     * Restores the stock Home page by removing only the four widget keys.
     *
     * It is one edit, so a failure leaves the previous configuration intact rather than half
     * reset. Workouts, routines, weigh-ins, the profile and every other setting are untouched.
     */
    suspend fun resetHomeWidgets() {
        context.userDataStore.edit { prefs ->
            prefs.remove(HOME_WIDGET_ORDER)
            prefs.remove(HOME_WIDGET_HIDDEN)
            prefs.remove(HOME_WIDGET_PHOTO_PATH)
            prefs.remove(HOME_WIDGET_WEEKLY_GOAL)
        }
    }

    /**
     * The routine the athlete has scheduled their week with, or 0 when none has been picked.
     */
    val activeRoutineIdFlow: Flow<Long> = safePreferencesFlow.map { prefs ->
        prefs[ACTIVE_ROUTINE_ID] ?: 0L
    }

    suspend fun setActiveRoutineId(id: Long) {
        context.userDataStore.edit { it[ACTIVE_ROUTINE_ID] = id }
    }

    /** The active weekly Schedule, or 0 when the athlete has not chosen one. */
    val activeScheduleIdFlow: Flow<Long> = safePreferencesFlow.map { prefs ->
        prefs[ACTIVE_SCHEDULE_ID] ?: 0L
    }

    suspend fun setActiveScheduleId(id: Long) {
        context.userDataStore.edit { prefs ->
            prefs[ACTIVE_SCHEDULE_ID] = id.coerceAtLeast(0L)
        }
    }

    /**
     * Promotes a migrated legacy program to the active Schedule without overwriting a choice the
     * athlete has already made in the new UI.
     */
    suspend fun migrateActiveRoutine(
        legacyRoutineId: Long,
        scheduleId: Long,
        /**
         * True when the app is promoting the key during a normal start. The key is then consumed,
         * so a later deliberate deactivation cannot resurrect the old plan. A backup restore
         * keeps it untouched because the archive contract preserves the stored value.
         */
        consumeLegacyKey: Boolean = false
    ) {
        if (legacyRoutineId <= 0L || scheduleId <= 0L) return
        context.userDataStore.edit { prefs ->
            val currentSchedule = prefs[ACTIVE_SCHEDULE_ID] ?: 0L
            val oldActive = prefs[ACTIVE_ROUTINE_ID] ?: 0L
            if (currentSchedule == 0L && oldActive == legacyRoutineId) {
                prefs[ACTIVE_SCHEDULE_ID] = scheduleId
                if (consumeLegacyKey) prefs[ACTIVE_ROUTINE_ID] = 0L
            }
        }
    }

    /**
     * The last release information read from GitHub.
     *
     * Kept so the About screen can show the release notes without a network, and so it can say
     * that what it is showing was last refreshed at a certain time.
     */
    val cachedReleaseFlow: Flow<String?> = safePreferencesFlow.map { prefs ->
        prefs[CACHED_GITHUB_RELEASE]
    }

    /** Keeps a copy of the release information for the About screen. */
    suspend fun saveCachedRelease(release: com.example.data.model.GithubRelease) {
        val json = com.example.data.api.ReleaseApi.releaseToJson(release) ?: return
        context.userDataStore.edit { it[CACHED_GITHUB_RELEASE] = json }
    }

    /** False until the athlete finishes the first run onboarding. */
    val onboardingCompletedFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted() {
        context.userDataStore.edit { it[ONBOARDING_COMPLETED] = true }
    }

    val defaultRestTimers = listOf(
        com.example.data.model.CustomRestTimer(name = "Quick Rest", totalSeconds = 30),
        com.example.data.model.CustomRestTimer(name = "Standard Rest", totalSeconds = 90),
        com.example.data.model.CustomRestTimer(name = "Heavy Compound", totalSeconds = 180)
    )

    val savedRestTimersFlow: Flow<List<com.example.data.model.CustomRestTimer>> = safePreferencesFlow.map { preferences ->
        decodeRestTimers(preferences[SAVED_REST_TIMERS_JSON])
    }

    private fun decodeRestTimers(rawJson: String?): List<com.example.data.model.CustomRestTimer> {
        if (rawJson.isNullOrBlank()) return defaultRestTimers
        return try {
            val array = org.json.JSONArray(rawJson)
            val list = mutableListOf<com.example.data.model.CustomRestTimer>()
            for (i in 0 until array.length()) {
                // Skip a malformed element instead of discarding every timer with it.
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name", "Rest Timer").ifBlank { "Rest Timer" }
                val totalSeconds = obj.optInt("totalSeconds", 90).coerceIn(5, 3600)
                val storedId = obj.optString("id", "")
                val id = storedId.ifBlank {
                    // Deterministic, so a legacy timer keeps one identity across reads and the
                    // first save that includes it persists that same id.
                    java.util.UUID.nameUUIDFromBytes("$i|$name|$totalSeconds".toByteArray(Charsets.UTF_8)).toString()
                }
                list.add(
                    com.example.data.model.CustomRestTimer(
                        id = id,
                        name = name,
                        totalSeconds = totalSeconds
                    )
                )
            }
            if (list.isEmpty()) defaultRestTimers else list
        } catch (_: Exception) {
            defaultRestTimers
        }
    }

    /** Per-exercise default rest in seconds; absent means no automatic timer. */
    val exerciseDefaultRestsFlow: Flow<Map<Long, Int>> = safePreferencesFlow.map { prefs ->
        parseExerciseDefaultRests(prefs[EXERCISE_DEFAULT_RESTS_JSON])
    }

    suspend fun setExerciseDefaultRest(exerciseId: Long, seconds: Int) {
        if (exerciseId <= 0L) return
        context.userDataStore.edit { prefs ->
            val current = parseExerciseDefaultRests(prefs[EXERCISE_DEFAULT_RESTS_JSON]).toMutableMap()
            if (seconds > 0) current[exerciseId] = seconds.coerceIn(1, 3600) else current.remove(exerciseId)
            prefs[EXERCISE_DEFAULT_RESTS_JSON] = encodeExerciseDefaultRests(current)
        }
    }

    private fun parseExerciseDefaultRests(raw: String?): Map<Long, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val id = key.toLongOrNull() ?: return@forEach
                    val seconds = obj.optInt(key, 0)
                    if (seconds > 0) put(id, seconds.coerceIn(1, 3600))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeExerciseDefaultRests(values: Map<Long, Int>): String {
        val obj = org.json.JSONObject()
        values.filterValues { it > 0 }.forEach { (id, seconds) -> obj.put(id.toString(), seconds) }
        return obj.toString()
    }

    private fun encodeRestTimers(timers: List<com.example.data.model.CustomRestTimer>): String {
        val array = org.json.JSONArray()
        for (timer in timers) {
            val obj = org.json.JSONObject().apply {
                put("id", timer.id)
                put("name", timer.name)
                put("totalSeconds", timer.totalSeconds)
            }
            array.put(obj)
        }
        return array.toString()
    }

    suspend fun saveRestTimers(timers: List<com.example.data.model.CustomRestTimer>) {
        context.userDataStore.edit { preferences ->
            preferences[SAVED_REST_TIMERS_JSON] = encodeRestTimers(timers)
        }
    }

    /**
     * Atomically transforms the persisted timer list inside one DataStore edit.
     *
     * A caller must not read the list from a lazily shared flow and write it back: two quick
     * saves, or a delete immediately after a save, can otherwise start from a stale snapshot.
     */
    suspend fun updateRestTimers(
        transform: (List<com.example.data.model.CustomRestTimer>) ->
            List<com.example.data.model.CustomRestTimer>
    ) {
        context.userDataStore.edit { preferences ->
            val current = decodeRestTimers(preferences[SAVED_REST_TIMERS_JSON])
            preferences[SAVED_REST_TIMERS_JSON] = encodeRestTimers(transform(current))
        }
    }

    val geminiApiKeyFlow: Flow<String> = safePreferencesFlow.map { preferences ->
        ApiKeyCipher.decrypt(preferences[GEMINI_API_KEY] ?: "")
    }

    val geminiModelFlow: Flow<String> = safePreferencesFlow.map { preferences ->
        preferences[GEMINI_MODEL_NAME] ?: ""
    }

    /**
     * The athlete's chosen weight unit, readable before the profile has ever been saved.
     *
     * This is deliberately not gated on [userProfileFlow]'s "saved" flag. During onboarding the
     * profile does not exist yet, so a flow that only reports a saved profile reads as null and the
     * unit the athlete picked on the "About you" page was never applied: the chips sat there, the
     * DataStore value changed, and nothing in the UI followed.
     *
     * The key order matters. [WEIGHT_UNIT] is the live setting every path writes through
     * (`setWeightUnit`), including the onboarding chips. [PROFILE_PREFERRED_UNIT] is written only by
     * `saveUserProfile`, so it is the fallback for an athlete whose profile was stored before this
     * existed and who has never opened Settings. Reading the profile key alone is what kept the
     * onboarding chips dead: nothing writes it until the form is submitted.
     */
    val preferredUnitFlow: Flow<String> = safePreferencesFlow.map { prefs ->
        prefs[WEIGHT_UNIT] ?: prefs[PROFILE_PREFERRED_UNIT] ?: "kg"
    }

    val userProfileFlow: Flow<UserProfile?> = safePreferencesFlow.map { prefs ->
        if (prefs[PROFILE_IS_SAVED] == true) {
            UserProfile(
                id = 1,
                name = prefs[PROFILE_NAME] ?: "Athlete",
                heightCm = prefs[PROFILE_HEIGHT_CM] ?: 178.0,
                // 0 rather than an invented 75: the caller merges this with the profile stored in
                // Room and the weigh-in history. A default here would shadow a real Room weight.
                currentWeightKg = prefs[PROFILE_CURRENT_WEIGHT_KG] ?: 0.0,
                targetWeightKg = prefs[PROFILE_TARGET_WEIGHT_KG] ?: 78.0,
                age = prefs[PROFILE_AGE] ?: 26,
                preferredUnit = prefs[PROFILE_PREFERRED_UNIT] ?: "kg",
                fitnessLevel = prefs[PROFILE_FITNESS_LEVEL] ?: "Intermediate"
            )
        } else {
            null
        }
    }

    /**
     * The profile weight as it is actually stored, without a made-up default.
     *
     * Used by the database open repair, which must not stamp 75 kg on every historical set merely
     * because the DataStore key is missing. Returns null when no profile is saved or its weight is
     * not usable.
     */
    suspend fun storedProfileWeightKg(): Double? {
        val prefs = safePreferencesFlow.first()
        if (prefs[PROFILE_IS_SAVED] != true) return null
        return prefs[PROFILE_CURRENT_WEIGHT_KG]?.takeIf { it > 0.0 }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        context.userDataStore.edit { prefs ->
            prefs[PROFILE_IS_SAVED] = true
            prefs[PROFILE_NAME] = profile.name
            prefs[PROFILE_HEIGHT_CM] = profile.heightCm
            prefs[PROFILE_CURRENT_WEIGHT_KG] = profile.currentWeightKg
            prefs[PROFILE_TARGET_WEIGHT_KG] = profile.targetWeightKg
            prefs[PROFILE_AGE] = profile.age
            prefs[PROFILE_PREFERRED_UNIT] = profile.preferredUnit
            prefs[PROFILE_FITNESS_LEVEL] = profile.fitnessLevel
        }
    }

    suspend fun clearUserProfile() {
        context.userDataStore.edit { prefs ->
            prefs.remove(PROFILE_IS_SAVED)
            prefs.remove(PROFILE_NAME)
            prefs.remove(PROFILE_HEIGHT_CM)
            prefs.remove(PROFILE_CURRENT_WEIGHT_KG)
            prefs.remove(PROFILE_TARGET_WEIGHT_KG)
            prefs.remove(PROFILE_AGE)
            prefs.remove(PROFILE_PREFERRED_UNIT)
            prefs.remove(PROFILE_FITNESS_LEVEL)
            prefs.remove(PROFILE_AVATAR_PATH)
        }
    }

    /**
     * The auto saved workout in progress, or null when there is none.
     *
     * Non-null on startup means the athlete closed the app mid workout and the session can be
     * offered back to them.
     */
    val activeWorkoutDraftFlow: Flow<String?> = safePreferencesFlow.map { prefs ->
        prefs[ACTIVE_WORKOUT_DRAFT]?.takeIf { it.isNotBlank() }
    }

    /** Writes the workout in progress, replacing whatever was saved before. */
    suspend fun saveWorkoutDraft(json: String) {
        context.userDataStore.edit { prefs ->
            prefs[ACTIVE_WORKOUT_DRAFT] = json
        }
    }

    /** Forgets the workout in progress. Called when the workout is finished, saved or discarded. */
    suspend fun clearWorkoutDraft() {
        context.userDataStore.edit { prefs ->
            prefs.remove(ACTIVE_WORKOUT_DRAFT)
        }
    }

    /**
     * The path of the athlete's profile picture, or "" when they have not chosen one.
     *
     * Kept beside the profile rather than inside it because the picture is a file on disk, not a
     * field of the athlete.
     */
    val profileAvatarPathFlow: Flow<String> = safePreferencesFlow.map { prefs ->
        prefs[PROFILE_AVATAR_PATH].orEmpty()
    }

    /** Records the profile picture, or clears it when [path] is blank. */
    suspend fun setProfileAvatarPath(path: String) {
        context.userDataStore.edit { prefs ->
            if (path.isBlank()) {
                prefs.remove(PROFILE_AVATAR_PATH)
            } else {
                prefs[PROFILE_AVATAR_PATH] = path
            }
        }
    }

    /**
     * Body weight benchmark personal records, 0 meaning "not achieved yet".
     *
     * They live outside the workout history on purpose: deleting the workout that set the record
     * must not wipe the record from the athlete profile.
     *
     * Each one carries the load it was done at alongside the rep count. The record used to be a
     * bare rep count taken only from sets logged at bodyweight, which threw away two things the AI
     * needs: a set done with a dumbbell on the bar was not a bodyweight set so it was ignored
     * entirely, and there was no way to tell "20 reps at bodyweight" apart from "20 reps holding
     * +10 kg", which are very different athletes.
     */
    val benchmarkPullUpsFlow: Flow<Int> = safePreferencesFlow.map { it[PR_PULL_UPS] ?: 0 }
    val benchmarkPushUpsFlow: Flow<Int> = safePreferencesFlow.map { it[PR_PUSH_UPS] ?: 0 }
    val benchmarkBulgarianSplitSquatFlow: Flow<Int> =
        safePreferencesFlow.map { it[PR_BULGARIAN_SPLIT_SQUAT] ?: 0 }

    val benchmarkPullUpsAddedWeightFlow: Flow<Int> =
        safePreferencesFlow.map { it[PR_PULL_UPS_ADDED] ?: 0 }
    val benchmarkPushUpsAddedWeightFlow: Flow<Int> =
        safePreferencesFlow.map { it[PR_PUSH_UPS_ADDED] ?: 0 }
    val benchmarkBulgarianSplitSquatAddedWeightFlow: Flow<Int> =
        safePreferencesFlow.map { it[PR_BULGARIAN_SPLIT_SQUAT_ADDED] ?: 0 }

    suspend fun saveBenchmarkPullUps(reps: Int, addedKg: Int = 0) {
        if (reps <= 0) return
        context.userDataStore.edit {
            it[PR_PULL_UPS] = reps
            it[PR_PULL_UPS_ADDED] = if (addedKg > 0) addedKg else 0
        }
    }

    suspend fun saveBenchmarkPushUps(reps: Int, addedKg: Int = 0) {
        if (reps <= 0) return
        context.userDataStore.edit {
            it[PR_PUSH_UPS] = reps
            it[PR_PUSH_UPS_ADDED] = if (addedKg > 0) addedKg else 0
        }
    }

    suspend fun saveBenchmarkBulgarianSplitSquat(reps: Int, addedKg: Int = 0) {
        if (reps <= 0) return
        context.userDataStore.edit {
            it[PR_BULGARIAN_SPLIT_SQUAT] = reps
            it[PR_BULGARIAN_SPLIT_SQUAT_ADDED] = if (addedKg > 0) addedKg else 0
        }
    }

    /** Personal records are part of the athlete profile, so "Delete App Data" removes them. */
    suspend fun clearBenchmarkRecords() {
        context.userDataStore.edit { prefs ->
            prefs.remove(PR_PULL_UPS)
            prefs.remove(PR_PUSH_UPS)
            prefs.remove(PR_BULGARIAN_SPLIT_SQUAT)
            prefs.remove(PR_PULL_UPS_ADDED)
            prefs.remove(PR_PUSH_UPS_ADDED)
            prefs.remove(PR_BULGARIAN_SPLIT_SQUAT_ADDED)
        }
    }

    suspend fun saveGeminiApiKey(apiKey: String) {
        context.userDataStore.edit { preferences ->
            preferences[GEMINI_API_KEY] = ApiKeyCipher.encrypt(apiKey.trim())
        }
    }

    suspend fun clearGeminiApiKey() {
        context.userDataStore.edit { preferences ->
            preferences.remove(GEMINI_API_KEY)
        }
    }

    suspend fun saveGeminiModel(modelName: String) {
        context.userDataStore.edit { preferences ->
            val clean = modelName.trim().removePrefix("models/")
            if (clean.isBlank()) {
                preferences.remove(GEMINI_MODEL_NAME)
            } else {
                preferences[GEMINI_MODEL_NAME] = clean
            }
        }
    }

    suspend fun clearGeminiModel() {
        context.userDataStore.edit { preferences ->
            preferences.remove(GEMINI_MODEL_NAME)
        }
    }

    /**
     * Removes every entry stored in the preferences DataStore: the Gemini API key, the selected
     * Gemini model, the saved profile (name, height, weights, age, unit, fitness level) and the
     * custom rest timer presets.
     */
    suspend fun clearAllPreferences() {
        context.userDataStore.edit { preferences ->
            preferences.clear()
        }
    }
}