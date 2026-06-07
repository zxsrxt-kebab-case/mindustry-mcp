package com.mindustrymcp.server.schematic

import java.io.*
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import java.util.Base64

data class SchematicData(
    val width: Short,
    val height: Short,
    val tags: Map<String, String>,
    val blocks: List<SchematicBlock>
)

data class SchematicBlock(
    val name: String,
    val x: Short,
    val y: Short,
    val config: Any? = null,
    val rotation: Byte = 0
)

object SchematicFormat {
    private const val HEADER = "msch"
    private const val VERSION: Byte = 1

    private val blockSizes = mapOf(
        "micro-processor" to 1,
        "logic-processor" to 2,
        "hyper-processor" to 3,
        "message" to 1,
        "switch" to 1,
        "memory-cell" to 1,
        "memory-bank" to 2,
        "logic-display" to 3,
        "large-logic-display" to 6,
        "conveyor" to 1,
        "titanium-conveyor" to 1,
        "junction" to 1,
        "router" to 1,
        "distributor" to 2,
        "sorter" to 1,
        "inverted-sorter" to 1,
        "overflow-gate" to 1,
        "underflow-gate" to 1,
        "bridge-conveyor" to 1,
        "container" to 2,
        "vault" to 3,
        "unloader" to 1,
        "copper-wall" to 1,
        "copper-wall-large" to 2,
        "titanium-wall" to 1,
        "titanium-wall-large" to 2,
        "thorium-wall" to 1,
        "thorium-wall-large" to 2,
        "phase-wall" to 1,
        "phase-wall-large" to 2,
        "surge-wall" to 1,
        "surge-wall-large" to 2,
        "duo" to 1,
        "scatter" to 2,
        "scorch" to 1,
        "hail" to 1,
        "wave" to 2,
        "lancer" to 2,
        "arc" to 1,
        "swarmer" to 2,
        "salvo" to 2,
        "fuse" to 3,
        "ripple" to 3,
        "cyclone" to 3,
        "spectre" to 3,
        "meltdown" to 4,
        "air-factory" to 3,
        "ground-factory" to 3,
        "naval-factory" to 3,
        "additive-reconstructor" to 3,
        "multiplicative-reconstructor" to 5,
        "exponential-reconstructor" to 7,
        "tetrative-reconstructor" to 9,
        "power-node" to 1,
        "power-node-large" to 2,
        "surge-tower" to 2,
        "battery" to 1,
        "battery-large" to 3,
    )

    fun getBlockSize(name: String): Int = blockSizes[name] ?: 1

    // Mindustry Point2.pack format
    private fun packPoint(x: Int, y: Int): Int = (x and 0xFFFF) or ((y and 0xFFFF) shl 16)
    private fun unpackX(packed: Int): Short = (packed and 0xFFFF).toShort()
    private fun unpackY(packed: Int): Short = ((packed ushr 16) and 0xFFFF).toShort()

    fun encode(schematic: SchematicData): ByteArray {
        val baos = ByteArrayOutputStream()
        val out = DataOutputStream(baos)

        out.write(HEADER.toByteArray())
        out.writeByte(VERSION.toInt())

        val compressedBaos = ByteArrayOutputStream()
        DataOutputStream(DeflaterOutputStream(compressedBaos)).use { stream ->
            stream.writeShort(schematic.width.toInt())
            stream.writeShort(schematic.height.toInt())

            stream.writeByte(schematic.tags.size)
            for ((key, value) in schematic.tags) {
                stream.writeUTF(key)
                stream.writeUTF(value)
            }

            val blockTypes = schematic.blocks.map { it.name }.distinct()
            stream.writeByte(blockTypes.size)
            for (type in blockTypes) {
                stream.writeUTF(type)
            }

            stream.writeInt(schematic.blocks.size)
            for (block in schematic.blocks) {
                stream.writeByte(blockTypes.indexOf(block.name))
                stream.writeInt(packPoint(block.x.toInt(), block.y.toInt()))
                writeConfig(stream, block)
                stream.writeByte(block.rotation.toInt())
            }
        }
        out.write(compressedBaos.toByteArray())

        return baos.toByteArray()
    }

    fun encodeBase64(schematic: SchematicData): String =
        Base64.getEncoder().encodeToString(encode(schematic))

    fun decode(data: ByteArray): SchematicData {
        val input = DataInputStream(ByteArrayInputStream(data))

        val header = ByteArray(4)
        input.readFully(header)
        require(String(header) == HEADER) { "Invalid schematic header" }

        val version = input.readByte()
        require(version == VERSION) { "Unsupported schematic version: $version" }

        val remaining = input.readAllBytes()
        val decompressed = InflaterInputStream(ByteArrayInputStream(remaining)).readAllBytes()
        return parsePayload(decompressed)
    }

    fun decodeBase64(base64: String): SchematicData =
        decode(Base64.getDecoder().decode(base64.trim()))

    private fun parsePayload(data: ByteArray): SchematicData {
        val input = DataInputStream(ByteArrayInputStream(data))

        val width = input.readShort()
        val height = input.readShort()

        val tagCount = input.readUnsignedByte()
        val tags = mutableMapOf<String, String>()
        repeat(tagCount) {
            tags[input.readUTF()] = input.readUTF()
        }

        val dictSize = input.readUnsignedByte()
        val dict = mutableListOf<String>()
        repeat(dictSize) {
            dict.add(input.readUTF())
        }

        val blockCount = input.readInt()
        val blocks = mutableListOf<SchematicBlock>()
        repeat(blockCount) {
            val typeIndex = input.readUnsignedByte()
            val packed = input.readInt()
            val x = unpackX(packed)
            val y = unpackY(packed)
            val config = readConfig(input, dict[typeIndex])
            val rotation = input.readByte()
            blocks.add(SchematicBlock(dict[typeIndex], x, y, config, rotation))
        }

        return SchematicData(width, height, tags, blocks)
    }

    private fun writeConfig(out: DataOutputStream, block: SchematicBlock) {
        when {
            block.name.contains("processor") && block.config is ProcessorConfig -> {
                val compressed = compressProcessorCode(block.config.code, block.config.links)
                out.writeByte(14) // TypeIO: byte array
                out.writeInt(compressed.size)
                out.write(compressed)
            }
            block.config is Int -> {
                out.writeByte(1) // TypeIO: int (e.g. factory plan index)
                out.writeInt(block.config)
            }
            block.config is String -> {
                out.writeByte(4) // TypeIO: string
                out.writeByte(1) // exists marker
                val bytes = (block.config as String).toByteArray(Charsets.UTF_8)
                out.writeShort(bytes.size)
                out.write(bytes)
            }
            block.config is ContentConfig -> {
                out.writeByte(5) // TypeIO: Content
                out.writeByte(block.config.contentType)
                out.writeShort(block.config.id)
            }
            else -> {
                out.writeByte(0) // null config
            }
        }
    }

    private fun readConfig(input: DataInputStream, blockName: String): Any? {
        val typeTag = input.readUnsignedByte()
        return when (typeTag) {
            0 -> null
            1 -> input.readInt()
            2 -> input.readLong()
            3 -> input.readFloat()
            4 -> { // string with existence marker (TypeIO.writeString format)
                val exists = input.readByte().toInt()
                if (exists == 1) {
                    val len = input.readUnsignedShort()
                    val bytes = ByteArray(len)
                    input.readFully(bytes)
                    String(bytes, Charsets.UTF_8)
                } else {
                    null
                }
            }
            5 -> { // Content
                val contentType = input.readByte().toInt()
                val contentId = input.readUnsignedShort()
                ContentConfig(contentType, contentId)
            }
            7 -> { // Point2
                input.readInt()
            }
            8 -> { // Point2 array
                val count = input.readUnsignedShort()
                repeat(count) { input.readInt() }
                null
            }
            10 -> true // boolean true
            11 -> { // double
                input.readDouble()
                null
            }
            12 -> { // Building
                input.readInt()
                null
            }
            13 -> { // LAccess
                input.readUnsignedShort()
                null
            }
            14 -> {
                val len = input.readInt()
                val bytes = ByteArray(len)
                input.readFully(bytes)
                if (blockName.contains("processor")) {
                    decompressProcessorCode(bytes)
                } else {
                    bytes
                }
            }
            15 -> false // boolean false
            16 -> { // UnitCommand
                input.readUnsignedShort()
                null
            }
            18 -> { // Vec2
                input.readFloat()
                input.readFloat()
                null
            }
            else -> null
        }
    }

    private fun compressProcessorCode(code: String, links: List<ProcessorLink> = emptyList()): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(DeflaterOutputStream(baos)).use { stream ->
            stream.writeByte(1) // version (single byte, confirmed from real schematics)
            val codeBytes = code.toByteArray(Charsets.UTF_8)
            stream.writeInt(codeBytes.size)
            stream.write(codeBytes)
            stream.writeInt(links.size)
            for (link in links) {
                stream.writeUTF(link.name)
                stream.writeShort(link.x)
                stream.writeShort(link.y)
            }
        }
        return baos.toByteArray()
    }

    private fun decompressProcessorCode(compressed: ByteArray): ProcessorConfig {
        val decompressed = InflaterInputStream(ByteArrayInputStream(compressed)).readAllBytes()
        val input = DataInputStream(ByteArrayInputStream(decompressed))

        val version = input.readByte().toInt()
        val code = if (version == 0) {
            input.readUTF()
        } else {
            val len = input.readInt()
            val bytes = ByteArray(len)
            input.readFully(bytes)
            String(bytes, Charsets.UTF_8)
        }

        val linkCount = input.readInt()
        val links = mutableListOf<ProcessorLink>()
        repeat(linkCount) {
            val name = input.readUTF()
            val x = input.readShort().toInt()
            val y = input.readShort().toInt()
            links.add(ProcessorLink(name, x, y))
        }

        return ProcessorConfig(code, links)
    }
}

data class ProcessorConfig(
    val code: String,
    val links: List<ProcessorLink> = emptyList()
)

data class ProcessorLink(
    val name: String,
    val x: Int,
    val y: Int
)

data class ContentConfig(
    val contentType: Int,
    val id: Int
) {
    companion object {
        const val CONTENT_UNIT = 6
        fun unit(id: Int) = ContentConfig(CONTENT_UNIT, id)
    }
}
