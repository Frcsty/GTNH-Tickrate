package com.frcsty.gtnhtick.network;

import com.frcsty.gtnhtick.GTNHTick;
import com.frcsty.gtnhtick.tick.ServerTickState;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

/** Server to client sync of the tick state. Clients without the mod ignore the channel. */
public final class TickNetwork {

    private static SimpleNetworkWrapper channel;

    private TickNetwork() {}

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(GTNHTick.MODID);
        channel.registerMessage(TickStateMessage.Handler.class, TickStateMessage.class, 0, Side.CLIENT);
        channel.registerMessage(TickOverlayMessage.Handler.class, TickOverlayMessage.class, 1, Side.CLIENT);
    }

    /** Sends the current state to every connected player. */
    public static void broadcastState() {
        if (channel == null
                || MinecraftServer.getServer() == null
                || MinecraftServer.getServer().getConfigurationManager() == null) {
            return;
        }
        channel.sendToAll(currentState());
    }

    public static void sendState(EntityPlayerMP player) {
        if (channel != null) {
            channel.sendTo(currentState(), player);
        }
    }

    public static void sendOverlay(TickOverlayMessage message, EntityPlayerMP player) {
        if (channel != null) {
            channel.sendTo(message, player);
        }
    }

    private static TickStateMessage currentState() {
        return new TickStateMessage(
                ServerTickState.getRate(),
                ServerTickState.isFrozen(),
                ServerTickState.isStepping(),
                ServerTickState.isSprinting());
    }
}
