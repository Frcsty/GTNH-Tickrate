package com.frcsty.gtnhtick.network;

import com.frcsty.gtnhtick.client.TickOverlayHud;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Live numbers for the /tick overlay HUD, or "hide" when the overlay was turned off. */
public class TickOverlayMessage implements IMessage {

    private static final int VISIBLE = 1;
    private static final int FROZEN = 1 << 1;
    private static final int STEPPING = 1 << 2;
    private static final int SPRINTING = 1 << 3;

    public boolean visible;
    public float measuredTps;
    public float millisPerTick;
    public float targetRate;
    public boolean frozen;
    public boolean stepping;
    public boolean sprinting;

    public TickOverlayMessage() {}

    public TickOverlayMessage(
            float measuredTps,
            float millisPerTick,
            float targetRate,
            boolean frozen,
            boolean stepping,
            boolean sprinting) {
        this.visible = true;
        this.measuredTps = measuredTps;
        this.millisPerTick = millisPerTick;
        this.targetRate = targetRate;
        this.frozen = frozen;
        this.stepping = stepping;
        this.sprinting = sprinting;
    }

    public static TickOverlayMessage hidden() {
        return new TickOverlayMessage();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int flags = buf.readUnsignedByte();
        visible = (flags & VISIBLE) != 0;
        frozen = (flags & FROZEN) != 0;
        stepping = (flags & STEPPING) != 0;
        sprinting = (flags & SPRINTING) != 0;
        measuredTps = buf.readFloat();
        millisPerTick = buf.readFloat();
        targetRate = buf.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte((visible ? VISIBLE : 0)
                | (frozen ? FROZEN : 0)
                | (stepping ? STEPPING : 0)
                | (sprinting ? SPRINTING : 0));
        buf.writeFloat(measuredTps);
        buf.writeFloat(millisPerTick);
        buf.writeFloat(targetRate);
    }

    public static class Handler implements IMessageHandler<TickOverlayMessage, IMessage> {

        @Override
        public IMessage onMessage(TickOverlayMessage message, MessageContext ctx) {
            TickOverlayHud.receive(message);
            return null;
        }
    }
}
