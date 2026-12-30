package com.spacemishka.app.amateurfunktraining.core.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Versionsvergleich des Update-Checks.
 *
 * Der Check meldet nur dann einen Hinweis, wenn das GitHub-Tag semantisch groesser ist als die
 * installierte Version. Der Flavor-Suffix (z. B. "1.0.12-full") darf dabei nicht stoeren.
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
}
