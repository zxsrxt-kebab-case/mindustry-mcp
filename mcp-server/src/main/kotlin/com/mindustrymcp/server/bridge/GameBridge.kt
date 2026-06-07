package com.mindustrymcp.server.bridge

import com.mindustrymcp.shared.BridgeRequest
import com.mindustrymcp.shared.BridgeResponse
import com.mindustrymcp.shared.DEFAULT_BRIDGE_PORT
import kotlinx.serialization.json.*
import kotlinx.serialization.encodeToString
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

class GameBridge {
    private var socket: Socket? = null
    private var input: DataInputStream? = null
    private var output: DataOutputStream? = null
    private val requestId = AtomicInteger(0)

    val isConnected: Boolean get() = socket?.isConnected == true && socket?.isClosed == false

    fun connect(host: String = "localhost", port: Int = DEFAULT_BRIDGE_PORT) {
        disconnect()
        val s = Socket(host, port)
        s.soTimeout = 5000
        socket = s
        input = DataInputStream(s.getInputStream())
        output = DataOutputStream(s.getOutputStream())
    }

    fun disconnect() {
        socket?.close()
        socket = null
        input = null
        output = null
    }

    @Synchronized
    fun request(method: String, params: Map<String, JsonElement> = emptyMap()): BridgeResponse {
        val out = output ?: throw IllegalStateException("Not connected to game")
        val inp = input ?: throw IllegalStateException("Not connected to game")

        val req = BridgeRequest(requestId.incrementAndGet(), method, params)
        val json = Json.encodeToString(req)
        val bytes = json.toByteArray(Charsets.UTF_8)

        out.writeInt(bytes.size)
        out.write(bytes)
        out.flush()

        val responseLen = inp.readInt()
        val responseBytes = ByteArray(responseLen)
        inp.readFully(responseBytes)
        val responseJson = String(responseBytes, Charsets.UTF_8)

        return Json.decodeFromString<BridgeResponse>(responseJson)
    }
}
