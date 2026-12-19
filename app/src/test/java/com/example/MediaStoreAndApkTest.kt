package com.example

import android.content.Context
import android.content.pm.Signature
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.util.ApkInstaller
import com.example.util.MediaStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File

/**
 * F5/F6 additions for 36-010 and 40-005: MediaStore extension and copy
 * behaviour through the real content resolver shadow, and ApkInstaller
 * updateFile name sanitisation against hostile release metadata.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MediaStoreAndApkTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun extensionForMapsPickerMimeTypes() {
        assertEquals("bin", MediaStore.extensionFor(null))
        assertEquals("mp4", MediaStore.extensionFor("video/mp4"))
        assertEquals("mp4", MediaStore.extensionFor("video/quicktime"))
        assertEquals("gif", MediaStore.extensionFor("image/gif"))
        assertEquals("png", MediaStore.extensionFor("image/png"))
        assertEquals("webp", MediaStore.extensionFor("image/webp"))
        assertEquals("jpg", MediaStore.extensionFor("image/jpeg"))
        assertEquals("jpg", MediaStore.extensionFor("application/octet-stream"))
    }

    @Test
    fun copyStoresPickedBytesUnderTheOwnedPath() {
        val uri = Uri.parse("content://test.media/pick/1")
        shadowOf(context.contentResolver).registerInputStream(
            uri, ByteArrayInputStream("picked-bytes".toByteArray())
        )
        val target = File(temp.newFolder(), "nested/avatar.png")
        val stored = MediaStore.copy(context, target, uri, "image/png")
        assertEquals(target.absolutePath, stored)
        assertEquals("picked-bytes", target.readText())
        assertFalse("staging file must be moved, not left behind", File(target.parentFile, "avatar.png.part").exists())
    }

    @Test
    fun copyRefusesEmptyStreamAndKeepsTargetAbsent() {
        val uri = Uri.parse("content://test.media/pick/empty")
        shadowOf(context.contentResolver).registerInputStream(
            uri, ByteArrayInputStream(ByteArray(0))
        )
        val target = File(temp.newFolder(), "avatar.png")
        assertNull(MediaStore.copy(context, target, uri, "image/png"))
        assertFalse(target.exists())
    }

    @Test
    fun copyRefusesUnreadableUri() {
        val uri = Uri.parse("content://test.media/pick/missing")
        val target = File(temp.newFolder(), "avatar.png")
        val stored = MediaStore.copy(context, target, uri, "image/png")
        assertNull(stored)
        assertFalse(target.exists())
    }

    @Test
    fun updateFileStripsTraversalAndUnsafeCharacters() {
        val updatesDir = File(context.filesDir, "updates").canonicalFile

        val traversal = ApkInstaller.updateFile(context, "../../evil.apk")
        assertEquals("evil.apk", traversal.name)
        assertEquals(updatesDir, traversal.canonicalFile.parentFile)

        val backslash = ApkInstaller.updateFile(context, "..\\evil.apk")
        assertEquals("evil.apk", backslash.name)

        val absolute = ApkInstaller.updateFile(context, "/sdcard/Download/IronPulse.apk")
        assertEquals("IronPulse.apk", absolute.name)
        assertEquals(updatesDir, absolute.canonicalFile.parentFile)

        val unsafe = ApkInstaller.updateFile(context, "my app!.apk")
        assertEquals("my_app_.apk", unsafe.name)

        val blank = ApkInstaller.updateFile(context, "")
        assertEquals("update.apk", blank.name)

        val dotsOnly = ApkInstaller.updateFile(context, "...")
        assertEquals("update.apk", dotsOnly.name)
    }

    @Test
    fun updateFileCapsOverlongNames() {
        val longName = "a".repeat(200) + ".apk"
        val file = ApkInstaller.updateFile(context, longName)
        assertTrue("name must be capped, was " + file.name.length, file.name.length <= 120)
        assertEquals(File(context.filesDir, "updates").canonicalFile, file.canonicalFile.parentFile)
    }

    @Test
    fun signatureDigestsDeduplicateAndFormatAsLowercaseHex() {
        assertTrue(ApkInstaller.signatureDigests(emptyList()).isEmpty())

        val signature = Signature(byteArrayOf(0x0A, 0xFF.toByte(), 0x00, 0x7B))
        val digests = ApkInstaller.signatureDigests(listOf(signature, signature))
        assertEquals(1, digests.size)
        val digest = digests.single()
        assertEquals("0aff007b", digest)
        assertTrue(digest.matches(Regex("[0-9a-f]+")))
    }
}
