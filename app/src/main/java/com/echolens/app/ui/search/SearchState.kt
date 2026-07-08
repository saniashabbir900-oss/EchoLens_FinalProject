package com.echolens.app.ui.search

import com.echolens.app.domain.model.Echo

sealed class SearchState {
    object Idle : SearchState()
    object Loading : SearchState()
    data class Results(val echoes: List<Echo>, val query: String) : SearchState()
    data class Empty(val query: String) : SearchState()
}
