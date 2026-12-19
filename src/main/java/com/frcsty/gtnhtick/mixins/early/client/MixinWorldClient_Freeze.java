package com.frcsty.gtnhtick.mixins.early.client;

import com.frcsty.gtnhtick.tick.ClientTickState;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import net.minecraft.client.multiplayer.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The client advances world time on its own between server time updates; not while frozen. */
@Mixin(WorldClient.class)
public abstract class MixinWorldClient_Freeze {

    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;func_82738_a(J)V"))
    private boolean gtnhtick$totalTime(WorldClient world, long time) {
        return ClientTickState.runsNormally();
    }

    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;setWorldTime(J)V"))
    private boolean gtnhtick$dayTime(WorldClient world, long time) {
        return ClientTickState.runsNormally();
    }
}
