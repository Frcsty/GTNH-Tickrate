package com.frcsty.gtnhtick.mixins.early.client;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.frcsty.gtnhtick.tick.ClientTickState;
import com.frcsty.gtnhtick.tick.FreezeRules;
import com.llamalad7.mixinextras.sugar.Local;

/**
 * Frozen entities render at partialTicks = 1 (their current state), like vanilla. With the frame's partialTicks they
 * would jump between their last two ticks every frame. Hooked at the method head so it holds for Angelica's paths too.
 */
@Mixin(RenderManager.class)
public abstract class MixinRenderManager_Freeze {

    @ModifyVariable(method = "renderEntityStatic", at = @At("HEAD"), argsOnly = true)
    private float gtnhtick$frozenPartialTicks(float partialTicks, @Local(argsOnly = true) Entity entity) {
        if (!ClientTickState.runsNormally() && !FreezeRules.ticksWhileFrozen(entity)) {
            return 1.0F;
        }
        return partialTicks;
    }
}
