package com.mindustrymcp.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class BridgeRequest(
    val id: Int,
    val method: String,
    val params: Map<String, JsonElement> = emptyMap()
)

@Serializable
data class BridgeResponse(
    val id: Int,
    val result: JsonElement? = null,
    val error: String? = null
)

object BridgeMethods {
    const val PROCESSOR_LIST = "processor_list"
    const val PROCESSOR_READ = "processor_read"
    const val PROCESSOR_WRITE = "processor_write"
    const val GAME_STATUS = "game_status"
    const val GAME_SENSOR = "game_sensor"
    const val MESSAGE_READ = "message_read"
    const val LOGIC_BLOCKS_LIST = "logic_blocks_list"
}

const val DEFAULT_BRIDGE_PORT = 9876
