package com.mindustrymcp.mod.handlers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import mindustry.Vars;
import mindustry.gen.Call;
import mindustry.world.Tile;
import mindustry.world.blocks.logic.LogicBlock;
import mindustry.world.blocks.logic.LogicBlock.LogicBuild;
import mindustry.world.blocks.logic.LogicDisplay;
import mindustry.world.blocks.logic.MemoryBlock;
import mindustry.world.blocks.logic.MessageBlock;
import mindustry.world.blocks.logic.SwitchBlock;
import com.mindustrymcp.mod.MindustryMcpMod;

public class ProcessorHandler {

    public static JsonElement listLogicBlocks() {
        JsonArray result = new JsonArray();
        if (Vars.world == null) return result;

        for (int x = 0; x < Vars.world.width(); x++) {
            for (int y = 0; y < Vars.world.height(); y++) {
                Tile tile = Vars.world.tile(x, y);
                if (tile == null || tile.build == null) continue;
                if (tile.build.tile != tile) continue;

                JsonObject entry = null;

                if (tile.build instanceof LogicBuild proc) {
                    entry = new JsonObject();
                    entry.addProperty("category", "processor");
                    entry.addProperty("hasCode", proc.code != null && !proc.code.isEmpty());
                    entry.addProperty("codeLength", proc.code != null ? proc.code.length() : 0);
                } else if (tile.build instanceof MessageBlock.MessageBuild msg) {
                    entry = new JsonObject();
                    entry.addProperty("category", "message");
                    entry.addProperty("text", msg.message != null ? msg.message.toString() : "");
                } else if (tile.build instanceof MemoryBlock.MemoryBuild mem) {
                    entry = new JsonObject();
                    entry.addProperty("category", "memory");
                    entry.addProperty("size", mem.memory.length);
                } else if (tile.build instanceof SwitchBlock.SwitchBuild sw) {
                    entry = new JsonObject();
                    entry.addProperty("category", "switch");
                    entry.addProperty("enabled", sw.enabled);
                } else if (tile.build instanceof LogicDisplay.LogicDisplayBuild) {
                    entry = new JsonObject();
                    entry.addProperty("category", "display");
                }

                if (entry != null) {
                    entry.addProperty("type", tile.build.block.name);
                    entry.addProperty("x", tile.x);
                    entry.addProperty("y", tile.y);
                    entry.addProperty("mine", MindustryMcpMod.isPlacedByPlayer(tile.x, tile.y));
                    result.add(entry);
                }
            }
        }
        return result;
    }

    public static JsonElement listProcessors() {
        JsonArray result = new JsonArray();

        if (Vars.world == null) return result;

        for (int x = 0; x < Vars.world.width(); x++) {
            for (int y = 0; y < Vars.world.height(); y++) {
                Tile tile = Vars.world.tile(x, y);
                if (tile == null || tile.build == null) continue;
                if (!(tile.build instanceof LogicBuild proc)) continue;
                if (tile.build.tile != tile) continue;

                JsonObject entry = new JsonObject();
                entry.addProperty("type", tile.build.block.name);
                entry.addProperty("x", tile.x);
                entry.addProperty("y", tile.y);
                entry.addProperty("hasCode", proc.code != null && !proc.code.isEmpty());
                entry.addProperty("codeLength", proc.code != null ? proc.code.length() : 0);
                result.add(entry);
            }
        }

        return result;
    }

    public static JsonElement readProcessor(int x, int y) {
        Tile tile = Vars.world.tile(x, y);
        if (tile == null || tile.build == null) {
            throw new IllegalArgumentException("No building at (" + x + ", " + y + ")");
        }
        if (!(tile.build instanceof LogicBuild proc)) {
            throw new IllegalArgumentException("Block at (" + x + ", " + y + ") is not a processor, it is: " + tile.build.block.name);
        }

        JsonObject result = new JsonObject();
        result.addProperty("type", tile.build.block.name);
        result.addProperty("x", x);
        result.addProperty("y", y);
        result.addProperty("code", proc.code != null ? proc.code : "");

        JsonArray links = new JsonArray();
        for (LogicBlock.LogicLink link : proc.links) {
            JsonObject linkObj = new JsonObject();
            linkObj.addProperty("name", link.name);
            linkObj.addProperty("x", link.x);
            linkObj.addProperty("y", link.y);
            links.add(linkObj);
        }
        result.add("links", links);

        return result;
    }

    public static JsonElement writeProcessor(int x, int y, String code) {
        Tile tile = Vars.world.tile(x, y);
        if (tile == null || tile.build == null) {
            throw new IllegalArgumentException("No building at (" + x + ", " + y + ")");
        }
        if (!(tile.build instanceof LogicBuild proc)) {
            throw new IllegalArgumentException("Block at (" + x + ", " + y + ") is not a processor");
        }

        proc.updateCode(code);

        JsonObject result = new JsonObject();
        result.addProperty("success", true);
        result.addProperty("message", "Code written to " + tile.build.block.name + " at (" + x + ", " + y + ")");
        return result;
    }
}
