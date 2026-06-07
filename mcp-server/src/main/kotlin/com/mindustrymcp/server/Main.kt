package com.mindustrymcp.server

import com.mindustrymcp.server.tools.registerMlogTools
import com.mindustrymcp.server.tools.registerSchematicTools
import com.mindustrymcp.server.tools.registerGameTools
import io.modelcontextprotocol.kotlin.sdk.Implementation
import io.modelcontextprotocol.kotlin.sdk.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.StdioServerTransport
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.io.asSink
import kotlinx.io.asSource
import kotlinx.io.buffered

fun main(args: Array<String>) {
    runBlocking {
        val server = Server(
            Implementation(name = "mindustry-mcp", version = "0.1.0"),
            ServerOptions(
                capabilities = ServerCapabilities(
                    tools = ServerCapabilities.Tools(listChanged = true)
                )
            )
        )

        registerMlogTools(server)
        registerSchematicTools(server)
        registerGameTools(server)

        val transport = StdioServerTransport(
            System.`in`.asSource().buffered(),
            System.out.asSink().buffered()
        )
        server.connect(transport)

        val job = coroutineContext[Job]
        job?.join()
    }
}
