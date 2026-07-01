package com.echolens.app.ui.home

import androidx.lifecycle.viewModelScope
import com.echolens.app.domain.usecase.GetEchoesUseCase
import com.echolens.app.service.audio.CaptureEventBus
import com.echolens.app.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getEchoesUseCase: GetEchoesUseCase,
    private val captureEventBus: CaptureEventBus
) : BaseViewModel() {

    private val _state = MutableStateFlow<HomeState>(HomeState.Loading)
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init {
        loadEchoes()
    }

    private fun loadEchoes() {
        viewModelScope.launch {
            getEchoesUseCase()
                .catch { _state.value = HomeState.Error(it.message ?: "Unknown error") }
                .collect { echoes ->
                    _state.value = if (echoes.isEmpty()) HomeState.Empty else HomeState.Success(echoes)
                }
        }
    }

    fun triggerCapture() {
        captureEventBus.trigger()
    }
}
