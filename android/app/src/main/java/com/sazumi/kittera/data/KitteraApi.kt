package com.sazumi.kittera.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.sazumi.kittera.BuildConfig
import com.sazumi.kittera.media.KitteraException
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink
import okio.source
import org.json.JSONException
import org.json.JSONObject

data class BotHealth(val sazumi_online: Boolean, val sazumi_max_bytes: Long)

data class UploadTicket(val sazumi_code: String, val sazumi_wa_link: String, val sazumi_expires_at: Long)

class KitteraApi(private val sazumi_context: Context) {
    private val sazumi_client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val sazumi_quick_client = sazumi_client.newBuilder()
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    fun hasInternet(): Boolean {
        val sazumi_manager = sazumi_context.getSystemService(ConnectivityManager::class.java)
        val sazumi_network = sazumi_manager.getNetworkCapabilities(sazumi_manager.activeNetwork) ?: return false
        return sazumi_network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun health(): BotHealth {
        val sazumi_request = Request.Builder().url("${BuildConfig.SAZUMI_API_URL}/health").build()
        return run(sazumi_quick_client.newCall(sazumi_request)) { sazumi_json, _ ->
            BotHealth(
                sazumi_online = sazumi_json.getString("whatsapp") == "online",
                sazumi_max_bytes = sazumi_json.getLong("max_bytes")
            )
        }
    }

    suspend fun upload(
        sazumi_uri: Uri,
        sazumi_size: Long,
        sazumi_mime: String,
        sazumi_on_progress: (Float) -> Unit
    ): UploadTicket {
        val sazumi_file = StreamBody(sazumi_context, sazumi_uri, sazumi_size, sazumi_mime, sazumi_on_progress)
        val sazumi_body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "media", sazumi_file)
            .build()
        val sazumi_request = Request.Builder()
            .url("${BuildConfig.SAZUMI_API_URL}/upload")
            .post(sazumi_body)
            .build()
        return run(sazumi_client.newCall(sazumi_request)) { sazumi_json, sazumi_response ->
            val sazumi_link = sazumi_json.getString("wa_link")
            if (!sazumi_link.startsWith("https://wa.me/")) throw JSONException("Invalid link")
            val sazumi_now = System.currentTimeMillis()
            val sazumi_server_now = sazumi_response.headers.getDate("Date")?.time ?: sazumi_now
            UploadTicket(
                sazumi_code = sazumi_json.getString("code"),
                sazumi_wa_link = sazumi_link,
                sazumi_expires_at = sazumi_now + sazumi_json.getLong("expires_at") - sazumi_server_now
            )
        }
    }

    private suspend fun <T> run(sazumi_call: Call, sazumi_parse: (JSONObject, Response) -> T): T {
        try {
            val sazumi_response = await(sazumi_call)
            return withContext(Dispatchers.IO) {
                sazumi_response.use {
                    val sazumi_text = it.body.string()
                    if (!it.isSuccessful) throw KitteraException(describeError(sazumi_text))
                    sazumi_parse(JSONObject(sazumi_text), it)
                }
            }
        } catch (sazumi_error: FileNotFoundException) {
            throw KitteraException("The file can't be read anymore. Choose it again.")
        } catch (sazumi_error: IOException) {
            throw KitteraException(
                if (hasInternet()) "Can't reach the Kittera server. Try again in a moment."
                else "No internet connection. Connect and try again."
            )
        } catch (sazumi_error: JSONException) {
            throw KitteraException("The Kittera server sent an unexpected answer. Try again later.")
        }
    }

    private suspend fun await(sazumi_call: Call): Response = suspendCancellableCoroutine { sazumi_waiter ->
        sazumi_waiter.invokeOnCancellation { sazumi_call.cancel() }
        sazumi_call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                sazumi_waiter.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                sazumi_waiter.resume(response)
            }
        })
    }

    private fun describeError(sazumi_text: String): String {
        val sazumi_name = try {
            JSONObject(sazumi_text).optString("error")
        } catch (sazumi_error: JSONException) {
            ""
        }
        return when (sazumi_name) {
            "bot_offline" -> sazumi_offline_message
            "too_large" -> "This file is larger than the server allows."
            "unsupported_type" -> "The server doesn't support this file type."
            "storage_full" -> "The server is busy. Try again in a few minutes."
            "rate_limited" -> "Too many uploads. Try again in 10 minutes."
            else -> "The upload didn't go through. Try again."
        }
    }

    companion object {
        const val sazumi_offline_message = "The WhatsApp bot is offline. Try again in a few minutes."
    }
}

private class StreamBody(
    private val sazumi_context: Context,
    private val sazumi_uri: Uri,
    private val sazumi_size: Long,
    private val sazumi_mime: String,
    private val sazumi_on_progress: (Float) -> Unit
) : RequestBody() {
    override fun contentType(): MediaType = sazumi_mime.toMediaType()

    override fun contentLength(): Long = sazumi_size

    override fun writeTo(sink: BufferedSink) {
        val sazumi_stream = try {
            sazumi_context.contentResolver.openInputStream(sazumi_uri)
        } catch (sazumi_error: SecurityException) {
            null
        } ?: throw FileNotFoundException()
        sazumi_stream.source().use { sazumi_source ->
            var sazumi_sent = 0L
            while (true) {
                val sazumi_count = sazumi_source.read(sink.buffer, 64 * 1024L)
                if (sazumi_count == -1L) break
                sink.emitCompleteSegments()
                sazumi_sent += sazumi_count
                sazumi_on_progress((sazumi_sent.toFloat() / sazumi_size).coerceAtMost(1f))
            }
        }
    }
}
