// network/ApiService.kt
package com.kapil.laptopctrl.network

import retrofit2.Response
import retrofit2.http.*

// --- Request Models ---
data class TypeRequest(val text: String)
data class KeyRequest(val key: String)
data class HotkeyRequest(val keys: List<String>)
data class VolumeRequest(val level: Int)
data class CommandRequest(val command: String)

// --- Response Models ---
data class StatusResponse(val status: String)

// Matches the server's /system/info response (get_quick_stats)
data class SystemInfo(
    val cpu_percent: Double,
    val ram_percent: Double,
    val ram_used_gb: Double,
    val ram_total_gb: Double,
    val disk_percent: Double,
    val battery_percent: Double?,
    val battery_plugged: Boolean?,
    val battery_secs_left: Long?,
    val platform: String,
    val timestamp: String
)

// Matches server's /system/run response
data class CommandResult(
    val stdout: String,
    val stderr: String,
    val returncode: Int
)

data class ResolutionResponse(val width: Int, val height: Int)
data class PingResponse(val status: String, val server: String)

interface ApiService {

    // --- Health ---
    @GET("ping")
    suspend fun ping(): Response<PingResponse>

    // --- Keyboard ---
    @POST("keyboard/type")
    suspend fun typeText(@Body req: TypeRequest): Response<StatusResponse>

    @POST("keyboard/key")
    suspend fun pressKey(@Body req: KeyRequest): Response<StatusResponse>

    @POST("keyboard/hotkey")
    suspend fun pressHotkey(@Body req: HotkeyRequest): Response<StatusResponse>

    // --- System ---
    @GET("system/info")
    suspend fun getSystemInfo(): Response<SystemInfo>

    @POST("system/shutdown")
    suspend fun shutdown(): Response<StatusResponse>

    @POST("system/restart")
    suspend fun restart(): Response<StatusResponse>

    @POST("system/sleep")
    suspend fun sleep(): Response<StatusResponse>

    @POST("system/lock")
    suspend fun lock(): Response<StatusResponse>

    @POST("system/run")
    suspend fun runCommand(@Body req: CommandRequest): Response<CommandResult>

    // --- Media ---
    @POST("media/play_pause")
    suspend fun playPause(): Response<StatusResponse>

    @POST("media/next")
    suspend fun nextTrack(): Response<StatusResponse>

    @POST("media/prev")
    suspend fun prevTrack(): Response<StatusResponse>

    @POST("media/volume_up")
    suspend fun volumeUp(): Response<StatusResponse>

    @POST("media/volume_down")
    suspend fun volumeDown(): Response<StatusResponse>

    @POST("media/mute")
    suspend fun mute(): Response<StatusResponse>

    // --- Screen ---
    @GET("screen/resolution")
    suspend fun getResolution(
        @Query("token") token: String
    ): Response<ResolutionResponse>
}
