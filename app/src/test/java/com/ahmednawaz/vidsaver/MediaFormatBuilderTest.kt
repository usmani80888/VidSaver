package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaFormatBuilderTest {

    @Test
    fun buildsAllRequestedVideoTiersWhenInfoIsNull() {
        val options = MediaFormatBuilder.buildVideoOptions(null)
        assertEquals(4, options.size)
        assertEquals("1080p", options[0].label)
        assertEquals("720p", options[1].label)
        assertEquals("480p", options[2].label)
        assertTrue(options[3].label.contains("320p"))
    }

    @Test
    fun buildsHighQualityAudioOptions() {
        val options = MediaFormatBuilder.buildAudioOptions(null)
        assertEquals(3, options.size)
        assertEquals("mp3", options[0].extension)
        assertEquals(320, options[0].audioBitrateKbps)
        assertEquals("mp3", options[1].extension)
        assertEquals(192, options[1].audioBitrateKbps)
        assertEquals("m4a", options[2].extension)
    }

    @Test
    fun formatsBytesInEnglish() {
        assertEquals("Auto", MediaFormatBuilder.formatBytes(null))
        assertEquals("1.0 MB", MediaFormatBuilder.formatBytes(1024L * 1024L))
        assertEquals("1.50 GB", MediaFormatBuilder.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun selectorHandlesBothLandscapeAndVerticalFormats() {
        val selector = MediaFormatBuilder.buildVideoSelector(1080)
        assertTrue(selector.contains("height<=1080"))
        assertTrue(selector.contains("width<=1080"))
    }
}
