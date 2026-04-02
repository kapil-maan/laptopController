// data/LaptopRepository.kt
package com.kapil.laptopctrl.data

import com.kapil.laptopctrl.network.*
import okhttp3.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String) : Result<Nothing>()
}

@Singleton
class LaptopRepository @Inject constructor() {

    private var apiService: ApiService? = null
    private var baseUrl: String = ""
    private var authToken: String = ""

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)  // longer for stream
        .writeTimeout(10, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $authToken")
                .build()
            chain.proceed(request)
        }
        .build()

    fun configure(ip: String, port: Int, token: String) {
        baseUrl = "http://$ip:$port/"
        authToken = token
        apiService = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    fun getStreamUrl(): String = "${baseUrl}screen/stream?token=$authToken"
    fun getAuthToken(): String = authToken
    fun getOkHttpClient(): OkHttpClient = okHttpClient

    suspend fun ping(): Result<PingResponse> = safeCall {
        apiService!!.ping().body()!!
    }

    suspend fun typeText(text: String): Result<StatusResponse> = safeCall {
        apiService!!.typeText(TypeRequest(text)).body()!!
    }

    suspend fun pressKey(key: String): Result<StatusResponse> = safeCall {
        apiService!!.pressKey(KeyRequest(key)).body()!!
    }

    suspend fun pressHotkey(keys: List<String>): Result<StatusResponse> = safeCall {
        apiService!!.pressHotkey(HotkeyRequest(keys)).body()!!
    }

    suspend fun getSystemInfo(): Result<SystemInfo> = safeCall {
        apiService!!.getSystemInfo().body()!!
    }

    suspend fun shutdown(): Result<StatusResponse> = safeCall {
        apiService!!.shutdown().body()!!
    }

    suspend fun restart(): Result<StatusResponse> = safeCall {
        apiService!!.restart().body()!!
    }

    suspend fun sleep(): Result<StatusResponse> = safeCall {
        apiService!!.sleep().body()!!
    }

    suspend fun lock(): Result<StatusResponse> = safeCall {
        apiService!!.lock().body()!!
    }

    suspend fun playPause(): Result<StatusResponse> = safeCall {
        apiService!!.playPause().body()!!
    }

    suspend fun nextTrack(): Result<StatusResponse> = safeCall {
        apiService!!.nextTrack().body()!!
    }

    suspend fun prevTrack(): Result<StatusResponse> = safeCall {
        apiService!!.prevTrack().body()!!
    }

    suspend fun volumeUp(): Result<StatusResponse> = safeCall {
        apiService!!.volumeUp().body()!!
    }

    suspend fun volumeDown(): Result<StatusResponse> = safeCall {
        apiService!!.volumeDown().body()!!
    }

    suspend fun mute(): Result<StatusResponse> = safeCall {
        apiService!!.mute().body()!!
    }

    suspend fun runCommand(command: String): Result<CommandResult> = safeCall {
        apiService!!.runCommand(CommandRequest(command)).body()!!
    }

    private suspend fun <T> safeCall(call: suspend () -> T): Result<T> {
        return try {
            Result.Success(call())
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }
}
