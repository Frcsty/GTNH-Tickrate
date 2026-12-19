package com.frcsty.gtnhtick.mixins.early.client;

import com.frcsty.gtnhtick.tick.ClientTickState;
import net.minecraft.client.particle.EffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Frozen particles render at partialTicks = 1 so they hold still instead of jittering. */
@Mixin(EffectRenderer.class)
public abstract class MixinEffectRenderer_Freeze {

    @ModifyVariable(
            method = {"renderParticles", "renderLitParticles"},
            at = @At("HEAD"),
            argsOnly = true)
    private float gtnhtick$frozenPartialTicks(float partialTicks) {
        return ClientTickState.runsNormally() ? partialTicks : 1.0F;
    }
}
