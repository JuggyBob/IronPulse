package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.UserDataBackupManager
import com.example.data.backup.cloud.CloudBackupErrorCode
import com.example.data.backup.cloud.CloudBackupOutcome
import com.example.data.backup.cloud.CloudBackupPermissions
import com.example.data.backup.cloud.CloudBackupPreferences
import com.example.data.backup.cloud.CloudBackupReason
import com.example.data.backup.cloud.CloudBackupRunner
import com.example.data.db.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * F6a additions for 19-012: CloudBackupRunner refusal paths that need no SAF
 * provider, CloudBackupPreferences state transitions, and persisted-permission
 * checks. Worker/scheduler need the WorkManager test harness and real
 * providers; those are specified as blocked in the cluster result.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CloudBackupFixTest {

    private lateinit var context: Context
    private lateinit var prefs: CloudBackupPreferences

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("ironpulse_cloud_backup", Context.MODE_PRIVATE)
            .edit().clear().commit()
        prefs = CloudBackupPreferences(context)
    }

    private fun runnerWithManager(runBlock: suspend (CloudBackupRunner) -> Unit) = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val manager = UserDataBackupManager(context, db)
            runBlock(CloudBackupRunner(context, manager, prefs))
        } finally {
            db.close()
        }
    }

    @Test
    fun runnerRefusesManualRunWhenNoFolderConfigured() {
        var outcome: CloudBackupOutcome? = null
        runnerWithManager { runner ->
            outcome = runner.run(CloudBackupReason.MANUAL)
        }
        val failed = outcome as? CloudBackupOutcome.Failed
        assertTrue("unconfigured run must fail, was " + outcome, failed != null)
        assertEquals(CloudBackupErrorCode.NOT_CONFIGURED, failed!!.code)
        assertFalse(failed.retryable)
    }

    @Test
    fun runnerRefusesAutomaticRunWhenNoFolderConfigured() {
        var outcome: CloudBackupOutcome? = null
        runnerWithManager { runner ->
            outcome = runner.run(CloudBackupReason.AUTO)
        }
        val failed = outcome as? CloudBackupOutcome.Failed
        assertTrue(failed != null)
        assertEquals(CloudBackupErrorCode.NOT_CONFIGURED, failed!!.code)
    }

    @Test
    fun findLatestBackupOnUnknownTreeReturnsNull() {
        var latest: com.example.data.backup.cloud.CloudBackupFile? = null
        var ran = false
        runnerWithManager { runner ->
            latest = runner.findLatestBackup(
                Uri.parse("content://com.example.nonexistent/tree/primary%3ADownload")
            )
            ran = true
        }
        assertTrue(ran)
        assertNull(latest)
    }

    @Test
    fun preferencesFolderLifecycleResetsStatusForNewDestination() {
        val first = Uri.parse("content://provider.tree/folder/one")
        val second = Uri.parse("content://provider.tree/folder/two")

        assertTrue(prefs.saveFolder(first, "One", "provider.authority"))
        assertEquals(first, prefs.folderUri())
        assertTrue(prefs.recordSuccess(123456L, "IronPulse_Cloud_Backup_a.ironpulse"))
        assertTrue(prefs.recordFailure(123999L, "network down"))
        assertEquals(123999L, prefs.config.value.lastFailureEpochMillis)

        // A new destination must not inherit the old folder's success or failure.
        assertTrue(prefs.saveFolder(second, "Two", "provider.authority"))
        assertEquals(second, prefs.folderUri())
        assertEquals(0L, prefs.config.value.lastSuccessEpochMillis)
        assertEquals(0L, prefs.config.value.lastFailureEpochMillis)

        assertTrue(prefs.setAutoEnabled(true))
        assertTrue(prefs.config.value.autoBackupEnabled)

        assertTrue(prefs.clearFolder())
        assertNull(prefs.folderUri())
        assertFalse(prefs.config.value.autoBackupEnabled)
        assertEquals(0L, prefs.config.value.lastSuccessEpochMillis)
    }

    @Test
    fun persistedWritePermissionRoundTrips() {
        val tree = Uri.parse(
            "content://com.android.externalstorage.documents/tree/primary%3ADownload%2FIronPulse"
        )
        assertFalse(CloudBackupPermissions.hasPersistedWrite(context, tree))
        CloudBackupPermissions.takePersistableWrite(context, tree)
        assertTrue(CloudBackupPermissions.hasPersistedWrite(context, tree))
        CloudBackupPermissions.release(context, tree)
        assertFalse(CloudBackupPermissions.hasPersistedWrite(context, tree))
    }
}
