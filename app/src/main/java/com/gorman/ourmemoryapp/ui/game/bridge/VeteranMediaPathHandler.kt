package com.gorman.ourmemoryapp.ui.game.bridge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.webkit.WebResourceResponse
import androidx.webkit.WebViewAssetLoader
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.gorman.ourmemoryapp.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

class VeteranMediaPathHandler(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
    private val resolvePortraitUrl: suspend (String) -> String?
) : WebViewAssetLoader.PathHandler {

    private val placeholderBytes: ByteArray by lazy { encodePlaceholder() }

    override fun handle(path: String): WebResourceResponse? {
        if (!path.startsWith(VETERAN_PREFIX)) return null
        val veteranId = path.removePrefix(VETERAN_PREFIX).substringBefore('?').trim()
        if (veteranId.isEmpty()) return placeholderResponse()
        val bytes = runBlocking(ioDispatcher) {
            withTimeoutOrNull(FETCH_TIMEOUT_MILLIS) { loadPortraitBytes(veteranId) }
        }
        return if (bytes != null) {
            WebResourceResponse(MIME_IMAGE_JPEG, null, ByteArrayInputStream(bytes))
        } else {
            placeholderResponse()
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    private suspend fun loadPortraitBytes(veteranId: String): ByteArray? {
        val portraitUrl = runCatching { resolvePortraitUrl(veteranId) }
            .getOrElse { error ->
                if (error is CancellationException) throw error
                null
            }
            ?.takeIf { it.isNotBlank() } ?: return null
        val diskBytes = readFromDiskCache(portraitUrl)
        if (diskBytes != null) return diskBytes
        return fetchViaCoil(portraitUrl)
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun readFromDiskCache(url: String): ByteArray? {
        val snapshot = context.imageLoader.diskCache?.openSnapshot(url) ?: return null
        return snapshot.use { entry ->
            val file = File(entry.data.toString())
            if (file.exists()) file.readBytes() else null
        }
    }

    private suspend fun fetchViaCoil(url: String): ByteArray? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(TARGET_PORTRAIT_PX)
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return null
        val bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return null
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        return output.toByteArray()
    }

    private fun encodePlaceholder(): ByteArray {
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.portrait_placeholder)
        val output = ByteArrayOutputStream()
        bitmap?.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)
        return output.toByteArray()
    }

    private fun placeholderResponse() =
        WebResourceResponse(MIME_IMAGE_PNG, null, ByteArrayInputStream(placeholderBytes))

    companion object {
        private const val VETERAN_PREFIX = "veteran/"
        private const val MIME_IMAGE_JPEG = "image/jpeg"
        private const val MIME_IMAGE_PNG = "image/png"
        private const val TARGET_PORTRAIT_PX = 256
        private const val JPEG_QUALITY = 85
        private const val PNG_QUALITY = 100
        private const val FETCH_TIMEOUT_MILLIS = 4000L
    }
}
