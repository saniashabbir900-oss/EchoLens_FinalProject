package com.echolens.app.service.capture

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@Singleton
class CameraXCaptureHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val executor = Executors.newSingleThreadExecutor()

    suspend fun capturePhoto(outputDir: File): String? = withContext(Dispatchers.Main) {
        runCatching {
            val lifecycle = AlwaysActiveLifecycle()
            val provider: ProcessCameraProvider = suspendCoroutine { cont ->
                ProcessCameraProvider.getInstance(context).also { future ->
                    future.addListener(
                        { cont.resume(future.get()) },
                        ContextCompat.getMainExecutor(context)
                    )
                }
            }

            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            provider.bindToLifecycle(lifecycle, CameraSelector.DEFAULT_BACK_CAMERA, imageCapture)

            val outputFile = File(outputDir, "photo_${System.currentTimeMillis()}.jpg")
            val options = ImageCapture.OutputFileOptions.Builder(outputFile).build()

            val result: String? = suspendCoroutine { cont ->
                imageCapture.takePicture(
                    options,
                    executor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                            cont.resume(outputFile.absolutePath)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            cont.resume(null)
                        }
                    }
                )
            }

            provider.unbindAll()
            lifecycle.destroy()
            result
        }.getOrNull()
    }

    private class AlwaysActiveLifecycle : LifecycleOwner {
        private val registry = LifecycleRegistry(this)

        init {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        override val lifecycle: Lifecycle get() = registry

        fun destroy() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }
}
