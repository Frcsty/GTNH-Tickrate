package com.frcsty.gtnhtick;

import net.minecraft.command.ICommand;
import net.minecraft.server.MinecraftServer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.frcsty.gtnhtick.command.CommandTick;
import com.frcsty.gtnhtick.tick.ServerTickState;
import com.frcsty.gtnhtick.tick.TickOverlay;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;

@Mod(
    modid = GTNHTick.MODID,
    name = "GTNH Tick",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    acceptableRemoteVersions = "*")
public class GTNHTick {

    public static final String MODID = "gtnhtick";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @SidedProxy(clientSide = "com.frcsty.gtnhtick.ClientProxy", serverSide = "com.frcsty.gtnhtick.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Config.load(event.getSuggestedConfigurationFile());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        // Like vanilla, nothing is persisted: every server start runs at 20 TPS, unfrozen.
        ServerTickState.reset();
        TickOverlay.reset();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        CommandTick command = new CommandTick();
        warnOnCollision(event.getServer(), command.getCommandName());
        for (String alias : command.getCommandAliases()) {
            warnOnCollision(event.getServer(), alias);
        }
        event.registerServerCommand(command);
        TickOverlay.setPermissionCommand(command);
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        ServerTickState.reset();
        TickOverlay.reset();
    }

    private static void warnOnCollision(MinecraftServer server, String name) {
        Object existing = server.getCommandManager()
            .getCommands()
            .get(name);
        if (existing instanceof ICommand) {
            LOG.warn(
                "Command /{} is already registered by {}; GTNH Tick registers its own /{}",
                name,
                existing.getClass()
                    .getName(),
                name);
        }
    }
}
