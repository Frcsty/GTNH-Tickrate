package com.frcsty.gtnhtick.network;

import com.frcsty.gtnhtick.client.ClientSync;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** The server's tick state: target rate, frozen, stepping (frozen but running ticks) and sprinting. */
public class TickStateMessage implements IMessage {

    private static final int FROZEN = 1;
    private static final int STEPPING = 1 << 1;
    private static final int SPRINTING = 1 << 2;

    public float rate;
    public boolean frozen;
    public boolean stepping;
    public boolean sprinting;

    public TickStateMessage() {}

    public TickStateMessage(float rate, boolean frozen, boolean stepping, boolean sprinting) {
        this.rate = rate;
        this.frozen = frozen;
        this.stepping = stepping;
        this.sprinting = sprinting;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        rate = buf.readFloat();
        int flags = buf.readUnsignedByte();
        frozen = (flags & FROZEN) != 0;
        stepping = (flags & STEPPING) != 0;
        sprinting = (flags & SPRINTING) != 0;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeFloat(rate);
        buf.writeByte((frozen ? FROZEN : 0) | (stepping ? STEPPING : 0) | (sprinting ? SPRINTING : 0));
    }

    public static class Handler implements IMessageHandler<TickStateMessage, IMessage> {

        @Override
        public IMessage onMessage(TickStateMessage message, MessageContext ctx) {
            // Runs on the network thread; ClientSync hands it to the client thread
            ClientSync.apply(message.rate, message.frozen, message.stepping, message.sprinting);
            return null;
        }
    }
}
