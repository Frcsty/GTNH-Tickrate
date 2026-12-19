package com.frcsty.gtnhtick.mixins.late.ae2;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.frcsty.gtnhtick.tick.ServerTickState;

/**
 * AE2 grids (crafting CPUs, interfaces, storage and export buses) update from TickHandler's ServerTickEvent, not from
 * their tile entities. Grid.update() has that single caller. The rest of the handler (tiles becoming ready, queues)
 * keeps running.
 */
@Pseudo
@Mixin(targets = "appeng.me.Grid", remap = false)
public abstract class MixinGrid_Freeze {

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void gtnhtick$freeze(CallbackInfo ci) {
        if (!ServerTickState.runsNormally()) {
            ci.cancel();
        }
    }
}
