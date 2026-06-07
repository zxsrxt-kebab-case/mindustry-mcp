package com.mindustrymcp.server.tools

import com.mindustrymcp.server.mlog.MlogReference
import com.mindustrymcp.server.mlog.MlogValidator
import io.modelcontextprotocol.kotlin.sdk.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.TextContent
import io.modelcontextprotocol.kotlin.sdk.Tool
import io.modelcontextprotocol.kotlin.sdk.server.Server
import kotlinx.serialization.json.*

fun registerMlogTools(server: Server) {
    server.addTool(
        name = "mlog_reference",
        description = "Get reference documentation for Mindustry Logic (mlog) instructions. " +
            "Query can be: an instruction name (e.g. 'op', 'sensor'), a category " +
            "('io', 'block', 'operation', 'flow', 'unit'), or a special topic " +
            "('ops', 'sensors', 'processors'). Leave empty for full reference.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("query", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive(
                        "Instruction name, category, or topic. Leave empty for full reference."))
                })
            },
            required = emptyList()
        )
    ) { request ->
        val query = request.arguments["query"]?.jsonPrimitive?.contentOrNull
        val result = MlogReference.getReference(query)
        CallToolResult(content = listOf(TextContent(result)))
    }

    server.addTool(
        name = "mlog_validate",
        description = "Validate Mindustry Logic (mlog) code. Checks for syntax errors, " +
            "unknown instructions, wrong argument counts, invalid op operations, " +
            "and invalid jump conditions.",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("code", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("The mlog code to validate"))
                })
            },
            required = listOf("code")
        )
    ) { request ->
        val code = request.arguments["code"]?.jsonPrimitive?.content
            ?: return@addTool CallToolResult(content = listOf(TextContent("Error: 'code' is required")), isError = true)

        val result = MlogValidator.validate(code)
        val output = buildString {
            if (result.valid) {
                appendLine("Valid mlog code (${result.instructionCount} instructions)")
            } else {
                appendLine("Invalid mlog code (${result.errors.size} errors)")
                for (err in result.errors) {
                    appendLine("  Line ${err.line}: ${err.message}")
                    appendLine("    ${err.instruction}")
                }
            }
            for (warning in result.warnings) {
                appendLine("Warning: $warning")
            }
        }
        CallToolResult(content = listOf(TextContent(output)))
    }

    server.addTool(
        name = "mlog_generate",
        description = "Get mlog code templates for common tasks. Available templates: " +
            "sorter (item sorting), turret-control (auto-targeting turret), " +
            "unit-mine (mining with units), display-text (text on display), " +
            "resource-monitor (monitor resource levels), unit-patrol (unit patrol route).",
        inputSchema = Tool.Input(
            properties = buildJsonObject {
                put("template", buildJsonObject {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Template name"))
                })
            },
            required = listOf("template")
        )
    ) { request ->
        val template = request.arguments["template"]?.jsonPrimitive?.content ?: ""
        val code = getTemplate(template)
        CallToolResult(content = listOf(TextContent(code)))
    }
}

private fun getTemplate(name: String): String = when (name) {
    "sorter" -> """
        |# Item Sorter — reads core contents, configures sorter
        |sensor items @this @totalItems
        |sensor copper @this @copper
        |sensor lead @this @lead
        |op lessThan isLess copper lead
        |jump 7 equal isLess true
        |control config sorter1 @copper 0 0 0
        |jump 8 always 0 0
        |control config sorter1 @lead 0 0 0
        |end
    """.trimMargin()

    "turret-control" -> """
        |# Auto Turret Controller — targets nearest enemy
        |radar enemy any any distance turret1 1 target
        |sensor tx target @x
        |sensor ty target @y
        |sensor dead target @dead
        |jump 0 equal dead true
        |control shoot turret1 tx ty 1 0
        |end
    """.trimMargin()

    "unit-mine" -> """
        |# Unit Mining — bind flare units to mine copper
        |ubind @flare
        |sensor mineX @unit @mineX
        |sensor mineY @unit @mineY
        |sensor cap @unit @itemCapacity
        |sensor items @unit @totalItems
        |jump 10 lessThan items cap
        |# Full — drop items at core
        |ulocate building core false @copper cx cy found _
        |ucontrol approach cx cy 5 0 0
        |ucontrol itemDrop @this 999 0 0 0
        |jump 0 always 0 0
        |# Mine copper
        |ulocate ore core false @copper ox oy found _
        |ucontrol approach ox oy 5 0 0
        |ucontrol mine ox oy 0 0 0
        |end
    """.trimMargin()

    "display-text" -> """
        |# Display Text — show text on a logic display
        |draw clear 0 0 0 0 0 0
        |draw color 255 255 255 255 0 0
        |print "Hello World!"
        |drawflush display1
        |printflush message1
        |end
    """.trimMargin()

    "resource-monitor" -> """
        |# Resource Monitor — print core resources to message
        |ubind @flare
        |ulocate building core false @copper cx cy found core
        |sensor copper core @copper
        |sensor lead core @lead
        |sensor silicon core @silicon
        |print "Core Resources:\n"
        |print "Copper: "
        |print copper
        |print "\nLead: "
        |print lead
        |print "\nSilicon: "
        |print silicon
        |printflush message1
        |end
    """.trimMargin()

    "unit-patrol" -> """
        |# Unit Patrol — move units between waypoints
        |set wp 0
        |# Waypoint 0
        |jump 6 notEqual wp 0
        |ucontrol approach 100 100 5 0 0
        |ucontrol within 100 100 5 near 0
        |jump 12 equal near false
        |# Waypoint 1
        |jump 10 notEqual wp 1
        |ucontrol approach 200 200 5 0 0
        |ucontrol within 200 200 5 near 0
        |jump 12 equal near false
        |# Advance waypoint
        |op add wp wp 1
        |op mod wp wp 2
        |ubind @flare
        |end
    """.trimMargin()

    else -> "Unknown template: '$name'. Available: sorter, turret-control, unit-mine, display-text, resource-monitor, unit-patrol"
}
