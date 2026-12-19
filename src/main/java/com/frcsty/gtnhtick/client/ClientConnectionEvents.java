package com.frcsty.gtnhtick.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/** Every connection starts at 20 TPS, unfrozen; a server with the mod sends its state on login. */
public class ClientConnectionEvents {

    @SubscribeEvent
    public void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
        ClientSync.reset();
        TickOverlayHud.reset();
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        ClientSync.reset();
        TickOverlayHud.reset();
    }
}
