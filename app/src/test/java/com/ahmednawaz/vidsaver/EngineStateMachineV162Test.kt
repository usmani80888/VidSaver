package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.YtDlpEngineManager
import com.ahmednawaz.vidsaver.model.EngineHealthState
import com.ahmednawaz.vidsaver.model.EngineStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

class EngineStateMachineV162Test {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createSyntheticArchive(version: String, paddingBytes: Int = 1800): ByteArray {
        val baos = ByteArrayOutputStream()
        val noise = ByteArray(paddingBytes)
        java.util.Random(162).nextBytes(noise)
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
    fun missingUpgradingArtifactAutoRecoversToReadyWithNoWarning() {
        val engineDir = tempFolder.newFolder("yt-dlp")
        val backupDir = tempFolder.newFolder("vidspot-engine-backup")
        val stagingDir = tempFolder.newFolder("vidspot-engine-staging")
        val target = File(engineDir, "yt-dlp")
        val backup = File(backupDir, "yt-dlp.bak")
        // Simulate leftover stale upgrading artifact without a working yt-dlp binary
        File(stagingDir, "yt-dlp.upgrading.leftover").writeText("partial")
        val bundled = createSyntheticArchive("2026.12.12")

        val recovery = YtDlpEngineManager.recoverOrInstallBundled(
            targetFile = target,
            bundledVersion = "2026.12.12",
            externalBackupFile = backup,
            stagingDir = stagingDir,
            bundledStreamProvider = { ByteArrayInputStream(bundled) }
        )

        assertTrue(recovery is YtDlpEngineManager.RecoveryResult.Ready)
        val status = YtDlpEngineManager.StateReducer.onInitSuccess(
            (recovery as YtDlpEngineManager.RecoveryResult.Ready).version
        )
        assertEquals(EngineHealthState.READY, status.state)
        assertEquals("2026.12.12", status.version)
        assertNull(status.message)
        assertTrue(status.isReady)
        assertFalse(status.needsRepair)
        assertTrue(YtDlpEngineManager.isValidEngineArchive(backup))
        assertFalse(File(stagingDir, "yt-dlp.upgrading.leftover").exists())
    }

    @Test
    fun externalBackupSurvivesFullYtDlpDirectoryDeletion() {
        val engineDir = tempFolder.newFolder("yt-dlp-wiped")
        val backupDir = tempFolder.newFolder("vidspot-engine-backup-safe")
        val stagingDir = tempFolder.newFolder("vidspot-engine-staging-safe")
        val target = File(engineDir, "yt-dlp")
        val backup = File(backupDir, "yt-dlp.bak")
        val valid = createSyntheticArchive("2026.12.12")

        target.writeBytes(valid)
        assertTrue(YtDlpEngineManager.saveRollbackCopy(target, externalBackupFile = backup))

        // Simulate YoutubeDLUpdater calling FileUtils.deleteDirectory(ytdlpDir)
        engineDir.deleteRecursively()
        assertFalse(target.exists())
        assertTrue(backup.exists())

        // Preflight restores cleanly from protected external backup
        val recovered = YtDlpEngineManager.recoverOrInstallBundled(
            targetFile = target,
            bundledVersion = "2026.12.12",
            externalBackupFile = backup,
            stagingDir = stagingDir,
            bundledStreamProvider = { throw IOException("bundled unavailable") }
        )
        assertTrue(recovered is YtDlpEngineManager.RecoveryResult.Ready)
        assertEquals("restored_backup", (recovered as YtDlpEngineManager.RecoveryResult.Ready).action)
        assertEquals("2026.12.12", YtDlpEngineManager.readValidVersion(target))
    }

    @Test
    fun interruptedUpdateWithWorkingEngineTransitionsToSingleInfoMessageAndStaysReady() {
        val start = YtDlpEngineManager.StateReducer.onStartUpdate(
            EngineStatus(EngineHealthState.READY, version = "2026.12.12")
        )
        assertEquals(EngineHealthState.UPDATING, start.state)
        assertTrue(start.isBusy)

        val failedKept = YtDlpEngineManager.StateReducer.onUpdateFailedWorkingKept("2026.12.12")
        assertEquals(EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT, failedKept.state)
        assertTrue(failedKept.isReady)
        assertFalse(failedKept.needsRepair)
        assertFalse(failedKept.isBusy)
        assertEquals("2026.12.12", failedKept.version)
        assertEquals(
            "Update did not complete. Your working engine is active.",
            failedKept.message
        )
    }

    @Test
    fun corruptEngineShowsNeedsRepairOnceThenRepairsToReadyAndClearsStaleFlag() {
        val engineDir = tempFolder.newFolder("yt-dlp-corrupt-v162")
        val backupDir = tempFolder.newFolder("backup-v162")
        val stagingDir = tempFolder.newFolder("staging-v162")
        val target = File(engineDir, "yt-dlp").apply { writeText("corrupt") }
        val backup = File(backupDir, "yt-dlp.bak")

        val brokenStatus = YtDlpEngineManager.StateReducer.onInitFailure()
        assertEquals(EngineHealthState.NEEDS_REPAIR, brokenStatus.state)
        assertTrue(brokenStatus.needsRepair)
        assertEquals(YtDlpEngineManager.USER_FRIENDLY_REPAIR_MESSAGE, brokenStatus.message)
        assertFalse(brokenStatus.message!!.contains("/data/user/"))

        val repairing = YtDlpEngineManager.StateReducer.onStartRepair(brokenStatus)
        assertEquals(EngineHealthState.REPAIRING, repairing.state)
        assertTrue(repairing.isBusy)

        val repaired = YtDlpEngineManager.forceRepairFromBundled(
            targetFile = target,
            externalBackupFile = backup,
            stagingDir = stagingDir,
            bundledStreamProvider = { ByteArrayInputStream(createSyntheticArchive("2026.12.12")) }
        )
        assertTrue(repaired is YtDlpEngineManager.RecoveryResult.Ready)
        val after = YtDlpEngineManager.StateReducer.onRepairSuccess(
            (repaired as YtDlpEngineManager.RecoveryResult.Ready).version
        )
        assertEquals(EngineHealthState.READY, after.state)
        assertEquals("2026.12.12", after.version)
        assertTrue(after.isReady)
        assertFalse(after.needsRepair)

        // Simulates restart after repair: init succeeds with verified binary -> still READY, no message
        val afterRestart = YtDlpEngineManager.StateReducer.onInitSuccess("2026.12.12")
        assertEquals(EngineHealthState.READY, afterRestart.state)
        assertNull(afterRestart.message)
    }

    @Test
    fun updateDuringActiveDownloadIsBlockedSafelyWithoutFlippingToNeedsRepair() {
        val current = EngineStatus(EngineHealthState.READY, version = "2026.12.12")
        val blocked = YtDlpEngineManager.StateReducer.onBlockedWhileBusy(current)
        assertTrue(blocked.isReady)
        assertFalse(blocked.needsRepair)
        assertEquals("2026.12.12", blocked.version)
        assertEquals(YtDlpEngineManager.USER_FRIENDLY_BUSY_MESSAGE, blocked.message)
    }
}
