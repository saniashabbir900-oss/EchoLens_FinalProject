package com.echolens.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("echolens_prefs")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val hasCompletedOnboarding: Flow<Boolean> =
        context.dataStore.data.map { it[KEY_ONBOARDING_DONE] ?: false }

    val autoTranscribe: Flow<Boolean> =
        context.dataStore.data.map { it[KEY_AUTO_TRANSCRIBE] ?: true }

    val showBubble: Flow<Boolean> =
        context.dataStore.data.map { it[KEY_SHOW_BUBBLE] ?: true }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    suspend fun setAutoTranscribe(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_TRANSCRIBE] = enabled }
    }

    suspend fun setShowBubble(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_BUBBLE] = show }
    }

    fun hasCompletedOnboardingBlocking(): Boolean = runCatching {
        context.getSharedPreferences("echolens_sync_prefs", Context.MODE_PRIVATE)
            .getBoolean("onboarding_done", false)
    }.getOrDefault(false)

    suspend fun setOnboardingDoneSync(done: Boolean) {
        setOnboardingDone(done)
        context.getSharedPreferences("echolens_sync_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("onboarding_done", done).apply()
    }

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_AUTO_TRANSCRIBE = booleanPreferencesKey("auto_transcribe")
        private val KEY_SHOW_BUBBLE = booleanPreferencesKey("show_bubble")
    }
}
