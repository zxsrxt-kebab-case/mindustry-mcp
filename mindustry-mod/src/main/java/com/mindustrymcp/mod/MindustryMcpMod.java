package com.mindustrymcp.mod;

import arc.Core;
import arc.Events;
import arc.util.Log;
import mindustry.Vars;
import mindustry.game.EventType;
import mindustry.mod.Mod;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class MindustryMcpMod extends Mod {
    private BridgeServer bridge;
    private static final Set<Long> playerPlacedBlocks = Collections.synchronizedSet(new HashSet<>());

    public MindustryMcpMod() {
        Log.info("[MCP] Mindustry MCP Bridge mod loaded");
    }

    @Override
    public void init() {
        bridge = new BridgeServer(9876);

        Events.on(EventType.WorldLoadEvent.class, e -> {
            playerPlacedBlocks.clear();
            if (!bridge.isRunning()) {
                bridge.start();
                Log.info("[MCP] Bridge server started on port 9876");
            }
        });

        Events.on(EventType.BlockBuildEndEvent.class, e -> {
            if (e.unit == Vars.player.unit() && e.tile != null && !e.breaking) {
                playerPlacedBlocks.add(packPos(e.tile.x, e.tile.y));
            }
        });

        Events.on(EventType.ClientLoadEvent.class, e -> {
            Core.app.post(() -> {
                Vars.ui.showInfoToast("[accent]MCP Bridge[white] ready on port [accent]9876", 5f);
            });
        });

        Log.info("[MCP] MCP Bridge mod initialized");
    }

    public static boolean isPlacedByPlayer(int x, int y) {
        return playerPlacedBlocks.contains(packPos(x, y));
    }

    private static long packPos(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    public void dispose() {
        if (bridge != null) {
            bridge.stop();
        }
    }
}
