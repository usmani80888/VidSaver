package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.data.MediaStoreSaver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RenameCollisionTest {

    @Test
    fun sanitizesIllegalCharactersAndPreservesCleanName() {
        val cleaned = MediaStoreSaver.sanitizeCustomBaseName("My: Cool* Video?/2026.mp4", fallback = "Auto")
        assertEquals("My Cool Video 2026", cleaned)
    }

    @Test
    fun blankInputFallsBackToAutoTitleAndCapsLength() {
        assertEquals("Auto Video Title", MediaStoreSaver.sanitizeCustomBaseName("   ..   ", fallback = "Auto Video Title"))
        val longName = "a".repeat(120)
        assertTrue(MediaStoreSaver.sanitizeCustomBaseName(longName, "Auto").length <= 80)
    }

    @Test
    fun resolvesNameCollisionsWithNumericSuffix() {
        val existing = setOf("my_reel.mp4", "My_Reel (1).mp4")
        assertEquals("my_reel (2).mp4", MediaStoreSaver.resolveCollisionName("my_reel", "mp4", existing))
        assertEquals("fresh.jpg", MediaStoreSaver.resolveCollisionName("fresh", "jpg", existing))
    }
}
