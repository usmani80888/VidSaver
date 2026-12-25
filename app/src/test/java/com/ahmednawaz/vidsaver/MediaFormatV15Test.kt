package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaFormatV15Test {

    @Test
    fun emits2KAnd4KOnlyWhenSourceContainsMatchingStreams() {
        val specs4k = listOf(
            MediaFormatBuilder.FormatSpec(2160, true, 12000, false, 180_000_000L),
            MediaFormatBuilder.FormatSpec(1440, true, 6500, false, 95_000_000L),
            MediaFormatBuilder.FormatSpec(1080, true, 3500, false, 50_000_000L),
            MediaFormatBuilder.FormatSpec(720, true, 1800, true, 24_000_000L)
        )
        val options4k = MediaFormatBuilder.buildVideoOptionsFromSpecs(specs4k, bestAudioSize = 5_000_000L)
        assertEquals(listOf("2160p", "1440p", "1080p", "720p"), options4k.map { it.label })
        assertEquals(185_000_000L, options4k.first().estimatedSizeBytes)
    }

    @Test
    fun source720pNeverShowsFake2KOr4K() {
        val specs720 = listOf(
            MediaFormatBuilder.FormatSpec(720, true, 1500, true, 12_000_000L),
            MediaFormatBuilder.FormatSpec(480, true, 900, true, 7_000_000L)
        )
        val options = MediaFormatBuilder.buildVideoOptionsFromSpecs(specs720, bestAudioSize = null)
        assertEquals(listOf("720p", "480p"), options.map { it.label })
        assertFalse(options.any { it.label.contains("2160") || it.label.contains("1440") || it.label.contains("1080") })
    }

    @Test
    fun photoOptionsOnlyOfferedWhenNoVideoStreamsExist() {
        val videoPost = MediaFormatBuilder.buildPhotoOptions("https://cdn.example.com/thumb.jpg", hasVideoStreams = true)
        assertTrue(videoPost.isEmpty())

        val photoPost = MediaFormatBuilder.buildPhotoOptions("https://cdn.example.com/pic.png?size=lg", hasVideoStreams = false)
        assertEquals(1, photoPost.size)
        assertEquals(MediaType.PHOTO, photoPost.first().mediaType)
        assertEquals("png", photoPost.first().extension)
    }
}
