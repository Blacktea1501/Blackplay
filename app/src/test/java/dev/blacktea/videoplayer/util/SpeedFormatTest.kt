package dev.blacktea.videoplayer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedFormatTest {
    @Test
    fun `whole speeds have no decimals`() {
        assertEquals("1x", formatSpeed(1f))
        assertEquals("2x", formatSpeed(2f))
    }

    @Test
    fun `keeps up to two decimals`() {
        assertEquals("0.5x", formatSpeed(0.5f))
        assertEquals("0.25x", formatSpeed(0.25f))
    }

    @Test
    fun `hides float noise`() {
        assertEquals("2.3x", formatSpeed(2.3000002f))
        assertEquals("3x", formatSpeed(2.9999998f))
    }
}
