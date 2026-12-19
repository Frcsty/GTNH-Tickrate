package com.frcsty.gtnhtick.mixins.early.client;

import com.frcsty.gtnhtick.tick.ClientTickState;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.EffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Particles stop while frozen: no particle ticks and no new random display particles (torches, portals...). */
@Mixin(Minecraft.class)
public abstract class MixinMinecraft_Freeze {

    @WrapWithCondition(
            method = "runTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/EffectRenderer;updateEffects()V"))
    private boolean gtnhtick$tickParticles(EffectRenderer effects) {
        return ClientTickState.runsNormally();
    }

    @WrapWithCondition(
            method = "runTick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/multiplayer/WorldClient;doVoidFogParticles(III)V"))
    private boolean gtnhtick$randomDisplayTicks(WorldClient world, int x, int y, int z) {
        return ClientTickState.runsNormally();
    }
}
