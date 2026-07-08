package com.echolens.app.service.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.echolens.app.data.preferences.AppPreferences
import com.echolens.app.service.audio.AudioCaptureService
import com.echolens.app.service.capture.FloatingBubbleService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var appPreferences: AppPreferences

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        if (appPreferences.hasCompletedOnboardingBlocking()) {
            context.startForegroundService(Intent(context, AudioCaptureService::class.java))
            context.startForegroundService(Intent(context, FloatingBubbleService::class.java))
        }
    }
}
