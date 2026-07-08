package com.echolens.app.ui.detail

import com.echolens.app.domain.model.Echo

sealed class DetailState {
    object Loading : DetailState()
    data class Success(val echo: Echo) : DetailState()
    object Error : DetailState()
    object Deleted : DetailState()
}
