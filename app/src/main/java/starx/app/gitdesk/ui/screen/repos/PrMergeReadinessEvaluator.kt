package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.domain.model.PrCheckRun
import starx.app.gitdesk.domain.model.RepoPullRequest

enum class PrMergeReadinessLevel {
    READY,
    WARNING,
    BLOCKED,
    NEUTRAL
}

data class PrMergeReadiness(
    val level: PrMergeReadinessLevel,
    val titleZh: String,
    val titleEn: String,
    val detailZh: String,
    val detailEn: String,
    val canAttemptMerge: Boolean
)

object PrMergeReadinessEvaluator {

    fun evaluate(
        pr: RepoPullRequest,
        checkRuns: List<PrCheckRun> = emptyList()
    ): PrMergeReadiness {
        if (pr.isMerged) {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.NEUTRAL,
                titleZh = "已合并",
                titleEn = "Merged",
                detailZh = "此 Pull Request 已成功合入 ${pr.baseBranch}。",
                detailEn = "This pull request has been merged into ${pr.baseBranch}.",
                canAttemptMerge = false
            )
        }
        if (!pr.state.equals("open", ignoreCase = true)) {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.NEUTRAL,
                titleZh = "已关闭",
                titleEn = "Closed",
                detailZh = "此 Pull Request 当前处于关闭状态。",
                detailEn = "This pull request is currently closed.",
                canAttemptMerge = false
            )
        }
        if (pr.isDraft) {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.BLOCKED,
                titleZh = "草稿 PR（不可合并）",
                titleEn = "Draft PR (Not Mergeable)",
                detailZh = "需先将此 PR 标记为 Ready for Review 后才能合并。",
                detailEn = "Mark this PR as Ready for Review before merging.",
                canAttemptMerge = false
            )
        }

        val state = pr.mergeableState.trim().lowercase()
        val failedChecks = checkRuns.count {
            it.status == "completed" &&
                it.conclusion != "success" &&
                it.conclusion != "neutral" &&
                it.conclusion != "skipped"
        }
        val pendingChecks = checkRuns.count { it.status != "completed" }

        if (state == "dirty" || pr.mergeable == false) {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.BLOCKED,
                titleZh = "存在合并冲突",
                titleEn = "Merge Conflicts Detected",
                detailZh = "与目标分支 ${pr.baseBranch} 存在冲突，需先解决冲突后才能合并。",
                detailEn = "Resolve conflicts with ${pr.baseBranch} before merging.",
                canAttemptMerge = false
            )
        }

        if (state == "blocked") {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.BLOCKED,
                titleZh = "受分支保护规则拦截",
                titleEn = "Blocked by Branch Protection",
                detailZh = "目标分支 ${pr.baseBranch} 要求必需的 Code Review 或通过状态检查。",
                detailEn = "Branch ${pr.baseBranch} requires approving reviews or required checks.",
                canAttemptMerge = true
            )
        }

        if (state == "unstable" || failedChecks > 0) {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.WARNING,
                titleZh = "CI 检查存在失败项",
                titleEn = "Checks Failing",
                detailZh = if (failedChecks > 0) {
                    "当前有 $failedChecks 项检查未通过，请确认后再合并。"
                } else {
                    "部分状态检查未通过（unstable），请谨慎合并。"
                },
                detailEn = if (failedChecks > 0) {
                    "$failedChecks check(s) failed. Review before merging."
                } else {
                    "Some status checks are failing (unstable)."
                },
                canAttemptMerge = true
            )
        }

        if (state == "behind") {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.WARNING,
                titleZh = "分支落后于 ${pr.baseBranch}",
                titleEn = "Branch Out of Date",
                detailZh = "当前分支落后于基线分支，建议先同步最新提交。",
                detailEn = "This branch is behind ${pr.baseBranch}. Updating is recommended.",
                canAttemptMerge = true
            )
        }

        if (pendingChecks > 0) {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.WARNING,
                titleZh = "CI 检查进行中",
                titleEn = "Checks In Progress",
                detailZh = "仍有 $pendingChecks 项检查正在运行，建议等待完成。",
                detailEn = "$pendingChecks check(s) are still running.",
                canAttemptMerge = true
            )
        }

        if (state == "clean" || pr.mergeable == true) {
            return PrMergeReadiness(
                level = PrMergeReadinessLevel.READY,
                titleZh = "满足合并条件",
                titleEn = "Ready to Merge",
                detailZh = "无冲突且未触发分支保护拦截，可安全合入 ${pr.baseBranch}。",
                detailEn = "No conflicts and checks look good to merge into ${pr.baseBranch}.",
                canAttemptMerge = true
            )
        }

        return PrMergeReadiness(
            level = PrMergeReadinessLevel.NEUTRAL,
            titleZh = "合并状态计算中",
            titleEn = "Checking Mergeability",
            detailZh = "GitHub 正在评估此 PR 的可合并性与保护规则。",
            detailEn = "GitHub is calculating mergeability for this pull request.",
            canAttemptMerge = true
        )
    }
}
