package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.YtDlpEngineManager
import com.ahmednawaz.vidsaver.model.MediaError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class YtDlpEngineSelfHealTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createSyntheticYtDlpArchive(version: String, paddingBytes: Int = 1800): ByteArray {
        val baos = ByteArrayOutputStream()
        val noise = ByteArray(paddingBytes)
        java.util.Random(42).nextBytes(noise)
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("yt_dlp/version.py"))
            zos.write("__version__ = '$version'\n".toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("yt_dlp/__main__.py"))
            zos.write(noise)
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    @Test
    fun cleanupRemovesStaleUpgradingFilesButPreservesBinaryBackupAndUserCookies() {
        val engineDir = tempFolder.newFolder("yt-dlp")
        val target = File(engineDir, "yt-dlp").apply { writeBytes(createSyntheticYtDlpArchive("2026.12.12")) }
        val backup = File(engineDir, "yt-dlp.bak").apply { writeBytes(createSyntheticYtDlpArchive("2026.12.01")) }
        val stale1 = File(engineDir, "yt-dlp.upgrading").apply { writeText("partial") }
        val stale2 = File(engineDir, "yt-dlp.upgrading.abc-123").apply { writeText("partial") }
        val stale3 = File(engineDir, "yt-dlp.tmp").apply { writeText("tmp") }
        val cookies = File(tempFolder.newFolder("auth"), "cookies.txt").apply { writeText("user cookie") }

        val cleaned = YtDlpEngineManager.cleanupStaleArtifacts(engineDir)

        assertTrue(cleaned.containsAll(listOf("yt-dlp.upgrading", "yt-dlp.upgrading.abc-123", "yt-dlp.tmp")))
        assertFalse(stale1.exists())
        assertFalse(stale2.exists())
        assertFalse(stale3.exists())
        assertTrue(target.exists())
        assertTrue(backup.exists())
        assertTrue(cookies.exists())
    }

    @Test
    fun missingUpgradingFileAndMissingBinaryRecoversFromBundled() {
        val engineDir = tempFolder.newFolder("yt-dlp-missing")
        val target = File(engineDir, "yt-dlp")
        val bundled = createSyntheticYtDlpArchive("2026.12.12")

        val result = YtDlpEngineManager.recoverOrInstallBundled(
            targetFile = target,
            bundledVersion = "2026.12.12",
            bundledStreamProvider = { ByteArrayInputStream(bundled) }
        )

        assertTrue(result is YtDlpEngineManager.RecoveryResult.Ready)
        val ready = result as YtDlpEngineManager.RecoveryResult.Ready
        assertEquals("2026.12.12", ready.version)
        assertEquals("recovered_bundled", ready.action)
        assertTrue(YtDlpEngineManager.isValidEngineArchive(target))
        assertTrue(YtDlpEngineManager.isValidEngineArchive(YtDlpEngineManager.backupFileFor(target)))
    }

    @Test
    fun corruptUpdatedBinaryTriggersRollbackToBackup() {
        val engineDir = tempFolder.newFolder("yt-dlp-corrupt")
        val target = File(engineDir, "yt-dlp")
        val goodOld = createSyntheticYtDlpArchive("2026.12.12")
        target.writeBytes(goodOld)
        assertTrue(YtDlpEngineManager.saveRollbackCopy(target))

        // Simulate a corrupt/truncated upstream update replacing yt-dlp
        target.writeText("NOT_A_VALID_ZIP_BINARY")
        File(engineDir, "yt-dlp.upgrading").writeText("leftover")

        val postCheck = YtDlpEngineManager.verifyPostUpdateOrRollback(target)

        assertTrue(postCheck is YtDlpEngineManager.RecoveryResult.Ready)
        val ready = postCheck as YtDlpEngineManager.RecoveryResult.Ready
        assertEquals("2026.12.12", ready.version)
        assertEquals("update_rolled_back", ready.action)
        assertFalse(File(engineDir, "yt-dlp.upgrading").exists())
        assertEquals("2026.12.12", YtDlpEngineManager.readValidVersion(target))
    }

    @Test
    fun interruptedAtomicInstallKeepsExistingWorkingEngine() {
        val engineDir = tempFolder.newFolder("yt-dlp-interrupted")
        val target = File(engineDir, "yt-dlp")
        target.writeBytes(createSyntheticYtDlpArchive("2026.12.12"))

        val outcome = YtDlpEngineManager.installAtomically(target) {
            throw IOException("Network dropped mid-update")
        }

        assertTrue(outcome is YtDlpEngineManager.InstallOutcome.Failure)
        assertEquals("2026.12.12", YtDlpEngineManager.readValidVersion(target))
        // No leftover .upgrading.* temp files
        val leftovers = engineDir.listFiles().orEmpty().filter { it.name.contains("upgrading") }
        assertTrue("Expected zero leftover temp files, found: $leftovers", leftovers.isEmpty())
    }

    @Test
    fun corruptIncomingArchiveRejectedWithoutOverwritingWorkingBinary() {
        val engineDir = tempFolder.newFolder("yt-dlp-bad-incoming")
        val target = File(engineDir, "yt-dlp")
        target.writeBytes(createSyntheticYtDlpArchive("2026.12.12"))

        val badPayload = "garbage-data-not-a-zip-archive".repeat(100).toByteArray(Charsets.UTF_8)
        val outcome = YtDlpEngineManager.installAtomically(target) {
            ByteArrayInputStream(badPayload)
        }

        assertTrue(outcome is YtDlpEngineManager.InstallOutcome.Failure)
        assertEquals("2026.12.12", YtDlpEngineManager.readValidVersion(target))
    }

    @Test
    fun offlineUpdateWithStaleUpgradingFilePreservesWorkingEngine() {
        val engineDir = tempFolder.newFolder("yt-dlp-offline")
        val target = File(engineDir, "yt-dlp")
        target.writeBytes(createSyntheticYtDlpArchive("2026.12.12"))
        File(engineDir, "yt-dlp.upgrading").writeText("interrupted previous run")

        val check = YtDlpEngineManager.verifyPostUpdateOrRollback(target)

        assertTrue(check is YtDlpEngineManager.RecoveryResult.Ready)
        assertEquals("2026.12.12", (check as YtDlpEngineManager.RecoveryResult.Ready).version)
        assertFalse(File(engineDir, "yt-dlp.upgrading").exists())
    }

    @Test
    fun forceRepairReinstallsBundledOverBrokenBinary() {
        val engineDir = tempFolder.newFolder("yt-dlp-repair")
        val target = File(engineDir, "yt-dlp")
        target.writeText("broken binary")
        File(engineDir, "yt-dlp.upgrading").writeText("stale")

        val repair = YtDlpEngineManager.forceRepairFromBundled(target) {
            ByteArrayInputStream(createSyntheticYtDlpArchive("2026.12.12"))
        }

        assertTrue(repair is YtDlpEngineManager.RecoveryResult.Ready)
        assertEquals("repaired_bundled", (repair as YtDlpEngineManager.RecoveryResult.Ready).action)
        assertEquals("2026.12.12", YtDlpEngineManager.readValidVersion(target))
        assertFalse(File(engineDir, "yt-dlp.upgrading").exists())
    }

    @Test
    fun userFacingEngineErrorNeverExposesInternalPaths() {
        val raw = "/data/user/0/com.ahmednawaz.vidsaver/no_backup/youtubedl-android/yt-dlp/yt-dlp.upgrading: The source file doesn't exist."
        val clean = YtDlpEngineManager.sanitizeUiEngineError(raw)
        assertEquals(YtDlpEngineManager.USER_FRIENDLY_REPAIR_MESSAGE, clean)
        assertFalse(clean.contains("/data/user/"))
        assertFalse(clean.contains("no_backup"))
        assertFalse(clean.contains("yt-dlp.upgrading"))

        val err = MediaError.EngineNeedsRepair(clean)
        assertTrue(err.suggestRepair)
        assertTrue(err.canRetry)
        assertFalse(err.userMessage.contains("/data/user/"))
    }
}
