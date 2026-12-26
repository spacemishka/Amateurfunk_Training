package com.spacemishka.app.amateurfunktraining.core.update

import android.content.Context

/**
 * Steuert den "Was ist neu"-Hinweis nach einer App-Aktualisierung.
 *
 * Merkt sich in SharedPreferences, welche Version der Nutzer bereits gesehen
 * hat, und liefert alle Changelog-Eintraege, die neuer sind. Analog zum
 * [UpdateCheckManager] (Hinweis pro Version wegklickbar); wiederverwendet
 * dessen Versionsvergleich [UpdateCheckManager.isNewer] und
 * [UpdateCheckManager.installedVersion].
 */
class WhatsNewManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Changelog-Eintraege, die neuer als die zuletzt gesehene Version sind
     * (neuester zuerst). Leer, wenn der Nutzer alles gesehen hat.
     *
     * War die gesehene Version noch nie gesetzt (z. B. Update von einer Version
     * ohne "Was ist neu"-Feature), werden die [MAX_CATCHUP] aktuellsten
     * Eintraege als Uebersicht gezeigt.
     */
    fun getUnseenReleases(): List<ChangelogEntry> {
        val installed = UpdateCheckManager.installedVersion()
        val seen = prefs.getString(KEY_SEEN_VERSION, "").orEmpty()
        if (!UpdateCheckManager.isNewer(installed, seen)) return emptyList()
        val newer = AppChangelog.entries.filter { UpdateCheckManager.isNewer(it.version, seen) }
        return if (seen.isEmpty()) newer.take(MAX_CATCHUP) else newer
    }

    /** Neuester Eintrag – fuer den manuellen Aufruf ("Was ist neu" in den Einstellungen). */
    fun getLatestRelease(): ChangelogEntry? = AppChangelog.entries.firstOrNull()

    /** Merkt sich, dass der Nutzer die aktuellen Neuerungen gesehen hat. */
    fun markSeen() {
        prefs.edit().putString(KEY_SEEN_VERSION, UpdateCheckManager.installedVersion()).apply()
    }

    companion object {
        private const val PREFS_NAME = "whats_new"
        private const val KEY_SEEN_VERSION = "***"
        private const val MAX_CATCHUP = 3
    }
}