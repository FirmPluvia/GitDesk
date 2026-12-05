package starx.app.gitdesk.data.local

import android.content.Context
import android.net.Uri
import starx.app.gitdesk.domain.model.PreparedWorkspace
import starx.app.gitdesk.domain.model.RawStagedFile
import starx.app.gitdesk.domain.model.RecentSourceRecord
import starx.app.gitdesk.domain.model.WorkspaceSourceType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StagingWorkspaceManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val safFileManager: SafFileManager,
    private val builtInBrowserRepo: BuiltInFileBrowserRepository,
    private val archiveExtractor: ArchiveExtractor,
    private val gitIgnoreMatcher: GitIgnoreMatcher,
    private val recentSourceStorage: RecentSourceStorage
) {
    private val stagingRoot: File
        get() = File(context.cacheDir, "gitdesk_staging").apply { if (!exists()) mkdirs() }

    suspend fun prepareFromSafTree(treeUri: Uri): Result<PreparedWorkspace> = withContext(Dispatchers.IO) {
        safFileManager.persistTreePermission(treeUri)
        val sessionDir = createSessionDir()
        safFileManager.copyTreeToDir(treeUri, sessionDir).map { name ->
            recentSourceStorage.addRecord(
                RecentSourceRecord(
                    uriOrPath = treeUri.toString(),
                    displayName = name,
                    isSafUri = true,
                    isArchive = false
                )
            )
            buildWorkspace(sessionDir, name, WorkspaceSourceType.FOLDER)
        }
    }

    suspend fun prepareFromSafArchive(fileUri: Uri): Result<PreparedWorkspace> = withContext(Dispatchers.IO) {
        val archiveTempDir = createSessionDir("archive_tmp")
        val extractDir = createSessionDir()
        runCatching {
            val copiedArchive = safFileManager.copySingleFileToDir(fileUri, archiveTempDir).getOrThrow()
            if (!archiveExtractor.isSupportedArchive(copiedArchive.name)) {
                throw IllegalArgumentException("仅支持 .zip / .tar / .tar.gz / .tgz / .7z 格式")
            }
            archiveExtractor.extract(copiedArchive, extractDir).getOrThrow()
            archiveTempDir.deleteRecursively()
            recentSourceStorage.addRecord(
                RecentSourceRecord(
                    uriOrPath = fileUri.toString(),
                    displayName = copiedArchive.name,
                    isSafUri = true,
                    isArchive = true
                )
            )
            buildWorkspace(extractDir, copiedArchive.name, WorkspaceSourceType.ARCHIVE)
        }.onFailure {
            archiveTempDir.deleteRecursively()
            extractDir.deleteRecursively()
        }
    }

    suspend fun prepareFromBuiltInPaths(paths: List<String>, useRoot: Boolean): Result<PreparedWorkspace> =
        withContext(Dispatchers.IO) {
            if (paths.isEmpty()) return@withContext Result.failure(IllegalArgumentException("未选择任何文件或目录"))
            val singleFile = if (paths.size == 1) File(paths.first()) else null
            if (singleFile != null && !singleFile.isDirectory && archiveExtractor.isSupportedArchive(singleFile.name)) {
                val archiveTempDir = createSessionDir("archive_tmp")
                val extractDir = createSessionDir()
                return@withContext runCatching {
                    builtInBrowserRepo.copyPathsToStaging(paths, archiveTempDir, useRoot).getOrThrow()
                    val stagedArchive = File(archiveTempDir, singleFile.name)
                    archiveExtractor.extract(stagedArchive, extractDir).getOrThrow()
                    archiveTempDir.deleteRecursively()
                    recentSourceStorage.addRecord(
                        RecentSourceRecord(
                            uriOrPath = singleFile.absolutePath,
                            displayName = singleFile.name,
                            isSafUri = false,
                            isArchive = true
                        )
                    )
                    buildWorkspace(extractDir, singleFile.name, WorkspaceSourceType.ARCHIVE)
                }.onFailure {
                    archiveTempDir.deleteRecursively()
                    extractDir.deleteRecursively()
                }
            }

            val sessionDir = createSessionDir()
            runCatching {
                builtInBrowserRepo.copyPathsToStaging(paths, sessionDir, useRoot).getOrThrow()
                val sourceName = if (paths.size == 1) File(paths.first()).name else "已选 ${paths.size} 项"
                val type = if (paths.size == 1 && File(paths.first()).isDirectory) {
                    WorkspaceSourceType.FOLDER
                } else {
                    WorkspaceSourceType.MULTI_SELECT
                }
                if (paths.size == 1) {
                    recentSourceStorage.addRecord(
                        RecentSourceRecord(
                            uriOrPath = paths.first(),
                            displayName = sourceName,
                            isSafUri = false,
                            isArchive = false
                        )
                    )
                }
                buildWorkspace(sessionDir, sourceName, type)
            }.onFailure {
                sessionDir.deleteRecursively()
            }
        }

    fun reprocessWorkspace(
        workspace: PreparedWorkspace,
        stripRootFolder: Boolean,
        applyGitignore: Boolean,
        useDefaultExcludes: Boolean,
        customExcludesText: String
    ): PreparedWorkspace {
        val processed = gitIgnoreMatcher.processFiles(
            rawFiles = workspace.rawFiles,
            stripRootFolder = stripRootFolder,
            applyGitignore = applyGitignore,
            useDefaultExcludes = useDefaultExcludes,
            customExcludesText = customExcludesText
        )
        return workspace.copy(
            stripRootFolder = stripRootFolder,
            applyGitignore = applyGitignore,
            useDefaultExcludes = useDefaultExcludes,
            customExcludesText = customExcludesText,
            processedFiles = processed
        )
    }

    fun getCacheSizeBytes(): Long = calculateSize(stagingRoot)

    fun clearStagingCache() {
        stagingRoot.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun buildWorkspace(
        sessionDir: File,
        sourceName: String,
        sourceType: WorkspaceSourceType
    ): PreparedWorkspace {
        val rawFiles = scanFiles(sessionDir, sessionDir)
        val detectedRoot = gitIgnoreMatcher.detectCommonRootFolder(rawFiles)
        val stripByDefault = sourceType == WorkspaceSourceType.ARCHIVE && detectedRoot != null
        val processed = gitIgnoreMatcher.processFiles(
            rawFiles = rawFiles,
            stripRootFolder = stripByDefault,
            applyGitignore = true,
            useDefaultExcludes = true,
            customExcludesText = ""
        )
        return PreparedWorkspace(
            sessionId = sessionDir.name,
            sourceName = sourceName,
            sourceType = sourceType,
            stagingDirPath = sessionDir.absolutePath,
            rawFiles = rawFiles,
            stripRootFolder = stripByDefault,
            canStripRootFolder = detectedRoot != null,
            detectedRootFolderName = detectedRoot,
            applyGitignore = true,
            useDefaultExcludes = true,
            customExcludesText = "",
            processedFiles = processed
        )
    }

    private fun scanFiles(rootDir: File, current: File): List<RawStagedFile> {
        val results = mutableListOf<RawStagedFile>()
        val children = current.listFiles() ?: return results
        for (child in children) {
            if (child.isDirectory) {
                results.addAll(scanFiles(rootDir, child))
            } else {
                val rel = child.relativeTo(rootDir).invariantSeparatorsPath
                results.add(
                    RawStagedFile(
                        relativePath = rel,
                        absolutePath = child.absolutePath,
                        sizeBytes = child.length()
                    )
                )
            }
        }
        return results
    }

    private fun createSessionDir(prefix: String = "session"): File {
        return File(stagingRoot, "${prefix}_${UUID.randomUUID()}").apply { mkdirs() }
    }

    private fun calculateSize(file: File): Long {
        if (!file.exists()) return 0L
        if (!file.isDirectory) return file.length()
        return file.listFiles()?.sumOf { calculateSize(it) } ?: 0L
    }
}
