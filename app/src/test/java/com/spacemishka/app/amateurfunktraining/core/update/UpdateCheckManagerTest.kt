package com.spacemishka.app.amateurfunktraining.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Versionsvergleich, Cache-Revalidierung und URL-Aufbau des Update-Checks.
 *
 * Der Check meldet nur dann einen Hinweis, wenn das GitHub-Tag semantisch groesser ist als die
 * installierte Version. Der Flavor-Suffix (z. B. "1.0.12-full") darf dabei nicht stoeren.
 * Ein gecachtes Ergebnis wird gegen die installierte Version revalidiert, damit ein frisch
 * installiertes Update den Hinweis nicht erneut ausloest.
 */
class UpdateCheckManagerTest {

    @Test
    fun neueresReleaseWirdErkannt() {
        assertTrue(UpdateCheckManager.isNewer("v1.0.13", "1.0.12"))
        assertTrue(UpdateCheckManager.isNewer("1.0.13", "1.0.12"))
        assertTrue(UpdateCheckManager.isNewer("1.10.0", "1.9.9"))
        assertTrue(UpdateCheckManager.isNewer("v2", "1.9.9"))
    }

    @Test
    fun gleicheOderAeltereVersionWirdNichtGemeldet() {
        assertFalse(UpdateCheckManager.isNewer("v1.0.12", "1.0.12"))
        assertFalse(UpdateCheckManager.isNewer("v1.0.11", "1.0.12"))
        assertFalse(UpdateCheckManager.isNewer("v1.9.9", "1.10.0"))
        assertFalse(UpdateCheckManager.isNewer("", "1.0.12"))
    }

    @Test
    fun flavorSuffixWirdIgnoriert() {
        assertTrue(UpdateCheckManager.isNewer("v1.0.13", "1.0.12-full"))
        assertFalse(UpdateCheckManager.isNewer("v1.0.12", "1.0.12-full"))
    }

    // --- Cache-Revalidierung (Fix fuer den Falsch-Positiv-Dialog) ---

    @Test
    fun gecachterTagWirdNachUpdateNichtMehrGemeldet() {
        // Der Screenshot-Fall: gecachter Tag 1.0.16, App wurde auf 1.0.16 aktualisiert.
        assertFalse(UpdateCheckManager.cachedUpdateApplies("1.0.16", "", "1.0.16"))
        // Installierte Version ist sogar neuer als der gecachte Tag.
        assertFalse(UpdateCheckManager.cachedUpdateApplies("1.0.16", "", "1.0.17"))
    }

    @Test
    fun gecachterTagWirdGemeldetSolangeAeltereInstalliertIst() {
        assertTrue(UpdateCheckManager.cachedUpdateApplies("1.0.16", "", "1.0.15"))
        assertTrue(UpdateCheckManager.cachedUpdateApplies("v1.0.16", "", "1.0.15"))
    }

    @Test
    fun wegGeklickterTagWirdNichtGemeldet() {
        assertFalse(UpdateCheckManager.cachedUpdateApplies("1.0.16", "1.0.16", "1.0.15"))
        // Ein anderer weggeklickter Tag blockiert einen neueren gecachten Tag nicht.
        assertTrue(UpdateCheckManager.cachedUpdateApplies("1.0.17", "1.0.16", "1.0.15"))
    }

    @Test
    fun leererTagWirdNichtGemeldet() {
        assertFalse(UpdateCheckManager.cachedUpdateApplies("", "", "1.0.15"))
    }

    // --- URL-Aufbau (Fix fuer den 404: GitHub-Tags tragen "v"-Praefix) ---

    @Test
    fun releaseSeiteBekommtVPraefix() {
        assertEquals(
            "https://github.com/spacemishka/Amateurfunk_Training/releases/tag/v1.0.16",
            UpdateCheckManager.releasePageUrl("1.0.16")
        )
        // Idempotent, falls der Tag das Praefix schon hat.
        assertEquals(
            "https://github.com/spacemishka/Amateurfunk_Training/releases/tag/v1.0.16",
            UpdateCheckManager.releasePageUrl("v1.0.16")
        )
    }

    @Test
    fun apkDownloadUrlZeigtAufFlavorAsset() {
        val url = UpdateCheckManager.apkDownloadUrl("1.0.16")
        assertTrue(url, url.contains("/releases/download/v1.0.16/"))
        assertTrue(url, url.contains("AmateurfunkTraining-1.0.16-"))
        assertTrue(url, url.endsWith(".apk"))
    }
}
