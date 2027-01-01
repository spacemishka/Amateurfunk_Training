package com.spacemishka.app.amateurfunktraining.core.update

import android.content.Context
import com.spacemishka.app.amateurfunktraining.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

data class GitHubRelease(
    val tagName: String,
    val htmlUrl: String,
    val publishedAt: String,
    /** Direkter Download-Link zum flavor-gerechten APK-Asset (null, falls nicht gefunden). */
    val apkUrl: String? = null
)

@Serializable
private data class AssetDto(
    @SerialName("name") val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String
)

@Serializable
private data class LatestReleaseDto(
    @SerialName("tag_name") val tagName: String,
    @SerialName("html_url") val htmlUrl: String,
    @SerialName("published_at") val publishedAt: String,
    @SerialName("assets") val assets: List<AssetDto> = emptyList()
)

/**
 * Prueft die GitHub-Releases nach einer neueren App-Version.
 *
 * Der Netzwerk-Check ist auf eine Stunde gedrosselt; Ergebnis und bereits
 * wegklickbare Version werden in SharedPreferences zwischengespeichert, damit
 * der Hinweis nicht bei jedem App-Start erscheint. Ein neues Release wird
 * dadurch spaetestens eine Stunde nach der Veroeffentlichung gemeldet.
 *
 * Das zwischengespeicherte Ergebnis wird bei jeder Nutzung gegen die aktuell
 * installierte Version revalidiert: Ist die App inzwischen aktualisiert worden
 * (oder ist der gecachte Tag nicht mehr neuer), unterbleibt der Hinweis. Das
 * verhindert den Dialog "Version X ist erschienen. Installiert ist Version X."
 * direkt nach einem Update.
 */
class UpdateCheckManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * @return die neuere Version, wenn eine vorhanden ist und noch nicht weggeklickt wurde,
     *         sonst null. Offline-Fehler werden still ignoriert (Retry beim naechsten Start).
     */
    suspend fun checkForUpdate(): GitHubRelease? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val lastCheck = prefs.getLong(KEY_LAST_CHECK, 0L)
        val storedTag = prefs.getString(KEY_LAST_NEWER_TAG, "").orEmpty()
        val dismissedTag = prefs.getString(KEY_DISMISSED_TAG, "").orEmpty()

        // Gedrosselt: zwischengespeichertes Ergebnis wiederverwenden, kein Netzwerkcall.
        // Der gecachte Tag wird nur angeboten, wenn er immer noch neuer als die
        // installierte Version ist und nicht weggeklickt wurde (die App koennte
        // seit dem Caching aktualisiert worden sein).
        if (now - lastCheck < CHECK_INTERVAL_MS) {
            return@withContext storedTag
                .takeIf { cachedUpdateApplies(it, dismissedTag, installedVersion()) }
                ?.let { tag -> cachedRelease(tag) }
        }

        val fetched = runCatching { fetchLatestRelease() }.getOrNull()
            // Netzwerkfehler: Zeitstempel nicht aktualisieren, naechster Start probiert erneut.
            ?: return@withContext null

        val newer = fetched.takeIf { isNewer(it.tagName, installedVersion()) }

        prefs.edit()
            .putLong(KEY_LAST_CHECK, now)
            .putString(KEY_LAST_NEWER_TAG, newer?.tagName.orEmpty())
            .putString(KEY_LAST_RELEASE_URL, newer?.htmlUrl.orEmpty())
            .putString(KEY_LAST_APK_URL, newer?.apkUrl.orEmpty())
            .apply()

        newer?.takeIf { it.tagName != dismissedTag }
    }

    /** Merkt sich, dass der Hinweis fuer diese Version bereits weggeklickt wurde. */
    fun dismiss(tag: String) {
        prefs.edit().putString(KEY_DISMISSED_TAG, tag).apply()
    }

    /**
     * Baut das Release fuer einen gecachten Tag. Bevorzugt die beim letzten
     * Netzwerk-Check gespeicherten URLs; faellt auf eine Rekonstruktion aus dem
     * Tag zurueck (mit dem von GitHub erwarteten "v"-Praefix), falls der Cache
     * noch aus einer alten Version stammt.
     */
    private fun cachedRelease(tag: String): GitHubRelease {
        val htmlUrl = prefs.getString(KEY_LAST_RELEASE_URL, "").orEmpty()
            .ifEmpty { releasePageUrl(tag) }
        val apkUrl = prefs.getString(KEY_LAST_APK_URL, "").orEmpty()
            .ifEmpty { apkDownloadUrl(tag) }
            .ifEmpty { null }
        return GitHubRelease(tag, htmlUrl, "", apkUrl)
    }

    private fun fetchLatestRelease(): GitHubRelease? {
        val connection = URL(API_URL).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "AmateurfunkTraining-Android")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val dto = json.decodeFromString<LatestReleaseDto>(body)
            val apkUrl = dto.assets
                .firstOrNull { it.name.endsWith("-${BuildConfig.FLAVOR}.apk") }
                ?.browserDownloadUrl
            GitHubRelease(
                tagName = dto.tagName.removePrefix("v"),
                htmlUrl = dto.htmlUrl,
                publishedAt = dto.publishedAt,
                apkUrl = apkUrl
            )
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "update_check"
        private const val KEY_LAST_CHECK = "last_check_ms"
        private const val KEY_LAST_NEWER_TAG = "last_newer_tag"
        private const val KEY_LAST_RELEASE_URL = "last_release_url"
        private const val KEY_LAST_APK_URL = "last_apk_url"
        private const val KEY_DISMISSED_TAG = "dismissed_tag"
        private const val CHECK_INTERVAL_MS = 60L * 60 * 1000
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 10_000
        private const val API_URL =
            "https://api.github.com/repos/spacemishka/Amateurfunk_Training/releases/latest"
        private const val RELEASES_BASE_URL =
            "https://github.com/spacemishka/Amateurfunk_Training/releases/tag"
        private const val DOWNLOADS_BASE_URL =
            "https://github.com/spacemishka/Amateurfunk_Training/releases/download"

        /** Installierte Version ohne Flavor-Suffix (z. B. "-full"). */
        fun installedVersion(): String = BuildConfig.VERSION_NAME.substringBefore("-")

        /** Semantischer Versionsvergleich; "v"-Praefix wird ignoriert. */
        fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
            val remote = remoteVersion.removePrefix("v")
                .split(".").map { it.trim().toIntOrNull() ?: 0 }
            val current = currentVersion.substringBefore("-")
                .split(".").map { it.trim().toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(remote.size, current.size)) {
                val r = remote.getOrElse(i) { 0 }
                val c = current.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        /**
         * Ob ein gecachter "neuerer Version"-Tag noch als Update angeboten werden soll:
         * er muss vorhanden sein, nicht weggeklickt sein und vor allem immer noch
         * neuer als die installierte Version. Die App koennte ja seit dem Caching
         * aktualisiert worden sein; ohne diese Revalidierung meldete der Hinweis
         * sonst "Version X ist erschienen. Installiert ist Version X."
         */
        fun cachedUpdateApplies(
            storedTag: String,
            dismissedTag: String,
            installedVersion: String
        ): Boolean =
            storedTag.isNotEmpty() &&
                storedTag != dismissedTag &&
                isNewer(storedTag, installedVersion)

        /** GitHub-Release-Seite fuer einen Tag. GitHub-Tags tragen das "v"-Praefix. */
        fun releasePageUrl(tag: String): String {
            val bare = tag.removePrefix("v")
            return "$RELEASES_BASE_URL/v$bare"
        }

        /** Direkter Download-Link zum APK-Asset des aktuellen Flavors. */
        fun apkDownloadUrl(tag: String): String {
            val bare = tag.removePrefix("v")
            return "$DOWNLOADS_BASE_URL/v$bare/AmateurfunkTraining-$bare-${BuildConfig.FLAVOR}.apk"
        }
    }
}