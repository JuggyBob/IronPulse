/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data

import android.content.Context

/**
 * Small display-string mapper for non-Compose data-layer code.
 *
 * The backup and export engines are plain Kotlin objects/classes. They receive this mapper
 * explicitly from the one component that owns a [Context] (`UserDataBackupManager` and
 * `ExportController`), so there is no global/static Context and no application-singleton hack.
 * Android resources resolve with the app's selected locale; unit tests that construct these
 * engines directly use the [ForBackupTests] / [ForExportTests] fallbacks instead.
 */
fun interface DisplayText {
    operator fun invoke(resId: Int, vararg args: Any?): String

    companion object {
        /** Production binding: resolve from the explicitly supplied [Context]. */
        fun from(context: Context): DisplayText = DisplayText { resId, args ->
            if (args.isEmpty()) context.getString(resId) else context.getString(resId, *args)
        }

        /** JVM-only fallback; no assertions depend on the exact text. */
        val ForBackupTests: DisplayText = DisplayText { _, _ -> "The backup contains invalid data." }

        /** JVM-only fallback; no assertions depend on the exact text. */
        val ForExportTests: DisplayText = DisplayText { _, _ -> "The export could not be prepared." }
    }
}
