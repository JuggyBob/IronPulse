/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * New standalone code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.model

import android.content.Context
import com.example.R

/**
 * The single BMI calculation used by the Profile tab and the launcher widget.
 *
 * Both surfaces must agree exactly, so the formula lives here rather than beside either drawing
 * layer. A missing or nonsensical height returns 0, which callers render as unavailable rather
 * than as a misleading number.
 */
object ProfileMetrics {
    fun bmi(weightKg: Double, heightCm: Double): Double {
        if (weightKg <= 0.0 || heightCm <= 0.0) return 0.0
        val heightM = heightCm / 100.0
        val value = weightKg / (heightM * heightM)
        return if (value.isFinite()) value else 0.0
    }

    fun bmiText(weightKg: Double, heightCm: Double): String {
        val value = bmi(weightKg, heightCm)
        return if (value > 0.0) String.format(java.util.Locale.US, "%.1f", value) else "—"
    }

    /**
     * Localized counterpart of [bmiText]. The number format is unchanged; only the
     * "unavailable" placeholder is resolved through a resource.
     */
    fun bmiText(context: Context, weightKg: Double, heightCm: Double): String {
        val value = bmi(weightKg, heightCm)
        return if (value > 0.0) {
            String.format(java.util.Locale.US, "%.1f", value)
        } else {
            context.getString(R.string.exercise_bmi_unavailable)
        }
    }

    /**
     * Display label for a stored fitness level. The stored values stay canonical English for
     * matching, exports and preferences; this resolves them through the localized profile
     * strings only at the point where the athlete sees them. An unrecognised (custom) value is
     * returned unchanged.
     */
    fun fitnessLevelDisplay(context: Context, level: String): String =
        when (level.trim().lowercase(java.util.Locale.US)) {
            "beginner" -> context.getString(R.string.profile_fitness_beginner)
            "intermediate" -> context.getString(R.string.profile_fitness_intermediate)
            "advanced" -> context.getString(R.string.profile_fitness_advanced)
            else -> level
        }
}
