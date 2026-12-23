package com.sazumi.kittera.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

enum class WhatsAppChoice(val sazumi_label: String, val sazumi_package: String) {
    Regular("WhatsApp", "com.whatsapp"),
    Business("WhatsApp Business", "com.whatsapp.w4b")
}

enum class HistoryStatus { Ready, Opened, Failed }

data class HistoryItem(
    val sazumi_id: Long,
    val sazumi_date: Long,
    val sazumi_expires_at: Long,
    val sazumi_status: HistoryStatus,
    val sazumi_thumbnail: String
)

class KitteraStorage(private val sazumi_context: Context) {
    private val sazumi_prefs = sazumi_context.getSharedPreferences("kittera", Context.MODE_PRIVATE)
    private val sazumi_thumbnails = File(sazumi_context.filesDir, "thumbnails")

    var sazumi_whatsapp: WhatsAppChoice
        get() = WhatsAppChoice.entries.find { it.name == sazumi_prefs.getString("whatsapp", null) }
            ?: WhatsAppChoice.Regular
        set(sazumi_value) = sazumi_prefs.edit().putString("whatsapp", sazumi_value.name).apply()

    var sazumi_notice_accepted: Boolean
        get() = sazumi_prefs.getBoolean("notice_accepted", false)
        set(sazumi_value) = sazumi_prefs.edit().putBoolean("notice_accepted", sazumi_value).apply()

    fun readHistory(): List<HistoryItem> = try {
        val sazumi_array = JSONArray(sazumi_prefs.getString("history", null) ?: "[]")
        List(sazumi_array.length()) { sazumi_index ->
            val sazumi_json = sazumi_array.getJSONObject(sazumi_index)
            HistoryItem(
                sazumi_id = sazumi_json.getLong("id"),
                sazumi_date = sazumi_json.getLong("date"),
                sazumi_expires_at = sazumi_json.getLong("expires_at"),
                sazumi_status = HistoryStatus.valueOf(sazumi_json.getString("status")),
                sazumi_thumbnail = sazumi_json.getString("thumbnail")
            )
        }
    } catch (sazumi_error: JSONException) {
        emptyList()
    } catch (sazumi_error: IllegalArgumentException) {
        emptyList()
    }

    fun writeHistory(sazumi_items: List<HistoryItem>) {
        val sazumi_array = JSONArray()
        sazumi_items.forEach {
            sazumi_array.put(
                JSONObject()
                    .put("id", it.sazumi_id)
                    .put("date", it.sazumi_date)
                    .put("expires_at", it.sazumi_expires_at)
                    .put("status", it.sazumi_status.name)
                    .put("thumbnail", it.sazumi_thumbnail)
            )
        }
        sazumi_prefs.edit().putString("history", sazumi_array.toString()).apply()
    }

    suspend fun saveThumbnail(sazumi_id: Long, sazumi_uri: Uri): String {
        val sazumi_request = ImageRequest.Builder(sazumi_context)
            .data(sazumi_uri)
            .size(256)
            .allowHardware(false)
            .build()
        val sazumi_result = SingletonImageLoader.get(sazumi_context).execute(sazumi_request) as? SuccessResult
            ?: return ""
        return withContext(Dispatchers.IO) {
            val sazumi_file = File(sazumi_thumbnails, "$sazumi_id.jpg")
            try {
                sazumi_thumbnails.mkdirs()
                sazumi_file.outputStream().use {
                    sazumi_result.image.toBitmap().compress(Bitmap.CompressFormat.JPEG, 80, it)
                }
                sazumi_file.absolutePath
            } catch (sazumi_error: IOException) {
                ""
            }
        }
    }

    suspend fun deleteThumbnail(sazumi_item: HistoryItem) = withContext(Dispatchers.IO) {
        File(sazumi_thumbnails, "${sazumi_item.sazumi_id}.jpg").delete()
    }
}
