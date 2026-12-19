package com.frcsty.gtnhtick.tick;

import com.frcsty.gtnhtick.network.TickNetwork;
import com.frcsty.gtnhtick.network.TickOverlayMessage;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.command.ICommand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

/**
 * Server side of /tick overlay: measures the real tick rate and sends it once a second to players who turned the
 * overlay on. Players who lose permission for /tick stop receiving it. Not persisted.
 */
public final class TickOverlay {

    private static final long SEND_INTERVAL_NANOS = 1_000_000_000L;

    private static final Set<UUID> subscribers = new HashSet<>();
    private static ICommand permissionCommand;

    private static long windowStartNanos = System.nanoTime();
    private static long windowTicks;

    private TickOverlay() {}

    /** The command whose permission decides who may keep the overlay. */
    public static void setPermissionCommand(ICommand command) {
        permissionCommand = command;
    }

    public static void reset() {
        subscribers.clear();
        windowStartNanos = System.nanoTime();
        windowTicks = 0;
    }

    /** @return true when the overlay is now on for this player */
    public static boolean toggle(EntityPlayerMP player) {
        UUID id = player.getUniqueID();
        if (subscribers.remove(id)) {
            TickNetwork.sendOverlay(TickOverlayMessage.hidden(), player);
            return false;
        }
        subscribers.add(id);
        return true;
    }

    public static class Events {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            windowTicks++;
            long now = System.nanoTime();
            long elapsed = now - windowStartNanos;
            if (elapsed < SEND_INTERVAL_NANOS) {
                return;
            }
            float measuredTps = (float) (windowTicks * 1_000_000_000.0 / elapsed);
            windowStartNanos = now;
            windowTicks = 0;
            if (!subscribers.isEmpty()) {
                send(measuredTps);
            }
        }

        @SubscribeEvent
        public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            subscribers.remove(event.player.getUniqueID());
        }
    }

    private static void send(float measuredTps) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) {
            return;
        }
        TickOverlayMessage message = new TickOverlayMessage(
                measuredTps,
                (float) (averageNanos(server.tickTimeArray) / 1_000_000.0),
                ServerTickState.getRate(),
                ServerTickState.isFrozen(),
                ServerTickState.isStepping(),
                ServerTickState.isSprinting());
        @SuppressWarnings("unchecked")
        List<EntityPlayerMP> online = server.getConfigurationManager().playerEntityList;
        Set<UUID> sent = new HashSet<>();
        for (EntityPlayerMP player : online) {
            UUID id = player.getUniqueID();
            if (!subscribers.contains(id)) {
                continue;
            }
            if (permissionCommand != null && !permissionCommand.canCommandSenderUseCommand(player)) {
                TickNetwork.sendOverlay(TickOverlayMessage.hidden(), player);
                continue;
            }
            TickNetwork.sendOverlay(message, player);
            sent.add(id);
        }
        // Drop players who are gone or lost permission
        for (Iterator<UUID> it = subscribers.iterator(); it.hasNext(); ) {
            if (!sent.contains(it.next())) {
                it.remove();
            }
        }
    }

    private static double averageNanos(long[] samples) {
        long sum = 0;
        int count = 0;
        for (long sample : samples) {
            if (sample > 0) {
                sum += sample;
                count++;
            }
        }
        return count == 0 ? 0 : (double) sum / count;
    }
}
