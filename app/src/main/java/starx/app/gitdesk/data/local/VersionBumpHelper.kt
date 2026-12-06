package starx.app.gitdesk.data.local

data class DetectedProjectVersion(
    val filePath: String,
    val fileSha: String,
    val rawContent: String,
    val currentVersionName: String,
    val currentVersionCode: Int?,
    val suggestedVersionName: String,
    val suggestedVersionCode: Int?
)

object VersionBumpHelper {

    private val gradleVersionNameRegex = Regex("""(versionName\s*=\s*")([^"]+)(")""")
    private val gradleVersionCodeRegex = Regex("""(versionCode\s*=\s*)(\d+)""")
    private val gradleArchivesNameRegex = Regex("""(archivesName\.set\("[^"]*?-v)([^"]+)("\))""")
    private val packageJsonVersionRegex = Regex("""("version"\s*:\s*")([^"]+)(")""")

    fun incrementPatchVersion(version: String): String {
        val clean = version.trim().removePrefix("v").removePrefix("V")
        val parts = clean.split(".")
        if (parts.isEmpty()) return "1.0.1"
        val lastNum = parts.last().toIntOrNull() ?: return "$clean.1"
        return (parts.dropLast(1) + (lastNum + 1).toString()).joinToString(".")
    }

    fun detectFromGradleKts(filePath: String, fileSha: String, content: String): DetectedProjectVersion? {
        val nameMatch = gradleVersionNameRegex.find(content) ?: return null
        val curName = nameMatch.groupValues[2]
        val curCode = gradleVersionCodeRegex.find(content)?.groupValues?.get(2)?.toIntOrNull()
        return DetectedProjectVersion(
            filePath = filePath,
            fileSha = fileSha,
            rawContent = content,
            currentVersionName = curName,
            currentVersionCode = curCode,
            suggestedVersionName = incrementPatchVersion(curName),
            suggestedVersionCode = curCode?.plus(1)
        )
    }

    fun detectFromPackageJson(filePath: String, fileSha: String, content: String): DetectedProjectVersion? {
        val nameMatch = packageJsonVersionRegex.find(content) ?: return null
        val curName = nameMatch.groupValues[2]
        return DetectedProjectVersion(
            filePath = filePath,
            fileSha = fileSha,
            rawContent = content,
            currentVersionName = curName,
            currentVersionCode = null,
            suggestedVersionName = incrementPatchVersion(curName),
            suggestedVersionCode = null
        )
    }

    fun applyVersionBump(
        filePath: String,
        content: String,
        newVersionName: String,
        newVersionCode: Int?
    ): String {
        val cleanName = newVersionName.trim().removePrefix("v").removePrefix("V")
        return if (filePath.endsWith(".gradle.kts", ignoreCase = true) || filePath.endsWith(".gradle", ignoreCase = true)) {
            var updated = gradleVersionNameRegex.replace(content) { m ->
                "${m.groupValues[1]}$cleanName${m.groupValues[3]}"
            }
            updated = gradleArchivesNameRegex.replace(updated) { m ->
                "${m.groupValues[1]}$cleanName${m.groupValues[3]}"
            }
            if (newVersionCode != null) {
                updated = gradleVersionCodeRegex.replace(updated) { m ->
                    "${m.groupValues[1]}$newVersionCode"
                }
            }
            updated
        } else {
            packageJsonVersionRegex.replace(content) { m ->
                "${m.groupValues[1]}$cleanName${m.groupValues[3]}"
            }
        }
    }
}
