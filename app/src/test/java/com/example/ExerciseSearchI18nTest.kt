package com.example

import com.example.data.model.Exercise
import com.example.data.model.ExerciseSearch
import com.example.data.model.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Search keys are Unicode-folded so a typed accent (or the lack of one) does not hide an exercise,
 * and CJK names remain searchable by substring / character bigrams. The exercise objects themselves
 * are never rewritten: ranking only reads their canonical names, ids and metadata.
 */
class ExerciseSearchI18nTest {

    private fun ex(name: String, category: String = "Chest", equipment: String = "Bodyweight") =
        Exercise(
            id = name.hashCode().toLong(),
            name = name,
            category = category,
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            equipment = equipment
        )

    @Test
    fun `English regression ranking is unchanged`() {
        val catalog = listOf(
            ex("Archer Push Ups"),
            ex("Push Ups"),
            ex("Weighted Push Ups"),
            ex("Bench Press", category = "Chest", equipment = "Barbell")
        )
        val names = ExerciseSearch.rank(catalog, "push ups").map { it.name }
        assertEquals("Push Ups", names.first())
        assertTrue(names.contains("Archer Push Ups"))
        assertTrue(names.contains("Weighted Push Ups"))
    }

    @Test
    fun `German French and Spanish diacritics fold to base letters`() {
        val catalog = listOf(
            ex("Kniebeuge", category = "Legs"),
            ex("Développé couché", category = "Chest"),
            ex("Sentadilla", category = "Legs")
        )
        assertEquals("kniebeuge", ExerciseSearch.normalize("Kniebeuge"))
        assertEquals("developpe couche", ExerciseSearch.normalize("développé couché"))
        assertEquals("sentadilla", ExerciseSearch.normalize("Sentadilla"))
        assertEquals("developpe couche", ExerciseSearch.normalize("DEVELOPPÉ COUCHÉ"))

        assertEquals("Kniebeuge", ExerciseSearch.rank(catalog, "kniebeuge").first().name)
        assertEquals("Développé couché", ExerciseSearch.rank(catalog, "developpe couche").first().name)
        assertEquals("Sentadilla", ExerciseSearch.rank(catalog, "sentadilla").first().name)
    }

    @Test
    fun `an accent can be typed or omitted on either side`() {
        val catalog = listOf(ex("Développé couché"), ex("Push Ups"))
        assertEquals("Développé couché", ExerciseSearch.rank(catalog, "developpe").first().name)
        assertEquals("Développé couché", ExerciseSearch.rank(catalog, "développé").first().name)
    }

    @Test
    fun `decomposed accents normalize the same as precomposed ones`() {
        assertEquals(
            ExerciseSearch.normalize("développé"),
            ExerciseSearch.normalize("de\u0301veloppe\u0301")
        )
    }

    @Test
    fun `Chinese substring query returns the matches`() {
        val catalog = listOf(ex("杠铃深蹲"), ex("深蹲"), ex("跳跃"), ex("Bench Press"))
        val names = ExerciseSearch.rank(catalog, "深蹲").map { it.name }
        assertEquals("深蹲", names.first())
        assertTrue(names.contains("杠铃深蹲"))
        assertTrue(!names.contains("跳跃"))
    }

    @Test
    fun `Japanese kana and kanji queries return the matches`() {
        val catalog = listOf(ex("スクワット"), ex("ベンチプレス"), ex("腕立て伏せ"), ex("Bench Press"))
        assertEquals("スクワット", ExerciseSearch.rank(catalog, "スクワット").first().name)
        assertEquals("腕立て伏せ", ExerciseSearch.rank(catalog, "腕立て").first().name)
    }

    @Test
    fun `short CJK queries still take part in bigram matching`() {
        val catalog = listOf(ex("深蹲跳"), ex("跳跃"), ex("卧推"))
        val names = ExerciseSearch.rank(catalog, "深蹲").map { it.name }
        assertTrue(names.contains("深蹲跳"))
        assertTrue(!names.contains("卧推"))
    }

    @Test
    fun `full width Latin letters and spaces fold to ASCII`() {
        assertEquals("push up", ExerciseSearch.normalize("ＰＵＳＨ　ＵＰ"))
        assertEquals(
            "Push Up",
            ExerciseSearch.rank(listOf(ex("Push Up"), ex("Bench Press")), "ＰＵＳＨ　ＵＰ").first().name
        )
    }

    @Test
    fun `empty strings and punctuation only queries are safe`() {
        val catalog = listOf(ex("Push Ups"), ex("Bench Press"))
        assertEquals(catalog, ExerciseSearch.rank(catalog, ""))
        assertEquals("", ExerciseSearch.normalize(""))
        assertEquals("", ExerciseSearch.normalize("!!! ---"))
        assertEquals("中文", ExerciseSearch.normalize("!!! --- 中文?"))
        // A punctuation-only query normalizes to blank, and blank means "caller decides the order"
        assertEquals(catalog, ExerciseSearch.rank(catalog, "!!! ---"))
    }

    @Test
    fun `ranking leaves canonical names and stable identifiers untouched`() {
        val original = ex("Développé couché", category = "Chest")
        val result = ExerciseSearch.rank(listOf(original, ex("Push Ups")), "developpe")
        assertTrue(result.contains(original))
        assertEquals(original.id, result.first { it.name == original.name }.id)
    }
}
