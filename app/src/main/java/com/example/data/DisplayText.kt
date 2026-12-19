/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data

import android.content.Context
import com.example.data.locale.AppLocale

/**
 * Small display-string mapper for non-Compose data-layer code.
 *
 * The backup and export engines are plain Kotlin objects/classes. They receive this mapper
 * explicitly from the one component that owns a [Context] (`UserDataBackupManager` and
 * `ExportController`), so there is no global/static Context and no application-singleton hack.
 * [from] wraps the supplied context with the persisted app language on first use, so engines
 * reached from a cold background process (a worker, a backup run) resolve the athlete's chosen
 * language on pre-33 devices instead of the system locale; unit tests that construct these
 * engines directly use the [ForBackupTests] / [ForExportTests] fallbacks instead.
 */
fun interface DisplayText {
    operator fun invoke(resId: Int, vararg args: Any?): String

    companion object {
        /**
         * Production binding: resolve from the explicitly supplied [Context], wrapped with the
         * persisted app language (see class doc). The wrap is lazy -- it blocking-reads the
         * persisted tag only when the first string is actually resolved, which for the backup
         * and export engines is on their IO work, never at construction on the caller thread.
         */
        fun from(context: Context): DisplayText {
            val appContext = context.applicationContext
            val localized: Lazy<Context> = lazy { AppLocale.wrapPersisted(appContext) }
            return DisplayText { resId, args ->
                val ctx = localized.value
                if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
            }
        }

        /** JVM-only fallback; no assertions depend on the exact text. */
        val ForBackupTests: DisplayText = DisplayText { _, _ -> "The backup contains invalid data." }

        /** JVM-only fallback; no assertions depend on the exact text. */
        val ForExportTests: DisplayText = DisplayText { _, _ -> "The export could not be prepared." }
    }
}
