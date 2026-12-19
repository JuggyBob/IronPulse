/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.UserDataBackupManager
import com.example.data.db.AppDatabase
import com.example.data.backup.DataTransferState
import com.example.data.repository.FitnessRepository
import com.example.ui.viewmodel.DataTransferController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * 05-013 + 05-012: a throwing onImportSettled callback must not flip a committed
 * restore to failure; widgets/completion still run and the state lands on Success.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataTransferControllerTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    @Test
    fun settleCallbackFailureDoesNotFailCommittedImport() = runBlocking {
        val repository = FitnessRepository(
            exerciseDao = db.exerciseDao(),
            workoutDao = db.workoutDao(),
            userProfileDao = db.userProfileDao(),
            savedRoutineDao = db.savedRoutineDao(),
            scheduleDao = db.scheduleDao(),
            bodyWeightDao = db.bodyWeightDao(),
            chatDao = db.chatDao(),
            geminiSummaryDao = db.geminiSummaryDao()
        )
        val manager = UserDataBackupManager(context = context, db = db)
        val archive = File.createTempFile("dt-test-backup", ".ironpulse", context.cacheDir)
        manager.exportToFile(archive)

        var widgetsChanged = false
        var importCompleted = false
        val controller = DataTransferController(
            application = context.applicationContext as Application,
            backupManager = manager,
            scope = scope,
            onBeforeImportApply = {},
            onImportSettled = { throw RuntimeException("settle boom") },
            onImportCompleted = { importCompleted = true },
            onWidgetsChanged = { widgetsChanged = true }
        )

        val uri = Uri.parse("content://test/backup.ironpulse")
        shadowOf(context.contentResolver).registerInputStream(uri, archive.inputStream())
        controller.inspectUserDataImport(uri)
        withTimeout(30_000) {
            controller.dataTransferState.first { it is DataTransferState.ReadyToImport }
        }

        controller.confirmUserDataImport()
        val success = withTimeout(30_000) {
            var terminal: DataTransferState? = null
            while (terminal == null) {
                // Confirm hopscotches onto the Android main dispatcher, which Robolectric
                // only pumps on idle().
                shadowOf(android.os.Looper.getMainLooper()).idle()
                val current = controller.dataTransferState.value
                if (current is DataTransferState.Success || current is DataTransferState.Error) {
                    terminal = current
                } else {
                    kotlinx.coroutines.delay(25)
                }
            }
            terminal!!
        }
        assertTrue(
            "settle failure must not flip a committed import to Error, was $success",
            success is DataTransferState.Success
        )
        assertTrue(widgetsChanged)
        assertTrue(importCompleted)
        assertTrue(archive.delete())
    }
}
