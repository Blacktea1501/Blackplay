package dev.blacktea.videoplayer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryFormatTest {
    @Test
    fun `file sizes use the biggest fitting unit`() {
        assertEquals("0 B", formatFileSize(0))
        assertEquals("512 B", formatFileSize(512))
        assertEquals("48 KB", formatFileSize(48 * 1024))
        assertEquals("4.8 MB", formatFileSize((4.8 * 1024 * 1024).toLong()))
        assertEquals("1.2 GB", formatFileSize((1.2 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun `a negative size counts as zero`() {
        assertEquals("0 B", formatFileSize(-5))
    }

    @Test
    fun `resolution labels`() {
        assertEquals("4K", formatResolutionLabel(3840, 2160))
        assertEquals("1440p", formatResolutionLabel(2560, 1440))
        assertEquals("1080p", formatResolutionLabel(1920, 1080))
        assertEquals("720p", formatResolutionLabel(1280, 720))
        assertEquals("480p", formatResolutionLabel(854, 480))
        assertEquals("360p", formatResolutionLabel(640, 360))
    }

    @Test
    fun `portrait video gets the same label as landscape`() {
        assertEquals("1080p", formatResolutionLabel(1080, 1920))
    }

    @Test
    fun `a wide cinema frame is labelled by its width`() {
        assertEquals("1080p", formatResolutionLabel(1920, 800))
    }

    @Test
    fun `an unknown size has no label`() {
        assertEquals("", formatResolutionLabel(0, 0))
    }

    @Test
    fun `details join resolution and size, and skip what is unknown`() {
        assertEquals("1080p · 4.0 MB", formatVideoDetails(1920, 1080, 4L * 1024 * 1024))
        assertEquals("1080p", formatVideoDetails(1920, 1080, 0))
        assertEquals("4.0 MB", formatVideoDetails(0, 0, 4L * 1024 * 1024))
        assertEquals("", formatVideoDetails(0, 0, 0))
    }

    @Test
    fun `folder counts`() {
        assertEquals("1 folder", formatFolderCount(1))
        assertEquals("3 folders", formatFolderCount(3))
    }

    @Test
    fun `video counts`() {
        assertEquals("0 videos", formatVideoCount(0))
        assertEquals("1 video", formatVideoCount(1))
        assertEquals("12 videos", formatVideoCount(12))
    }
}
