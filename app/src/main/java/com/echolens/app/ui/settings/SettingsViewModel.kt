package com.echolens.app.ui.settings

import androidx.lifecycle.viewModelScope
import com.echolens.app.data.preferences.AppPreferences
import com.echolens.app.domain.usecase.DeleteAllEchoesUseCase
import com.echolens.app.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val deleteAllEchoesUseCase: DeleteAllEchoesUseCase
) : BaseViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(appPreferences.autoTranscribe, appPreferences.showBubble) { auto, bubble ->
                SettingsState(autoTranscribe = auto, showBubble = bubble)
            }.collect { _state.value = it }
        }
    }

    fun setAutoTranscribe(enabled: Boolean) {
        launchIO { appPreferences.setAutoTranscribe(enabled) }
    }

    fun setShowBubble(show: Boolean) {
        launchIO { appPreferences.setShowBubble(show) }
    }

    fun clearAllData(onDone: () -> Unit) {
        _state.value = _state.value.copy(isClearing = true)
        launchIO {
            deleteAllEchoesUseCase()
            _state.value = _state.value.copy(isClearing = false)
            launchMain { onDone() }
        }
    }
}
