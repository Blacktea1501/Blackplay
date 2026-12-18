package dev.blacktea.videoplayer.util

import dev.blacktea.videoplayer.model.DynamicRange
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoInfoFormatTest {
    @Test
    fun `resolution is named by its short side`() {
        assertEquals("1920×1080 (1080p)", formatResolution(1920, 1080))
        assertEquals("1080×1920 (1080p)", formatResolution(1080, 1920))
        assertEquals("1280×720 (720p)", formatResolution(1280, 720))
    }

    @Test
    fun `resolution from 2160 up is 4K`() {
        assertEquals("3840×2160 (4K)", formatResolution(3840, 2160))
    }

    @Test
    fun `unknown resolution`() {
        assertEquals("Unknown", formatResolution(0, 0))
    }

    @Test
    fun `frame rate drops trailing zeros`() {
        assertEquals("30 fps", formatFps(30f))
        assertEquals("29.97 fps", formatFps(29.97f))
    }

    @Test
    fun `bitrate uses Mbps from one million and kbps below`() {
        assertEquals("4.2 Mbps", formatBitrate(4_200_000))
        assertEquals("800 kbps", formatBitrate(800_000))
    }

    @Test
    fun `codec names`() {
        assertEquals("H.264 (AVC)", formatCodec("video/avc"))
        assertEquals("AV1", formatCodec("video/av01"))
        assertEquals("Unknown", formatCodec(null))
        assertEquals("x-unknown", formatCodec("video/x-unknown"))
    }

    @Test
    fun `dynamic range names`() {
        assertEquals("SDR", formatDynamicRange(DynamicRange.SDR))
        assertEquals("HDR10 (PQ)", formatDynamicRange(DynamicRange.HDR10))
        assertEquals("HDR (HLG)", formatDynamicRange(DynamicRange.HLG))
    }

    @Test
    fun `channel names`() {
        assertEquals("Mono", formatChannels(1))
        assertEquals("Stereo", formatChannels(2))
        assertEquals("5.1", formatChannels(6))
        assertEquals("3 channels", formatChannels(3))
    }
}
