package com.ironvault.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ClipboardBannerState(
    val label: String = "",
    val secondsRemaining: Int = 0,
    val totalSeconds: Int = ClipboardGuard.AUTO_CLEAR_SECONDS
) {
    val isActive: Boolean get() = secondsRemaining > 0
}

class ClipboardGuard(
    context: Context,
    private val scope: CoroutineScope
) {
    private val clipboard =
        context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    private val _state = MutableStateFlow(ClipboardBannerState())
    val state: StateFlow<ClipboardBannerState> = _state.asStateFlow()

    private var timerJob: Job? = null

    fun copySensitive(label: String, secret: String) {
        val clip = ClipData.newPlainText("IronVault", secret).apply {
            val extras = PersistableBundle()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            } else {
                extras.putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
            description.extras = extras
        }
        clipboard.setPrimaryClip(clip)

        timerJob?.cancel()
        timerJob = scope.launch {
            for (sec in AUTO_CLEAR_SECONDS downTo 1) {
                _state.value = ClipboardBannerState(
                    label = label,
                    secondsRemaining = sec,
                    totalSeconds = AUTO_CLEAR_SECONDS
                )
                delay(1_000L)
            }
            clearNow()
        }
    }

    fun clearNow() {
        timerJob?.cancel()
        timerJob = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip()
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
        _state.value = ClipboardBannerState()
    }

    companion object {
        const val AUTO_CLEAR_SECONDS = 30
    }
}
