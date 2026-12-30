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
    val publishedAt: String
)

@Serializable
private data class LatestReleaseDto(
    @SerialName("tag_name") val tagName: String,
    @SerialName("html_url") val htmlUrl: String,
    @SerialName("published_at") val publishedAt: String
)

/**
 * Prueft die GitHub-Releases nach einer neueren App-Version.
 *
 * Der Netzwerk-Check ist auf eine Stunde gedrosselt; Ergebnis und bereits
 * wegklickbare Version werden in SharedPreferences zwischengespeichert,
 * damit der Hinweis nicht bei jedem App-Start erscheint. Ein neues Release
 * wird dadurch spaetestens eine Stunde nach der Veroeffentlichung gemeldet
 * (vorher 24 Stunden, wodurch ein frisch veroeffentlichtes Release einen
 * ganzen Tag lang unbemerkt blieb).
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
        if (now - lastCheck < CHECK_INTERVAL_MS) {
            return@withContext storedTag
                .takeIf { it.isNotEmpty() && it != dismissedTag }
                ?.let { releaseFromTag(it) }
        }

        val fetched = runCatching { fetchLatestRelease() }.getOrNull()
            // Netzwerkfehler: Zeitstempel nicht aktualisieren, naechster Start probiert erneut.
            ?: return@withContext null

        prefs.edit()
            .putLong(KEY_LAST_CHECK, now)
            .apply()

        val newer = fetched.takeIf { isNewer(it.tagName, installedVersion()) }
        prefs.edit()
            .putString(KEY_LAST_NEWER_TAG, newer?.tagName.orEmpty())
            .apply()

        newer?.takeIf { it.tagName != dismissedTag }
    }

    /** Merkt sich, dass der Hinweis fuer diese Version bereits weggeklickt wurde. */
    fun dismiss(tag: String) {
        prefs.edit().putString(KEY_DISMISSED_TAG, tag).apply()
    }

    private fun releaseFromTag(tag: String) = GitHubRelease(
        tagName = tag,
        htmlUrl = "$RELEASES_BASE_URL/$tag",
        publishedAt = ""
    )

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
            GitHubRelease(
                tagName = dto.tagName.removePrefix("v"),
                htmlUrl = dto.htmlUrl,
                publishedAt = dto.publishedAt
            )
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "update_check"
        private const val KEY_LAST_CHECK = "last_check_ms"
        private const val KEY_LAST_NEWER_TAG = "last_newer_tag"
        private const val KEY_DISMISSED_TAG = "dismissed_tag"
        private const val CHECK_INTERVAL_MS = 60L * 60 * 1000
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 10_000
        private const val API_URL =
            "https://api.github.com/repos/spacemishka/Amateurfunk_Training/releases/latest"
        private const val RELEASES_BASE_URL =
            "https://github.com/spacemishka/Amateurfunk_Training/releases/tag"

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
    }
}