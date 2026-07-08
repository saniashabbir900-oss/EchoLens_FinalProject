package com.echolens.app.ui.home

import com.echolens.app.domain.model.Echo

sealed class HomeState {
    object Loading : HomeState()
    object Empty : HomeState()
    data class Success(val echoes: List<Echo>) : HomeState()
    data class Error(val message: String) : HomeState()
}
