package com.interstellar.proxy.ui

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.interstellar.proxy.R
import com.interstellar.proxy.data.Settings

/**
 * 可选应用锁：系统生物识别 / 设备凭据。默认关；不自造密码。
 */
object AppLock {
    @Volatile
    var unlockedThisSession: Boolean = false

    fun canAuthenticate(activity: FragmentActivity): Int {
        val mgr = BiometricManager.from(activity)
        return mgr.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        )
    }

    fun authenticate(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onFail: () -> Unit,
    ) {
        if (!Settings.appLockEnabled) {
            unlockedThisSession = true
            onSuccess()
            return
        }
        if (unlockedThisSession) {
            onSuccess()
            return
        }
        val status = canAuthenticate(activity)
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            // 设备无可用凭据时不挡进入，避免把自己锁死
            unlockedThisSession = true
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlockedThisSession = true
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        onFail()
                    } else {
                        onFail()
                    }
                }

                override fun onAuthenticationFailed() {
                    // keep prompt open; no-op
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.app_lock_title))
            .setSubtitle(activity.getString(R.string.app_lock_subtitle))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            .build()
        prompt.authenticate(info)
    }

    fun lockOnBackground() {
        if (Settings.appLockEnabled) unlockedThisSession = false
    }
}
