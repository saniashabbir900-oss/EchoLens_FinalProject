package com.echolens.app.ui.search

import androidx.lifecycle.viewModelScope
import com.echolens.app.domain.usecase.SearchEchoesUseCase
import com.echolens.app.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchEchoesUseCase: SearchEchoesUseCase
) : BaseViewModel() {

    private val _state = MutableStateFlow<SearchState>(SearchState.Idle)
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private val _query = MutableStateFlow("")

    init {
        observeQuery()
    }

    fun onQueryChanged(query: String) {
        _query.value = query
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun observeQuery() {
        viewModelScope.launch {
            _query
                .debounce(300)
                .distinctUntilChanged()
                .flatMapLatest { query ->
                    if (query.isBlank()) {
                        _state.value = SearchState.Idle
                        flowOf(null)
                    } else {
                        _state.value = SearchState.Loading
                        searchEchoesUseCase(query)
                            .catch { _state.value = SearchState.Idle }
                    }
                }
                .collect { echoes ->
                    echoes ?: return@collect
                    val q = _query.value
                    _state.value = if (echoes.isEmpty()) SearchState.Empty(q)
                    else SearchState.Results(echoes, q)
                }
        }
    }
}
