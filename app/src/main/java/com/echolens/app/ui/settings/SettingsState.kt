package com.echolens.app.ui.settings

data class SettingsState(
    val autoTranscribe: Boolean = true,
    val showBubble: Boolean = true,
    val isClearing: Boolean = false
)
