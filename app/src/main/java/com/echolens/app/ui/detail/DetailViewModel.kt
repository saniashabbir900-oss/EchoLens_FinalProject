package com.echolens.app.ui.detail

import android.util.Log
import com.echolens.app.domain.repository.EchoRepository
import com.echolens.app.domain.usecase.DeleteEchoUseCase
import com.echolens.app.domain.usecase.UpdateTranscriptionUseCase
import com.echolens.app.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject

private const val TAG = "DetailViewModel"

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val echoRepository: EchoRepository,
    private val deleteEchoUseCase: DeleteEchoUseCase,
    private val updateTranscriptionUseCase: UpdateTranscriptionUseCase
) : BaseViewModel() {

    private val _state = MutableStateFlow<DetailState>(DetailState.Loading)
    val state: StateFlow<DetailState> = _state.asStateFlow()

    fun loadEcho(id: Long) {
        Log.d(TAG, "loadEcho: id=$id")
        launchIO {
            echoRepository.observeEchoById(id).collectLatest { echo ->
                Log.d(TAG, "loadEcho: Flow emission — echo=${if (echo == null) "null" else "id=${echo.id} isTranscribed=${echo.isTranscribed} transcription='${echo.transcription.take(50)}'"}")
                _state.value = if (echo != null) DetailState.Success(echo) else DetailState.Error
            }
        }
    }

    fun deleteEcho(id: Long) {
        launchIO {
            deleteEchoUseCase(id)
            _state.value = DetailState.Deleted
        }
    }

    fun updateTranscription(id: Long, text: String) {
        launchIO {
            updateTranscriptionUseCase(id, text)
        }
    }

    fun updatePeople(id: Long, people: List<String>) {
        launchIO { echoRepository.updatePeople(id, people) }
    }
}
