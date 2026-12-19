package com.frcsty.gtnhtick.tick;

import com.frcsty.gtnhtick.Config;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Decides per event handler whether a server or world tick event reaches it while the game is frozen.
 * <ul>
 * <li>WorldTickEvent (server side): skipped, unless the handler is in worldTickHandlersToKeep.</li>
 * <li>ServerTickEvent: delivered, unless the handler is in serverTickHandlersToFreeze.</li>
 * </ul>
 * Used by the mixins on FML's ASMEventHandler and GTNHLib's StaticASMEventHandler.
 */
public final class FrozenEventPolicy {

    public static final byte UNRESOLVED = 0;
    public static final byte DEFAULT = 1;
    public static final byte FREEZE_SERVER_TICK = 2;
    public static final byte KEEP_WORLD_TICK = 3;

    private FrozenEventPolicy() {}

    public static byte resolve(String handler) {
        if (handler == null) {
            return DEFAULT;
        }
        if (Config.freezesServerTickHandler(handler)) {
            return FREEZE_SERVER_TICK;
        }
        if (Config.keepsWorldTickHandler(handler)) {
            return KEEP_WORLD_TICK;
        }
        return DEFAULT;
    }

    /** @return true when the event must not reach a handler with this policy */
    public static boolean skip(Event event, byte policy) {
        if (!(event instanceof TickEvent tick)) {
            return false;
        }
        if (tick.type == TickEvent.Type.SERVER) {
            return policy == FREEZE_SERVER_TICK && !ServerTickState.runsNormally();
        }
        if (tick.type == TickEvent.Type.WORLD && tick.side.isServer()) {
            return policy != KEEP_WORLD_TICK && !ServerTickState.runsNormally();
        }
        return false;
    }
}
