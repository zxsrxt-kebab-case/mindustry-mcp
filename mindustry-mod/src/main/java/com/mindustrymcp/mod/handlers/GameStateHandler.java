package com.mindustrymcp.mod.handlers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import mindustry.Vars;
import mindustry.content.Items;
import mindustry.core.GameState;
import mindustry.game.Team;
import mindustry.type.Item;
import mindustry.world.Tile;
import mindustry.world.blocks.logic.MessageBlock;
import mindustry.world.blocks.storage.CoreBlock;

public class GameStateHandler {

    public static JsonElement getStatus() {
        JsonObject result = new JsonObject();

        GameState state = Vars.state;
        result.addProperty("playing", state.isPlaying());
        result.addProperty("gameMode", state.rules.mode().name());
        result.addProperty("wave", state.wave);
        result.addProperty("mapName", state.map != null ? state.map.name() : "unknown");
        result.addProperty("mapWidth", Vars.world.width());
        result.addProperty("mapHeight", Vars.world.height());

        // Core resources
        CoreBlock.CoreBuild core = Team.sharded.core();
        if (core != null) {
            JsonObject resources = new JsonObject();
            for (Item item : Vars.content.items()) {
                int amount = core.items.get(item);
                if (amount > 0) {
                    resources.addProperty(item.name, amount);
                }
            }
            result.add("resources", resources);
        }

        result.addProperty("unitCount", Team.sharded.data().unitCount);

        return result;
    }

    public static JsonElement sensorBlock(int x, int y, String property) {
        Tile tile = Vars.world.tile(x, y);
        if (tile == null || tile.build == null) {
            throw new IllegalArgumentException("No building at (" + x + ", " + y + ")");
        }

        JsonObject result = new JsonObject();
        result.addProperty("block", tile.build.block.name);
        result.addProperty("x", x);
        result.addProperty("y", y);

        String prop = property.startsWith("@") ? property.substring(1) : property;

        switch (prop) {
            case "health" -> result.addProperty("value", tile.build.health);
            case "maxHealth" -> result.addProperty("value", tile.build.maxHealth);
            case "x" -> result.addProperty("value", tile.build.x);
            case "y" -> result.addProperty("value", tile.build.y);
            case "rotation" -> result.addProperty("value", tile.build.rotation);
            case "team" -> result.addProperty("value", tile.build.team.id);
            case "enabled" -> result.addProperty("value", tile.build.enabled);
            case "totalItems" -> result.addProperty("value",
                tile.build.items != null ? tile.build.items.total() : 0);
            case "itemCapacity" -> result.addProperty("value", tile.build.block.itemCapacity);
            case "totalLiquids" -> result.addProperty("value",
                tile.build.liquids != null ? tile.build.liquids.currentAmount() : 0);
            case "liquidCapacity" -> result.addProperty("value", tile.build.block.liquidCapacity);
            case "efficiency" -> result.addProperty("value", tile.build.efficiency);
            case "totalPower" -> result.addProperty("value",
                tile.build.power != null ? tile.build.power.status : 0);
            default -> {
                // Try to read item amounts
                Item item = Vars.content.items().find(i -> i.name.equals(prop));
                if (item != null && tile.build.items != null) {
                    result.addProperty("value", tile.build.items.get(item));
                } else {
                    throw new IllegalArgumentException("Unknown property: " + property);
                }
            }
        }

        return result;
    }

    public static JsonElement readMessage(int x, int y) {
        Tile tile = Vars.world.tile(x, y);
        if (tile == null || tile.build == null) {
            throw new IllegalArgumentException("No building at (" + x + ", " + y + ")");
        }
        if (!(tile.build instanceof MessageBlock.MessageBuild msg)) {
            throw new IllegalArgumentException("Block at (" + x + ", " + y + ") is not a message block, it is: " + tile.build.block.name);
        }

        JsonObject result = new JsonObject();
        result.addProperty("block", tile.build.block.name);
        result.addProperty("x", x);
        result.addProperty("y", y);
        result.addProperty("message", msg.message != null ? msg.message.toString() : "");
        return result;
    }
}
