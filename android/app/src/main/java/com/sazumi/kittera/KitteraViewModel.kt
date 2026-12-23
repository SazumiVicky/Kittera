package com.sazumi.kittera

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sazumi.kittera.data.BotHealth
import com.sazumi.kittera.data.HistoryItem
import com.sazumi.kittera.data.HistoryStatus
import com.sazumi.kittera.data.KitteraApi
import com.sazumi.kittera.data.KitteraStorage
import com.sazumi.kittera.data.UploadTicket
import com.sazumi.kittera.data.WhatsAppChoice
import com.sazumi.kittera.media.KitteraException
import com.sazumi.kittera.media.MediaInfo
import com.sazumi.kittera.media.MediaKind
import com.sazumi.kittera.media.convertMedia
import com.sazumi.kittera.media.readMedia
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { Home, History, About, Preview, Upload, Ready }

enum class BotStatus { Checking, Online, Offline, NoInternet }

enum class UploadPhase { Checking, Converting, Uploading, Done, Failed }

data class KitteraState(
    val sazumi_screen: Screen = Screen.Home,
    val sazumi_bot: BotStatus = BotStatus.Checking,
    val sazumi_limit: Long? = null,
    val sazumi_whatsapp: WhatsAppChoice = WhatsAppChoice.Regular,
    val sazumi_opening: Boolean = false,
    val sazumi_media: MediaInfo? = null,
    val sazumi_notice: Boolean = false,
    val sazumi_phase: UploadPhase = UploadPhase.Checking,
    val sazumi_progress: Float = 0f,
    val sazumi_ticket: UploadTicket? = null,
    val sazumi_message: String? = null,
    val sazumi_history: List<HistoryItem> = emptyList()
)

class KitteraViewModel(sazumi_application: Application) : AndroidViewModel(sazumi_application) {
    private val sazumi_api = KitteraApi(sazumi_application)
    private val sazumi_storage = KitteraStorage(sazumi_application)
    private val sazumi_folder = File(sazumi_application.cacheDir, "converted")
    private var sazumi_job: Job? = null
    private var sazumi_converted: File? = null

    private val sazumi_mutable = MutableStateFlow(
        KitteraState(
            sazumi_whatsapp = sazumi_storage.sazumi_whatsapp,
            sazumi_history = sazumi_storage.readHistory()
        )
    )
    val sazumi_state = sazumi_mutable.asStateFlow()

    init {
        sazumi_folder.deleteRecursively()
    }

    fun show(sazumi_screen: Screen) {
        sazumi_mutable.update { it.copy(sazumi_screen = sazumi_screen, sazumi_message = null) }
    }

    fun goBack() {
        val sazumi_now = sazumi_mutable.value
        when (sazumi_now.sazumi_screen) {
            Screen.Upload -> if (sazumi_now.sazumi_phase != UploadPhase.Done) cancelUpload()
            else -> show(Screen.Home)
        }
    }

    fun chooseWhatsApp(sazumi_choice: WhatsAppChoice) {
        sazumi_storage.sazumi_whatsapp = sazumi_choice
        sazumi_mutable.update { it.copy(sazumi_whatsapp = sazumi_choice) }
    }

    suspend fun refreshBot() {
        try {
            applyHealth(sazumi_api.health())
        } catch (sazumi_error: KitteraException) {
            markUnreachable()
        }
    }

    private fun applyHealth(sazumi_health: BotHealth) {
        sazumi_mutable.update {
            it.copy(
                sazumi_bot = if (sazumi_health.sazumi_online) BotStatus.Online else BotStatus.Offline,
                sazumi_limit = sazumi_health.sazumi_max_bytes
            )
        }
    }

    private fun markUnreachable() {
        val sazumi_status = if (sazumi_api.hasInternet()) BotStatus.Offline else BotStatus.NoInternet
        sazumi_mutable.update { it.copy(sazumi_bot = sazumi_status) }
    }

    fun openMedia(sazumi_uri: Uri) {
        sazumi_job?.cancel()
        sazumi_mutable.update {
            it.copy(
                sazumi_screen = Screen.Home,
                sazumi_opening = true,
                sazumi_notice = false,
                sazumi_message = null
            )
        }
        sazumi_job = viewModelScope.launch {
            try {
                clearConverted()
                val sazumi_media = readMedia(getApplication<Application>(), sazumi_uri)
                sazumi_mutable.update {
                    it.copy(
                        sazumi_screen = Screen.Preview,
                        sazumi_opening = false,
                        sazumi_media = sazumi_media,
                        sazumi_ticket = null
                    )
                }
            } catch (sazumi_error: KitteraException) {
                sazumi_mutable.update { it.copy(sazumi_opening = false, sazumi_message = sazumi_error.message) }
            }
        }
    }

    fun requestUpload() {
        if (sazumi_storage.sazumi_notice_accepted) {
            startUpload()
        } else {
            sazumi_mutable.update { it.copy(sazumi_notice = true) }
        }
    }

    fun acceptNotice() {
        sazumi_storage.sazumi_notice_accepted = true
        sazumi_mutable.update { it.copy(sazumi_notice = false) }
        startUpload()
    }

    fun closeNotice() {
        sazumi_mutable.update { it.copy(sazumi_notice = false) }
    }

    fun startUpload() {
        val sazumi_media = sazumi_mutable.value.sazumi_media ?: return
        sazumi_job?.cancel()
        sazumi_mutable.update {
            it.copy(
                sazumi_screen = Screen.Upload,
                sazumi_phase = UploadPhase.Checking,
                sazumi_progress = 0f,
                sazumi_message = null
            )
        }
        sazumi_job = viewModelScope.launch {
            try {
                val sazumi_ticket = sendMedia(sazumi_media)
                sazumi_mutable.update {
                    it.copy(sazumi_phase = UploadPhase.Done, sazumi_progress = 1f, sazumi_ticket = sazumi_ticket)
                }
                saveHistory(sazumi_media, HistoryStatus.Ready, sazumi_ticket.sazumi_expires_at)
                clearConverted()
                delay(1400)
                show(Screen.Ready)
            } catch (sazumi_error: CancellationException) {
                throw sazumi_error
            } catch (sazumi_error: Exception) {
                val sazumi_text = (sazumi_error as? KitteraException)?.message
                    ?: "Something went wrong. Try again."
                sazumi_mutable.update { it.copy(sazumi_phase = UploadPhase.Failed, sazumi_message = sazumi_text) }
                saveHistory(sazumi_media, HistoryStatus.Failed, 0)
            }
        }
    }

    private suspend fun sendMedia(sazumi_media: MediaInfo): UploadTicket {
        val sazumi_health = try {
            sazumi_api.health()
        } catch (sazumi_error: KitteraException) {
            markUnreachable()
            throw sazumi_error
        }
        applyHealth(sazumi_health)
        if (!sazumi_health.sazumi_online) throw KitteraException(KitteraApi.sazumi_offline_message)

        val sazumi_limit = sazumi_health.sazumi_max_bytes
        if (sazumi_media.isTooLarge(sazumi_limit)) throw KitteraException(tooLargeMessage(sazumi_limit))

        var sazumi_uri = sazumi_media.sazumi_uri
        var sazumi_size = sazumi_media.sazumi_size
        if (!sazumi_media.sazumi_direct) {
            val sazumi_file = sazumi_converted ?: convert(sazumi_media)
            sazumi_uri = Uri.fromFile(sazumi_file)
            sazumi_size = sazumi_file.length()
            if (sazumi_size > sazumi_limit) {
                throw KitteraException("After conversion, ${tooLargeMessage(sazumi_limit).replaceFirstChar { it.lowercase() }}")
            }
        }

        sazumi_mutable.update { it.copy(sazumi_phase = UploadPhase.Uploading, sazumi_progress = 0f) }
        val sazumi_mime = if (sazumi_media.sazumi_kind == MediaKind.Photo) "image/jpeg" else "video/mp4"
        return sazumi_api.upload(sazumi_uri, sazumi_size, sazumi_mime, ::setProgress)
    }

    private suspend fun convert(sazumi_media: MediaInfo): File {
        sazumi_mutable.update { it.copy(sazumi_phase = UploadPhase.Converting, sazumi_progress = 0f) }
        val sazumi_file = convertMedia(getApplication<Application>(), sazumi_media, sazumi_folder, ::setProgress)
        sazumi_converted = sazumi_file
        return sazumi_file
    }

    private fun setProgress(sazumi_value: Float) {
        sazumi_mutable.update { it.copy(sazumi_progress = sazumi_value) }
    }

    private fun tooLargeMessage(sazumi_limit: Long): String =
        "This file is over the ${sazumi_limit / (1024 * 1024)} MB limit. Trim it or choose another one."

    fun cancelUpload() {
        sazumi_job?.cancel()
        show(Screen.Preview)
    }

    fun markOpened() {
        val sazumi_id = sazumi_mutable.value.sazumi_media?.sazumi_id ?: return
        updateHistory { sazumi_items ->
            sazumi_items.map {
                if (it.sazumi_id == sazumi_id) it.copy(sazumi_status = HistoryStatus.Opened) else it
            }
        }
        sazumi_mutable.update { it.copy(sazumi_message = null) }
    }

    fun showMissingWhatsApp() {
        val sazumi_label = sazumi_mutable.value.sazumi_whatsapp.sazumi_label
        sazumi_mutable.update {
            it.copy(sazumi_message = "$sazumi_label isn't installed. Install it or choose the other app on Home.")
        }
    }

    fun deleteHistory(sazumi_item: HistoryItem) {
        updateHistory { sazumi_items -> sazumi_items.filter { it.sazumi_id != sazumi_item.sazumi_id } }
        viewModelScope.launch { sazumi_storage.deleteThumbnail(sazumi_item) }
    }

    private suspend fun saveHistory(
        sazumi_media: MediaInfo,
        sazumi_status: HistoryStatus,
        sazumi_expires_at: Long
    ) {
        val sazumi_thumbnail = sazumi_storage.saveThumbnail(sazumi_media.sazumi_id, sazumi_media.sazumi_uri)
        val sazumi_item = HistoryItem(
            sazumi_id = sazumi_media.sazumi_id,
            sazumi_date = System.currentTimeMillis(),
            sazumi_expires_at = sazumi_expires_at,
            sazumi_status = sazumi_status,
            sazumi_thumbnail = sazumi_thumbnail
        )
        updateHistory { sazumi_items ->
            listOf(sazumi_item) + sazumi_items.filter { it.sazumi_id != sazumi_item.sazumi_id }
        }
    }

    private fun updateHistory(sazumi_change: (List<HistoryItem>) -> List<HistoryItem>) {
        sazumi_mutable.update { it.copy(sazumi_history = sazumi_change(it.sazumi_history)) }
        sazumi_storage.writeHistory(sazumi_mutable.value.sazumi_history)
    }

    private suspend fun clearConverted() {
        sazumi_converted = null
        withContext(Dispatchers.IO) { sazumi_folder.deleteRecursively() }
    }

    override fun onCleared() {
        sazumi_folder.deleteRecursively()
    }
}
