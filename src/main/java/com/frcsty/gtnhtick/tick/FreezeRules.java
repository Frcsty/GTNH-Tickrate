package com.frcsty.gtnhtick.tick;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

/** Which things keep ticking while the game is frozen. */
public final class FreezeRules {

    /** Guards against broken riding chains. */
    private static final int MAX_RIDING_DEPTH = 16;

    private FreezeRules() {}

    /** Like vanilla: players, and anything a player rides or is ridden by, keep ticking while frozen. */
    public static boolean ticksWhileFrozen(Entity entity) {
        if (entity instanceof EntityPlayer) {
            return true;
        }
        Entity rider = entity.riddenByEntity;
        for (int i = 0; rider != null && i < MAX_RIDING_DEPTH; i++) {
            if (rider instanceof EntityPlayer) {
                return true;
            }
            rider = rider.riddenByEntity;
        }
        Entity mount = entity.ridingEntity;
        for (int i = 0; mount != null && i < MAX_RIDING_DEPTH; i++) {
            if (mount instanceof EntityPlayer) {
                return true;
            }
            mount = mount.ridingEntity;
        }
        return false;
    }
}
