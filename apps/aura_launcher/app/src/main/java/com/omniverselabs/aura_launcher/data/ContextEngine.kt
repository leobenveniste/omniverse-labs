package com.omniverselabs.aura_launcher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

enum class ContextualMode {
    NORMAL,
    AUDIO_FOCUS,
    NIGHT_CALM
}

data class AuraContextState(
    val activeMode: ContextualMode = ContextualMode.NORMAL
)

class ContextEngine(@Suppress("UNUSED_PARAMETER") context: Context) {
    private val _state = MutableStateFlow(AuraContextState())
    val state: StateFlow<AuraContextState> = _state.asStateFlow()

    private var nightCalmEnabled = true

    fun updateSettings(nightCalm: Boolean) {
        nightCalmEnabled = nightCalm
        refreshState()
    }

    fun startObserving() {
        refreshState()
    }

    fun stopObserving() = Unit

    fun refreshState() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        _state.value = AuraContextState(
            activeMode = selectContextualMode(
                hasAudio = false,
                hourOfDay = hour,
                nightCalm = nightCalmEnabled
            )
        )
    }

    companion object {
        fun selectContextualMode(
            hasAudio: Boolean,
            hourOfDay: Int,
            nightCalm: Boolean
        ): ContextualMode {
            if (hasAudio) return ContextualMode.AUDIO_FOCUS
            if (nightCalm && (hourOfDay >= 22 || hourOfDay < 7)) return ContextualMode.NIGHT_CALM
            return ContextualMode.NORMAL
        }
    }
}
