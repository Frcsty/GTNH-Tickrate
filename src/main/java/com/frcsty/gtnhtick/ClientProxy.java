package com.frcsty.gtnhtick;

import net.minecraftforge.common.MinecraftForge;

import com.frcsty.gtnhtick.client.ClientConnectionEvents;
import com.frcsty.gtnhtick.client.DebugOverlay;
import com.frcsty.gtnhtick.client.TickOverlayHud;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        FMLCommonHandler.instance()
            .bus()
            .register(new ClientConnectionEvents());
        MinecraftForge.EVENT_BUS.register(new DebugOverlay());
        MinecraftForge.EVENT_BUS.register(new TickOverlayHud());
    }
}
