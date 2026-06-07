package com.mindustrymcp.server.tools

import com.mindustrymcp.server.schematic.*
import io.modelcontextprotocol.kotlin.sdk.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.TextContent
import io.modelcontextprotocol.kotlin.sdk.Tool
import io.modelcontextprotocol.kotlin.sdk.server.Server
import kotlinx.serialization.json.*

fun registerSchematicTools(server: Server) {
    server.addTool(
        name = "schematic_create",
        description = "Create a Mindustry schematic (.msch) with blocks and processors. " +
            "Returns a base64 string that can be imported into Mindustry via clipboard. " +
            "Each block needs a type, x, y position. Processors also need mlog code. " +
            "Block types include: micro-processor, logic-processor, hyper-processor, " +
            "message, memory-cell, memory-bank, logic-display, large-logic-display, " +
            "switch, conveyor, router, sorter, duo, scatter, hail, salvo, etc.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("name", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Name for the schematic"))
                })
                put("description", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Description of what the schematic does"))
                })
                put("blocks", buildJsonObject {
                    put("type", JsonPrimitive("array"))
                    put("description", JsonPrimitive(
                        "Array of blocks. Each block: {type, x, y, rotation?, code?, links?}. " +
                        "For processors, 'code' is the mlog code string. " +
                        "'links' is optional array of {name, x, y} for linked blocks."))
                    put("items", buildJsonObject {
                        put("type", JsonPrimitive("object"))
                    })
                })
            },
            required = listOf("blocks")
        )
    ) { request ->
        try {
            val args = request.arguments
            val builder = SchematicBuilder()

            args["name"]?.jsonPrimitive?.contentOrNull?.let { builder.name(it) }
            args["description"]?.jsonPrimitive?.contentOrNull?.let { builder.description(it) }

            val blocksArray = args["blocks"]?.jsonArray
                ?: return@addTool CallToolResult(
                    content = listOf(TextContent("Error: 'blocks' array is required")),
                    isError = true
                )

            for (blockJson in blocksArray) {
                val obj = blockJson.jsonObject
                val type = obj["type"]?.jsonPrimitive?.content ?: continue
                val x = obj["x"]?.jsonPrimitive?.int ?: 0
                val y = obj["y"]?.jsonPrimitive?.int ?: 0
                val rotation = obj["rotation"]?.jsonPrimitive?.intOrNull ?: 0

                val code = obj["code"]?.jsonPrimitive?.contentOrNull
                val planIndex = obj["plan"]?.jsonPrimitive?.intOrNull

                if (code != null && type.contains("processor")) {
                    val links = obj["links"]?.jsonArray?.map { linkJson ->
                        val lo = linkJson.jsonObject
                        ProcessorLink(
                            lo["name"]?.jsonPrimitive?.content ?: "",
                            lo["x"]?.jsonPrimitive?.int ?: 0,
                            lo["y"]?.jsonPrimitive?.int ?: 0
                        )
                    } ?: emptyList()
                    builder.processor(type, x, y, code, links)
                } else if (planIndex != null) {
                    builder.block(type, x, y, rotation, planIndex)
                } else {
                    builder.block(type, x, y, rotation)
                }
            }

            val base64 = builder.buildBase64()
            val blockCount = blocksArray.size
            CallToolResult(content = listOf(TextContent(
                "Schematic created successfully ($blockCount blocks).\n\n" +
                "Base64 (paste into Mindustry):\n$base64"
            )))
        } catch (e: Exception) {
            CallToolResult(
                content = listOf(TextContent("Error creating schematic: ${e.message}")),
                isError = true
            )
        }
    }

    server.addTool(
        name = "schematic_read",
        description = "Read and parse a Mindustry schematic from base64 string. " +
            "Shows all blocks, their positions, and processor code if present.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("base64", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Base64-encoded schematic string"))
                })
            },
            required = listOf("base64")
        )
    ) { request ->
        try {
            val base64 = request.arguments["base64"]?.jsonPrimitive?.content
                ?: return@addTool CallToolResult(
                    content = listOf(TextContent("Error: 'base64' is required")),
                    isError = true
                )

            val schematic = SchematicFormat.decodeBase64(base64)
            val output = buildString {
                appendLine("Schematic: ${schematic.width}x${schematic.height}")
                if (schematic.tags.isNotEmpty()) {
                    appendLine("Tags: ${schematic.tags}")
                }
                appendLine("Blocks (${schematic.blocks.size}):")
                for (block in schematic.blocks) {
                    appendLine("  ${block.name} at (${block.x}, ${block.y})")
                    if (block.config is ProcessorConfig) {
                        appendLine("    Code (${block.config.code.lines().size} lines):")
                        for (line in block.config.code.lines()) {
                            appendLine("      $line")
                        }
                        if (block.config.links.isNotEmpty()) {
                            appendLine("    Links: ${block.config.links.map { "${it.name}@(${it.x},${it.y})" }}")
                        }
                    }
                }
            }
            CallToolResult(content = listOf(TextContent(output)))
        } catch (e: Exception) {
            CallToolResult(
                content = listOf(TextContent("Error reading schematic: ${e.message}")),
                isError = true
            )
        }
    }

    server.addTool(
        name = "schematic_add_processor",
        description = "Add a processor with mlog code to an existing schematic. " +
            "Takes a base64 schematic and returns a new base64 with the processor added.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("base64", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Base64-encoded schematic to modify"))
                })
                put("processor_type", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Processor type: micro-processor, logic-processor, or hyper-processor"))
                })
                put("x", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("y", buildJsonObject { put("type", JsonPrimitive("integer")) })
                put("code", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("mlog code for the processor"))
                })
            },
            required = listOf("base64", "code")
        )
    ) { request ->
        try {
            val args = request.arguments
            val base64 = args["base64"]?.jsonPrimitive?.content
                ?: return@addTool CallToolResult(
                    content = listOf(TextContent("Error: 'base64' is required")),
                    isError = true
                )
            val code = args["code"]?.jsonPrimitive?.content
                ?: return@addTool CallToolResult(
                    content = listOf(TextContent("Error: 'code' is required")),
                    isError = true
                )
            val procType = args["processor_type"]?.jsonPrimitive?.contentOrNull ?: "micro-processor"
            val x = args["x"]?.jsonPrimitive?.intOrNull ?: 0
            val y = args["y"]?.jsonPrimitive?.intOrNull ?: 0

            val schematic = SchematicFormat.decodeBase64(base64)
            val newBlock = SchematicBlock(
                procType, x.toShort(), y.toShort(),
                ProcessorConfig(code), 0
            )
            val newBlocks = schematic.blocks + newBlock

            var maxX = schematic.width.toInt()
            var maxY = schematic.height.toInt()
            val size = SchematicFormat.getBlockSize(procType)
            if (x + size > maxX) maxX = x + size
            if (y + size > maxY) maxY = y + size

            val newSchematic = schematic.copy(
                width = maxX.toShort(),
                height = maxY.toShort(),
                blocks = newBlocks
            )
            val result = SchematicFormat.encodeBase64(newSchematic)
            CallToolResult(content = listOf(TextContent(
                "Processor added. New schematic (${newBlocks.size} blocks):\n$result"
            )))
        } catch (e: Exception) {
            CallToolResult(
                content = listOf(TextContent("Error: ${e.message}")),
                isError = true
            )
        }
    }
}
