package com.frcsty.gtnhtick.mixins.early.fml;

import com.frcsty.gtnhtick.tick.FrozenEventPolicy;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.gameevent.TickEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Same as {@link MixinASMEventHandler_FrozenPolicy} for GTNHLib's static event handlers (@EventBusSubscriber). Its
 * {@code readable} is "ASM: <declaring class> <method><descriptor>".
 */
@Pseudo
@Mixin(targets = "com.gtnewhorizon.gtnhlib.eventbus.StaticASMEventHandler", remap = false)
public abstract class MixinStaticASMEventHandler_FrozenPolicy {

    @Shadow
    @Final
    private String readable;

    @Unique
    private byte gtnhtick$policy = FrozenEventPolicy.UNRESOLVED;

    @Inject(method = "invoke", at = @At("HEAD"), cancellable = true)
    private void gtnhtick$skipWhileFrozen(Event event, CallbackInfo ci) {
        byte policy = gtnhtick$policy;
        if (policy == FrozenEventPolicy.UNRESOLVED) {
            if (!(event instanceof TickEvent)) {
                return;
            }
            policy = gtnhtick$policy = FrozenEventPolicy.resolve(gtnhtick$handlerName());
        }
        if (FrozenEventPolicy.skip(event, policy)) {
            ci.cancel();
        }
    }

    /** "ASM: a.b.C method(Ldesc;)V" to "a.b.C#method" */
    @Unique
    private String gtnhtick$handlerName() {
        if (readable == null || !readable.startsWith("ASM: ")) {
            return null;
        }
        String[] parts = readable.substring(5).split(" ", 2);
        if (parts.length < 2) {
            return null;
        }
        int descriptor = parts[1].indexOf('(');
        String method = descriptor < 0 ? parts[1] : parts[1].substring(0, descriptor);
        return parts[0] + "#" + method;
    }
}
