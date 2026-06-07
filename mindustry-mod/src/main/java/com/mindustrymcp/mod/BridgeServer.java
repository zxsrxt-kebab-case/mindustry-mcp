package com.mindustrymcp.mod;

import arc.Core;
import arc.util.Log;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mindustrymcp.mod.handlers.GameStateHandler;
import com.mindustrymcp.mod.handlers.ProcessorHandler;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class BridgeServer {
    private final int port;
    private ServerSocket serverSocket;
    private Thread serverThread;
    private volatile boolean running;
    private final Gson gson = new Gson();

    public BridgeServer(int port) {
        this.port = port;
    }

    public boolean isRunning() {
        return running;
    }

    public void start() {
        if (running) return;
        running = true;

        serverThread = new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                Log.info("[MCP] Bridge listening on port @", port);

                while (running) {
                    try {
                        Socket client = serverSocket.accept();
                        Log.info("[MCP] Client connected: @", client.getRemoteSocketAddress());
                        new Thread(() -> handleClient(client), "MCP-Client").start();
                    } catch (IOException e) {
                        if (running) {
                            Log.err("[MCP] Accept error", e);
                        }
                    }
                }
            } catch (IOException e) {
                Log.err("[MCP] Failed to start bridge server", e);
            }
        }, "MCP-Bridge");
        serverThread.setDaemon(true);
        serverThread.start();
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {}
    }

    private void handleClient(Socket client) {
        try (
            DataInputStream in = new DataInputStream(client.getInputStream());
            DataOutputStream out = new DataOutputStream(client.getOutputStream())
        ) {
            client.setSoTimeout(30000);

            while (running && !client.isClosed()) {
                int len = in.readInt();
                if (len <= 0 || len > 1_000_000) {
                    Log.warn("[MCP] Invalid message length: @", len);
                    break;
                }

                byte[] data = new byte[len];
                in.readFully(data);
                String json = new String(data, StandardCharsets.UTF_8);

                JsonObject request = gson.fromJson(json, JsonObject.class);
                JsonObject response = processRequest(request);

                byte[] respBytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
                out.writeInt(respBytes.length);
                out.write(respBytes);
                out.flush();
            }
        } catch (EOFException e) {
            Log.info("[MCP] Client disconnected");
        } catch (Exception e) {
            Log.err("[MCP] Client error", e);
        }
    }

    private JsonObject processRequest(JsonObject request) {
        int id = request.has("id") ? request.get("id").getAsInt() : 0;
        String method = request.has("method") ? request.get("method").getAsString() : "";
        JsonObject params = request.has("params") ? request.getAsJsonObject("params") : new JsonObject();

        JsonObject response = new JsonObject();
        response.addProperty("id", id);

        try {
            CompletableFuture<JsonElement> future = new CompletableFuture<>();

            Core.app.post(() -> {
                try {
                    JsonElement result = dispatch(method, params);
                    future.complete(result);
                } catch (Exception e) {
                    future.completeExceptionally(e);
                }
            });

            JsonElement result = future.get(5, TimeUnit.SECONDS);
            response.add("result", result);
        } catch (Exception e) {
            response.addProperty("error", e.getMessage() != null ? e.getMessage() : e.toString());
        }

        return response;
    }

    private JsonElement dispatch(String method, JsonObject params) {
        return switch (method) {
            case "processor_list" -> ProcessorHandler.listProcessors();
            case "processor_read" -> ProcessorHandler.readProcessor(
                params.get("x").getAsInt(),
                params.get("y").getAsInt()
            );
            case "processor_write" -> ProcessorHandler.writeProcessor(
                params.get("x").getAsInt(),
                params.get("y").getAsInt(),
                params.get("code").getAsString()
            );
            case "game_status" -> GameStateHandler.getStatus();
            case "game_sensor" -> GameStateHandler.sensorBlock(
                params.get("x").getAsInt(),
                params.get("y").getAsInt(),
                params.get("property").getAsString()
            );
            case "logic_blocks_list" -> ProcessorHandler.listLogicBlocks();
            case "message_read" -> GameStateHandler.readMessage(
                params.get("x").getAsInt(),
                params.get("y").getAsInt()
            );
            default -> throw new IllegalArgumentException("Unknown method: " + method);
        };
    }
}
