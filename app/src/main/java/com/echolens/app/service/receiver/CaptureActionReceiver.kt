package com.echolens.app.service.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.echolens.app.service.audio.CaptureEventBus
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CaptureActionReceiver : BroadcastReceiver() {

    @Inject lateinit var captureEventBus: CaptureEventBus

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.echolens.app.ACTION_CAPTURE") {
            captureEventBus.trigger()
        }
    }
}
