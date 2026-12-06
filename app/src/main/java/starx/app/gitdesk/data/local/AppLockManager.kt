package starx.app.gitdesk.data.local

import android.app.KeyguardManager
import android.content.Context
import android.content.SharedPreferences
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppLockManager @Inject constructor(
    private val prefs: SharedPreferences
) {
    private val _isEnabled = MutableStateFlow(prefs.getBoolean(KEY_APP_LOCK_ENABLED, false))
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _isUnlocked = MutableStateFlow(!_isEnabled.value)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
        _isEnabled.value = enabled
        if (!enabled) {
            _isUnlocked.value = true
        }
    }

    fun markUnlocked() {
        _isUnlocked.value = true
    }

    fun lockIfEnabled() {
        if (_isEnabled.value) {
            _isUnlocked.value = false
        }
    }

    fun canAuthenticate(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            if (bm != null) {
                val res = bm.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                return res == BiometricManager.BIOMETRIC_SUCCESS
            }
        }
        val km = context.getSystemService(KeyguardManager::class.java)
        return km?.isDeviceSecure == true
    }

    fun authenticate(
        context: Context,
        title: String = "验证身份以解锁 GitDesk",
        subtitle: String = "保护您的 GitHub Token、签名模板与 AI 密钥",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("当前 Android 版本低于 9.0，不支持系统生物识别锁")
            return
        }
        val executor = context.mainExecutor
        val cancellationSignal = CancellationSignal()
        val builder = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        } else {
            builder.setNegativeButton("取消", executor) { _, _ ->
                onError("已取消验证")
            }
        }

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                _isUnlocked.value = true
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onError(errString?.toString()?.ifBlank { "验证未完成" } ?: "验证未完成")
            }

            override fun onAuthenticationFailed() {
                onError("生物识别未匹配，请重试")
            }
        }

        runCatching {
            builder.build().authenticate(cancellationSignal, executor, callback)
        }.onFailure { err ->
            onError(err.message ?: "无法调起系统生物识别验证")
        }
    }

    companion object {
        private const val KEY_APP_LOCK_ENABLED = "app_lock_biometric_enabled"
    }
}
