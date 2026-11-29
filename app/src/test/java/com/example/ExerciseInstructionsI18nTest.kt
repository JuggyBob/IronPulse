package com.example

import com.example.data.model.ExerciseInstructions
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Instruction prose is no longer English-only: translated catalogs use CJK sentence terminators
 * that are not followed by a space, and can follow an English sentence directly. These tests keep
 * the original English behaviour while pinning the non-Latin splits.
 */
class ExerciseInstructionsI18nTest {

    @Test
    fun `English regression keeps order and protects decimals and abbreviations`() {
        val text = "Set the bench to 30.5 degrees. Use a light weight, e.g. 10 kg, on the first set. " +
            "Then add weight as needed!"
        assertEquals(
            listOf(
                "Set the bench to 30.5 degrees.",
                "Use a light weight, e.g. 10 kg, on the first set.",
                "Then add weight as needed!"
            ),
            ExerciseInstructions.steps(text)
        )
    }

    @Test
    fun `Japanese ideographic full stop splits a run-on paragraph`() {
        assertEquals(
            listOf("背中をまっすぐにします。", "膝を少し曲げます。", "ゆっくり立ち上がります。"),
            ExerciseInstructions.steps("背中をまっすぐにします。膝を少し曲げます。ゆっくり立ち上がります。")
        )
    }

    @Test
    fun `Japanese full width question and exclamation marks also end a step`() {
        assertEquals(
            listOf("準備できましたか？", "始めましょう！", "最後まで続けます。"),
            ExerciseInstructions.steps("準備できましたか？始めましょう！最後まで続けます。")
        )
    }

    @Test
    fun `Chinese full stop splits a run-on paragraph`() {
        assertEquals(
            listOf("双脚与肩同宽。", "收紧核心。", "缓慢下蹲。"),
            ExerciseInstructions.steps("双脚与肩同宽。收紧核心。缓慢下蹲。")
        )
    }

    @Test
    fun `English punctuation followed by CJK prose splits too`() {
        assertEquals(
            listOf("Grip the bar.", "背中をまっすぐ！", "Next rep.", "收紧核心。"),
            ExerciseInstructions.steps("Grip the bar. 背中をまっすぐ！Next rep. 收紧核心。")
        )
    }

    @Test
    fun `author line breaks, bullets and mixed scripts keep their order`() {
        assertEquals(
            listOf("Lie on the bench。", "Keep your back flat。", "Press up！", "Lower slowly。"),
            ExerciseInstructions.steps("1. Lie on the bench。Keep your back flat。\n2. Press up！Lower slowly。")
        )
    }

    @Test
    fun `empty fragments and ideographic spaces do not create empty steps`() {
        assertEquals(emptyList<String>(), ExerciseInstructions.steps(""))
        assertEquals(emptyList<String>(), ExerciseInstructions.steps("   \n  "))
        assertEquals(
            listOf("立ち上がります。", "次に進みます。"),
            ExerciseInstructions.steps("立ち上がります。　次に進みます。")
        )
    }

    @Test
    fun `decimals and abbreviations are not split in mixed script prose`() {
        val text = "角度は 30.5 度、e.g. 10 kg から始めます。"
        assertEquals(listOf(text), ExerciseInstructions.steps(text))
    }

    @Test
    fun `every protected abbreviation keeps its period inside the step`() {
        assertEquals(
            listOf(
                "Use a light weight, e.g. 10 kg.",
                "Add 5 kg vs. the last set.",
                "Rest approx. 60 s.",
                "Do 10 reps, etc. Then stop.",
                "No. 1 starts now.",
                "Finish."
            ),
            ExerciseInstructions.steps(
                "Use a light weight, e.g. 10 kg. Add 5 kg vs. the last set. Rest approx. 60 s. " +
                    "Do 10 reps, etc. Then stop. No. 1 starts now. Finish."
            )
        )
    }
}
