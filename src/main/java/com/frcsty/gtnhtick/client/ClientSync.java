package com.frcsty.gtnhtick.client;

import net.minecraft.client.Minecraft;

import com.frcsty.gtnhtick.mixins.early.client.MinecraftAccessor;
import com.frcsty.gtnhtick.mixins.early.client.TimerAccessor;
import com.frcsty.gtnhtick.tick.ClientTickState;

/** Applies server tick state on the client thread and keeps the client timer in step with it. */
public final class ClientSync {

    private ClientSync() {}

    /** Callable from any thread. */
    public static void apply(float rate, boolean frozen, boolean stepping, boolean sprinting) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                ClientTickState.apply(rate, frozen, stepping, sprinting);
                updateTimer();
            });
    }

    /** Callable from any thread. Back to 20 TPS, unfrozen. */
    public static void reset() {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                ClientTickState.reset();
                updateTimer();
            });
    }

    private static void updateTimer() {
        TimerAccessor timer = (TimerAccessor) ((MinecraftAccessor) Minecraft.getMinecraft()).gtnhtick$getTimer();
        timer.gtnhtick$setTicksPerSecond(ClientTickState.getClientTicksPerSecond());
    }
}
