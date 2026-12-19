package com.frcsty.gtnhtick.mixins.early.network;

import net.minecraft.network.NetHandlerPlayServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.frcsty.gtnhtick.tick.ServerTickState;

/**
 * Keepalives go out every 40 ticks, but clients drop the connection after 20 s without packets: below 2 TPS idle
 * players would time out. Scaled to the rate so a keepalive always goes out every 2 s of real time (40 ticks at 20).
 */
@Mixin(NetHandlerPlayServer.class)
public abstract class MixinNetHandlerPlayServer_KeepAlive {

    @ModifyConstant(method = "onNetworkTick", constant = @Constant(longValue = 40L))
    private long gtnhtick$keepAliveInterval(long ticks) {
        return Math.max(1L, Math.round(ServerTickState.getRate() * 2.0));
    }
}
