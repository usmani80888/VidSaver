package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.EngineHealthState
import com.ahmednawaz.vidsaver.model.EngineStatus
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

/**
 * Pure-Kotlin atomic installer, protected-backup manager, and single-source-of-truth state reducer
 * for the yt-dlp zipapp binary.
 *
 * Key v1.6.2 guarantee:
 * - Rollback backups (`yt-dlp.bak`) live OUTSIDE `youtubedl-android/yt-dlp/` so library internals
 *   calling `FileUtils.deleteDirectory(ytdlpDir)` can never wipe the rollback copy.
 * - Repair/Update preflight cleans stale `yt-dlp.upgrading*` artifacts and restores a valid binary
 *   BEFORE invoking `YoutubeDL.getInstance().init(...)`.
 */
object YtDlpEngineManager {

    const val USER_FRIENDLY_REPAIR_MESSAGE = "Download engine needs repair. Tap Repair Engine."
    const val USER_FRIENDLY_UPDATE_KEPT_MESSAGE =
        "Update did not complete. Your working engine is active."
    const val USER_FRIENDLY_BUSY_MESSAGE =
        "Pause active downloads before updating or repairing the engine."
    const val BACKUP_FILE_NAME = "yt-dlp.bak"
    const val MIN_VALID_BINARY_BYTES = 1024L

    enum class EngineStage {
        NONE,
        CLEANUP,
        EXTRACT,
        INIT,
        VERSION_CHECK,
        METADATA_CHECK,
        UPDATE,
        READY
    }

    private val engineErrorIndicators = listOf(
        "enoent",
        "no such file",
        "source file doesn't exist",
        "not initialized",
        "failed to initialize",
        "permission denied",
        "exec format error",
        "zipexception",
        "bad zipfile",
        "syntaxerror",
        "modulenotfounderror",
        "importerror",
        "libpython",
        "libffmpeg",
        "cannot locate symbol"
    )

    /**
     * Returns true when an error message indicates a broken local engine/runtime rather than
     * a network outage or platform access restriction (403/429/private/login).
     */
    fun isLocalEngineFailure(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val lower = raw.lowercase()
        return engineErrorIndicators.any { lower.contains(it) }
    }

    /**
     * Performs a safe emergency wipe of ONLY the app-private `youtubedl-android` engine root
     * and staging directory. Any stray cookie file found inside `engineRootDir` is backed up
     * to [authDir] first. Never touches downloads, Library history, settings, or [authDir].
     */
    fun emergencyResetEngineDir(
        engineRootDir: File,
        stagingDir: File?,
        authDir: File?
    ): List<String> {
        val actions = mutableListOf<String>()

        // Safety check: rescue any stray cookie file that might somehow exist under engineRootDir
        if (engineRootDir.exists() && authDir != null) {
            runCatching {
                engineRootDir.walkTopDown().forEach { f ->
                    if (f.isFile && f.name.contains("cookie", ignoreCase = true)) {
                        if (!authDir.exists()) authDir.mkdirs()
                        val rescued = File(authDir, f.name)
                        if (!rescued.exists() || rescued.length() == 0L) {
                            f.copyTo(rescued, overwrite = true)
                            actions += "rescued_cookie:${f.name}"
                        }
                    }
                }
            }
        }

        if (stagingDir != null && stagingDir.exists()) {
            if (runCatching { stagingDir.deleteRecursively() }.getOrDefault(false)) {
                actions += "cleared_staging"
            }
        }

        if (engineRootDir.exists()) {
            val deleted = runCatching { engineRootDir.deleteRecursively() }.getOrDefault(false)
            if (deleted) {
                actions += "reset_engine_root"
            } else {
                // Quarantine fallback if OS refuses recursive delete of a locked file
                val quarantine = File(
                    engineRootDir.parentFile,
                    "youtubedl-android.broken-${System.currentTimeMillis()}"
                )
                if (runCatching { engineRootDir.renameTo(quarantine) }.getOrDefault(false)) {
                    actions += "quarantined_engine_root"
                } else {
                    actions += "partial_reset_failed"
                }
            }
        }

        return actions
    }

    private val knownStaleNames = setOf(
        "yt-dlp.upgrading",
        "yt-dlp.tmp",
        "yt-dlp.new",
        "yt-dlp.part"
    )

    sealed class InstallOutcome {
        data class Success(val version: String, val previousVersion: String?) : InstallOutcome()
        data class Failure(val reason: String, val rolledBackTo: String?) : InstallOutcome()
    }

    sealed class RecoveryResult {
        data class Ready(
            val version: String,
            val action: String,
            val cleanedArtifacts: List<String> = emptyList()
        ) : RecoveryResult()

        data class Failed(
            val reason: String,
            val cleanedArtifacts: List<String> = emptyList()
        ) : RecoveryResult()
    }

    /**
     * Pure state transitions enforcing the 5-state contract:
     * READY, UPDATING, REPAIRING, NEEDS_REPAIR, UPDATE_FAILED_WORKING_ENGINE_KEPT.
     */
    object StateReducer {
        fun onInitSuccess(version: String): EngineStatus = EngineStatus(
            state = EngineHealthState.READY,
            version = version,
            message = null
        )

        fun onInitFailure(): EngineStatus = EngineStatus(
            state = EngineHealthState.NEEDS_REPAIR,
            version = null,
            message = USER_FRIENDLY_REPAIR_MESSAGE
        )

        fun onStartUpdate(current: EngineStatus): EngineStatus = EngineStatus(
            state = EngineHealthState.UPDATING,
            version = current.version,
            message = "Checking for updates..."
        )

        fun onStartRepair(current: EngineStatus): EngineStatus = EngineStatus(
            state = EngineHealthState.REPAIRING,
            version = current.version,
            message = "Repairing download engine..."
        )

        fun onUpdateSuccess(version: String, infoMessage: String): EngineStatus = EngineStatus(
            state = EngineHealthState.READY,
            version = version,
            message = infoMessage
        )

        fun onUpdateFailedWorkingKept(verifiedVersion: String): EngineStatus = EngineStatus(
            state = EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT,
            version = verifiedVersion,
            message = USER_FRIENDLY_UPDATE_KEPT_MESSAGE
        )

        fun onRepairSuccess(version: String): EngineStatus = EngineStatus(
            state = EngineHealthState.READY,
            version = version,
            message = "Engine repaired ($version). Downloads and settings are safe."
        )

        fun onBlockedWhileBusy(current: EngineStatus): EngineStatus =
            if (current.isReady && !current.version.isNullOrBlank()) {
                EngineStatus(
                    state = EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT,
                    version = current.version,
                    message = USER_FRIENDLY_BUSY_MESSAGE
                )
            } else {
                EngineStatus(
                    state = current.state,
                    version = current.version,
                    message = USER_FRIENDLY_BUSY_MESSAGE
                )
            }
    }

    fun backupFileFor(targetFile: File, externalBackupFile: File? = null): File {
        if (externalBackupFile != null) return externalBackupFile
        val dir = targetFile.parentFile ?: File(".")
        return File(dir, BACKUP_FILE_NAME)
    }

    /**
     * Deletes ONLY stale/interrupted yt-dlp staging files inside [targetDir] and optional [stagingDir].
     * Never deletes `yt-dlp`, protected `yt-dlp.bak`, cookies, downloads, or history.
     */
    fun cleanupStaleArtifacts(targetDir: File?, stagingDir: File? = null): List<String> {
        val removed = mutableListOf<String>()
        listOfNotNull(targetDir, stagingDir).distinctBy { it.absolutePath }.forEach { dir ->
            if (!dir.exists() || !dir.isDirectory) return@forEach
            val children = dir.listFiles() ?: return@forEach
            for (file in children) {
                val name = file.name
                val isStale = name in knownStaleNames ||
                    name.startsWith("yt-dlp.upgrading.") ||
                    name.startsWith("yt-dlp.tmp.")
                if (isStale && file.isFile) {
                    if (runCatching { file.delete() }.getOrDefault(false)) {
                        removed += name
                    }
                }
            }
        }
        return removed
    }

    fun isValidEngineArchive(file: File, minBytes: Long = MIN_VALID_BINARY_BYTES): Boolean {
        if (!file.exists() || !file.isFile || file.length() < minBytes) return false
        return EngineDiagnostics.readYtDlpVersionFromArchive(file) != null
    }

    fun readValidVersion(file: File, minBytes: Long = MIN_VALID_BINARY_BYTES): String? {
        if (!isValidEngineArchive(file, minBytes)) return null
        return EngineDiagnostics.readYtDlpVersionFromArchive(file)
    }

    /**
     * Saves a verified copy of [targetFile] to [externalBackupFile] (preferred, outside `ytdlpDir`)
     * or sibling `yt-dlp.bak` so interrupted or corrupt updates can roll back safely.
     */
    fun saveRollbackCopy(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        externalBackupFile: File? = null
    ): Boolean {
        if (!isValidEngineArchive(targetFile, minBytes)) return false
        val backupFile = backupFileFor(targetFile, externalBackupFile)
        val backupDir = backupFile.parentFile ?: return false
        if (!backupDir.exists()) backupDir.mkdirs()
        val tmpBackup = File(backupDir, "yt-dlp.tmp.bak-${UUID.randomUUID()}")
        return try {
            targetFile.copyTo(tmpBackup, overwrite = true)
            if (!replaceFile(tmpBackup, backupFile)) return false
            isValidEngineArchive(backupFile, minBytes)
        } catch (_: Exception) {
            false
        } finally {
            runCatching { if (tmpBackup.exists()) tmpBackup.delete() }
        }
    }

    /**
     * Atomically installs a new yt-dlp archive from [streamProvider] into [targetFile]:
     * 1. Streams into a unique temp file inside [stagingDir] (or `targetDir`).
     * 2. Verifies size and zipapp `__version__`.
     * 3. Saves rollback backup of the current valid binary to [externalBackupFile].
     * 4. Replaces [targetFile] and re-verifies; rolls back from backup on failure.
     */
    fun installAtomically(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        externalBackupFile: File? = null,
        stagingDir: File? = null,
        streamProvider: () -> InputStream
    ): InstallOutcome {
        val targetDir = targetFile.parentFile
            ?: return InstallOutcome.Failure("Engine directory unavailable", null)
        if (!targetDir.exists()) targetDir.mkdirs()
        val stageRoot = stagingDir ?: targetDir
        if (!stageRoot.exists()) stageRoot.mkdirs()

        val previousValidVersion = readValidVersion(targetFile, minBytes)
        val tempFile = File(stageRoot, "yt-dlp.upgrading.${UUID.randomUUID()}")

        return try {
            streamProvider().use { input ->
                FileOutputStream(tempFile).use { out ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                    out.fd.sync()
                }
            }

            if (!tempFile.exists() || tempFile.length() < minBytes) {
                return InstallOutcome.Failure("Staged engine file is missing or incomplete", previousValidVersion)
            }

            val newVersion = EngineDiagnostics.readYtDlpVersionFromArchive(tempFile)
                ?: return InstallOutcome.Failure("Staged engine archive is corrupt or missing version info", previousValidVersion)

            val hadBackup = if (previousValidVersion != null) {
                saveRollbackCopy(targetFile, minBytes, externalBackupFile)
            } else {
                isValidEngineArchive(backupFileFor(targetFile, externalBackupFile), minBytes)
            }

            val replaced = replaceFile(tempFile, targetFile)
            val verifiedAfterReplace = replaced && readValidVersion(targetFile, minBytes) != null
            if (!verifiedAfterReplace) {
                val restored = if (hadBackup) restoreFromBackup(targetFile, minBytes, externalBackupFile) else null
                return InstallOutcome.Failure(
                    reason = "Failed to finalize engine replacement",
                    rolledBackTo = restored
                )
            }

            targetFile.setExecutable(true, false)
            saveRollbackCopy(targetFile, minBytes, externalBackupFile)
            InstallOutcome.Success(version = newVersion, previousVersion = previousValidVersion)
        } catch (e: Exception) {
            val restored = if (readValidVersion(targetFile, minBytes) == null) {
                restoreFromBackup(targetFile, minBytes, externalBackupFile)
            } else {
                previousValidVersion
            }
            InstallOutcome.Failure(
                reason = EngineDiagnostics.redactSecrets(e.message ?: e.javaClass.simpleName),
                rolledBackTo = restored
            )
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    /**
     * Startup / init preflight self-heal (runs BEFORE `YoutubeDL.init()`):
     * cleans stale `.upgrading` files, keeps valid binary >= bundledVersion, restores from
     * protected backup, or atomically installs bundled engine.
     */
    fun recoverOrInstallBundled(
        targetFile: File,
        bundledVersion: String,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        externalBackupFile: File? = null,
        stagingDir: File? = null,
        bundledStreamProvider: () -> InputStream
    ): RecoveryResult {
        val cleaned = cleanupStaleArtifacts(targetFile.parentFile, stagingDir)
        val installedVer = readValidVersion(targetFile, minBytes)

        if (installedVer != null && EngineDiagnostics.compareVersions(installedVer, bundledVersion) >= 0) {
            if (!isValidEngineArchive(backupFileFor(targetFile, externalBackupFile), minBytes)) {
                saveRollbackCopy(targetFile, minBytes, externalBackupFile)
            }
            return RecoveryResult.Ready(version = installedVer, action = "kept_existing", cleanedArtifacts = cleaned)
        }

        // If target binary is missing/corrupt, check protected backup first before streaming bundled
        if (installedVer == null) {
            val restoredBackup = restoreFromBackup(targetFile, minBytes, externalBackupFile)
            if (restoredBackup != null && EngineDiagnostics.compareVersions(restoredBackup, bundledVersion) >= 0) {
                return RecoveryResult.Ready(
                    version = restoredBackup,
                    action = "restored_backup",
                    cleanedArtifacts = cleaned
                )
            }
        }

        return when (
            val install = installAtomically(
                targetFile = targetFile,
                minBytes = minBytes,
                externalBackupFile = externalBackupFile,
                stagingDir = stagingDir,
                streamProvider = bundledStreamProvider
            )
        ) {
            is InstallOutcome.Success -> RecoveryResult.Ready(
                version = install.version,
                action = if (installedVer == null) "recovered_bundled" else "upgraded_bundled",
                cleanedArtifacts = cleaned
            )
            is InstallOutcome.Failure -> {
                val backupRestored = restoreFromBackup(targetFile, minBytes, externalBackupFile)
                when {
                    backupRestored != null -> RecoveryResult.Ready(
                        version = backupRestored,
                        action = "rolled_back_backup",
                        cleanedArtifacts = cleaned
                    )
                    installedVer != null -> RecoveryResult.Ready(
                        version = installedVer,
                        action = "fallback_existing",
                        cleanedArtifacts = cleaned
                    )
                    else -> RecoveryResult.Failed(
                        reason = install.reason,
                        cleanedArtifacts = cleaned
                    )
                }
            }
        }
    }

    /**
     * Explicit Repair Engine preflight (runs BEFORE `YoutubeDL.init()`):
     * cleans stale artifacts and atomically restores the bundled engine (falling back to protected
     * backup only if bundled extraction fails) without touching downloads, history, settings, or cookies.
     */
    fun forceRepairFromBundled(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        externalBackupFile: File? = null,
        stagingDir: File? = null,
        bundledStreamProvider: () -> InputStream
    ): RecoveryResult {
        val cleaned = cleanupStaleArtifacts(targetFile.parentFile, stagingDir)
        return when (
            val install = installAtomically(
                targetFile = targetFile,
                minBytes = minBytes,
                externalBackupFile = externalBackupFile,
                stagingDir = stagingDir,
                streamProvider = bundledStreamProvider
            )
        ) {
            is InstallOutcome.Success -> RecoveryResult.Ready(
                version = install.version,
                action = "repaired_bundled",
                cleanedArtifacts = cleaned
            )
            is InstallOutcome.Failure -> {
                val existing = readValidVersion(targetFile, minBytes)
                    ?: restoreFromBackup(targetFile, minBytes, externalBackupFile)
                if (existing != null) {
                    RecoveryResult.Ready(
                        version = existing,
                        action = "repair_fallback_existing",
                        cleanedArtifacts = cleaned
                    )
                } else {
                    RecoveryResult.Failed(reason = install.reason, cleanedArtifacts = cleaned)
                }
            }
        }
    }

    /**
     * Post-update integrity check: verifies [targetFile] or rolls back from protected backup.
     */
    fun verifyPostUpdateOrRollback(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        externalBackupFile: File? = null,
        stagingDir: File? = null
    ): RecoveryResult {
        val cleaned = cleanupStaleArtifacts(targetFile.parentFile, stagingDir)
        val afterVer = readValidVersion(targetFile, minBytes)
        if (afterVer != null) {
            saveRollbackCopy(targetFile, minBytes, externalBackupFile)
            return RecoveryResult.Ready(
                version = afterVer,
                action = "update_verified",
                cleanedArtifacts = cleaned
            )
        }

        val restored = restoreFromBackup(targetFile, minBytes, externalBackupFile)
        return if (restored != null) {
            RecoveryResult.Ready(
                version = restored,
                action = "update_rolled_back",
                cleanedArtifacts = cleaned
            )
        } else {
            RecoveryResult.Failed(
                reason = "Updated engine archive is missing or corrupt and no backup was available",
                cleanedArtifacts = cleaned
            )
        }
    }

    fun restoreFromBackup(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        externalBackupFile: File? = null
    ): String? {
        val backupFile = backupFileFor(targetFile, externalBackupFile)
        val backupVer = readValidVersion(backupFile, minBytes) ?: return null
        val targetDir = targetFile.parentFile ?: return null
        if (!targetDir.exists()) targetDir.mkdirs()
        val tmpRestore = File(targetDir, "yt-dlp.tmp.restore-${UUID.randomUUID()}")
        return try {
            backupFile.copyTo(tmpRestore, overwrite = true)
            if (!replaceFile(tmpRestore, targetFile)) return null
            targetFile.setExecutable(true, false)
            readValidVersion(targetFile, minBytes) ?: backupVer
        } catch (_: Exception) {
            null
        } finally {
            runCatching { if (tmpRestore.exists()) tmpRestore.delete() }
        }
    }

    /**
     * Converts raw engine filesystem errors into a clean user-facing message that never exposes
     * internal `/data/user/0/...` paths.
     */
    fun sanitizeUiEngineError(@Suppress("UNUSED_PARAMETER") raw: String?): String =
        USER_FRIENDLY_REPAIR_MESSAGE

    private fun replaceFile(source: File, destination: File): Boolean {
        if (!source.exists()) return false
        if (source.renameTo(destination)) return true
        return try {
            source.copyTo(destination, overwrite = true)
            source.delete()
            destination.exists()
        } catch (_: Exception) {
            false
        }
    }
}
