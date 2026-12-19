package com.frcsty.gtnhtick.mixins.early.world;

import com.frcsty.gtnhtick.tick.ServerTickState;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.village.VillageCollection;
import net.minecraft.village.VillageSiege;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gates the simulation parts of WorldServer.tick() one by one, like vanilla does. Chunk loading/unloading, the player
 * chunk map and portal cleanup keep running so players can move around a frozen world.
 */
@Mixin(WorldServer.class)
public abstract class MixinWorldServer_Freeze {

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;areAllPlayersAsleep()Z"))
    private boolean gtnhtick$skipNight(WorldServer world, Operation<Boolean> original) {
        return ServerTickState.runsNormally() && original.call(world);
    }

    @WrapOperation(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/SpawnerAnimals;findChunksForSpawning(Lnet/minecraft/world/WorldServer;ZZZ)I"))
    private int gtnhtick$spawnMobs(
            SpawnerAnimals spawner,
            WorldServer world,
            boolean hostile,
            boolean peaceful,
            boolean animals,
            Operation<Integer> original) {
        return ServerTickState.runsNormally() ? original.call(spawner, world, hostile, peaceful, animals) : 0;
    }

    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/storage/WorldInfo;incrementTotalWorldTime(J)V"))
    private boolean gtnhtick$totalTime(WorldInfo info, long time) {
        return ServerTickState.runsNormally();
    }

    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/storage/WorldInfo;setWorldTime(J)V"))
    private boolean gtnhtick$dayTime(WorldInfo info, long time) {
        return ServerTickState.runsNormally();
    }

    /** Scheduled block ticks (redstone, fluids, crops' scheduled updates). */
    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;tickUpdates(Z)Z"))
    private boolean gtnhtick$scheduledTicks(WorldServer world, boolean runAll, Operation<Boolean> original) {
        return ServerTickState.runsNormally() && original.call(world, runAll);
    }

    /** Random ticks, lightning strikes, snow and ice. */
    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;func_147456_g()V"))
    private boolean gtnhtick$randomTicks(WorldServer world) {
        return ServerTickState.runsNormally();
    }

    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/village/VillageCollection;tick()V"))
    private boolean gtnhtick$villages(VillageCollection villages) {
        return ServerTickState.runsNormally();
    }

    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/village/VillageSiege;tick()V"))
    private boolean gtnhtick$sieges(VillageSiege siege) {
        return ServerTickState.runsNormally();
    }

    /** Block events: pistons, note blocks, chests opening. */
    @WrapWithCondition(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;func_147488_Z()V"))
    private boolean gtnhtick$blockEvents(WorldServer world) {
        return ServerTickState.runsNormally();
    }
}
