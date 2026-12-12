package com.ald.sakuai.ui.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.theme.Saku

/**
 * The phone's own lock (fingerprint, face, PIN, pattern or password) guards the app.
 * Android's built-in prompt is used, so no extra library and no PIN of Saku AI's own to forget.
 */
object AppLock {
    /** Locked again after the app has been out of sight this long; short trips (file picker, camera) do not lock. */
    const val GRACE_MILLIS = 30_000L

    /** False when the phone itself has no screen lock: there is then nothing to ask for. */
    fun available(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    /** True while Android's prompt (or its PIN screen) is up, so leaving for it does not count as leaving the app. */
    @Volatile
    var prompting = false
        private set

    fun authenticate(activity: Activity, title: String, onSuccess: () -> Unit, onFailure: (String) -> Unit = {}) {
        prompting = true
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(
            CancellationSignal(),
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    prompting = false
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    prompting = false
                    onFailure(errString?.toString() ?: "Tidak bisa membuka kunci.")
                }
            },
        )
    }
}

/** Covers the whole app and takes every touch until unlocked. */
@Composable
fun LockScreen(attempt: Int, onUnlock: () -> Unit) {
    // Asks right away each time the lock appears; the button is there if the prompt was dismissed.
    LaunchedEffect(attempt) { onUnlock() }
    Box(
        Modifier.fillMaxSize().background(Saku.Background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.safeDrawingPadding().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(painterResource(R.drawable.logo_saku), contentDescription = null, modifier = Modifier.size(72.dp))
            Text("Saku AI terkunci", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Buka dengan sidik jari, wajah, atau kunci layar HP.",
                color = Saku.TextMuted, fontSize = 14.sp, textAlign = TextAlign.Center,
            )
            Box(Modifier.padding(top = 10.dp)) { PrimaryButton("Buka kunci", onClick = onUnlock) }
        }
    }
}
