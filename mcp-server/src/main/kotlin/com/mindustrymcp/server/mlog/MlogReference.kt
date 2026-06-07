package com.mindustrymcp.server.mlog

data class MlogInstruction(
    val name: String,
    val category: String,
    val syntax: String,
    val description: String,
    val example: String = ""
)

object MlogReference {
    private val instructions = listOf(
        // I/O
        MlogInstruction("read", "io", "read result cell index",
            "Read a value from a memory cell/bank at index into result.",
            "read x cell1 0"),
        MlogInstruction("write", "io", "write value cell index",
            "Write a value to a memory cell/bank at index.",
            "write 42 cell1 0"),
        MlogInstruction("draw", "io", "draw <type> <args...>",
            "Add a draw operation to the display buffer. Types: clear, color, col, stroke, line, rect, lineRect, poly, linePoly, triangle, image.",
            "draw clear 0 0 0 0 0 0\ndraw color 255 0 0 255 0 0\ndraw rect 10 10 50 50 0 0"),
        MlogInstruction("print", "io", "print value",
            "Append value to the text buffer.",
            "print \"Hello World\""),
        MlogInstruction("drawflush", "io", "drawflush display",
            "Flush the draw buffer to a display.",
            "drawflush display1"),
        MlogInstruction("printflush", "io", "printflush message",
            "Flush the text buffer to a message block.",
            "printflush message1"),
        MlogInstruction("getlink", "io", "getlink result index",
            "Get the linked block at index.",
            "getlink block 0"),
        MlogInstruction("control", "block", "control <type> block <args...>",
            "Control a building. Types: enabled, shoot, shootp, config, color.",
            "control enabled conveyor1 1 0 0 0\ncontrol shoot turret1 10 20 1 0"),
        MlogInstruction("radar", "block", "radar <filter1> <filter2> <filter3> <sort> turret order result",
            "Find units near a building. Filters: any, enemy, ally, player, attacker, flying, boss, ground. Sort: distance, health, shield, armor, maxHealth.",
            "radar enemy any any distance turret1 1 unit"),
        MlogInstruction("sensor", "block", "sensor result block property",
            "Read a property from a block or unit. Properties: @x, @y, @health, @maxHealth, @ammo, @totalItems, @copper, etc.",
            "sensor hp unit1 @health"),

        // Operations
        MlogInstruction("set", "operation", "set variable value",
            "Set a variable to a value.",
            "set x 10"),
        MlogInstruction("op", "operation", "op <operation> result a b",
            "Perform a math/logic operation. Operations: add, sub, mul, div, idiv, mod, pow, equal, notEqual, land, lessThan, lessThanEq, greaterThan, greaterThanEq, strictEqual, shl, shr, or, and, xor, not, max, min, angle, angleDiff, len, noise, abs, log, log10, floor, ceil, sqrt, rand, sin, cos, tan, asin, acos, atan.",
            "op add result a b\nop mul x x 2"),
        MlogInstruction("lookup", "operation", "lookup <type> result index",
            "Look up content by index. Types: block, unit, item, liquid.",
            "lookup item result 0"),
        MlogInstruction("packcolor", "operation", "packcolor result r g b a",
            "Pack RGBA (0-1 floats) into a single color value.",
            "packcolor color 1 0 0 1"),

        // Flow Control
        MlogInstruction("jump", "flow", "jump addr <condition> a b",
            "Jump to address if condition is met. Conditions: equal, notEqual, lessThan, lessThanEq, greaterThan, greaterThanEq, strictEqual, always.",
            "jump 0 lessThan x 10\njump 5 always 0 0"),
        MlogInstruction("end", "flow", "end",
            "Jump back to instruction 0.",
            "end"),
        MlogInstruction("wait", "flow", "wait seconds",
            "Pause execution for a number of seconds.",
            "wait 0.5"),
        MlogInstruction("stop", "flow", "stop",
            "Halt execution of the processor entirely.",
            "stop"),

        // Unit Control
        MlogInstruction("ubind", "unit", "ubind unitType",
            "Bind the next unit of the given type. Cycles through all units of that type.",
            "ubind @flare"),
        MlogInstruction("ucontrol", "unit", "ucontrol <type> <args...>",
            "Control the currently bound unit. Types: idle, stop, move, approach, pathfind, autoPathfind, boost, target, targetp, itemDrop, itemTake, payDrop, payTake, payEnter, mine, flag, build, getBlock, within.",
            "ucontrol move 100 200 0 0 0\nucontrol approach 100 200 5 0 0\nucontrol mine 100 200 0 0 0"),
        MlogInstruction("uradar", "unit", "uradar <filter1> <filter2> <filter3> <sort> 0 order result",
            "Find units near the bound unit (like radar but for units).",
            "uradar enemy any any distance 0 1 target"),
        MlogInstruction("ulocate", "unit", "ulocate <type> <group> <enemy> @copper outx outy found building",
            "Locate buildings/ores/spawns/damaged allies. Types: building, ore, spawn, damaged.",
            "ulocate building core true @copper cx cy found core\nulocate ore core false @coal ox oy found _"),
    )

    val opOperations = listOf(
        "add", "sub", "mul", "div", "idiv", "mod", "pow",
        "equal", "notEqual", "land", "lessThan", "lessThanEq",
        "greaterThan", "greaterThanEq", "strictEqual",
        "shl", "shr", "or", "and", "xor", "not",
        "max", "min", "angle", "angleDiff", "len", "noise",
        "abs", "log", "log10", "floor", "ceil", "sqrt", "rand",
        "sin", "cos", "tan", "asin", "acos", "atan"
    )

    val jumpConditions = listOf(
        "equal", "notEqual", "lessThan", "lessThanEq",
        "greaterThan", "greaterThanEq", "strictEqual", "always"
    )

    val categories = listOf("io", "block", "operation", "flow", "unit")

    val processors = mapOf(
        "micro-processor" to ProcessorSpec("micro-processor", 1, 1, 7, 120),
        "logic-processor" to ProcessorSpec("logic-processor", 2, 2, 10, 480),
        "hyper-processor" to ProcessorSpec("hyper-processor", 3, 3, 25, 480),
    )

    val sensorProperties = listOf(
        "@x", "@y", "@health", "@maxHealth", "@ammo", "@ammoCapacity",
        "@totalItems", "@itemCapacity", "@totalLiquids", "@liquidCapacity",
        "@totalPower", "@powerCapacity", "@powerNetStored", "@powerNetCapacity",
        "@powerNetIn", "@powerNetOut", "@heat", "@efficiency", "@progress",
        "@timescale", "@rotation", "@controlled", "@payloadCount", "@payloadType",
        "@enabled", "@config", "@dead", "@team", "@flag", "@speed",
        "@name", "@type", "@firstItem", "@mineX", "@mineY", "@mining",
        "@boosting", "@shooting", "@range", "@shootX", "@shootY", "@size",
        "@copper", "@lead", "@metaglass", "@graphite", "@sand", "@coal",
        "@titanium", "@thorium", "@scrap", "@silicon", "@plastanium",
        "@phase-fabric", "@surge-alloy", "@spore-pod", "@blast-compound",
        "@pyratite"
    )

    fun getAll(): List<MlogInstruction> = instructions

    fun getByCategory(category: String): List<MlogInstruction> =
        instructions.filter { it.category == category }

    fun getByName(name: String): MlogInstruction? =
        instructions.find { it.name == name }

    fun getReference(query: String?): String {
        if (query.isNullOrBlank()) return buildFullReference()

        val byName = getByName(query)
        if (byName != null) return formatInstruction(byName)

        val byCategory = getByCategory(query)
        if (byCategory.isNotEmpty()) return formatCategory(query, byCategory)

        if (query == "ops" || query == "operations") return formatOps()
        if (query == "sensors" || query == "properties") return formatSensors()
        if (query == "processors") return formatProcessors()

        return "Unknown query: '$query'. Available: ${categories.joinToString()}, ops, sensors, processors, or an instruction name."
    }

    private fun buildFullReference(): String = buildString {
        appendLine("# Mindustry Logic (mlog) Reference")
        appendLine()
        for (cat in categories) {
            appendLine("## ${cat.uppercase()}")
            for (instr in getByCategory(cat)) {
                appendLine("  ${instr.name} — ${instr.description}")
                appendLine("  Syntax: ${instr.syntax}")
                appendLine()
            }
        }
        appendLine("## PROCESSORS")
        for ((_, spec) in processors) {
            appendLine("  ${spec.name}: ${spec.sizeX}x${spec.sizeY}, ${spec.maxLinks} links, ${spec.instructionsPerTick} instr/tick")
        }
    }

    private fun formatInstruction(instr: MlogInstruction) = buildString {
        appendLine("## ${instr.name} (${instr.category})")
        appendLine("Syntax: ${instr.syntax}")
        appendLine(instr.description)
        if (instr.example.isNotBlank()) {
            appendLine("\nExamples:")
            appendLine(instr.example)
        }
    }

    private fun formatCategory(cat: String, instrs: List<MlogInstruction>) = buildString {
        appendLine("## ${cat.uppercase()} Instructions")
        for (instr in instrs) {
            appendLine("${instr.name} — ${instr.description}")
            appendLine("  Syntax: ${instr.syntax}")
            appendLine()
        }
    }

    private fun formatOps() = buildString {
        appendLine("## op operations (${opOperations.size} total)")
        appendLine("Syntax: op <operation> result a b")
        appendLine()
        appendLine("Math: add, sub, mul, div, idiv, mod, pow, abs, log, log10, floor, ceil, sqrt, rand")
        appendLine("Trig: sin, cos, tan, asin, acos, atan, angle, angleDiff, len")
        appendLine("Compare: equal, notEqual, lessThan, lessThanEq, greaterThan, greaterThanEq, strictEqual")
        appendLine("Logic: land, and, or, xor, not")
        appendLine("Bitwise: shl, shr")
        appendLine("Other: max, min, noise")
    }

    private fun formatSensors() = buildString {
        appendLine("## Sensor Properties")
        appendLine("Use with: sensor result block @property")
        appendLine()
        for (prop in sensorProperties) {
            appendLine("  $prop")
        }
    }

    private fun formatProcessors() = buildString {
        appendLine("## Processors")
        for ((_, spec) in processors) {
            appendLine("${spec.name}: ${spec.sizeX}x${spec.sizeY}, ${spec.maxLinks} links, ${spec.instructionsPerTick} instructions/tick")
        }
    }
}

data class ProcessorSpec(
    val name: String,
    val sizeX: Int,
    val sizeY: Int,
    val maxLinks: Int,
    val instructionsPerTick: Int
)
