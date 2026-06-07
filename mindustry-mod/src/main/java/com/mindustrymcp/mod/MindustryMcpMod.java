package com.mindustrymcp.mod;

import arc.Core;
import arc.Events;
import arc.util.Log;
import mindustry.Vars;
import mindustry.game.EventType;
import mindustry.mod.Mod;

public class MindustryMcpMod extends Mod {
    private BridgeServer bridge;

    public MindustryMcpMod() {
        Log.info("[MCP] Mindustry MCP Bridge mod loaded");
    }

    @Override
    public void init() {
        bridge = new BridgeServer(9876);

        Events.on(EventType.WorldLoadEvent.class, e -> {
            if (!bridge.isRunning()) {
                bridge.start();
                Log.info("[MCP] Bridge server started on port 9876");
            }
        });

        Events.on(EventType.ClientLoadEvent.class, e -> {
            Core.app.post(() -> {
                Vars.ui.showInfoToast("[accent]MCP Bridge[white] ready on port [accent]9876", 5f);
            });
        });

        Log.info("[MCP] MCP Bridge mod initialized");
    }

    public void dispose() {
        if (bridge != null) {
            bridge.stop();
        }
    }
}
