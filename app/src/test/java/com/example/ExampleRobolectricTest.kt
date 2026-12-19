package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineParser
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("IronPulse", appName)
  }

  @Test
  fun `test routine parser JSON round trip`() {
    val originalItems = listOf(
        RoutineExerciseItem(
            exerciseId = 101L,
            exerciseName = "Weighted Pull-up",
            exerciseType = ExerciseType.ADDED_WEIGHT,
            category = "Back",
            equipment = "Pull-up Bar",
            targetSets = 4,
            targetReps = 6,
            targetWeight = 10.0,
            prescription = "4 sets x 6 reps (+10kg)"
        ),
        RoutineExerciseItem(
            exerciseId = 102L,
            exerciseName = "Barbell Bench Press",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            category = "Chest",
            equipment = "Barbell",
            targetSets = 3,
            targetReps = 8,
            targetWeight = 80.0,
            prescription = "3 sets x 8 reps"
        )
    )

    val serialized = RoutineParser.serializeExercises(originalItems)
    val dummyDb = listOf(
        Exercise(id = 101L, name = "Weighted Pull-up", category = "Back", exerciseType = ExerciseType.ADDED_WEIGHT, description = "", equipment = "Pull-up Bar"),
        Exercise(id = 102L, name = "Barbell Bench Press", category = "Chest", exerciseType = ExerciseType.STANDARD_WEIGHT, description = "", equipment = "Barbell")
    )

    val parsed = RoutineParser.parseExercises(serialized, dummyDb)
    assertEquals(2, parsed.size)
    assertEquals(101L, parsed[0].exerciseId)
    assertEquals("Weighted Pull-up", parsed[0].exerciseName)
    assertEquals(4, parsed[0].targetSets)
    assertEquals(6, parsed[0].targetReps)
    assertEquals(102L, parsed[1].exerciseId)
    assertEquals("Barbell Bench Press", parsed[1].exerciseName)
    assertEquals(3, parsed[1].targetSets)
    assertEquals(8, parsed[1].targetReps)
  }

  @Test
  fun `test routine parser structured text from AI`() {
    val rawAiResponse = """
        ### Day 1: Upper Body Power
        EXERCISE: Barbell Bench Press | 4 sets x 8 reps
        EXERCISE: Weighted Dips | 3 sets x 6 reps
        EXERCISE: Cable Tricep Pushdown | 3 sets x 12 reps
    """.trimIndent()

    val dummyDb = listOf(
        Exercise(id = 1L, name = "Barbell Bench Press", category = "Chest", equipment = "Barbell", exerciseType = ExerciseType.STANDARD_WEIGHT, description = ""),
        Exercise(id = 2L, name = "Weighted Dips", category = "Chest", equipment = "Dip Bar", exerciseType = ExerciseType.ADDED_WEIGHT, description = ""),
        Exercise(id = 3L, name = "Cable Tricep Pushdown", category = "Arms", equipment = "Cable", exerciseType = ExerciseType.STANDARD_WEIGHT, description = "")
    )

    val parsed = RoutineParser.parseExercises(rawAiResponse, dummyDb)
    assertEquals(3, parsed.size)
    assertEquals("Barbell Bench Press", parsed[0].exerciseName)
    assertEquals(4, parsed[0].targetSets)
    assertEquals(8, parsed[0].targetReps)
    assertEquals("Weighted Dips", parsed[1].exerciseName)
    assertEquals(3, parsed[1].targetSets)
    assertEquals(6, parsed[1].targetReps)
    assertEquals("Cable Tricep Pushdown", parsed[2].exerciseName)
  }

  @Test
  fun `test extractJson cleans markdown code blocks`() {
    val fencedJson = """
        ```json
        {
          "is_gibberish": false,
          "routine_name": "Chest Blast",
          "exercises": []
        }
        ```
    """.trimIndent()
    val extracted = RoutineParser.extractJson(fencedJson)
    org.junit.Assert.assertTrue(extracted.startsWith("{"))
    org.junit.Assert.assertTrue(extracted.endsWith("}"))

    val json = org.json.JSONObject(extracted)
    assertEquals(false, json.getBoolean("is_gibberish"))
    assertEquals("Chest Blast", json.getString("routine_name"))
  }


  // 40-001: the former standard-library-only and JSON-literal tests were
  // deleted - they asserted test-local data and could never fail for a
  // production regression. Real parser behaviour is pinned by the tests
  // above/below and by RoutineParserFixTest.

  @Test
  fun `test exercise database deduplication and unique constraint prevents duplicates`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.db.AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val dao = db.exerciseDao()
    
    // Seed initial list
    val seed = listOf(
      com.example.data.model.Exercise(name = "Push-up", category = "Chest", exerciseType = com.example.data.model.ExerciseType.ADDED_WEIGHT, equipment = "Bodyweight"),
      com.example.data.model.Exercise(name = "Pull-up", category = "Back", exerciseType = com.example.data.model.ExerciseType.ADDED_WEIGHT, equipment = "Pull-up Bar"),
      com.example.data.model.Exercise(name = "Barbell Bench Press", category = "Chest", exerciseType = com.example.data.model.ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
    )
    dao.insertAll(seed)
    val initialCount = dao.getCount()
    assertEquals(3, initialCount)

    // Attempt to re-insert the entire list (should be ignored by unique constraint)
    dao.insertAll(seed)
    val countAfterReinsert = dao.getCount()
    assertEquals(3, countAfterReinsert)

    // Run deduplicateByName query
    dao.deduplicateByName()
    assertEquals(3, dao.getCount())

    db.close()
  }

  @Test
  fun `test cleanPrescription removes equipment but retains sets, reps, and loads`() {
    // Parenthesized equipment removed
    assertEquals("4 sets x 8 reps", RoutineParser.cleanPrescription("4 sets x 8 reps (Barbell)", "Barbell"))
    assertEquals("3 sets x 10 reps", RoutineParser.cleanPrescription("3 sets x 10 reps with dumbbells", "Dumbbell"))
    assertEquals("4x8 @ 80kg", RoutineParser.cleanPrescription("4x8 @ 80kg (Barbell)", "Barbell"))
    assertEquals("3 sets x 12 reps", RoutineParser.cleanPrescription("3 sets x 12 reps - Cable", "Cable"))
    assertEquals("4x6 @ +15kg", RoutineParser.cleanPrescription("4x6 @ +15kg (Dip Belt)", "Bar & Dip Belt"))
    assertEquals("3 sets x 30s", RoutineParser.cleanPrescription("3 sets x 30s", "Bodyweight"))
    // Pure equipment returns empty string to trigger fallback
    assertEquals("", RoutineParser.cleanPrescription("Barbell", "Barbell"))
    assertEquals("", RoutineParser.cleanPrescription("Dumbbells", "Dumbbells"))
  }

  @Test
  fun `test parseDays extracts clean prescriptions without equipment from unstructured text`() {
    val sampleExercises = listOf(
        com.example.data.model.Exercise(id = 1, name = "Barbell Bench Press", category = "Chest", exerciseType = com.example.data.model.ExerciseType.STANDARD_WEIGHT, equipment = "Barbell"),
        com.example.data.model.Exercise(id = 2, name = "Incline Dumbbell Press", category = "Chest", exerciseType = com.example.data.model.ExerciseType.STANDARD_WEIGHT, equipment = "Dumbbells"),
        com.example.data.model.Exercise(id = 3, name = "Weighted Pull-up", category = "Back", exerciseType = com.example.data.model.ExerciseType.ADDED_WEIGHT, equipment = "Bar & Dip Belt")
    )
    val text = """
        1. Bench Press (Barbell) (4x8)
        2. Incline Dumbbell Press - 3 sets x 10 reps
        3. Pull-up (Weighted) = 4 sets x 6 reps @ +10kg
    """.trimIndent()

    val parsedDays = RoutineParser.parseDays(text, sampleExercises)
    assertEquals(1, parsedDays.size)
    val exercises = parsedDays.first().exercises
    assertEquals(3, exercises.size)

    // The prescription is always reduced to "<sets> sets x <reps> reps" and nothing else.
    //
    // A tag that carries the load as well ("4 sets x 6 reps @ +10kg") is too wide for the pill it
    // is shown in and wraps onto its own line, and the load is the athlete's to set, not the
    // program's. The load is kept in the structured fields, not in the text.
    assertEquals("4 sets x 8 reps", exercises[0].prescription)
    org.junit.Assert.assertFalse(exercises[0].prescription.contains("Barbell", ignoreCase = true))

    assertEquals("3 sets x 10 reps", exercises[1].prescription)
    org.junit.Assert.assertFalse(exercises[1].prescription.contains("Dumbbell", ignoreCase = true))

    assertEquals("4 sets x 6 reps", exercises[2].prescription)
    org.junit.Assert.assertFalse(exercises[2].prescription.contains("Weighted", ignoreCase = true))
  }
}
