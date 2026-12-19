package com.frcsty.gtnhtick.core;

import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.launchwrapper.Launch;

/**
 * Coremod and early mixin loader. Only uses {@link IEarlyMixinLoader}, which every GTNHMixins/UniMixins version has
 * (the newer builders API is missing from some packs).
 */
@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.TransformerExclusions("com.frcsty.gtnhtick.core")
public class GTNHTickCore implements IFMLLoadingPlugin, IEarlyMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.gtnhtick.early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        List<String> mixins = new ArrayList<>();
        Collections.addAll(
                mixins,
                // Tick rate, sprint and per-tick state in the server loop
                "server.MixinMinecraftServer_TickLoop",
                "server.MixinMinecraftServer_TickState",
                // Real-time autosave interval while the rate is not 20
                "server.MixinMinecraftServer_Autosave",
                // Freeze and step for worlds, entities and tile entities
                "world.MixinWorld_Freeze",
                "world.MixinWorldServer_Freeze",
                // Per-handler filtering of server and world tick events while frozen
                "fml.MixinASMEventHandler_FrozenPolicy",
                // Keepalive every 2 s of real time at any rate
                "network.MixinNetHandlerPlayServer_KeepAlive");
        if (classExists("com.gtnewhorizon.gtnhlib.eventbus.StaticASMEventHandler")) {
            mixins.add("fml.MixinStaticASMEventHandler_FrozenPolicy");
        }
        if (FMLLaunchHandler.side().isClient()) {
            Collections.addAll(
                    mixins,
                    "client.MinecraftAccessor",
                    "client.TimerAccessor",
                    "client.MixinMinecraft_Freeze",
                    "client.MixinWorldClient_Freeze",
                    "client.MixinRenderManager_Freeze",
                    "client.MixinTileEntityRendererDispatcher_Freeze",
                    "client.MixinEffectRenderer_Freeze");
        }
        return mixins;
    }

    private static boolean classExists(String name) {
        try {
            return Launch.classLoader.getClassBytes(name) != null;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public String[] getASMTransformerClass() {
        return null;
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {}

    @Override
    public String getAccessTransformerClass() {
        return null;
    }

    @Override
    public String toString() {
        // The early mixin loader identifies coremods by toString()
        return "GTNH Tick Core";
    }
}
