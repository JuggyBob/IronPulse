package com.example

import com.example.data.api.ReleaseApi
import com.example.data.model.AppVersion
import com.example.data.model.GithubRelease
import com.example.data.model.ReleaseAsset
import com.example.data.model.UpdateVerification
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * F6a additions for 21-021: update download URL gate, redirect revalidation
 * (official-to-CDN allowed, official-to-evil refused), download cancellation,
 * version equality in the install gate, and fail-closed asset selection.
 * Interceptors answer in-process: no network is touched.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateReleaseFixTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val officialUrl =
        "https://github.com/JuggyBob/IronPulse/releases/download/v2.0.1/IronPulse2.0.1-release.apk"

    private fun asset(url: String = officialUrl) = ReleaseAsset(
        name = "IronPulse2.0.1-release.apk", downloadUrl = url, size = 4L
    )

    private fun redirectResponse(request: okhttp3.Request, location: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(302)
            .message("Redirect")
            .header("Location", location)
            .body("".toResponseBody())
            .build()

    private fun okResponse(request: okhttp3.Request, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody())
            .build()

    @Test
    fun officialAssetUrlAcceptsOnlyOwnReleaseDownloads() {
        val api = ReleaseApi()
        assertTrue(api.isOfficialAssetUrl(officialUrl))
        assertFalse(api.isOfficialAssetUrl("http://github.com/JuggyBob/IronPulse/releases/download/v1/app.apk"))
        assertFalse(api.isOfficialAssetUrl("https://github.com/JuggyBob/OtherRepo/releases/download/v1/app.apk"))
        assertFalse(api.isOfficialAssetUrl("https://github.com/JuggyBob/IronPulse/releases/tag/v1"))
        assertFalse(api.isOfficialAssetUrl("https://github.com/JuggyBob/IronPulse/releases/download"))
        assertFalse(api.isOfficialAssetUrl("https://evil.example.com/JuggyBob/IronPulse/releases/download/v1/app.apk"))
        assertFalse(api.isOfficialAssetUrl("not a url"))
    }

    @Test
    fun redirectToUnofficialHostIsRefusedAndWritesNothing() = runBlocking {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                redirectResponse(chain.request(), "https://evil.example.com/steal.apk")
            }
            .build()
        val api = ReleaseApi(httpClient = client)
        val destination = File(temp.newFolder(), "app.apk")

        val result = api.downloadAsset(asset(), destination)

        assertTrue(result.isFailure)
        assertTrue(
            "redirect refusal must be explained: " + result.exceptionOrNull()?.message,
            result.exceptionOrNull()?.message?.contains("not the official release") == true
        )
        assertFalse(destination.exists())
    }

    @Test
    fun redirectToGithubCdnIsFollowedToCompletion() = runBlocking {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                if (request.url.host == "github.com") {
                    redirectResponse(
                        request,
                        "https://objects.githubusercontent.com/release-asset/app.apk"
                    )
                } else {
                    okResponse(request, "apk!")
                }
            }
            .build()
        val api = ReleaseApi(httpClient = client)
        val destination = File(temp.newFolder(), "app.apk")

        val result = api.downloadAsset(asset(), destination)

        assertTrue("cdn download must succeed: " + result.exceptionOrNull(), result.isSuccess)
        assertEquals("apk!", destination.readText())
    }

    @Test
    fun nonOfficialAssetUrlIsRefusedBeforeAnyRequest() = runBlocking {
        var hits = 0
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                hits++
                okResponse(chain.request(), "nope")
            }
            .build()
        val api = ReleaseApi(httpClient = client)
        val destination = File(temp.newFolder(), "app.apk")

        val result = api.downloadAsset(
            asset(url = "https://evil.example.com/app.apk"), destination
        )

        assertTrue(result.isFailure)
        assertEquals(0, hits)
        assertFalse(destination.exists())
    }

    @Test
    fun cancellingADownloadStopsItAndLeavesNoFile() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                entered.countDown()
                release.await(15, TimeUnit.SECONDS)
                okResponse(chain.request(), "late bytes")
            }
            .build()
        val api = ReleaseApi(httpClient = client)
        val folder = temp.newFolder()
        val destination = File(folder, "app.apk")

        var cancelled = false
        runBlocking {
            val job = CoroutineScope(Dispatchers.IO).async {
                api.downloadAsset(asset(), destination)
            }
            assertTrue("download must reach the transport", entered.await(15, TimeUnit.SECONDS))
            job.cancel()
            release.countDown()
            try {
                withTimeout(15_000L) { job.await() }
            } catch (e: CancellationException) {
                cancelled = true
            }
        }
        assertTrue("cancellation must propagate", cancelled)
        assertFalse(destination.exists())
        assertTrue(
            "no partial download may survive cancellation",
            folder.listFiles().isNullOrEmpty()
        )
    }

    @Test
    fun downloadVersionGateIgnoresBuildMetadata() {
        // 2.0.1+build.9 is the same version as 2.0.1: build metadata after '+'
        // must not block a genuine update or pass off a different version.
        assertNull(
            UpdateVerification.problem(
                expectedDigest = null, actualDigest = null, packageProblem = null,
                downloadedVersion = "2.0.1+build.9",
                expectedVersion = AppVersion.parse("2.0.1"),
                installedVersion = AppVersion.parse("2.0.0")
            )
        )
        val wrong = UpdateVerification.problem(
            expectedDigest = null, actualDigest = null, packageProblem = null,
            downloadedVersion = "2.0.0",
            expectedVersion = AppVersion.parse("2.0.1"),
            installedVersion = AppVersion.parse("1.0.0")
        )
        assertNotNull(wrong)
        assertTrue(wrong!!.contains("not version 2.0.1"))
    }

    @Test
    fun downloadVersionGateFailsClosedOnUnreadableOrNotNewer() {
        val unreadable = UpdateVerification.problem(
            expectedDigest = null, actualDigest = null, packageProblem = null,
            downloadedVersion = null,
            expectedVersion = AppVersion.parse("2.0.1"),
            installedVersion = AppVersion.parse("1.0.0")
        )
        assertTrue(unreadable!!.contains("could not be read"))

        val notNewer = UpdateVerification.problem(
            expectedDigest = null, actualDigest = null, packageProblem = null,
            downloadedVersion = "2.0.1",
            expectedVersion = AppVersion.parse("2.0.1"),
            installedVersion = AppVersion.parse("2.0.1")
        )
        assertTrue(notNewer!!.contains("not newer"))
    }

    @Test
    fun blankExpectedDigestFailsClosed() {
        val problem = UpdateVerification.problem(
            expectedDigest = "", actualDigest = "abc123", packageProblem = null
        )
        assertNotNull("an empty published digest must never silently pass", problem)
    }

    @Test
    fun installableApkIgnoresDebugAndWrongVersions() {
        val release = GithubRelease(
            name = "IronPulse 2.0.1", tagName = "v2.0.1",
            version = AppVersion.parse("2.0.1"), body = "",
            publishedAt = null, htmlUrl = "https://github.com/JuggyBob/IronPulse/releases/tag/v2.0.1",
            assets = listOf(
                ReleaseAsset(name = "IronPulse2.0.1-debug.apk", downloadUrl = officialUrl),
                ReleaseAsset(name = "IronPulse2.0.1-release.apk", downloadUrl = officialUrl)
            )
        )
        assertEquals("IronPulse2.0.1-release.apk", release.installableApk()?.name)

        val wrongOnly = release.copy(
            assets = listOf(
                ReleaseAsset(name = "IronPulse9.9.9-release.apk", downloadUrl = officialUrl)
            )
        )
        assertNull("a wrong-version asset must fail closed", wrongOnly.installableApk())
    }
}
