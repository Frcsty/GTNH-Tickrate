package com.frcsty.gtnhtick.mixins.early.server;

import com.frcsty.gtnhtick.GTNHTick;
import com.frcsty.gtnhtick.tick.ServerTickState;
import com.frcsty.gtnhtick.tick.TickClock;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Drives the vanilla server loop with {@link TickClock}: it keeps its 50 "ms" per tick, which the virtual clock turns
 * into one tick at the target rate. WrapOperation chains with ServerUtilities' Redirect of getSystemTimeMillis and
 * with the other mods hooking run().
 */
@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer_TickLoop {

    private static long gtnhtick$lastLagWarningNanos;

    @WrapOperation(
            method = "run",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getSystemTimeMillis()J"))
    private long gtnhtick$virtualTime(Operation<Long> original) {
        // Still call through, so mods reading real time here (ServerUtilities' watchdog) keep working
        original.call();
        return TickClock.virtualMillis();
    }

    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V", remap = false))
    private void gtnhtick$scaledSleep(long virtualMillis, Operation<Void> original) throws InterruptedException {
        if (ServerTickState.isSprinting()) {
            Thread.yield();
            return;
        }
        long realNanos = Math.min(TickClock.toRealNanos(virtualMillis), TickClock.MAX_SLEEP_NANOS);
        if (realNanos >= 1_000_000L) {
            original.call(realNanos / 1_000_000L);
        } else if (realNanos > 0) {
            Thread.sleep(0L, (int) realNanos);
        } else {
            Thread.yield();
        }
    }

    /** "Can't keep up!": muted while sprinting, reported in real time when the rate is not 20. */
    @WrapWithCondition(
            method = "run",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lorg/apache/logging/log4j/Logger;warn(Ljava/lang/String;[Ljava/lang/Object;)V",
                            ordinal = 0,
                            remap = false))
    private boolean gtnhtick$cantKeepUp(Logger logger, String message, Object[] args) {
        if (ServerTickState.isSprinting()) {
            return false;
        }
        if (ServerTickState.getRate() == ServerTickState.DEFAULT_RATE) {
            return true;
        }
        long now = System.nanoTime();
        if (now - gtnhtick$lastLagWarningNanos < 15_000_000_000L) {
            return false;
        }
        gtnhtick$lastLagWarningNanos = now;
        long behindVirtual = args.length > 0 && args[0] instanceof Long ? (Long) args[0] : 0L;
        GTNHTick.LOG.warn(
                "Can't keep up! Is the server overloaded? Running {}ms behind at a target of {} TPS, skipping {} tick(s)",
                TickClock.toRealMillis(behindVirtual),
                ServerTickState.getRate(),
                behindVirtual / 50L);
        return false;
    }
}
