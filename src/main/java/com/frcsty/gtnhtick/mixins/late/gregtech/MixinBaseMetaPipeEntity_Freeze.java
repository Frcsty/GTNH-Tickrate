package com.frcsty.gtnhtick.mixins.late.gregtech;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.frcsty.gtnhtick.tick.ServerTickState;

/**
 * GT's non-ticking cables and pipes are driven from GTProxy's ServerTickEvent, not from their tile entities.
 * tickManagedCables() has that single caller. Structure update queues in the same handler keep running.
 */
@Pseudo
@Mixin(targets = "gregtech.api.metatileentity.BaseMetaPipeEntity", remap = false)
public abstract class MixinBaseMetaPipeEntity_Freeze {

    @Inject(method = "tickManagedCables", at = @At("HEAD"), cancellable = true)
    private static void gtnhtick$freeze(CallbackInfo ci) {
        if (!ServerTickState.runsNormally()) {
            ci.cancel();
        }
    }
}
