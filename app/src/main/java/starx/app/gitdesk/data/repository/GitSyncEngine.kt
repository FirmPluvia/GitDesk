package starx.app.gitdesk.data.repository

import android.util.Base64
import starx.app.gitdesk.data.local.GitSha1Hasher
import starx.app.gitdesk.data.remote.GitHubApiService
import starx.app.gitdesk.data.remote.dto.CreateBlobRequestDto
import starx.app.gitdesk.data.remote.dto.CreateCommitRequestDto
import starx.app.gitdesk.data.remote.dto.CreateRefRequestDto
import starx.app.gitdesk.data.remote.dto.CreateTreeItemDto
import starx.app.gitdesk.data.remote.dto.CreateTreeRequestDto
import starx.app.gitdesk.data.remote.dto.PutFileContentRequestDto
import starx.app.gitdesk.data.remote.dto.UpdateRefRequestDto
import starx.app.gitdesk.domain.model.DiffChangeType
import starx.app.gitdesk.domain.model.DiffFileItem
import starx.app.gitdesk.domain.model.PreparedWorkspace
import starx.app.gitdesk.domain.model.PushDiffSummary
import starx.app.gitdesk.domain.model.PushRequest
import starx.app.gitdesk.domain.model.PushStage
import starx.app.gitdesk.domain.model.RemoteTreeBlob
import starx.app.gitdesk.domain.model.SyncStrategy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitSyncEngine @Inject constructor(
    private val apiService: GitHubApiService,
    private val sha1Hasher: GitSha1Hasher
) {

    suspend fun analyzeDiff(
        owner: String,
        repoName: String,
        baseBranch: String,
        targetBranch: String,
        createNewBranch: Boolean,
        strategy: SyncStrategy,
        subdirectoryPrefix: String,
        workspace: PreparedWorkspace,
        onLog: ((String) -> Unit)? = null
    ): Result<PushDiffSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPrefix = subdirectoryPrefix.trim().trim('/')
            val localFiles = workspace.includedFiles
            if (localFiles.isEmpty()) {
                throw IllegalStateException("没有可推送的有效文件（可能全部被排除或超限）")
            }

            onLog?.invoke("正在计算 ${localFiles.size} 个本地文件的 Git SHA-1…")
            val localMap = LinkedHashMap<String, Pair<starx.app.gitdesk.domain.model.StagedFileEntry, String>>()
            for (file in localFiles) {
                val remotePath = if (strategy == SyncStrategy.SUBDIRECTORY && cleanPrefix.isNotEmpty()) {
                    "$cleanPrefix/${file.relativePath}"
                } else {
                    file.relativePath
                }
                val sha = sha1Hasher.computeBlobSha1(File(file.absolutePath))
                localMap[remotePath] = file to sha
            }

            onLog?.invoke("正在获取远程分支 $baseBranch 的目录树…")
            val refResp = apiService.getBranchRef(owner, repoName, baseBranch)
            val isEmptyRepo = refResp.code() == 404 || refResp.code() == 409

            var baseCommitSha: String? = null
            var baseTreeSha: String? = null
            val remoteMap = LinkedHashMap<String, RemoteTreeBlob>()

            if (!isEmptyRepo) {
                if (!refResp.isSuccessful) {
                    throw IllegalStateException("获取分支引用失败: HTTP ${refResp.code()}")
                }
                baseCommitSha = refResp.body()?.obj?.sha
                    ?: throw IllegalStateException("未获取到分支 Commit SHA")

                val commitResp = apiService.getGitCommit(owner, repoName, baseCommitSha)
                if (!commitResp.isSuccessful) {
                    throw IllegalStateException("获取 Commit 详情失败: HTTP ${commitResp.code()}")
                }
                baseTreeSha = commitResp.body()?.tree?.sha
                    ?: throw IllegalStateException("未获取到 Tree SHA")

                val treeResp = apiService.getGitTree(owner, repoName, baseTreeSha, recursive = 1)
                if (!treeResp.isSuccessful) {
                    throw IllegalStateException("获取远程文件树失败: HTTP ${treeResp.code()}")
                }
                val nodes = treeResp.body()?.tree.orEmpty()
                for (node in nodes) {
                    if (node.type == "blob") {
                        remoteMap[node.path] = RemoteTreeBlob(
                            path = node.path,
                            sha = node.sha,
                            mode = node.mode
                        )
                    }
                }
            } else {
                onLog?.invoke("检测到空仓库，将自动初始化分支 $targetBranch")
            }

            val diffItems = mutableListOf<DiffFileItem>()
            val remoteKeepEntries = mutableListOf<RemoteTreeBlob>()

            for ((remotePath, pair) in localMap) {
                val (localFile, localSha) = pair
                val remoteNode = remoteMap[remotePath]
                if (remoteNode == null) {
                    diffItems.add(
                        DiffFileItem(
                            remotePath = remotePath,
                            localAbsolutePath = localFile.absolutePath,
                            sizeBytes = localFile.sizeBytes,
                            localSha = localSha,
                            remoteSha = null,
                            changeType = DiffChangeType.ADD
                        )
                    )
                } else if (remoteNode.sha != localSha) {
                    diffItems.add(
                        DiffFileItem(
                            remotePath = remotePath,
                            localAbsolutePath = localFile.absolutePath,
                            sizeBytes = localFile.sizeBytes,
                            localSha = localSha,
                            remoteSha = remoteNode.sha,
                            changeType = DiffChangeType.MODIFY
                        )
                    )
                } else {
                    diffItems.add(
                        DiffFileItem(
                            remotePath = remotePath,
                            localAbsolutePath = localFile.absolutePath,
                            sizeBytes = localFile.sizeBytes,
                            localSha = localSha,
                            remoteSha = remoteNode.sha,
                            changeType = DiffChangeType.UNCHANGED
                        )
                    )
                    remoteKeepEntries.add(remoteNode)
                }
            }

            for ((remotePath, remoteNode) in remoteMap) {
                if (!localMap.containsKey(remotePath)) {
                    if (strategy == SyncStrategy.MIRROR_SYNC) {
                        diffItems.add(
                            DiffFileItem(
                                remotePath = remotePath,
                                localAbsolutePath = null,
                                sizeBytes = 0L,
                                localSha = null,
                                remoteSha = remoteNode.sha,
                                changeType = DiffChangeType.DELETE
                            )
                        )
                    } else {
                        remoteKeepEntries.add(remoteNode)
                    }
                }
            }

            PushDiffSummary(
                owner = owner,
                repoName = repoName,
                targetBranch = targetBranch,
                createNewBranch = createNewBranch,
                baseBranch = baseBranch,
                strategy = strategy,
                subdirectoryPrefix = cleanPrefix,
                isEmptyRepo = isEmptyRepo,
                baseCommitSha = baseCommitSha,
                baseTreeSha = baseTreeSha,
                items = diffItems,
                remoteKeepEntries = remoteKeepEntries
            )
        }
    }

    suspend fun executePush(
        request: PushRequest,
        onProgress: (stage: PushStage, processed: Int, total: Int, percent: Int, rateLimit: String?, logLine: String?) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(PushStage.PREPARING_SHA, 0, 0, 5, null, "开始分析本地文件与远程目录树…")
            val diff = analyzeDiff(
                owner = request.owner,
                repoName = request.repoName,
                baseBranch = request.baseBranch,
                targetBranch = request.targetBranch,
                createNewBranch = request.createNewBranch,
                strategy = request.strategy,
                subdirectoryPrefix = request.subdirectoryPrefix,
                workspace = request.workspace,
                onLog = { msg -> onProgress(PushStage.DIFFING, 0, 0, 12, null, msg) }
            ).getOrThrow()

            var workingBaseCommitSha = diff.baseCommitSha
            var workingBaseTreeSha = diff.baseTreeSha
            val uploadQueue = diff.uploadItems.toMutableList()

            if (uploadQueue.isEmpty() && diff.deletedCount == 0 && !request.createNewBranch) {
                throw IllegalStateException("本地与远程完全一致，无需提交新 Commit")
            }

            // Initialize completely empty repo via Contents API first
            if (diff.isEmptyRepo && uploadQueue.isNotEmpty()) {
                val firstItem = uploadQueue.removeAt(0)
                onProgress(
                    PushStage.UPLOADING_BLOBS,
                    0,
                    uploadQueue.size + 1,
                    20,
                    null,
                    "正在初始化空仓库并写入首个文件: ${firstItem.remotePath}"
                )
                val bytes = File(firstItem.localAbsolutePath!!).readBytes()
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val initResp = apiService.putFileContent(
                    owner = request.owner,
                    repo = request.repoName,
                    path = firstItem.remotePath,
                    body = PutFileContentRequestDto(
                        message = if (uploadQueue.isEmpty()) request.commitMessage else "chore: initialize repository",
                        content = encoded,
                        branch = request.targetBranch
                    )
                )
                val initRate = initResp.headers()["X-RateLimit-Remaining"]
                if (!initResp.isSuccessful) {
                    throw IllegalStateException("初始化空仓库失败: HTTP ${initResp.code()}")
                }
                workingBaseCommitSha = initResp.body()?.commit?.sha
                if (uploadQueue.isEmpty()) {
                    val finalSha = workingBaseCommitSha ?: ""
                    onProgress(PushStage.COMPLETED, 1, 1, 100, initRate, "空仓库首次提交完成: $finalSha")
                    return@runCatching finalSha
                }
                val commitDetail = apiService.getGitCommit(request.owner, request.repoName, workingBaseCommitSha!!)
                workingBaseTreeSha = commitDetail.body()?.tree?.sha
            }

            val totalUploads = uploadQueue.size
            val uploadedBlobs = ConcurrentHashMap<String, String>()
            val completedCount = AtomicInteger(0)
            val semaphore = Semaphore(4)

            if (totalUploads > 0) {
                onProgress(PushStage.UPLOADING_BLOBS, 0, totalUploads, 20, null, "开始并发上传 $totalUploads 个变更 Blob…")
                coroutineScope {
                    uploadQueue.map { item ->
                        async {
                            semaphore.withPermit {
                                val file = File(item.localAbsolutePath!!)
                                val bytes = file.readBytes()
                                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                                val resp = apiService.createBlob(
                                    owner = request.owner,
                                    repo = request.repoName,
                                    body = CreateBlobRequestDto(content = b64, encoding = "base64")
                                )
                                val rate = resp.headers()["X-RateLimit-Remaining"]
                                if (!resp.isSuccessful) {
                                    throw IllegalStateException("上传 Blob 失败 (${item.remotePath}): HTTP ${resp.code()}")
                                }
                                val blobSha = resp.body()?.sha
                                    ?: throw IllegalStateException("Blob 响应缺少 SHA: ${item.remotePath}")
                                uploadedBlobs[item.remotePath] = blobSha

                                val done = completedCount.incrementAndGet()
                                val pct = 20 + ((done.toFloat() / totalUploads.toFloat()) * 60f).toInt()
                                onProgress(
                                    PushStage.UPLOADING_BLOBS,
                                    done,
                                    totalUploads,
                                    pct.coerceIn(20, 80),
                                    rate,
                                    "[$done/$totalUploads] HTTP ${resp.code()} | ${item.remotePath} (RateLimit: ${rate ?: "-"})"
                                )
                            }
                        }
                    }.awaitAll()
                }
            }

            // Build Tree
            onProgress(PushStage.CREATING_TREE, totalUploads, totalUploads, 85, null, "正在生成原子 Git Tree…")
            val treeItems = mutableListOf<CreateTreeItemDto>()
            for ((path, sha) in uploadedBlobs) {
                treeItems.add(CreateTreeItemDto(path = path, mode = "100644", type = "blob", sha = sha))
            }

            val treeReq = if (request.strategy == SyncStrategy.MIRROR_SYNC) {
                for (keep in diff.remoteKeepEntries) {
                    treeItems.add(CreateTreeItemDto(path = keep.path, mode = keep.mode, type = "blob", sha = keep.sha))
                }
                CreateTreeRequestDto(baseTree = null, tree = treeItems)
            } else {
                CreateTreeRequestDto(baseTree = workingBaseTreeSha, tree = treeItems)
            }

            val treeResp = apiService.createTree(request.owner, request.repoName, treeReq)
            val treeRate = treeResp.headers()["X-RateLimit-Remaining"]
            if (!treeResp.isSuccessful) {
                throw IllegalStateException("创建 Git Tree 失败: HTTP ${treeResp.code()}")
            }
            val newTreeSha = treeResp.body()?.sha ?: throw IllegalStateException("未返回 Tree SHA")
            onProgress(PushStage.CREATING_COMMIT, totalUploads, totalUploads, 90, treeRate, "Tree 创建成功: ${newTreeSha.take(7)}")

            // Create Commit
            val parents = listOfNotNull(workingBaseCommitSha)
            val commitResp = apiService.createCommit(
                owner = request.owner,
                repo = request.repoName,
                body = CreateCommitRequestDto(
                    message = request.commitMessage,
                    tree = newTreeSha,
                    parents = parents
                )
            )
            val commitRate = commitResp.headers()["X-RateLimit-Remaining"]
            if (!commitResp.isSuccessful) {
                throw IllegalStateException("创建 Commit 失败: HTTP ${commitResp.code()}")
            }
            val newCommitSha = commitResp.body()?.sha ?: throw IllegalStateException("未返回 Commit SHA")
            onProgress(PushStage.UPDATING_REF, totalUploads, totalUploads, 95, commitRate, "Commit 创建成功: ${newCommitSha.take(7)}")

            // Update or Create Ref
            val refUpdateResp = if (request.createNewBranch) {
                apiService.createRef(
                    owner = request.owner,
                    repo = request.repoName,
                    body = CreateRefRequestDto(ref = "refs/heads/${request.targetBranch}", sha = newCommitSha)
                )
            } else {
                apiService.updateRef(
                    owner = request.owner,
                    repo = request.repoName,
                    branch = request.targetBranch,
                    body = UpdateRefRequestDto(sha = newCommitSha, force = false)
                )
            }
            val refRate = refUpdateResp.headers()["X-RateLimit-Remaining"]
            if (!refUpdateResp.isSuccessful) {
                throw IllegalStateException("更新分支引用失败: HTTP ${refUpdateResp.code()}")
            }

            onProgress(
                PushStage.COMPLETED,
                totalUploads,
                totalUploads,
                100,
                refRate,
                "推送成功! 分支 ${request.targetBranch} 已更新至 ${newCommitSha.take(7)}"
            )
            newCommitSha
        }
    }
}
