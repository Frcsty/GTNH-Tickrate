package com.frcsty.gtnhtick.mixins.early.client;

import net.minecraft.util.Timer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Timer.class)
public interface TimerAccessor {

    @Accessor("ticksPerSecond")
    void gtnhtick$setTicksPerSecond(float ticksPerSecond);
}
