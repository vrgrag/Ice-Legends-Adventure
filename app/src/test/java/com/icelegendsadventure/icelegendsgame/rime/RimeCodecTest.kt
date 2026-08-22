package com.icelegendsadventure.icelegendsgame.rime

import com.icelegendsadventure.icelegendsgame.rime.mix.RimeVeil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RimeCodecTest {
    @Test
    fun veilUnlocksExpectedSecrets() {
        assertEquals("https://icelegendsadventure.com/config.php", RimeVeil.configEndpoint())
        assertEquals("d7ezZtidJXAXPfrbjkxYph", RimeVeil.attributionKey())
        assertEquals("1064094798324", RimeVeil.messagingProject())
        assertEquals("149.0.7912.88", RimeVeil.chromeVersion())
        assertEquals("537.36", RimeVeil.webkitVersion())
        assertTrue(RimeVeil.chromeVersion().startsWith("149."))
    }
}
