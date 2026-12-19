/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.lang.ref.WeakReference
import java.util.Locale

/**
 * The one place that turns the persisted language tag into an Android locale.
 *
 * The DataStore tag is authoritative. This object only *applies* it; it never invents a second
 * language setting. API 33+ uses the platform per-app locale API; API 24–32 wrap the activity
 * base context with a [Configuration] carrying the locale. In both cases the JVM default locale
 * is set too, because a lot of this codebase still formats through [Locale.getDefault()].
 *
 * Machine formats (date keys, hashes, export files, AI prompts, test tags) must keep using
 * `Locale.US`/`Locale.ROOT` explicitly — changing the app language must not change them.
 */
object AppLocale {

    @Volatile
    private var activityRef: WeakReference<Activity>? = null

    /** Set when a pre-33 selection lands while no activity is resumed; consumed at next resume. */
    @Volatile
    private var pendingRecreate = false

    /**
     * Bumped on every [setProcessDefault] call. Locale-keyed caches outside this object (for
     * example ThreadLocal date formatters) can include it in their key so a process-global
     * locale switch can never leave them formatting in the previous language.
     */
    @Volatile
    var processDefaultEpoch: Int = 0
        private set

    /** MainActivity registers itself while resumed so a pre-33 change can recreate it. */
    fun registerActivity(activity: Activity?) {
        activityRef = activity?.let(::WeakReference)
        if (activity != null && pendingRecreate) {
            // A selection settled while paused (e.g. a backup import finishing in the
            // background) could not recreate anything then; reconcile now that we are resumed.
            pendingRecreate = false
            val decor = activity.window?.decorView
            if (decor != null) {
                decor.post { activity.recreate() }
            } else {
                activity.recreate()
            }
        }
    }

    fun unregisterActivity(activity: Activity) {
        if (activityRef?.get() === activity) activityRef = null
    }

    /** The language Android reports for this process, before our own override is considered. */
    fun languageFromConfig(context: Context): AppLanguage {
        val configuration = context.resources.configuration
        val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.locales.get(0)
        } else {
            @Suppress("DEPRECATION")
            configuration.locale
        }
        return AppLanguage.fromLocale(locale) ?: AppLanguage.DEFAULT
    }

    /**
     * Blocks only once per cold start, in [android.app.Activity.attachBaseContext], before any
     * Compose content exists. DataStore is a small local file; the result is cached in memory for
     * the rest of the process. Any failure resolves to English so a broken preference can never
     * keep the app from starting.
     */
    fun persistedTagBlocking(context: Context): String = try {
        runBlocking { UserPreferencesRepository(context.applicationContext).languageTagFlow.first() }
    } catch (e: Exception) {
        AppLanguage.DEFAULT_TAG
    }

    /**
     * Makes existing `Locale.getDefault()` display formatters follow the app language.
     * This is process-global by nature; it is set once at startup and again on selection.
     */
    fun setProcessDefault(language: AppLanguage) {
        Locale.setDefault(language.displayLocale)
        processDefaultEpoch++
    }

    /**
     * A context whose resources use the persisted app language, reading the tag by blocking
     * first access. This is the seam for cold background entry points (workers, backup/export
     * engines built from an application context) on pre-33 devices, where the plain application
     * context would otherwise resolve the system locale (or English) instead of the athlete's
     * chosen language. Also makes the process default follow, as a cold process has neither.
     */
    fun wrapPersisted(context: Context): Context {
        val tag = persistedTagBlocking(context)
        val language = if (tag.isBlank()) {
            platformLanguage(context) ?: AppLanguage.DEFAULT
        } else {
            AppLanguage.fromTag(tag)
        }
        setProcessDefault(language)
        return wrap(context.applicationContext, language)
    }

    /**
     * Pre-33 path: a context whose resources use [language]. Used by `attachBaseContext`, which is
     * called before `super.onCreate`, so the activity starts with the right strings and layout
     * direction instead of flashing the system language first.
     */
    fun wrap(context: Context, language: AppLanguage): Context {
        val configuration = Configuration(context.resources.configuration)
        val locales = LocaleList(language.displayLocale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocales(locales)
        } else {
            // minSdk is 24, so this branch is unreachable on supported devices. Keep a simple
            // deprecated assignment for older tooling rather than calling APIs that do not exist
            // in every SDK stub.
            @Suppress("DEPRECATION")
            configuration.locale = language.displayLocale
        }
        return context.createConfigurationContext(configuration)
    }

    /** The app-specific locale set through System Settings > App Languages, if any. */
    fun platformLanguage(context: Context): AppLanguage? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching {
            val manager = context.getSystemService(LocaleManager::class.java) ?: return@runCatching null
            val locales = manager.applicationLocales ?: return@runCatching null
            if (locales.isEmpty()) null else AppLanguage.fromLocale(locales[0])
        }.getOrNull()
    }

    /** API 33+ write side. An empty list is not used: English is always an explicit choice. */
    fun setPlatformLocales(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        runCatching {
            val manager = context.getSystemService(LocaleManager::class.java) ?: return@runCatching
            manager.applicationLocales = LocaleList(language.displayLocale)
        }
    }

    /** Startup: make the process and platform agree with the persisted choice. */
    fun applyOnStartup(context: Context, language: AppLanguage) {
        setProcessDefault(language)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            platformLanguage(context) != language
        ) {
            setPlatformLocales(context, language)
        }
        // Pre-33 resources were already configured in attachBaseContext from the same tag.
    }

    /**
     * Called after the tag has been persisted. On API 33+ the platform change recreates the
     * activity itself; on older devices we do it explicitly, once, so resources are rebuilt.
     */
    fun applySelection(context: Context, language: AppLanguage) {
        setProcessDefault(language)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setPlatformLocales(context, language)
        } else {
            val activity = activityRef?.get()
            if (activity != null && !activity.isFinishing) {
                activity.recreate()
            } else {
                // No resumed activity to recreate (paused/backgrounded): remember to reconcile
                // in registerActivity when the activity next resumes, instead of dropping the
                // language change until process death.
                pendingRecreate = true
            }
        }
    }

    /**
     * Cold-start reconciliation.
     *
     * An explicit DataStore tag wins. If there is none, an app locale chosen in system settings
     * on API 33+ is adopted so the selector tells the truth; otherwise the default (English) is
     * used. The resolved value is written back, after which the DataStore tag is the only source
     * the app reads.
     */
    suspend fun reconcileOnStartup(context: Context): AppLanguage {
        val appContext = context.applicationContext
        val repo = UserPreferencesRepository(appContext)
        val stored = repo.languageTagFlow.first()
        val platform = platformLanguage(appContext)
        val resolved = when {
            stored.isNotBlank() -> AppLanguage.fromTag(stored)
            platform != null -> platform
            else -> AppLanguage.DEFAULT
        }
        if (stored != resolved.tag) repo.setLanguageTag(resolved.tag)
        applyOnStartup(appContext, resolved)
        return resolved
    }
}
