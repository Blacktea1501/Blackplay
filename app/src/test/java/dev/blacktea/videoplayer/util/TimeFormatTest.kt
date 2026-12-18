package dev.blacktea.videoplayer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    @Test
    fun `shows minutes and seconds under an hour`() {
        assertEquals("0:00", formatTime(0))
        assertEquals("0:59", formatTime(59_999))
        assertEquals("1:01", formatTime(61_000))
        assertEquals("59:59", formatTime(3_599_000))
    }

    @Test
    fun `adds hours from one hour up`() {
        assertEquals("1:00:00", formatTime(3_600_000))
        assertEquals("2:03:04", formatTime(2 * 3_600_000L + 3 * 60_000 + 4_000))
    }

    @Test
    fun `negative time shows as zero`() {
        assertEquals("0:00", formatTime(-5_000))
    }
}
