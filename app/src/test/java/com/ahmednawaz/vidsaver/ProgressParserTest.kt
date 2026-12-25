package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.ProgressParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ProgressParserTest {

    @Test
    fun parsesExactProgressTemplateLine() {
        val line = "VIDSAVER_PROG|12582912|18874368|18874368|2516582|3"
        val parsed = ProgressParser.parseLine(line, 0f, -1L)
        assertNotNull(parsed)
        assertEquals(12582912L, parsed!!.downloadedBytes)
        assertEquals(18874368L, parsed.totalBytes)
        assertEquals(2516582L, parsed.speedBytesPerSec)
        assertEquals(3L, parsed.etaSeconds)
        assertEquals(66.66f, parsed.progressPercent, 0.2f)
    }

    @Test
    fun parsesStandardYtDlpProgressLine() {
        val line = "[download]  65.2% of 18.42MiB at 2.41MiB/s ETA 00:03"
        val parsed = ProgressParser.parseLine(line, 0f, -1L)
        assertNotNull(parsed)
        assertEquals(65.2f, parsed!!.progressPercent, 0.05f)
        assertEquals(3L, parsed.etaSeconds)
        assertEquals("2.4 MB/s", ProgressParser.formatSpeed(parsed.speedBytesPerSec))
    }

    @Test
    fun detectsMergeAndExtractAudioHints() {
        val merge = ProgressParser.parseLine("[Merger] Merging formats into \"out.mp4\"", 95f, 0L)
        assertNotNull(merge)
        assertEquals("Merging HD video & audio...", merge!!.statusHint)

        val audio = ProgressParser.parseLine("[ExtractAudio] Destination: song.mp3", 96f, 0L)
        assertNotNull(audio)
        assertEquals("Converting to high-quality audio...", audio!!.statusHint)
    }

    @Test
    fun formatsSpeedUnitsAccurately() {
        assertEquals("", ProgressParser.formatSpeed(0))
        assertEquals("512 KB/s", ProgressParser.formatSpeed(512 * 1024L))
        assertEquals("2.4 MB/s", ProgressParser.formatSpeed((2.4 * 1024 * 1024).toLong()))
    }
}
