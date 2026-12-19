package com.frcsty.gtnhtick.mixins.early.world;

import com.frcsty.gtnhtick.tick.ClientTickState;
import com.frcsty.gtnhtick.tick.FreezeRules;
import com.frcsty.gtnhtick.tick.ServerTickState;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Freezes entities, weather entities, tile entities and weather. Server worlds follow {@link ServerTickState}, client
 * worlds follow {@link ClientTickState} (what the server sent). WrapWithCondition chains with Hodgepodge's
 * WrapOperations and Angelica's Redirect on the same calls.
 */
@Mixin(World.class)
public abstract class MixinWorld_Freeze {

    @Shadow
    public boolean isRemote;

    @Unique
    private boolean gtnhtick$runsNormally() {
        return isRemote ? ClientTickState.runsNormally() : ServerTickState.runsNormally();
    }

    /** Lightning and other weather effects. */
    @WrapWithCondition(
            method = "updateEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;onUpdate()V"))
    private boolean gtnhtick$tickWeatherEffect(Entity entity) {
        return gtnhtick$runsNormally();
    }

    @WrapWithCondition(
            method = "updateEntities",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/World;updateEntity(Lnet/minecraft/entity/Entity;)V"))
    private boolean gtnhtick$tickEntity(World world, Entity entity) {
        return gtnhtick$runsNormally() || FreezeRules.ticksWhileFrozen(entity);
    }

    @WrapWithCondition(
            method = "updateEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/tileentity/TileEntity;updateEntity()V"))
    private boolean gtnhtick$tickTileEntity(TileEntity tileEntity) {
        return gtnhtick$runsNormally();
    }

    @Inject(method = "updateWeather", at = @At("HEAD"), cancellable = true)
    private void gtnhtick$freezeWeather(CallbackInfo ci) {
        if (!gtnhtick$runsNormally()) {
            ci.cancel();
        }
    }

    /** Sky angle, rain and thunder render at partialTicks = 1 on a frozen client, so the sky holds still. */
    @ModifyVariable(
            method = {"getCelestialAngle", "getRainStrength", "getWeightedThunderStrength"},
            at = @At("HEAD"),
            argsOnly = true)
    private float gtnhtick$frozenPartialTicks(float partialTicks) {
        return isRemote && !ClientTickState.runsNormally() ? 1.0F : partialTicks;
    }
}
