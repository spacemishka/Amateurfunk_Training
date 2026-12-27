package com.spacemishka.app.amateurfunktraining.core.data

import android.content.Context
import com.spacemishka.app.amateurfunktraining.core.model.SavedPracticeSession
import kotlinx.serialization.json.Json

/**
 * Speichert laufende Uebungssessions, damit sie einen App-Neustart
 * (Process-Tod, `adb install -r`) ueberleben.
 *
 * Pro Uebungsmodus ([SavedPracticeSession.modeKey]) ein eigenes Feld:
 * Sessions verschiedener Themenloescherueberschreiben sich nicht.
 */
interface PracticeSessionStore {
    fun save(session: SavedPracticeSession)
    fun load(modeKey: String): SavedPracticeSession?
    fun clear(modeKey: String)
}

/** Test-Doppel — haelt Sessions nur im Speicher. */
class InMemoryPracticeSessionStore : PracticeSessionStore {
    private val sessions = mutableMapOf<String, SavedPracticeSession>()

    override fun save(session: SavedPracticeSession) {
        sessions[session.modeKey] = session
    }

    override fun load(modeKey: String): SavedPracticeSession? = sessions[modeKey]

    override fun clear(modeKey: String) {
        sessions.remove(modeKey)
    }
}

/**
 * SharedPreferences-basierter Store. Jede Session liegt unter einem eigenen
 * Schluessel, ein beschaedigter Eintrag vernichtet also nicht die anderen.
 */
class SharedPreferencesPracticeSessionStore(context: Context) : PracticeSessionStore {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun save(session: SavedPracticeSession) {
        prefs.edit()
            .putString(
                prefsKey(session.modeKey),
                json.encodeToString(SavedPracticeSession.serializer(), session)
            )
            .apply()
    }

    override fun load(modeKey: String): SavedPracticeSession? {
        val raw = prefs.getString(prefsKey(modeKey), null) ?: return null
        return runCatching {
            json.decodeFromString(SavedPracticeSession.serializer(), raw)
        }.getOrNull()
    }

    override fun clear(modeKey: String) {
        prefs.edit().remove(prefsKey(modeKey)).apply()
    }

    private fun prefsKey(modeKey: String) = "session_$modeKey"

    private companion object {
        const val PREFS_NAME = "practice_session"
    }
}