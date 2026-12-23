package com.sazumi.kittera.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.PorterDuff
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

suspend fun convertMedia(
    sazumi_context: Context,
    sazumi_media: MediaInfo,
    sazumi_folder: File,
    sazumi_on_progress: (Float) -> Unit
): File {
    withContext(Dispatchers.IO) { sazumi_folder.mkdirs() }
    return if (sazumi_media.sazumi_kind == MediaKind.Photo) {
        File(sazumi_folder, "${sazumi_media.sazumi_id}.jpg").also {
            convertPhoto(sazumi_context, sazumi_media.sazumi_uri, it)
        }
    } else {
        File(sazumi_folder, "${sazumi_media.sazumi_id}.mp4").also {
            convertVideo(sazumi_context, sazumi_media, it, sazumi_on_progress)
        }
    }
}

private suspend fun convertPhoto(sazumi_context: Context, sazumi_uri: Uri, sazumi_output: File) =
    withContext(Dispatchers.IO) {
        try {
            val sazumi_bitmap = decodePhoto(sazumi_context, sazumi_uri)
            if (sazumi_bitmap.hasAlpha()) {
                Canvas(sazumi_bitmap).drawColor(Color.WHITE, PorterDuff.Mode.DST_OVER)
            }
            val sazumi_saved = sazumi_output.outputStream().use {
                sazumi_bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)
            }
            if (!sazumi_saved) throw KitteraException("This photo couldn't be converted.")
            sazumi_bitmap.recycle()
        } catch (sazumi_error: OutOfMemoryError) {
            throw KitteraException("This photo is too large for your phone to convert.")
        } catch (sazumi_error: IOException) {
            throw KitteraException("This photo couldn't be converted. Check your free storage and try again.")
        }
    }

private fun decodePhoto(sazumi_context: Context, sazumi_uri: Uri): Bitmap {
    val sazumi_resolver = sazumi_context.contentResolver
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(sazumi_resolver, sazumi_uri)) { sazumi_decoder, _, _ ->
            sazumi_decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            sazumi_decoder.isMutableRequired = true
            sazumi_decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }
    }
    val sazumi_options = BitmapFactory.Options().apply { inMutable = true }
    val sazumi_bitmap = sazumi_resolver.openInputStream(sazumi_uri)?.use {
        BitmapFactory.decodeStream(it, null, sazumi_options)
    } ?: throw KitteraException("This photo format isn't supported on your phone.")
    val sazumi_rotation = readRotation(sazumi_context, sazumi_uri)
    if (sazumi_rotation == 0) return sazumi_bitmap
    val sazumi_matrix = Matrix().apply { postRotate(sazumi_rotation.toFloat()) }
    val sazumi_turned = Bitmap.createBitmap(
        sazumi_bitmap, 0, 0, sazumi_bitmap.width, sazumi_bitmap.height, sazumi_matrix, true
    )
    if (sazumi_turned !== sazumi_bitmap) sazumi_bitmap.recycle()
    return sazumi_turned
}

@OptIn(UnstableApi::class)
private suspend fun convertVideo(
    sazumi_context: Context,
    sazumi_media: MediaInfo,
    sazumi_output: File,
    sazumi_on_progress: (Float) -> Unit
) = withContext(Dispatchers.Main) {
    coroutineScope {
        val sazumi_result = CompletableDeferred<ExportResult>()
        val sazumi_builder = Transformer.Builder(sazumi_context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    sazumi_result.complete(exportResult)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    sazumi_result.completeExceptionally(
                        KitteraException("Your phone couldn't convert this video. Save it as MP4 (H.264) and try again.")
                    )
                }
            })
        if (!sazumi_media.sazumi_h264) {
            sazumi_builder.setEncoderFactory(
                DefaultEncoderFactory.Builder(sazumi_context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder().setBitrate(targetBitrate(sazumi_media)).build()
                    )
                    .build()
            )
        }
        val sazumi_transformer = sazumi_builder.build()
        val sazumi_item = EditedMediaItem.Builder(MediaItem.fromUri(sazumi_media.sazumi_uri)).build()

        try {
            if (sazumi_media.sazumi_h264) {
                sazumi_transformer.start(sazumi_item, sazumi_output.absolutePath)
            } else {
                val sazumi_sequence = if (sazumi_media.sazumi_audio) {
                    EditedMediaItemSequence.withAudioAndVideoFrom(listOf(sazumi_item))
                } else {
                    EditedMediaItemSequence.withVideoFrom(listOf(sazumi_item))
                }
                val sazumi_composition = Composition.Builder(sazumi_sequence)
                    .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
                    .build()
                sazumi_transformer.start(sazumi_composition, sazumi_output.absolutePath)
            }

            val sazumi_polling = launch {
                val sazumi_holder = ProgressHolder()
                while (isActive) {
                    if (sazumi_transformer.getProgress(sazumi_holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                        sazumi_on_progress(sazumi_holder.progress / 100f)
                    }
                    delay(200)
                }
            }
            val sazumi_export = try {
                sazumi_result.await()
            } finally {
                sazumi_polling.cancel()
            }
            if (isReduced(sazumi_media, sazumi_export)) {
                throw KitteraException("Your phone can't convert this video at its original resolution.")
            }
            sazumi_on_progress(1f)
        } finally {
            if (!sazumi_result.isCompleted) sazumi_transformer.cancel()
        }
    }
}

private fun targetBitrate(sazumi_media: MediaInfo): Int {
    val sazumi_pixels = sazumi_media.sazumi_width.toLong() * sazumi_media.sazumi_height
    val sazumi_minimum = sazumi_pixels * 4
    return maxOf(sazumi_media.sazumi_bitrate * 17 / 10, sazumi_minimum)
        .coerceIn(2_000_000L, 80_000_000L)
        .toInt()
}

@OptIn(UnstableApi::class)
private fun isReduced(sazumi_media: MediaInfo, sazumi_export: ExportResult): Boolean {
    if (sazumi_export.width <= 0 || sazumi_export.height <= 0) return false
    val sazumi_before = sazumi_media.sazumi_width.toLong() * sazumi_media.sazumi_height
    val sazumi_after = sazumi_export.width.toLong() * sazumi_export.height
    return sazumi_after < sazumi_before * 97 / 100
}
