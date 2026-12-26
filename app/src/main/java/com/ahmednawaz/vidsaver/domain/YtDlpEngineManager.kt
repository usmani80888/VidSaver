package com.ahmednawaz.vidsaver.domain

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

/**
 * Pure-Kotlin atomic installer and self-healing recovery manager for the yt-dlp zipapp binary.
 *
 * Designed to eliminate incomplete-update crashes such as:
 * "yt-dlp.upgrading: The source file doesn't exist"
 * without ever touching user downloads, Library history, settings, or cookies.
 */
object YtDlpEngineManager {

    const val USER_FRIENDLY_REPAIR_MESSAGE = "Download engine needs repair. Tap Repair Engine."
    const val USER_FRIENDLY_UPDATE_KEEPING_OLD =
        "Engine update did not complete. Your working engine was kept."
    const val BACKUP_FILE_NAME = "yt-dlp.bak"
    const val MIN_VALID_BINARY_BYTES = 1024L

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

    fun backupFileFor(targetFile: File): File {
        val dir = targetFile.parentFile ?: File(".")
        return File(dir, BACKUP_FILE_NAME)
    }

    /**
     * Deletes ONLY stale/interrupted yt-dlp staging files inside [targetDir].
     * Never deletes `yt-dlp`, `yt-dlp.bak`, cookies, downloads, or history.
     */
    fun cleanupStaleArtifacts(targetDir: File?): List<String> {
        if (targetDir == null || !targetDir.exists() || !targetDir.isDirectory) return emptyList()
        val removed = mutableListOf<String>()
        val children = targetDir.listFiles() ?: return emptyList()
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
     * Saves a verified copy of [targetFile] to `yt-dlp.bak` so interrupted or corrupt
     * upstream updates can roll back immediately.
     */
    fun saveRollbackCopy(targetFile: File, minBytes: Long = MIN_VALID_BINARY_BYTES): Boolean {
        if (!isValidEngineArchive(targetFile, minBytes)) return false
        val backupFile = backupFileFor(targetFile)
        val tmpBackup = File(targetFile.parentFile, "yt-dlp.tmp.bak-${UUID.randomUUID()}")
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
     * 1. Streams into a unique temp file (`yt-dlp.upgrading.<uuid>`).
     * 2. Verifies size and zipapp `__version__`.
     * 3. Saves rollback backup of the current valid binary (`yt-dlp.bak`).
     * 4. Replaces [targetFile] and re-verifies; rolls back from `yt-dlp.bak` on failure.
     */
    fun installAtomically(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        streamProvider: () -> InputStream
    ): InstallOutcome {
        val targetDir = targetFile.parentFile
            ?: return InstallOutcome.Failure("Engine directory unavailable", null)
        if (!targetDir.exists()) targetDir.mkdirs()

        val previousValidVersion = readValidVersion(targetFile, minBytes)
        val tempFile = File(targetDir, "yt-dlp.upgrading.${UUID.randomUUID()}")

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
                saveRollbackCopy(targetFile, minBytes)
            } else {
                isValidEngineArchive(backupFileFor(targetFile), minBytes)
            }

            val replaced = replaceFile(tempFile, targetFile)
            val verifiedAfterReplace = replaced && readValidVersion(targetFile, minBytes) != null
            if (!verifiedAfterReplace) {
                val restored = if (hadBackup) restoreFromBackup(targetFile, minBytes) else null
                return InstallOutcome.Failure(
                    reason = "Failed to finalize engine replacement",
                    rolledBackTo = restored
                )
            }

            targetFile.setExecutable(true, false)
            // Keep rollback copy synced to the newly verified working engine for future updates.
            saveRollbackCopy(targetFile, minBytes)
            InstallOutcome.Success(version = newVersion, previousVersion = previousValidVersion)
        } catch (e: Exception) {
            val restored = if (readValidVersion(targetFile, minBytes) == null) {
                restoreFromBackup(targetFile, minBytes)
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
     * Startup / init self-heal:
     * cleans stale `.upgrading` files, upgrades if bundled is newer or installed is missing/corrupt,
     * and falls back cleanly to `yt-dlp.bak` or an older valid binary if anything goes wrong.
     */
    fun recoverOrInstallBundled(
        targetFile: File,
        bundledVersion: String,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        bundledStreamProvider: () -> InputStream
    ): RecoveryResult {
        val cleaned = cleanupStaleArtifacts(targetFile.parentFile)
        val installedVer = readValidVersion(targetFile, minBytes)

        if (installedVer != null && EngineDiagnostics.compareVersions(installedVer, bundledVersion) >= 0) {
            // Ensure a healthy backup copy exists for future online updates.
            if (!isValidEngineArchive(backupFileFor(targetFile), minBytes)) {
                saveRollbackCopy(targetFile, minBytes)
            }
            return RecoveryResult.Ready(version = installedVer, action = "kept_existing", cleanedArtifacts = cleaned)
        }

        // Either missing/corrupt, or older than bundled version -> install bundled atomically.
        return when (val install = installAtomically(targetFile, minBytes, bundledStreamProvider)) {
            is InstallOutcome.Success -> RecoveryResult.Ready(
                version = install.version,
                action = if (installedVer == null) "recovered_bundled" else "upgraded_bundled",
                cleanedArtifacts = cleaned
            )
            is InstallOutcome.Failure -> {
                val backupRestored = restoreFromBackup(targetFile, minBytes)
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
     * Explicit Repair Engine action: cleans stale artifacts and reinstalls the bundled engine
     * atomically without touching downloads, Library history, settings, or cookies.
     */
    fun forceRepairFromBundled(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES,
        bundledStreamProvider: () -> InputStream
    ): RecoveryResult {
        val cleaned = cleanupStaleArtifacts(targetFile.parentFile)
        return when (val install = installAtomically(targetFile, minBytes, bundledStreamProvider)) {
            is InstallOutcome.Success -> RecoveryResult.Ready(
                version = install.version,
                action = "repaired_bundled",
                cleanedArtifacts = cleaned
            )
            is InstallOutcome.Failure -> {
                val existing = readValidVersion(targetFile, minBytes)
                    ?: restoreFromBackup(targetFile, minBytes)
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
     * Post-update integrity check: if an upstream `updateYoutubeDL` call left the binary
     * missing or corrupt, clean stale files and roll back immediately to `yt-dlp.bak`.
     */
    fun verifyPostUpdateOrRollback(
        targetFile: File,
        minBytes: Long = MIN_VALID_BINARY_BYTES
    ): RecoveryResult {
        val cleaned = cleanupStaleArtifacts(targetFile.parentFile)
        val afterVer = readValidVersion(targetFile, minBytes)
        if (afterVer != null) {
            saveRollbackCopy(targetFile, minBytes)
            return RecoveryResult.Ready(
                version = afterVer,
                action = "update_verified",
                cleanedArtifacts = cleaned
            )
        }

        val restored = restoreFromBackup(targetFile, minBytes)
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

    fun restoreFromBackup(targetFile: File, minBytes: Long = MIN_VALID_BINARY_BYTES): String? {
        val backupFile = backupFileFor(targetFile)
        val backupVer = readValidVersion(backupFile, minBytes) ?: return null
        val tmpRestore = File(targetFile.parentFile, "yt-dlp.tmp.restore-${UUID.randomUUID()}")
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
    fun sanitizeUiEngineError(raw: String?): String {
        if (raw.isNullOrBlank()) return USER_FRIENDLY_REPAIR_MESSAGE
        val lower = raw.lowercase()
        val isInternalFsIssue = lower.contains("/data/user/") ||
            lower.contains("no_backup") ||
            lower.contains("youtubedl-android") ||
            lower.contains("yt-dlp.upgrading") ||
            lower.contains("source file doesn't exist") ||
            lower.contains("enoent") ||
            lower.contains("no such file") ||
            lower.contains("zip") ||
            lower.contains("corrupt")
        return if (isInternalFsIssue) {
            USER_FRIENDLY_REPAIR_MESSAGE
        } else {
            USER_FRIENDLY_REPAIR_MESSAGE
        }
    }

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
