package starx.app.gitdesk.ui.screen.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.data.local.SecretTemplateStorage
import starx.app.gitdesk.domain.model.RepoSecret
import starx.app.gitdesk.domain.model.RepoVariable
import starx.app.gitdesk.domain.model.SecretMappingPreview
import starx.app.gitdesk.domain.model.SigningSecretTemplate
import starx.app.gitdesk.domain.repository.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import starx.app.gitdesk.ui.i18n.I18nCatalog

data class SecretsUiState(
    val owner: String = "",
    val repoName: String = "",
    val secrets: List<RepoSecret> = emptyList(),
    val variables: List<RepoVariable> = emptyList(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val selectedTemplateId: String? = null,
    val selectedPrefix: String? = null,
    val mappingPreview: SecretMappingPreview = SecretMappingPreview(),
    val customKeystoreBase64Name: String = "KEYSTORE_BASE64",
    val customKeystorePasswordName: String = "KEYSTORE_PASSWORD",
    val customKeyAliasName: String = "KEY_ALIAS",
    val customKeyPasswordName: String = "KEY_PASSWORD",
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class SecretsViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val secretTemplateStorage: SecretTemplateStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecretsUiState())
    val uiState: StateFlow<SecretsUiState> = _uiState.asStateFlow()

    val templates: StateFlow<List<SigningSecretTemplate>> = secretTemplateStorage.templates

    fun openRepo(owner: String, repoName: String) {
        val currentTemplates = templates.value
        val defaultTplId = _uiState.value.selectedTemplateId
            ?.takeIf { id -> currentTemplates.any { it.id == id } }
            ?: currentTemplates.firstOrNull()?.id

        _uiState.value = SecretsUiState(
            owner = owner,
            repoName = repoName,
            isLoading = true,
            selectedTemplateId = defaultTplId
        )
        loadSecrets(owner, repoName)
        loadVariables(owner, repoName)
    }

    fun refresh() {
        val s = _uiState.value
        if (s.owner.isBlank() || s.repoName.isBlank()) return
        loadSecrets(s.owner, s.repoName)
        loadVariables(s.owner, s.repoName)
    }

    private fun loadSecrets(owner: String, repoName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            gitHubRepository.listRepoSecrets(owner, repoName)
                .onSuccess { list ->
                    val prefix = _uiState.value.selectedPrefix
                    val preview = secretTemplateStorage.matchSecretNames(
                        existingNames = list.map { it.name },
                        preferredPrefix = prefix
                    )
                    _uiState.update {
                        it.copy(
                            secrets = list,
                            isLoading = false,
                            mappingPreview = preview,
                            customKeystoreBase64Name = preview.keystoreBase64Name,
                            customKeystorePasswordName = preview.keystorePasswordName,
                            customKeyAliasName = preview.keyAliasName,
                            customKeyPasswordName = preview.keyPasswordName
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: I18nCatalog.t("获取 Secrets 失败（请确认 Token 具备 Secrets 权限）", "Failed to load Secrets (ensure Token has Secrets permission)")
                        )
                    }
                }
        }
    }

    fun selectTemplate(templateId: String) {
        _uiState.update { it.copy(selectedTemplateId = templateId, statusMessage = null, errorMessage = null) }
    }

    fun selectPrefix(prefix: String?) {
        val existing = _uiState.value.secrets.map { it.name }
        val preview = secretTemplateStorage.matchSecretNames(existing, prefix)
        _uiState.update {
            it.copy(
                selectedPrefix = prefix,
                mappingPreview = preview,
                customKeystoreBase64Name = preview.keystoreBase64Name,
                customKeystorePasswordName = preview.keystorePasswordName,
                customKeyAliasName = preview.keyAliasName,
                customKeyPasswordName = preview.keyPasswordName
            )
        }
    }

    fun updateMappingNames(
        keystoreBase64Name: String,
        keystorePasswordName: String,
        keyAliasName: String,
        keyPasswordName: String
    ) {
        _uiState.update {
            it.copy(
                customKeystoreBase64Name = keystoreBase64Name,
                customKeystorePasswordName = keystorePasswordName,
                customKeyAliasName = keyAliasName,
                customKeyPasswordName = keyPasswordName
            )
        }
    }

    fun applySelectedTemplate() {
        val s = _uiState.value
        val template = templates.value.firstOrNull { it.id == s.selectedTemplateId }
            ?: templates.value.firstOrNull()
        if (template == null) {
            _uiState.update { it.copy(errorMessage = I18nCatalog.t("请先选择或创建一个签名密钥模板", "Please select or create a signing template first")) }
            return
        }

        val entries = listOf(
            s.customKeystoreBase64Name.trim() to template.keystoreBase64,
            s.customKeystorePasswordName.trim() to template.keystorePassword,
            s.customKeyAliasName.trim() to template.keyAlias,
            s.customKeyPasswordName.trim() to template.keyPassword
        ).filter { (name, value) -> name.isNotBlank() && value.isNotBlank() }

        if (entries.isEmpty()) {
            _uiState.update { it.copy(errorMessage = I18nCatalog.t("没有可写入的有效密钥字段", "No valid secret fields to write")) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            var successCount = 0
            for ((name, value) in entries) {
                val res = gitHubRepository.upsertRepoSecret(s.owner, s.repoName, name, value)
                if (res.isFailure) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = I18nCatalog.t("写入 $name 失败: ${res.exceptionOrNull()?.message ?: "未知错误"}", "Failed to write $name: ${res.exceptionOrNull()?.message ?: "Unknown error"}")
                        )
                    }
                    return@launch
                }
                successCount++
            }
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    statusMessage = I18nCatalog.t("已加密并写入 $successCount 项签名 Secret", "Encrypted & wrote $successCount signing secret(s)")
                )
            }
            loadSecrets(s.owner, s.repoName)
        }
    }

    fun upsertSingleSecret(name: String, value: String) {
        val s = _uiState.value
        val trimmedName = name.trim()
        if (trimmedName.isBlank() || value.isEmpty()) {
            _uiState.update { it.copy(errorMessage = I18nCatalog.t("Secret 名称与值不能为空", "Secret name and value are required")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            gitHubRepository.upsertRepoSecret(s.owner, s.repoName, trimmedName, value)
                .onSuccess {
                    _uiState.update {
                        it.copy(isSubmitting = false, statusMessage = I18nCatalog.t("已保存 Secret: $trimmedName", "Saved Secret: $trimmedName"))
                    }
                    loadSecrets(s.owner, s.repoName)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isSubmitting = false, errorMessage = err.message ?: I18nCatalog.t("保存 Secret 失败", "Failed to save Secret"))
                    }
                }
        }
    }

    fun deleteSecret(name: String) {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            gitHubRepository.deleteRepoSecret(s.owner, s.repoName, name)
                .onSuccess {
                    _uiState.update {
                        it.copy(isSubmitting = false, statusMessage = I18nCatalog.t("已删除 Secret: $name", "Deleted Secret: $name"))
                    }
                    loadSecrets(s.owner, s.repoName)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isSubmitting = false, errorMessage = err.message ?: I18nCatalog.t("删除 Secret 失败", "Failed to delete Secret"))
                    }
                }
        }
    }

    fun saveTemplate(template: SigningSecretTemplate) {
        secretTemplateStorage.upsertTemplate(template)
        if (_uiState.value.selectedTemplateId == null) {
            _uiState.update { it.copy(selectedTemplateId = template.id) }
        }
    }

    fun deleteTemplate(id: String) {
        secretTemplateStorage.deleteTemplate(id)
    }

    private fun loadVariables(owner: String, repoName: String) {
        viewModelScope.launch {
            gitHubRepository.listRepoVariables(owner, repoName)
                .onSuccess { list ->
                    _uiState.update { it.copy(variables = list) }
                }
        }
    }

    fun upsertVariable(name: String, value: String, isEdit: Boolean) {
        val s = _uiState.value
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = I18nCatalog.t("Variable 名称不能为空", "Variable name is required")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            val result = if (isEdit) {
                gitHubRepository.updateRepoVariable(s.owner, s.repoName, trimmed, value)
            } else {
                gitHubRepository.createRepoVariable(s.owner, s.repoName, trimmed, value)
            }
            result.onSuccess {
                _uiState.update { it.copy(isSubmitting = false, statusMessage = I18nCatalog.t("已保存 Variable: $trimmed", "Saved Variable: $trimmed")) }
                loadVariables(s.owner, s.repoName)
            }.onFailure { err ->
                _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message ?: I18nCatalog.t("保存 Variable 失败", "Failed to save Variable")) }
            }
        }
    }

    fun deleteVariable(name: String) {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            gitHubRepository.deleteRepoVariable(s.owner, s.repoName, name)
                .onSuccess {
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = I18nCatalog.t("已删除 Variable: $name", "Deleted Variable: $name")) }
                    loadVariables(s.owner, s.repoName)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message ?: I18nCatalog.t("删除 Variable 失败", "Failed to delete Variable")) }
                }
        }
    }
}
