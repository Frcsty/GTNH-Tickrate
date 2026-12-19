package com.frcsty.gtnhtick;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.minecraftforge.common.config.Configuration;

/** config/gtnhtick.cfg */
public final class Config {

    private static final String CATEGORY_FREEZE = "freeze";

    /** ServerTickEvent handlers that run simulation and are skipped while frozen. Format: class#method */
    public static final String[] DEFAULT_SERVER_TICK_HANDLERS_TO_FREEZE = {
        // GT wireless EU hatches pulling energy from the network
        "gregtech.common.misc.WirelessNetworkManager#onServerTick",
        // EnderIO conduit networks (items, fluids, power, redstone) and capacitor bank networks
        "crazypants.enderio.conduit.ConduitNetworkTickHandler#onServerTick",
        // OpenComputers robots run their machines from here (computer cases tick as tile entities)
        "li.cil.oc.common.EventHandler$#onServerTick",
        // Botania force relays moving blocks after pistons
        "vazkii.botania.common.block.BlockPistonRelay$EventHandler#tickEndWrapper",
        // Thaumic Tinkerer air/fire potion effects on hit entities
        "thaumic.tinkerer.common.potion.PotionEffectHandlerServer#onTickServer",
    };

    /** WorldTickEvent handlers that keep running while frozen (all others are skipped). Format: class#method */
    public static final String[] DEFAULT_WORLD_TICK_HANDLERS_TO_KEEP = {
        // ServerUtilities scheduled tasks: backups, restarts, notifications (wall-clock based)
        "serverutils.lib.data.Universe#onTickEvent",
    };

    private static Set<String> serverTickHandlersToFreeze =
            new HashSet<>(Arrays.asList(DEFAULT_SERVER_TICK_HANDLERS_TO_FREEZE));
    private static Set<String> worldTickHandlersToKeep =
            new HashSet<>(Arrays.asList(DEFAULT_WORLD_TICK_HANDLERS_TO_KEEP));

    private Config() {}

    public static void load(File file) {
        Configuration config = new Configuration(file);
        config.setCategoryComment(
                CATEGORY_FREEZE,
                "What keeps running while the game is frozen with /tick freeze. Entries are event handler methods as"
                        + " fully.qualified.ClassName#methodName (use ClassName$ for Scala objects, Outer$Inner for nested classes).");
        serverTickHandlersToFreeze = toSet(config.getStringList(
                "serverTickHandlersToFreeze",
                CATEGORY_FREEZE,
                DEFAULT_SERVER_TICK_HANDLERS_TO_FREEZE,
                "ServerTickEvent handlers skipped while frozen. ServerTickEvent itself keeps firing; these handlers run"
                        + " simulation (machines, pipes, networks) from it instead of from their tile entities."));
        worldTickHandlersToKeep = toSet(
                config.getStringList(
                        "worldTickHandlersToKeep",
                        CATEGORY_FREEZE,
                        DEFAULT_WORLD_TICK_HANDLERS_TO_KEEP,
                        "WorldTickEvent is skipped while frozen, except for these handlers (infrastructure that must keep running)."));
        if (config.hasChanged()) {
            config.save();
        }
    }

    public static boolean freezesServerTickHandler(String handler) {
        return serverTickHandlersToFreeze.contains(handler);
    }

    public static boolean keepsWorldTickHandler(String handler) {
        return worldTickHandlersToKeep.contains(handler);
    }

    private static Set<String> toSet(String[] values) {
        Set<String> set = new HashSet<>();
        Collections.addAll(set, values);
        set.remove("");
        return set;
    }
}
