package com.frcsty.gtnhtick.mixins.early.server;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.frcsty.gtnhtick.tick.ServerTickState;

@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer_TickState {

    /**
     * Start of the tick's world part. Not at tick() HEAD: ServerUtilities' pause-when-empty cancels tick() there,
     * and a cancelled tick must not count as a step or sprint tick.
     */
    @Inject(method = "updateTimeLightAndEntities", at = @At("HEAD"))
    private void gtnhtick$beginTick(CallbackInfo ci) {
        ServerTickState.beginTick();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void gtnhtick$endTick(CallbackInfo ci) {
        ServerTickState.endTick();
    }
}
