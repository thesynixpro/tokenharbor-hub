package dev.aprax.tokenharbor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

 data class DashboardState(
    val connected: Boolean = false,
    val running: Boolean = false,
    val pid: Int? = null,
    val uptimeSeconds: Long = 0,
    val keysLoaded: Int? = null,
    val lastError: String? = null,
    val logs: List<HarborLog> = emptyList(),
    val message: String = "Termux manager-এর সঙ্গে সংযোগ করা হচ্ছে…",
    val busy: Boolean = false
)

class HarborViewModel(application: Application) : AndroidViewModel(application) {
    private val api = HarborApi()
    private val _state = kotlinx.coroutines.flow.MutableStateFlow(DashboardState())
    val state = _state.asStateFlow()
    private var lastLogId = 0L
    private var managerBootId: String? = null
    private var autoStartAttempted = false

    init {
        viewModelScope.launch { monitorLoop() }
    }

    private suspend fun monitorLoop() {
        while (viewModelScope.coroutineContext.isActive) {
            val status = api.status()
            if (status != null) {
                if (managerBootId != status.managerStartedAt) {
                    managerBootId = status.managerStartedAt
                    lastLogId = 0L
                    _state.value = _state.value.copy(logs = emptyList())
                }
                val newLogs = api.logs(lastLogId)
                if (newLogs.isNotEmpty()) lastLogId = maxOf(lastLogId, newLogs.last().id)
                val mergedLogs = (_state.value.logs + newLogs).distinctBy { it.id }.takeLast(250)
                _state.value = _state.value.copy(
                    connected = true,
                    running = status.running,
                    pid = status.pid,
                    uptimeSeconds = status.uptimeSeconds,
                    keysLoaded = status.keysLoaded,
                    lastError = status.lastError,
                    logs = mergedLogs,
                    message = if (status.running) "Token Harbor সার্ভার সংযুক্ত" else "Manager চালু আছে, সার্ভার বন্ধ"
                )
            } else {
                _state.value = _state.value.copy(
                    connected = false,
                    running = false,
                    pid = null,
                    uptimeSeconds = 0,
                    message = "Manager পাওয়া যাচ্ছে না। Termux setup ও permission পরীক্ষা করুন।"
                )
                if (!autoStartAttempted) {
                    autoStartAttempted = true
                    val launch = TermuxBridge.startManager(getApplication())
                    _state.value = _state.value.copy(
                        message = if (launch.isSuccess) "Termux-এ Token Harbor Manager চালু করার অনুরোধ পাঠানো হয়েছে…"
                        else "Termux চালু করা যায়নি: ${launch.exceptionOrNull()?.message ?: "permission error"}"
                    )
                }
            }
            delay(2_000)
        }
    }

    fun start() = runCommand("start")
    fun stop() = runCommand("stop")
    fun restart() = runCommand("restart")

    private fun runCommand(action: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, message = "$action অনুরোধ পাঠানো হচ্ছে…")
            val online = api.command(action)
            if (!online && action != "stop") {
                autoStartAttempted = false
                val result = TermuxBridge.startManager(getApplication())
                _state.value = _state.value.copy(
                    message = if (result.isSuccess) "Termux manager চালু করার অনুরোধ পাঠানো হয়েছে"
                    else "কমান্ড পাঠানো যায়নি: ${result.exceptionOrNull()?.message ?: "unknown error"}"
                )
            } else {
                _state.value = _state.value.copy(message = if (online) "কমান্ড সম্পন্ন" else "Manager-এর সঙ্গে সংযোগ নেই")
            }
            delay(700)
            _state.value = _state.value.copy(busy = false)
        }
    }
}

