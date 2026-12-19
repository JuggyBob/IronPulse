package com.example.data.model

import android.content.Context
import com.example.R
import java.util.Locale

/**
 * The closed vocabularies of the exercise catalog.
 *
 * The dataset has its own vocabulary for body parts and muscle groups, which is what the catalog and
 * the AI parser speak now. Keeping the lists here rather than inline in the prompts and the UI is
 * what makes them verifiable: [ExerciseSchemaTest] asserts that the prompts, the body map and the
 * stored data all agree on these exact strings.
 *
 * The words the dataset stores are lower case (`"upper arms"`, `"pectorals"`). That is fine as a
 * machine key but wrong as a label: the exercise page showed "pectorals" and the editor offered a
 * list of Title Case names that the stored value did not match. The stored value and the label are
 * therefore separated here. Rows are seeded and displayed through [canonicalBodyPart] and
 * [canonicalTarget], which give every value its one display spelling, so a row can no longer be
 * outside the dropdown it is edited with.
 */
object ExerciseSchema {

    /**
     * The ten body parts hasaneyldrm/exercises-dataset uses, as its lower case keys.
     *
     * Note "waist" is the dataset's word for what the app calls Core, and "cardio" has no muscle
     * group of its own (it lands in Calisthenics). Both are deliberate: renaming them here would
     * stop the body map from matching the catalog.
     */
    private val BODY_PART_BY_KEY: Map<String, String> = linkedMapOf(
        "chest" to "Chest",
        "back" to "Back",
        "shoulders" to "Shoulders",
        "upper arms" to "Upper Arms",
        "lower arms" to "Lower Arms",
        "waist" to "Waist",
        "upper legs" to "Upper Legs",
        "lower legs" to "Lower Legs",
        "cardio" to "Cardio",
        "neck" to "Neck"
    )

    val DATASET_BODY_PARTS: Set<String> = BODY_PART_BY_KEY.keys

    /** The body part labels, in the order the editor dropdown shows them. */
    val BODY_PART_OPTIONS: List<String> = BODY_PART_BY_KEY.values.toList()

    /**
     * The dataset's target muscle vocabulary, spelled the way people write it.
     *
     * This is the list the exercise editor offers. It is also the set every seeded target is
     * resolved into by [canonicalTarget], which is what keeps "abs" and "Abdominals" from being two
     * different muscles in the same library.
     */
    val TARGET_MUSCLES: List<String> = listOf(
        "Pectorals", "Lats", "Upper Back", "Lower Back", "Trapezius", "Deltoids",
        "Rotator Cuff", "Biceps", "Triceps", "Forearms", "Abdominals", "Obliques",
        "Serratus Anterior", "Hip Flexors", "Adductors", "Abductors", "Glutes",
        "Hamstrings", "Quadriceps", "Calves", "Soleus", "Tibialis", "Ankles",
        "Neck", "Cardiovascular System", "Full Body"
    )

    /** The IronPulse muscle group chips, in the order the filter row shows them. */
    val MUSCLE_GROUP_CHIPS = MuscleCategory.ALL

    /**
     * Dataset targets that are a synonym of one of [TARGET_MUSCLES] rather than a spelling of it.
     *
     * The asset and the hand written IronPulse additions both use the short gym words ("abs",
     * "delts", "quads", "Back", "Core") while the editor uses the anatomy names. Resolving them
     * here means the seeder writes a value the dropdown can show, instead of a value it cannot.
     */
    private val TARGET_ALIASES: Map<String, String> = mapOf(
        "abs" to "Abdominals",
        "abdominals" to "Abdominals",
        "core" to "Abdominals",
        "waist" to "Abdominals",
        "pectorals" to "Pectorals",
        "pecs" to "Pectorals",
        "chest" to "Pectorals",
        "lats" to "Lats",
        "latissimus dorsi" to "Lats",
        "upper back" to "Upper Back",
        "back" to "Lats",
        "lower back" to "Lower Back",
        "spine" to "Lower Back",
        "spinal erectors" to "Lower Back",
        "traps" to "Trapezius",
        "trapezius" to "Trapezius",
        "delts" to "Deltoids",
        "deltoids" to "Deltoids",
        "shoulders" to "Deltoids",
        "rotator cuff" to "Rotator Cuff",
        "biceps" to "Biceps",
        "triceps" to "Triceps",
        "forearms" to "Forearms",
        "obliques" to "Obliques",
        "serratus anterior" to "Serratus Anterior",
        "hip flexors" to "Hip Flexors",
        "adductors" to "Adductors",
        "abductors" to "Abductors",
        "glutes" to "Glutes",
        "hamstrings" to "Hamstrings",
        "quads" to "Quadriceps",
        "quadriceps" to "Quadriceps",
        "legs" to "Quadriceps",
        "calves" to "Calves",
        "soleus" to "Soleus",
        "tibialis" to "Tibialis",
        "ankles" to "Ankles",
        "neck" to "Neck",
        "levator scapulae" to "Neck",
        "cardiovascular system" to "Cardiovascular System",
        "full body" to "Full Body"
    )

    /** Whether [raw] is one of the dataset's body part keys, ignoring case and surrounding space. */
    fun isKnownBodyPart(raw: String): Boolean = raw.trim().lowercase(Locale.ROOT) in DATASET_BODY_PARTS

    /**
     * The display spelling of a body part.
     *
     * A dataset row is stored in the same Title Case form the editor offers, so the two agree. An
     * unrecognised value is still title cased rather than left as a stray lower case word; it just
     * is not one of the ten known parts.
     */
    fun canonicalBodyPart(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return ""
        BODY_PART_BY_KEY[clean.lowercase(Locale.ROOT)]?.let { return it }
        return titleCase(clean)
    }

    /**
     * The display spelling of a target muscle.
     *
     * Known dataset synonyms are folded into [TARGET_MUSCLES]; anything already in that vocabulary
     * keeps its spelling, and an unknown value is title cased so at least the label is not lower
     * case. Seeding passes every target through this, so the stored library only contains values
     * the editor's dropdown can show.
     */
    fun canonicalTarget(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return ""
        TARGET_ALIASES[clean.lowercase(Locale.ROOT)]?.let { return it }
        TARGET_MUSCLES.firstOrNull { it.equals(clean, ignoreCase = true) }?.let { return it }
        return titleCase(clean)
    }

    /** Whether [raw] canonicalises to one of [TARGET_MUSCLES]. */
    fun isKnownTarget(raw: String): Boolean {
        val canonical = canonicalTarget(raw)
        return TARGET_MUSCLES.any { it.equals(canonical, ignoreCase = true) }
    }

    /**
     * Fallback body part for an AI created exercise whose `bodyPart` was missing or invented.
     *
     * The AI is asked to emit a dataset body part, but it does not always comply, and a wrong body
     * part would put the exercise on the wrong muscle on the body map. Deriving one from the
     * category guarantees the two always agree.
     */
    fun categoryToBodyPart(category: String): String = when (category) {
        MuscleCategory.CHEST -> "Chest"
        MuscleCategory.BACK -> "Back"
        MuscleCategory.SHOULDERS -> "Shoulders"
        MuscleCategory.ARMS -> "Upper Arms"
        MuscleCategory.CORE -> "Waist"
        MuscleCategory.LEGS -> "Upper Legs"
        MuscleCategory.CALISTHENICS -> "Cardio"
        else -> "Chest"
    }

    // ---- Display-only resource path -------------------------------------------------------
    //
    // Everything above is canonical/machine data: the stored Title Case values are what the
    // database, the AI parser, the seeder and the matching helpers speak, so they must never be
    // translated. The maps below resolve those *stored values* to display resources, giving a
    // screen a localized label without ever writing a localized value back into a row. Unknown
    // or free-text values simply fall back to the canonical value unchanged.

    private val BODY_PART_LABEL_RES: Map<String, Int> = mapOf(
        "chest" to R.string.exercise_body_part_chest,
        "back" to R.string.exercise_body_part_back,
        "shoulders" to R.string.exercise_body_part_shoulders,
        "upper arms" to R.string.exercise_body_part_upper_arms,
        "lower arms" to R.string.exercise_body_part_lower_arms,
        "waist" to R.string.exercise_body_part_waist,
        "upper legs" to R.string.exercise_body_part_upper_legs,
        "lower legs" to R.string.exercise_body_part_lower_legs,
        "cardio" to R.string.exercise_body_part_cardio,
        "neck" to R.string.exercise_body_part_neck
    )

    private val TARGET_LABEL_RES: Map<String, Int> = mapOf(
        "pectorals" to R.string.exercise_target_pectorals,
        "lats" to R.string.exercise_target_lats,
        "upper back" to R.string.exercise_target_upper_back,
        "lower back" to R.string.exercise_target_lower_back,
        "trapezius" to R.string.exercise_target_trapezius,
        "deltoids" to R.string.exercise_target_deltoids,
        "rotator cuff" to R.string.exercise_target_rotator_cuff,
        "biceps" to R.string.exercise_target_biceps,
        "triceps" to R.string.exercise_target_triceps,
        "forearms" to R.string.exercise_target_forearms,
        "abdominals" to R.string.exercise_target_abdominals,
        "obliques" to R.string.exercise_target_obliques,
        "serratus anterior" to R.string.exercise_target_serratus_anterior,
        "hip flexors" to R.string.exercise_target_hip_flexors,
        "adductors" to R.string.exercise_target_adductors,
        "abductors" to R.string.exercise_target_abductors,
        "glutes" to R.string.exercise_target_glutes,
        "hamstrings" to R.string.exercise_target_hamstrings,
        "quadriceps" to R.string.exercise_target_quadriceps,
        "calves" to R.string.exercise_target_calves,
        "soleus" to R.string.exercise_target_soleus,
        "tibialis" to R.string.exercise_target_tibialis,
        "ankles" to R.string.exercise_target_ankles,
        "neck" to R.string.exercise_target_neck,
        "cardiovascular system" to R.string.exercise_target_cardiovascular_system,
        "full body" to R.string.exercise_target_full_body
    )

    private val CATEGORY_LABEL_RES: Map<String, Int> = mapOf(
        "chest" to R.string.exercise_category_chest,
        "back" to R.string.exercise_category_back,
        "legs" to R.string.exercise_category_legs,
        "shoulders" to R.string.exercise_category_shoulders,
        "arms" to R.string.exercise_category_arms,
        "core" to R.string.exercise_category_core,
        "calisthenics" to R.string.exercise_category_calisthenics
    )

    /** Resource id for a localized body-part label, or null for a value outside the vocabulary. */
    fun bodyPartLabelResId(stored: String): Int? =
        BODY_PART_LABEL_RES[canonicalBodyPart(stored).lowercase(Locale.ROOT)]

    /** Localized label for a stored body part, falling back to the canonical value. */
    fun bodyPartLabel(context: Context, stored: String): String =
        bodyPartLabelResId(stored)?.let { context.getString(it) } ?: canonicalBodyPart(stored)

    /** Display labels aligned by index with [BODY_PART_OPTIONS] / [DATASET_BODY_PARTS]. */
    fun bodyPartLabels(context: Context): List<String> =
        BODY_PART_BY_KEY.keys.map { bodyPartLabel(context, it) }

    /** Resource id for a localized target label, or null for a value outside the vocabulary. */
    fun targetLabelResId(stored: String): Int? =
        TARGET_LABEL_RES[canonicalTarget(stored).lowercase(Locale.ROOT)]

    /** Localized label for a stored target, falling back to the canonical value. */
    fun targetLabel(context: Context, stored: String): String =
        targetLabelResId(stored)?.let { context.getString(it) } ?: canonicalTarget(stored)

    /** Display labels aligned by index with [TARGET_MUSCLES]. */
    fun targetLabels(context: Context): List<String> =
        TARGET_MUSCLES.map { targetLabel(context, it) }

    /** Resource id for a localized muscle-group chip label. */
    fun muscleCategoryLabelResId(category: String): Int? =
        CATEGORY_LABEL_RES[category.trim().lowercase(Locale.ROOT)]

    /** Localized label for a stored muscle category, falling back to the canonical value. */
    fun muscleCategoryLabel(context: Context, category: String): String =
        muscleCategoryLabelResId(category)?.let { context.getString(it) } ?: category

    /** Localized equivalents of [MUSCLE_GROUP_CHIPS] in the same order. */
    fun muscleGroupChips(context: Context): List<String> =
        MuscleCategory.ALL.map { muscleCategoryLabel(context, it) }

    private fun titleCase(value: String): String =
        value.split(' ').joinToString(" ") { word ->
            word.replaceFirstChar { char -> char.uppercaseChar() }
        }
}
