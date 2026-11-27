package com.medialarma.app.data.hardware

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.medialarma.app.domain.hardware.CameraRepository
import com.medialarma.app.domain.hardware.CameraSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlin.math.max

/** Lo que la pantalla de la cámara entrega: su ciclo de vida y la vista donde se dibuja la vista previa. */
class CameraXSession(val lifecycleOwner: LifecycleOwner, val previewView: PreviewView) : CameraSession

/**
 * Cámara trasera con CameraX. La foto se reduce a 1280 px por lado y se comprime en JPEG (calidad 80),
 * unos 150-300 KB: muy por debajo del límite de 2 MB de la API.
 */
class CameraXCameraRepository(private val context: Context) : CameraRepository {

    private var provider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null

    override suspend fun open(session: CameraSession): Result<Unit> = withContext(Dispatchers.Main) {
        val cameraSession = session as? CameraXSession
            ?: return@withContext Result.failure(IllegalArgumentException("Sesión de cámara no válida"))
        try {
            val cameraProvider = ProcessCameraProvider.awaitInstance(context)
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(cameraSession.previewView.surfaceProvider) }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                cameraSession.lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture
            )
            provider = cameraProvider
            imageCapture = capture
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e) // por ejemplo, el teléfono no tiene cámara trasera
        }
    }

    override suspend fun takePhoto(): Result<ByteArray> {
        val capture = imageCapture ?: return Result.failure(IllegalStateException("La cámara no está abierta"))
        val image = suspendCancellableCoroutine { cont ->
            capture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) = cont.resume(Result.success(image))
                    override fun onError(exception: ImageCaptureException) = cont.resume(Result.failure(exception))
                }
            )
        }
        return image.mapCatching { proxy ->
            withContext(Dispatchers.Default) { proxy.use { toJpeg(it.toBitmap(), it.imageInfo.rotationDegrees) } }
        }
    }

    /** Libera la cámara (al salir de la pantalla). Llamarlo dos veces no pasa nada. */
    override fun close() {
        provider?.unbindAll()
        provider = null
        imageCapture = null
    }

    private fun toJpeg(source: Bitmap, rotationDegrees: Int): ByteArray {
        val scale = MAX_SIDE.toFloat() / max(source.width, source.height)
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        }
        val output = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        return ByteArrayOutputStream().use { out ->
            output.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            if (output !== source) output.recycle()
            source.recycle()
            out.toByteArray()
        }
    }

    private companion object {
        const val MAX_SIDE = 1280
        const val JPEG_QUALITY = 80
    }
}

