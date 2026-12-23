package com.sazumi.kittera.media

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val sazumi_max_status_seconds = 90

enum class MediaKind { Photo, Video }

data class MediaInfo(
    val sazumi_id: Long,
    val sazumi_uri: Uri,
    val sazumi_kind: MediaKind,
    val sazumi_size: Long,
    val sazumi_width: Int,
    val sazumi_height: Int,
    val sazumi_duration_ms: Long,
    val sazumi_direct: Boolean,
    val sazumi_h264: Boolean,
    val sazumi_audio: Boolean,
    val sazumi_bitrate: Long
) {
    fun isTooLarge(sazumi_limit: Long): Boolean =
        (sazumi_direct || sazumi_kind == MediaKind.Video) && sazumi_size > sazumi_limit

    fun isTooLong(): Boolean = sazumi_duration_ms > sazumi_max_status_seconds * 1000L
}

class KitteraException(sazumi_message: String) : Exception(sazumi_message)

private val sazumi_mp4_brands = setOf("isom", "iso2", "iso4", "mp41", "mp42", "avc1", "MSNV")

suspend fun readMedia(sazumi_context: Context, sazumi_uri: Uri): MediaInfo = withContext(Dispatchers.IO) {
    if (sazumi_uri.scheme != "content") throw KitteraException("This file can't be opened.")
    try {
        val sazumi_resolver = sazumi_context.contentResolver
        val sazumi_head = sazumi_resolver.openInputStream(sazumi_uri)?.use { readHead(it) }
            ?: throw KitteraException("This file can't be opened.")
        val sazumi_mime = sazumi_resolver.getType(sazumi_uri).orEmpty()
        val sazumi_jpeg = sazumi_head[0] == 0xFF.toByte() &&
            sazumi_head[1] == 0xD8.toByte() &&
            sazumi_head[2] == 0xFF.toByte()
        val sazumi_mp4 = String(sazumi_head, 4, 4, Charsets.ISO_8859_1) == "ftyp" &&
            String(sazumi_head, 8, 4, Charsets.ISO_8859_1) in sazumi_mp4_brands
        val sazumi_size = readSize(sazumi_context, sazumi_uri)
        if (!sazumi_jpeg && (sazumi_mp4 || sazumi_mime.startsWith("video/"))) {
            readVideo(sazumi_context, sazumi_uri, sazumi_size, sazumi_mp4)
        } else {
            readPhoto(sazumi_context, sazumi_uri, sazumi_size, sazumi_jpeg)
        }
    } catch (sazumi_error: CancellationException) {
        throw sazumi_error
    } catch (sazumi_error: KitteraException) {
        throw sazumi_error
    } catch (sazumi_error: Exception) {
        throw KitteraException("This file can't be read. Choose another photo or video.")
    }
}

private fun readHead(sazumi_stream: InputStream): ByteArray {
    val sazumi_head = ByteArray(12)
    var sazumi_filled = 0
    while (sazumi_filled < sazumi_head.size) {
        val sazumi_count = sazumi_stream.read(sazumi_head, sazumi_filled, sazumi_head.size - sazumi_filled)
        if (sazumi_count < 0) break
        sazumi_filled += sazumi_count
    }
    return sazumi_head
}

private fun readSize(sazumi_context: Context, sazumi_uri: Uri): Long {
    val sazumi_resolver = sazumi_context.contentResolver
    val sazumi_length = sazumi_resolver.openAssetFileDescriptor(sazumi_uri, "r")?.use { it.length } ?: -1L
    if (sazumi_length > 0) return sazumi_length
    val sazumi_buffer = ByteArray(64 * 1024)
    var sazumi_total = 0L
    sazumi_resolver.openInputStream(sazumi_uri)?.use { sazumi_stream ->
        while (true) {
            val sazumi_count = sazumi_stream.read(sazumi_buffer)
            if (sazumi_count < 0) break
            sazumi_total += sazumi_count
        }
    }
    if (sazumi_total == 0L) throw IOException("Empty file")
    return sazumi_total
}

private fun readPhoto(
    sazumi_context: Context,
    sazumi_uri: Uri,
    sazumi_size: Long,
    sazumi_jpeg: Boolean
): MediaInfo {
    val sazumi_resolver = sazumi_context.contentResolver
    val sazumi_options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    sazumi_resolver.openInputStream(sazumi_uri)?.use { BitmapFactory.decodeStream(it, null, sazumi_options) }
    if (sazumi_options.outWidth <= 0 || sazumi_options.outHeight <= 0) {
        throw KitteraException("This photo format isn't supported on your phone.")
    }
    val sazumi_turned = sazumi_jpeg && readRotation(sazumi_context, sazumi_uri) % 180 != 0
    return MediaInfo(
        sazumi_id = System.currentTimeMillis(),
        sazumi_uri = sazumi_uri,
        sazumi_kind = MediaKind.Photo,
        sazumi_size = sazumi_size,
        sazumi_width = if (sazumi_turned) sazumi_options.outHeight else sazumi_options.outWidth,
        sazumi_height = if (sazumi_turned) sazumi_options.outWidth else sazumi_options.outHeight,
        sazumi_duration_ms = 0,
        sazumi_direct = sazumi_jpeg,
        sazumi_h264 = false,
        sazumi_audio = false,
        sazumi_bitrate = 0
    )
}

fun readRotation(sazumi_context: Context, sazumi_uri: Uri): Int = try {
    sazumi_context.contentResolver.openInputStream(sazumi_uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
} catch (sazumi_error: IOException) {
    0
}

private fun readVideo(
    sazumi_context: Context,
    sazumi_uri: Uri,
    sazumi_size: Long,
    sazumi_mp4: Boolean
): MediaInfo {
    val sazumi_videos = mutableListOf<String>()
    val sazumi_audios = mutableListOf<String>()
    val sazumi_extractor = MediaExtractor()
    try {
        sazumi_extractor.setDataSource(sazumi_context, sazumi_uri, null)
        for (sazumi_index in 0 until sazumi_extractor.trackCount) {
            val sazumi_mime = sazumi_extractor.getTrackFormat(sazumi_index)
                .getString(MediaFormat.KEY_MIME).orEmpty()
            if (sazumi_mime.startsWith("video/")) sazumi_videos += sazumi_mime
            if (sazumi_mime.startsWith("audio/")) sazumi_audios += sazumi_mime
        }
    } finally {
        sazumi_extractor.release()
    }
    if (sazumi_videos.isEmpty()) throw KitteraException("This video format isn't supported on your phone.")

    val sazumi_retriever = MediaMetadataRetriever()
    try {
        sazumi_retriever.setDataSource(sazumi_context, sazumi_uri)
        fun number(sazumi_key: Int): Long = sazumi_retriever.extractMetadata(sazumi_key)?.toLongOrNull() ?: 0L

        val sazumi_width = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).toInt()
        val sazumi_height = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).toInt()
        val sazumi_duration = number(MediaMetadataRetriever.METADATA_KEY_DURATION)
        val sazumi_turned = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0L
        val sazumi_h264 = sazumi_videos.all { it == MediaFormat.MIMETYPE_VIDEO_AVC }
        val sazumi_aac = sazumi_audios.all { it == MediaFormat.MIMETYPE_AUDIO_AAC }
        val sazumi_bitrate = number(MediaMetadataRetriever.METADATA_KEY_BITRATE).takeIf { it > 0 }
            ?: if (sazumi_duration > 0) sazumi_size * 8000 / sazumi_duration else 0L

        return MediaInfo(
            sazumi_id = System.currentTimeMillis(),
            sazumi_uri = sazumi_uri,
            sazumi_kind = MediaKind.Video,
            sazumi_size = sazumi_size,
            sazumi_width = if (sazumi_turned) sazumi_height else sazumi_width,
            sazumi_height = if (sazumi_turned) sazumi_width else sazumi_height,
            sazumi_duration_ms = sazumi_duration,
            sazumi_direct = sazumi_mp4 && sazumi_h264 && sazumi_aac,
            sazumi_h264 = sazumi_h264,
            sazumi_audio = sazumi_audios.isNotEmpty(),
            sazumi_bitrate = sazumi_bitrate
        )
    } finally {
        sazumi_retriever.release()
    }
}
