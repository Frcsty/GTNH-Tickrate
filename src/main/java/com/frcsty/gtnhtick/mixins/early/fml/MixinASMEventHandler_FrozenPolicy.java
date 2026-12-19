package com.frcsty.gtnhtick.mixins.early.fml;

import java.lang.reflect.Method;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.frcsty.gtnhtick.tick.FrozenEventPolicy;

import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.eventhandler.ASMEventHandler;
import cpw.mods.fml.common.eventhandler.Event;

/** Per-handler filtering of server and world tick events while frozen, see {@link FrozenEventPolicy}. */
@Mixin(value = ASMEventHandler.class, remap = false)
public abstract class MixinASMEventHandler_FrozenPolicy {

    @Unique
    private String gtnhtick$handler;

    @Unique
    private byte gtnhtick$policy = FrozenEventPolicy.UNRESOLVED;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void gtnhtick$rememberHandler(Object target, Method method, ModContainer owner, CallbackInfo ci) {
        gtnhtick$handler = method.getDeclaringClass()
            .getName() + "#"
            + method.getName();
    }

    @Inject(method = "invoke", at = @At("HEAD"), cancellable = true)
    private void gtnhtick$skipWhileFrozen(Event event, CallbackInfo ci) {
        byte policy = gtnhtick$policy;
        if (policy == FrozenEventPolicy.UNRESOLVED) {
            if (!(event instanceof cpw.mods.fml.common.gameevent.TickEvent)) {
                return;
            }
            // Resolved on the first tick event, after the config is loaded
            policy = gtnhtick$policy = FrozenEventPolicy.resolve(gtnhtick$handler);
        }
        if (FrozenEventPolicy.skip(event, policy)) {
            ci.cancel();
        }
    }
}
