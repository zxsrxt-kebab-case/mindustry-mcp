package com.mindustrymcp.server.schematic

class SchematicBuilder {
    private val blocks = mutableListOf<SchematicBlock>()
    private val tags = mutableMapOf<String, String>()
    private var autoSize = true

    fun name(name: String) = apply { tags["name"] = name }
    fun description(desc: String) = apply { tags["description"] = desc }
    fun tag(key: String, value: String) = apply { tags[key] = value }

    fun block(name: String, x: Int, y: Int, rotation: Int = 0, config: Any? = null) = apply {
        blocks.add(SchematicBlock(name, x.toShort(), y.toShort(), config, rotation.toByte()))
    }

    fun processor(
        type: String = "micro-processor",
        x: Int,
        y: Int,
        code: String,
        links: List<ProcessorLink> = emptyList()
    ) = apply {
        val config = ProcessorConfig(code, links)
        blocks.add(SchematicBlock(type, x.toShort(), y.toShort(), config, 0))
    }

    fun message(x: Int, y: Int) = apply {
        blocks.add(SchematicBlock("message", x.toShort(), y.toShort()))
    }

    fun factory(type: String, x: Int, y: Int, planIndex: Int) = apply {
        blocks.add(SchematicBlock(type, x.toShort(), y.toShort(), planIndex, 0))
    }

    fun reconstructor(type: String, x: Int, y: Int) = apply {
        blocks.add(SchematicBlock(type, x.toShort(), y.toShort()))
    }

    fun memoryCell(x: Int, y: Int) = apply {
        blocks.add(SchematicBlock("memory-cell", x.toShort(), y.toShort()))
    }

    fun memoryBank(x: Int, y: Int) = apply {
        blocks.add(SchematicBlock("memory-bank", x.toShort(), y.toShort()))
    }

    fun display(x: Int, y: Int, large: Boolean = false) = apply {
        val name = if (large) "large-logic-display" else "logic-display"
        blocks.add(SchematicBlock(name, x.toShort(), y.toShort()))
    }

    fun switchBlock(x: Int, y: Int) = apply {
        blocks.add(SchematicBlock("switch", x.toShort(), y.toShort()))
    }

    fun build(): SchematicData {
        require(blocks.isNotEmpty()) { "Schematic must have at least one block" }

        val (width, height) = if (autoSize) computeSize() else (0.toShort() to 0.toShort())
        return SchematicData(width, height, tags, blocks.toList())
    }

    fun buildBase64(): String = SchematicFormat.encodeBase64(build())

    private fun computeSize(): Pair<Short, Short> {
        var maxX = 0
        var maxY = 0
        for (block in blocks) {
            val size = SchematicFormat.getBlockSize(block.name)
            val bx = block.x + size
            val by = block.y + size
            if (bx > maxX) maxX = bx
            if (by > maxY) maxY = by
        }
        return maxX.toShort() to maxY.toShort()
    }
}
