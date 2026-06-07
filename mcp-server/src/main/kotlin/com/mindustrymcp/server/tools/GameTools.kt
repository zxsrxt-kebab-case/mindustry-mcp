package com.mindustrymcp.server.tools

import com.mindustrymcp.server.bridge.GameBridge
import com.mindustrymcp.shared.BridgeMethods
import io.modelcontextprotocol.kotlin.sdk.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.TextContent
import io.modelcontextprotocol.kotlin.sdk.Tool
import io.modelcontextprotocol.kotlin.sdk.server.Server
import kotlinx.serialization.json.*

private val bridge = GameBridge()

fun registerGameTools(server: Server) {
    server.addTool(
        name = "game_connect",
        description = "Connect to a running Mindustry instance with the MCP companion mod loaded. " +
            "The mod must be running and listening on the specified port (default 9876).",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("host", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Host address (default: localhost)"))
                })
                put("port", buildJsonObject {
                    put("type", JsonPrimitive("integer"))
                    put("description", JsonPrimitive("Port number (default: 9876)"))
                })
            },
            required = emptyList()
        )
    ) { request ->
        try {
            val host = request.arguments["host"]?.jsonPrimitive?.contentOrNull ?: "localhost"
            val port = request.arguments["port"]?.jsonPrimitive?.intOrNull ?: 9876
            bridge.connect(host, port)
            CallToolResult(content = listOf(TextContent("Connected to Mindustry at $host:$port")))
        } catch (e: Exception) {
            CallToolResult(
                content = listOf(TextContent("Failed to connect: ${e.message}. " +
                    "Make sure Mindustry is running with the MCP companion mod loaded.")),
                isError = true
            )
        }
    }

    server.addTool(
        name = "game_disconnect",
        description = "Disconnect from the running Mindustry instance.",
        inputSchema = Tool.Input(properties = buildJsonObject {}, required = emptyList())
    ) { _ ->
        bridge.disconnect()
        CallToolResult(content = listOf(TextContent("Disconnected from Mindustry")))
    }

    server.addTool(
        name = "game_status",
        description = "Get the current game status: map name, wave number, core resources, etc. " +
            "Requires an active connection to the game.",
        inputSchema = Tool.Input(properties = buildJsonObject {}, required = emptyList())
    ) { _ ->
        requireConnection {
            val resp = bridge.request(BridgeMethods.GAME_STATUS)
            if (resp.error != null) {
                CallToolResult(content = listOf(TextContent("Error: ${resp.error}")), isError = true)
            } else {
                CallToolResult(content = listOf(TextContent(
                    Json { prettyPrint = true }.encodeToString(JsonElement.serializer(), resp.result!!)
                )))
            }
        }
    }

    server.addTool(
        name = "logic_blocks_list",
        description = "List ALL logic blocks on the map: processors (with code info), " +
            "messages (with text), memory cells/banks (with size), switches (with state), " +
            "and displays. Requires game connection.",
        inputSchema = Tool.Input(properties = buildJsonObject {}, required = emptyList())
    ) { _ ->
        requireConnection {
            val resp = bridge.request(BridgeMethods.LOGIC_BLOCKS_LIST)
            if (resp.error != null) {
                CallToolResult(content = listOf(TextContent("Error: ${resp.error}")), isError = true)
            } else {
                CallToolResult(content = listOf(TextContent(
                    Json { prettyPrint = true }.encodeToString(JsonElement.serializer(), resp.result!!)
                )))
            }
        }
    }

    server.addTool(
        name = "processor_list",
        description = "List all logic processors on the current map. " +
            "Returns type, position, and whether they have code. Requires game connection.",
        inputSchema = Tool.Input(properties = buildJsonObject {}, required = emptyList())
    ) { _ ->
        requireConnection {
            val resp = bridge.request(BridgeMethods.PROCESSOR_LIST)
            if (resp.error != null) {
                CallToolResult(content = listOf(TextContent("Error: ${resp.error}")), isError = true)
            } else {
                CallToolResult(content = listOf(TextContent(
                    Json { prettyPrint = true }.encodeToString(JsonElement.serializer(), resp.result!!)
                )))
            }
        }
    }

    server.addTool(
        name = "processor_read",
        description = "Read the mlog code from a processor at the given coordinates. Requires game connection.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("x", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("y", buildJsonObject { put("type", JsonPrimitive("integer")) })
            },
            required = listOf("x", "y")
        )
    ) { request ->
        requireConnection {
            val params = mapOf(
                "x" to request.arguments["x"]!!,
                "y" to request.arguments["y"]!!
            )
            val resp = bridge.request(BridgeMethods.PROCESSOR_READ, params)
            if (resp.error != null) {
                CallToolResult(content = listOf(TextContent("Error: ${resp.error}")), isError = true)
            } else {
                CallToolResult(content = listOf(TextContent(
                    Json { prettyPrint = true }.encodeToString(JsonElement.serializer(), resp.result!!)
                )))
            }
        }
    }

    server.addTool(
        name = "processor_write",
        description = "Write mlog code to a processor at the given coordinates. Requires game connection.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("x", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("y", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("code", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("The mlog code to write"))
                })
            },
            required = listOf("x", "y", "code")
        )
    ) { request ->
        requireConnection {
            val params = mapOf(
                "x" to request.arguments["x"]!!,
                "y" to request.arguments["y"]!!,
                "code" to request.arguments["code"]!!
            )
            val resp = bridge.request(BridgeMethods.PROCESSOR_WRITE, params)
            if (resp.error != null) {
                CallToolResult(content = listOf(TextContent("Error: ${resp.error}")), isError = true)
            } else {
                CallToolResult(content = listOf(TextContent("Code written to processor successfully")))
            }
        }
    }

    server.addTool(
        name = "game_sensor",
        description = "Read a property from a block at given coordinates. " +
            "Properties: @health, @maxHealth, @totalItems, @copper, @lead, etc. Requires game connection.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("x", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("y", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("property", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Property to read (e.g. @health, @copper)"))
                })
            },
            required = listOf("x", "y", "property")
        )
    ) { request ->
        requireConnection {
            val params = mapOf(
                "x" to request.arguments["x"]!!,
                "y" to request.arguments["y"]!!,
                "property" to request.arguments["property"]!!
            )
            val resp = bridge.request(BridgeMethods.GAME_SENSOR, params)
            if (resp.error != null) {
                CallToolResult(content = listOf(TextContent("Error: ${resp.error}")), isError = true)
            } else {
                CallToolResult(content = listOf(TextContent(
                    Json { prettyPrint = true }.encodeToString(JsonElement.serializer(), resp.result!!)
                )))
            }
        }
    }
    server.addTool(
        name = "message_read",
        description = "Read the text content of a message block at given coordinates. " +
            "Useful for reading processor output. Requires game connection.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("x", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("y", buildJsonObject { put("type", JsonPrimitive("integer")) })
            },
            required = listOf("x", "y")
        )
    ) { request ->
        requireConnection {
            val params = mapOf(
                "x" to request.arguments["x"]!!,
                "y" to request.arguments["y"]!!
            )
            val resp = bridge.request(BridgeMethods.MESSAGE_READ, params)
            if (resp.error != null) {
                CallToolResult(content = listOf(TextContent("Error: ${resp.error}")), isError = true)
            } else {
                CallToolResult(content = listOf(TextContent(
                    Json { prettyPrint = true }.encodeToString(JsonElement.serializer(), resp.result!!)
                )))
            }
        }
    }
}

private inline fun requireConnection(block: () -> CallToolResult): CallToolResult {
    if (!bridge.isConnected) {
        return CallToolResult(
            content = listOf(TextContent(
                "Not connected to Mindustry. Use game_connect first."
            )),
            isError = true
        )
    }
    return try {
        block()
    } catch (e: Exception) {
        CallToolResult(
            content = listOf(TextContent("Connection error: ${e.message}")),
            isError = true
        )
    }
}
