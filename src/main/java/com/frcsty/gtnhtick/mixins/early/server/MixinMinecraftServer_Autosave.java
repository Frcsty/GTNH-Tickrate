package com.frcsty.gtnhtick.mixins.early.server;

import com.frcsty.gtnhtick.tick.AutosaveClock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.MinecraftServer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The autosave check is {@code tickCounter % 900 == 0}, right after {@code ++tickCounter} (read 0). Read 1 is the one
 * in that check. Modifying the counter rather than the 900 leaves Hodgepodge's configurable interval (which replaces
 * the constant) and ServerUtilities' backup hook after saveAllWorlds untouched.
 */
@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer_Autosave {

    @ModifyExpressionValue(
            method = "tick",
            at =
                    @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/server/MinecraftServer;tickCounter:I",
                            opcode = Opcodes.GETFIELD,
                            ordinal = 1))
    private int gtnhtick$autosaveCounter(int tickCounter) {
        return AutosaveClock.counterForAutosaveCheck(tickCounter);
    }
}
