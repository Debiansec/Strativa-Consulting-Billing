package com.example.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.util.UUID

enum class BiometricHardwareState {
    READY,
    NONE_ENROLLED,
    NO_HARDWARE,
    HARDWARE_UNAVAILABLE,
    UNKNOWN
}

data class BiometricHardwareInfo(
    val state: BiometricHardwareState,
    val isHardwarePresent: Boolean,
    val canAuthenticate: Boolean,
    val sensorType: String = "Capacitive / In-Display Optical Fingerprint Hardware",
    val securityLevelText: String = "Class 3 Strong Biometric Security",
    val description: String
)

object BiometricAuthManager {

    fun getHardwareInfo(context: Context): BiometricHardwareInfo {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

        return when (val result = biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                BiometricHardwareInfo(
                    state = BiometricHardwareState.READY,
                    isHardwarePresent = true,
                    canAuthenticate = true,
                    description = "Mobile Fingerprint Security Hardware Detected & Ready for Enrollment."
                )
            }
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                BiometricHardwareInfo(
                    state = BiometricHardwareState.NONE_ENROLLED,
                    isHardwarePresent = true,
                    canAuthenticate = false,
                    description = "Fingerprint sensor detected. No fingerprint enrolled in mobile device system settings."
                )
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                BiometricHardwareInfo(
                    state = BiometricHardwareState.NO_HARDWARE,
                    isHardwarePresent = false,
                    canAuthenticate = false,
                    description = "Device does not possess physical fingerprint hardware."
                )
            }
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                BiometricHardwareInfo(
                    state = BiometricHardwareState.HARDWARE_UNAVAILABLE,
                    isHardwarePresent = true,
                    canAuthenticate = false,
                    description = "Fingerprint hardware sensor is currently busy or unavailable."
                )
            }
            else -> {
                BiometricHardwareInfo(
                    state = BiometricHardwareState.UNKNOWN,
                    isHardwarePresent = true,
                    canAuthenticate = false,
                    description = "Biometric status code: $result"
                )
            }
        }
    }

    fun generateHardwareKey(): String {
        val randomHex = UUID.randomUUID().toString().take(8).uppercase()
        return "FP_SECURE_HW_$randomHex"
    }

    fun promptBiometricAuthentication(
        activity: FragmentActivity,
        title: String = "Strativa Biometric Authorization",
        subtitle: String = "Scan registered fingerprint on sensor",
        negativeButtonText: String = "Use Password Instead",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val biometricPrompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError("Biometric scan cancelled/error ($errorCode): $errString")
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Fingerprint not recognized. Please try again.")
            }
        })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()

        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            onError("Unable to launch biometric prompt: ${e.localizedMessage}")
        }
    }
}
