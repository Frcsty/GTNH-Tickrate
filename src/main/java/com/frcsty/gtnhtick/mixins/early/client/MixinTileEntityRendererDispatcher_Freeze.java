package com.frcsty.gtnhtick.mixins.early.client;

import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.frcsty.gtnhtick.tick.ClientTickState;

/** Frozen tile entities render at partialTicks = 1, so tick- and world-time-driven animations hold still. */
@Mixin(TileEntityRendererDispatcher.class)
public abstract class MixinTileEntityRendererDispatcher_Freeze {

    @ModifyVariable(
        method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntity;DDDF)V",
        at = @At("HEAD"),
        argsOnly = true)
    private float gtnhtick$frozenPartialTicks(float partialTicks) {
        return ClientTickState.runsNormally() ? partialTicks : 1.0F;
    }
}
