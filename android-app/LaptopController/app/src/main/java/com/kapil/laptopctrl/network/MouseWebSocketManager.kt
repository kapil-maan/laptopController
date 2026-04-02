// network/MouseWebSocketManager.kt
package com.kapil.laptopctrl.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.*
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

enum class WsState { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

@Singleton
class MouseWebSocketManager @Inject constructor() {

    private var webSocket: WebSocket? = null
    private val client = OkHttpClient()

    private val _state = MutableStateFlow(WsState.DISCONNECTED)
    val state: StateFlow<WsState> = _state

    fun connect(ip: String, port: Int, token: String) {
        _state.value = WsState.CONNECTING
        val url = "ws://$ip:$port/ws/mouse?token=$token"
        val request = Request.Builder().url(url).build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _state.value = WsState.CONNECTED
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable,
                                   response: Response?) {
                _state.value = WsState.ERROR
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _state.value = WsState.DISCONNECTED
            }
        })
    }

    fun sendMove(dx: Int, dy: Int) {
        send(JSONObject().apply {
            put("type", "move")
            put("dx", dx)
            put("dy", dy)
        }.toString())
    }

    fun sendClick(button: String = "left") {
        send(JSONObject().apply {
            put("type", "click")
            put("button", button)
        }.toString())
    }

    fun sendDoubleClick() {
        send(JSONObject().apply {
            put("type", "double_click")
        }.toString())
    }

    fun sendRightClick() {
        send(JSONObject().apply {
            put("type", "right_click")
        }.toString())
    }

    fun sendScroll(dy: Int) {
        send(JSONObject().apply {
            put("type", "scroll")
            put("dy", dy)
        }.toString())
    }

    fun sendDragStart() {
        send(JSONObject().apply { put("type", "drag_start") }.toString())
    }

    fun sendDragEnd() {
        send(JSONObject().apply { put("type", "drag_end") }.toString())
    }

    fun sendAbsoluteMove(x: Int, y: Int) {
        send(JSONObject().apply {
            put("type", "move_to")
            put("x", x)
            put("y", y)
        }.toString())
    }

    private fun send(json: String) {
        if (_state.value == WsState.CONNECTED) {
            webSocket?.send(json)
        }
    }

    fun disconnect() {
        webSocket?.close(1000, "User disconnected")
        _state.value = WsState.DISCONNECTED
    }
}