package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.EngineDiagnostics
import com.ahmednawaz.vidsaver.domain.YtDlpEngineManager
import com.ahmednawaz.vidsaver.model.EngineHealthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EmergencyEngineResetV163Test {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createShebangYtDlpZipapp(version: String, paddingBytes: Int = 1800): ByteArray {
        val shebang = "#!/usr/bin/env python3\n".toByteArray(Charsets.UTF_8)
        val zipBytes = ByteArrayOutputStream().apply {
            val noise = ByteArray(paddingBytes)
            java.util.Random(163).nextBytes(noise)
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("yt_dlp/version.py"))
                zos.write("__version__ = '$version'\n".toByteArray(Charsets.UTF_8))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("yt_dlp/__main__.py"))
                zos.write(noise)
                zos.closeEntry()
            }
        }.toByteArray()
        return shebang + zipBytes
    }

    @Test
    fun shebangPrefixedZipappParsesVersionAndValidStructure() {
        val file = tempFolder.newFile("yt-dlp-shebang")
        file.writeBytes(createShebangYtDlpZipapp("2026.12.12"))

        assertEquals(23L, EngineDiagnostics.findZipLocalHeaderOffset(file))
        assertTrue(EngineDiagnostics.hasValidZipappStructure(file))
        assertEquals("2026.12.12", EngineDiagnostics.readYtDlpVersionFromArchive(file))
    }

    @Test
    fun emergencyResetWipesBrokenEnginePreservesCookiesMediaAndRecoversToReady() {
        val noBackup = tempFolder.newFolder("no_backup")
        val engineRoot = File(noBackup, "youtubedl-android").apply { mkdirs() }
        val ytdlpDir = File(engineRoot, "yt-dlp").apply { mkdirs() }
        val pythonPkg = File(engineRoot, "packages/python").apply { mkdirs() }
        val ffmpegPkg = File(engineRoot, "packages/ffmpeg").apply { mkdirs() }
        val stagingDir = File(noBackup, "vidspot-engine-staging").apply { mkdirs() }
        val backupDir = File(noBackup, "vidspot-engine-backup").apply { mkdirs() }
        val authDir = File(noBackup, "auth").apply { mkdirs() }
        val moviesDir = tempFolder.newFolder("Movies/VidSpot")

        // Corrupt installed engine state + stale upgrading artifacts + half-extracted packages
        File(ytdlpDir, "yt-dlp").writeText("CORRUPT_BINARY")
        File(ytdlpDir, "yt-dlp.upgrading").writeText("partial")
        File(pythonPkg, "broken.so").writeText("half")
        File(ffmpegPkg, "broken.so").writeText("half")
        File(stagingDir, "yt-dlp.upgrading.123").writeText("partial")

        // Protected user files
        val userCookies = File(authDir, "cookies.txt").apply { writeText("# Netscape HTTP Cookie File\nuser_data") }
        val strayCookie = File(engineRoot, "stray_cookie.txt").apply { writeText("stray_cookie_data") }
        val userVideo = File(moviesDir, "saved_reel.mp4").apply { writeText("USER_VIDEO") }

        val actions = YtDlpEngineManager.emergencyResetEngineDir(
            engineRootDir = engineRoot,
            stagingDir = stagingDir,
            authDir = authDir
        )

        assertTrue(actions.contains("reset_engine_root"))
        assertTrue(actions.contains("cleared_staging"))
        assertFalse(engineRoot.exists())
        assertFalse(stagingDir.exists())

        // User cookies, stray cookie, and downloaded video MUST remain untouched
        assertTrue(userCookies.exists())
        assertEquals("# Netscape HTTP Cookie File\nuser_data", userCookies.readText())
        assertTrue(File(authDir, "stray_cookie.txt").exists())
        assertTrue(strayCookie.name.contains("cookie"))
        assertTrue(userVideo.exists())

        // Re-extract bundled shebang zipapp & verify READY
        val target = File(engineRoot, "yt-dlp/yt-dlp")
        val backup = File(backupDir, "yt-dlp.bak")
        val bundled = createShebangYtDlpZipapp("2026.12.12")
        val repaired = YtDlpEngineManager.forceRepairFromBundled(
            targetFile = target,
            externalBackupFile = backup,
            stagingDir = stagingDir,
            bundledStreamProvider = { ByteArrayInputStream(bundled) }
        )
        assertTrue(repaired is YtDlpEngineManager.RecoveryResult.Ready)
        val status = YtDlpEngineManager.StateReducer.onRepairSuccess(
            (repaired as YtDlpEngineManager.RecoveryResult.Ready).version
        )
        assertEquals(EngineHealthState.READY, status.state)
        assertEquals("2026.12.12", status.version)
        assertTrue(YtDlpEngineManager.isValidEngineArchive(backup))

        // Restart check stays READY
        val restartStatus = YtDlpEngineManager.StateReducer.onInitSuccess("2026.12.12")
        assertEquals(EngineHealthState.READY, restartStatus.state)
        assertEquals("2026.12.12", restartStatus.version)
    }

    @Test
    fun localEngineFailureClassifierDistinguishesRuntimeVsNetworkErrors() {
        assertTrue(YtDlpEngineManager.isLocalEngineFailure("ENOENT: yt-dlp.upgrading: The source file doesn't exist"))
        assertTrue(YtDlpEngineManager.isLocalEngineFailure("Permission denied executing libpython.so"))
        assertTrue(YtDlpEngineManager.isLocalEngineFailure("ModuleNotFoundError: No module named 'yt_dlp'"))
        assertTrue(YtDlpEngineManager.isLocalEngineFailure("IllegalStateException: instance not initialized"))

        assertFalse(YtDlpEngineManager.isLocalEngineFailure("HTTP Error 403: Forbidden"))
        assertFalse(YtDlpEngineManager.isLocalEngineFailure("HTTP Error 429: Too Many Requests"))
        assertFalse(YtDlpEngineManager.isLocalEngineFailure("Unable to resolve host www.facebook.com"))
        assertFalse(YtDlpEngineManager.isLocalEngineFailure("Private video. Sign in if you've been granted access."))
    }

    @Test
    fun diagnosticsIncludeStageNetworkAndPathsWhileRedactingSecretsAndUrls() {
        val report = EngineDiagnostics.buildDiagnosticsReport(
            appVersion = "1.6.3",
            versionCode = 12,
            ytdlpVersion = "2026.12.12",
            androidVersion = "14",
            sdkInt = 34,
            deviceModel = "TestPhone",
            lastErrorCategory = "ENGINE_REPAIR_REQUIRED",
            wifiOnly = false,
            maxParallel = 2,
            activeCount = 0,
            completedCount = 4,
            hasAuthorizedCookies = true,
            lastEngineErrorDetail = "IOException https://secret.example.com/private?token=ABC123",
            engineState = "NEEDS_REPAIR",
            lastEngineStage = "VERSION_CHECK",
            networkStatus = "Online (Wi-Fi)",
            enginePathsSummary = "  yt-dlp: exists=true, size=3080686\n  cookies.txt: present=YES"
        )
        assertTrue(report.contains("Network Status: Online (Wi-Fi)"))
        assertTrue(report.contains("Engine State: NEEDS_REPAIR"))
        assertTrue(report.contains("Last Engine Stage: VERSION_CHECK"))
        assertTrue(report.contains("yt-dlp: exists=true, size=3080686"))
        assertTrue(report.contains("cookies.txt: present=YES"))
        assertFalse(report.contains("ABC123"))
        assertFalse(report.contains("secret.example.com"))
        assertTrue(report.contains("[URL_REDACTED]"))
    }
}
