package com.frcsty.gtnhtick.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import com.frcsty.gtnhtick.tick.ClientTickState;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Adds the tick state to the F3 screen while it differs from the default (20 TPS, running normally). */
public class DebugOverlay {

    @SubscribeEvent
    public void onDebugText(RenderGameOverlayEvent.Text event) {
        if (!Minecraft.getMinecraft().gameSettings.showDebugInfo) {
            return;
        }
        String line = ClientTickState.describe();
        if (line != null) {
            event.left.add(line);
        }
    }
}
