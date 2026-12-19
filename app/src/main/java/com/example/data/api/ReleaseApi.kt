package com.example.data.api

import android.util.Log
import com.example.data.model.AppVersion
import com.example.data.model.GithubRelease
import com.example.data.model.ReleaseAsset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Reads the official releases of the IronPulse repository on GitHub.
 *
 * The repository this app is released from is the one it is built for, so the updater and the
 * release page always talk about the same releases. The owner and the name are constants here
 * rather than something a user can point somewhere else: an update that comes from anywhere but
 * the official repository is not an update, it is an invitation to install something else.
 *
 * Nothing is authenticated. The releases of a public repository are public, and the API serves
 * them to an unauthenticated request. No token is embedded in the app, and none is ever read from
 * the device.
 */
class ReleaseApi(
    private val owner: String = DEFAULT_OWNER,
    private val repository: String = DEFAULT_REPOSITORY,
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    /**
     * The latest published stable release.
     *
     * @return the release, or a failure with a message that can be shown to the athlete.
     */
    suspend fun fetchLatestRelease(): Result<GithubRelease> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                // The release metadata of a public repository is public, and the request is
                // anonymous on purpose: no token is built into the app, and none is read from the
                // device. The connection is TLS, and the answer is only ever used to find out which
                // version exists and where its own file is.
                //
                // lgtm[java/android/missing-certificate-pinning]
                .url(latestReleaseUrl())
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                // The API asks for a user agent, and it answers an anonymous request more
                // reliably with one.
                .header("User-Agent", USER_AGENT)
                .build()

            // The release metadata of a public repository is public, and the request is
            // anonymous on purpose: no token is built into the app, and none is read from the
            // device. The connection is TLS, and the answer is only ever used to find out which
            // version exists and where its own file is.
            executeValidated(request) { it.scheme == "https" && it.host == "api.github.com" }
                .use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val reason = when (response.code) {
                        403, 429 -> "GitHub is rate limiting the request. Try again in a little while."
                        404 -> "The release could not be found."
                        else -> "GitHub answered with ${response.code}."
                    }
                    return@withContext Result.failure(ReleaseApiException(reason, response.code))
                }

                val release = parseRelease(body)
                    ?: return@withContext Result.failure(
                        ReleaseApiException("GitHub sent an answer the app could not read.", response.code)
                    )
                Result.success(release)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ReleaseApiException) {
            Result.failure(e)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Could not read the latest release", e)
            Result.failure(ReleaseApiException("Could not reach GitHub. Check your connection.", null))
        }
    }

    /**
     * Whether a url is the official download of an asset of this repository.
     *
     * The url comes out of an API answer, so it is not trusted on its own. It has to be an https
     * url on this repository's own release download path, which is the only place an update may
     * come from. A release description is text and is never read as a link.
     */
    fun isOfficialAssetUrl(url: String): Boolean {
        val uri = try {
            URI(url)
        } catch (e: Exception) {
            return false
        }
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (!"github.com".equals(uri.host, ignoreCase = true)) return false
        val segments = uri.path?.split('/')?.filter { it.isNotEmpty() } ?: return false
        // Only this repository's own release-download path: a bare /releases/ prefix would also
        // admit tag/expanded-assets pages that merely share the prefix.
        return segments.size >= 5 &&
            segments[0].equals(owner, ignoreCase = true) &&
            segments[1].equals(repository, ignoreCase = true) &&
            segments[2] == "releases" &&
            segments[3] == "download"
    }

    /**
     * Whether [url] is on a GitHub release-asset CDN host. Real asset downloads redirect from
     * github.com to one of these signed hosts, so following the redirect is required -- but only
     * to these hosts over https, never to an arbitrary Location.
     */
    private fun isAllowedAssetCdnUrl(url: String): Boolean {
        val uri = try {
            URI(url)
        } catch (e: Exception) {
            return false
        }
        return "https".equals(uri.scheme, ignoreCase = true) &&
            ASSET_CDN_HOSTS.contains(uri.host?.lowercase(java.util.Locale.ROOT))
    }

    private fun isAllowedDownloadUrl(url: String): Boolean =
        isOfficialAssetUrl(url) || isAllowedAssetCdnUrl(url)

    /**
     * Executes [initial] without OkHttp's automatic redirect following, revalidating every
     * redirect target with [accept] before following it. The OkHttp call is cancelled when the
     * calling coroutine is cancelled, so dismissal actually stops the blocking request.
     */
    private suspend fun executeValidated(initial: Request, accept: (HttpUrl) -> Boolean): okhttp3.Response {
        val client = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        var request = initial
        var redirects = 0
        while (true) {
            val call = client.newCall(request)
            currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause is CancellationException) call.cancel()
            }
            val response = call.execute()
            if (response.code !in REDIRECT_CODES) return response
            val resolved = response.header("Location")?.let { request.url.resolve(it) }
            runCatching { response.close() }
            if (resolved == null || redirects >= MAX_REDIRECTS || !accept(resolved)) {
                throw ReleaseApiException(
                    "The link redirected somewhere that is not the official release, so it was not used.",
                    null
                )
            }
            redirects++
            request = request.newBuilder().url(resolved).build()
        }
    }

    /**
     * Downloads a release asset into the app's own storage.
     *
     * The file is written to a temporary name and only moved into place once it is complete, so an
     * interrupted download can never be mistaken for a finished one.
     *
     * @param onProgress how much has been read and how much there is in total, when GitHub says.
     */
    suspend fun downloadAsset(
        asset: ReleaseAsset,
        destination: File,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        // Unique per attempt: a cancelled download still writing must never share (and truncate
        // or delete) the part file of the retry that superseded it.
        val temporary = File(
            destination.parentFile,
            destination.name + "." + UUID.randomUUID().toString() + ".part"
        )
        try {
            if (!isOfficialAssetUrl(asset.downloadUrl)) {
                return@withContext Result.failure(
                    ReleaseApiException("The download link is not the official release, so it was not used.", null)
                )
            }

            val request = Request.Builder()
                .url(asset.downloadUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", USER_AGENT)
                .build()

            // The same anonymous TLS call as the metadata above, and the same reason: the
            // download is only ever the official file of an official release.
            executeValidated(request) { isAllowedDownloadUrl(it.toString()) }
                .use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        ReleaseApiException("The download failed (${response.code}).", response.code)
                    )
                }

                val source = response.body
                    ?: return@withContext Result.failure(
                        ReleaseApiException("The download was empty.", null)
                    )
                val total = source.contentLength().takeIf { it > 0L } ?: asset.size
                if (total > MAX_DOWNLOAD_BYTES) {
                    return@withContext Result.failure(
                        ReleaseApiException("The update is larger than IronPulse accepts.", null)
                    )
                }

                source.byteStream().use { input ->
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var written = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            currentCoroutineContext().ensureActive()
                            written += read
                            // Never let a hostile or corrupt asset fill the device.
                            if (written > MAX_DOWNLOAD_BYTES) {
                                temporary.delete()
                                return@withContext Result.failure(
                                    ReleaseApiException(
                                        "The update is larger than IronPulse accepts.",
                                        null
                                    )
                                )
                            }
                            output.write(buffer, 0, read)
                            onProgress(written, total)
                        }
                        output.flush()
                    }
                }

                if (temporary.length() <= 0L) {
                    temporary.delete()
                    return@withContext Result.failure(
                        ReleaseApiException("The downloaded file was empty.", null)
                    )
                }

                if (destination.exists()) destination.delete()
                if (!temporary.renameTo(destination)) {
                    temporary.delete()
                    return@withContext Result.failure(
                        ReleaseApiException("The download could not be saved.", null)
                    )
                }
                onProgress(destination.length(), destination.length())
                Result.success(destination)
            }
        } catch (e: CancellationException) {
            temporary.delete()
            throw e
        } catch (e: ReleaseApiException) {
            temporary.delete()
            Result.failure(e)
        } catch (e: Exception) {
            temporary.delete()
            // A cancelled call surfaces here as an IOException; honour the cancellation.
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "The release download did not finish", e)
            Result.failure(ReleaseApiException("The download was interrupted.", null))
        }
    }

    /** The URL of the latest published stable release. */
    fun latestReleaseUrl(): String =
        "https://api.github.com/repos/$owner/$repository/releases/latest"

    /** The page a person reads the releases on. */
    fun releasesPageUrl(): String =
        "https://github.com/$owner/$repository/releases"

    companion object {
        private const val TAG = "ReleaseApi"
        private const val USER_AGENT = "IronPulse-Android"
        private const val MAX_DOWNLOAD_BYTES = 200L * 1024L * 1024L
        private const val MAX_REDIRECTS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private val ASSET_CDN_HOSTS = setOf(
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com"
        )

        /** The GitHub account the IronPulse releases are published under. */
        const val DEFAULT_OWNER = "JuggyBob"

        /** The GitHub repository the IronPulse releases are published in. */
        const val DEFAULT_REPOSITORY = "IronPulse"

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        /**
         * Reads a release out of the JSON the GitHub API returns.
         *
         * @return the release, or null when the answer does not hold one.
         */
        fun parseRelease(json: String): GithubRelease? {
            return try {
                val root = JSONObject(json)
                val tag = root.optString("tag_name").trim()
                if (tag.isEmpty()) return null

                val assets = mutableListOf<ReleaseAsset>()
                val assetsArray = root.optJSONArray("assets")
                if (assetsArray != null) {
                    for (index in 0 until assetsArray.length()) {
                        val asset = assetsArray.optJSONObject(index) ?: continue
                        val name = asset.optString("name").trim()
                        val url = asset.optString("browser_download_url").trim()
                        if (name.isEmpty() || url.isEmpty()) continue
                        assets.add(
                            ReleaseAsset(
                                name = name,
                                downloadUrl = url,
                                size = asset.optLong("size", 0L),
                                contentType = asset.optString("content_type").takeIf { it.isNotBlank() },
                                digest = asset.optString("digest").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }

                GithubRelease(
                    name = root.optString("name").trim().ifBlank { tag },
                    tagName = tag,
                    version = AppVersion.parse(tag),
                    body = root.optString("body").orEmpty(),
                    publishedAt = parseTimestamp(root.optString("published_at")),
                    htmlUrl = root.optString("html_url").trim(),
                    assets = assets,
                    isPrerelease = root.optBoolean("prerelease", false),
                    isDraft = root.optBoolean("draft", false)
                )
            } catch (e: Exception) {
                Log.w(TAG, "Could not read the release", e)
                null
            }
        }

        /** Reads an ISO 8601 timestamp into milliseconds since the epoch. */
        private fun parseTimestamp(raw: String?): Long? {
            val text = raw?.trim().orEmpty()
            if (text.isEmpty()) return null
            return try {
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
                    .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                    .parse(text)?.time
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Writes a release back out in the shape the API answers with.
         *
         * The cached copy of the release information is kept in that shape, so it is read back
         * with the same code that reads the answer from GitHub. There is only ever one parser of a
         * release, and it is the one that was written for the real answer.
         */
        fun releaseToJson(release: GithubRelease): String? = try {
            val root = JSONObject()
            root.put("name", release.name)
            root.put("tag_name", release.tagName)
            root.put("body", release.body)
            root.put("html_url", release.htmlUrl)
            root.put("prerelease", release.isPrerelease)
            root.put("draft", release.isDraft)
            release.publishedAt?.let { millis ->
                root.put(
                    "published_at",
                    java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
                        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                        .format(java.util.Date(millis))
                )
            }
            val assets = org.json.JSONArray()
            release.assets.forEach { asset ->
                assets.put(
                    JSONObject()
                        .put("name", asset.name)
                        .put("browser_download_url", asset.downloadUrl)
                        .put("size", asset.size)
                        .put("content_type", asset.contentType ?: "")
                        .put("digest", asset.digest ?: "")
                )
            }
            root.put("assets", assets)
            root.toString()
        } catch (e: Exception) {
            Log.w(TAG, "Could not write the release for the cache", e)
            null
        }
    }
}

/**
 * A failure of the release service that already carries a message an athlete can read.
 */
class ReleaseApiException(
    message: String,
    /** The HTTP status code, when the failure came from one. */
    val statusCode: Int? = null
) : Exception(message)
