package com.frcsty.gtnhtick;

import com.frcsty.gtnhtick.network.TickNetwork;
import com.frcsty.gtnhtick.network.TickStateSender;
import com.frcsty.gtnhtick.tick.TickOverlay;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;

public class CommonProxy {

    public void init(FMLInitializationEvent event) {
        TickNetwork.init();
        FMLCommonHandler.instance()
            .bus()
            .register(new TickStateSender());
        FMLCommonHandler.instance()
            .bus()
            .register(new TickOverlay.Events());
    }
}
