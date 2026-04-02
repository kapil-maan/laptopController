// viewmodel/MainViewModel.kt
package com.kapil.laptopctrl.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kapil.laptopctrl.data.*
import com.kapil.laptopctrl.network.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConnectionState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val error: String? = null
)

data class SystemInfoState(
    val cpuPercent: Double = 0.0,
    val ramPercent: Double = 0.0,
    val ramUsedGb: Double = 0.0,
    val ramTotalGb: Double = 0.0,
    val batteryPercent: Double? = null,
    val batteryPlugged: Boolean? = null,
    val diskPercent: Double = 0.0
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: LaptopRepository,
    private val settingsRepo: SettingsRepository,
    val mouseWsManager: MouseWebSocketManager
) : ViewModel() {

    private val _connectionState = MutableStateFlow(ConnectionState())
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _systemInfo = MutableStateFlow(SystemInfoState())
    val systemInfo: StateFlow<SystemInfoState> = _systemInfo.asStateFlow()

    private val _serverConfig = MutableStateFlow(ServerConfig())
    val serverConfig: StateFlow<ServerConfig> = _serverConfig.asStateFlow()

    // For terminal output
    private val _commandResult = MutableStateFlow("")
    val commandResult: StateFlow<String> = _commandResult.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepo.serverConfig.collect { config ->
                _serverConfig.value = config
                if (config.isConfigured && !_connectionState.value.isConnected) {
                    connectToServer(config)
                }
            }
        }
    }

    fun connectToServer(config: ServerConfig) {
        viewModelScope.launch {
            _connectionState.value = ConnectionState(isConnecting = true)

            repository.configure(config.ip, config.port, config.token)

            when (val result = repository.ping()) {
                is Result.Success -> {
                    // Connect WebSocket for mouse
                    mouseWsManager.connect(config.ip, config.port, config.token)
                    _connectionState.value = ConnectionState(isConnected = true)

                    // Start polling system info every 3 seconds
                    startSystemInfoPolling()

                    // Save config for next launch
                    settingsRepo.saveConfig(config)
                }
                is Result.Error -> {
                    _connectionState.value = ConnectionState(
                        error = "Cannot connect: ${result.message}"
                    )
                }
            }
        }
    }

    fun disconnect() {
        mouseWsManager.disconnect()
        _connectionState.value = ConnectionState(isConnected = false)
        _systemInfo.value = SystemInfoState()
        _commandResult.value = ""
    }

    private fun startSystemInfoPolling() {
        viewModelScope.launch {
            while (_connectionState.value.isConnected) {
                when (val result = repository.getSystemInfo()) {
                    is Result.Success -> {
                        _systemInfo.value = SystemInfoState(
                            cpuPercent    = result.data.cpu_percent,
                            ramPercent    = result.data.ram_percent,
                            ramUsedGb     = result.data.ram_used_gb,
                            ramTotalGb    = result.data.ram_total_gb,
                            batteryPercent = result.data.battery_percent,
                            batteryPlugged = result.data.battery_plugged,
                            diskPercent   = result.data.disk_percent
                        )
                    }
                    is Result.Error -> {
                        // If we keep getting errors, connectivity may be lost
                    }
                }
                delay(3000)
            }
        }
    }

    // ─── Keyboard Actions ────────────────────────────────────────
    fun typeText(text: String) = viewModelScope.launch {
        repository.typeText(text)
    }

    fun pressKey(key: String) = viewModelScope.launch {
        repository.pressKey(key)
    }

    fun pressHotkey(keys: List<String>) = viewModelScope.launch {
        repository.pressHotkey(keys)
    }

    // ─── Media Actions ───────────────────────────────────────────
    fun playPause() = viewModelScope.launch { repository.playPause() }
    fun nextTrack() = viewModelScope.launch { repository.nextTrack() }
    fun prevTrack() = viewModelScope.launch { repository.prevTrack() }
    fun volumeUp()  = viewModelScope.launch { repository.volumeUp() }
    fun volumeDown()= viewModelScope.launch { repository.volumeDown() }
    fun mute()      = viewModelScope.launch { repository.mute() }

    // ─── System Actions ──────────────────────────────────────────
    fun shutdown()  = viewModelScope.launch { repository.shutdown() }
    fun restart()   = viewModelScope.launch { repository.restart() }
    fun sleep()     = viewModelScope.launch { repository.sleep() }
    fun lock()      = viewModelScope.launch { repository.lock() }

    // Fixed: now returns result so the terminal can display it
    fun runCommand(command: String) = viewModelScope.launch {
        _commandResult.value = "Running: $command\n..."
        when (val result = repository.runCommand(command)) {
            is Result.Success -> {
                val out = result.data.stdout.trim()
                val err = result.data.stderr.trim()
                val code = result.data.returncode
                _commandResult.value = buildString {
                    if (out.isNotEmpty()) appendLine(out)
                    if (err.isNotEmpty()) appendLine("STDERR: $err")
                    appendLine("[exit: $code]")
                }.trim()
            }
            is Result.Error -> {
                _commandResult.value = "Error: ${result.message}"
            }
        }
    }

    fun clearCommandResult() {
        _commandResult.value = ""
    }

    fun getStreamUrl(): String = repository.getStreamUrl()

    override fun onCleared() {
        mouseWsManager.disconnect()
        super.onCleared()
    }
}
