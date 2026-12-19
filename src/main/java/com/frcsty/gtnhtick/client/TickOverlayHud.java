package com.frcsty.gtnhtick.client;

import com.frcsty.gtnhtick.network.TickOverlayMessage;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;

/**
 * /tick overlay: live server TPS and ms per tick in the top-left corner. Hidden while F3 is open (it uses the same
 * corner), while the HUD is hidden (F1), and when no update arrived for a few seconds.
 */
public class TickOverlayHud {

    private static final long STALE_AFTER_MILLIS = 5_000L;
    private static final int MARGIN = 2;
    private static final int PADDING = 3;
    private static final int COLUMN_GAP = 6;

    private static volatile TickOverlayMessage latest;
    private static volatile long receivedAtMillis;

    /** Callable from the network thread. */
    public static void receive(TickOverlayMessage message) {
        latest = message.visible ? message : null;
        receivedAtMillis = System.currentTimeMillis();
    }

    public static void reset() {
        latest = null;
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        TickOverlayMessage data = latest;
        if (data == null
                || mc.gameSettings.showDebugInfo
                || mc.gameSettings.hideGUI
                || System.currentTimeMillis() - receivedAtMillis > STALE_AFTER_MILLIS) {
            return;
        }

        // Rows of {label, value}; a null label means the value spans the whole row
        List<String[]> rows = new ArrayList<>();
        String target = data.sprinting ? "sprint" : format(data.targetRate);
        rows.add(new String[] {
            "TPS", tpsColor(data) + format(data.measuredTps) + EnumChatFormatting.GRAY + " / " + target
        });
        rows.add(new String[] {"MSPT", msptColor(data) + format(data.millisPerTick) + EnumChatFormatting.GRAY + " ms"});
        if (data.sprinting) {
            rows.add(new String[] {null, EnumChatFormatting.AQUA + "Sprinting"});
        } else if (data.stepping) {
            rows.add(new String[] {null, EnumChatFormatting.AQUA + "Frozen - stepping"});
        } else if (data.frozen) {
            rows.add(new String[] {null, EnumChatFormatting.AQUA + "Frozen"});
        }

        FontRenderer font = mc.fontRenderer;
        int labelWidth = 0;
        for (String[] row : rows) {
            if (row[0] != null) {
                labelWidth = Math.max(labelWidth, font.getStringWidth(row[0]));
            }
        }
        int valueX = labelWidth + COLUMN_GAP;
        int width = 0;
        for (String[] row : rows) {
            int rowWidth = row[0] == null ? font.getStringWidth(row[1]) : valueX + font.getStringWidth(row[1]);
            width = Math.max(width, rowWidth);
        }
        int lineHeight = font.FONT_HEIGHT + 1;
        int left = MARGIN;
        int top = MARGIN;
        int right = left + width + PADDING * 2;
        int bottom = top + rows.size() * lineHeight + PADDING * 2 - 1;

        Gui.drawRect(left, top, right, bottom, 0x90000000);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            int x = left + PADDING;
            int y = top + PADDING + i * lineHeight;
            if (row[0] == null) {
                font.drawStringWithShadow(row[1], x, y, 0xFFFFFF);
            } else {
                font.drawStringWithShadow(row[0], x, y, 0xAAAAAA);
                font.drawStringWithShadow(row[1], x + valueX, y, 0xFFFFFF);
            }
        }
    }

    /** Green within 95 % of the target, yellow within 75 %, red below. White while sprinting or frozen. */
    private static EnumChatFormatting tpsColor(TickOverlayMessage data) {
        if (data.sprinting || data.frozen) {
            return EnumChatFormatting.WHITE;
        }
        float ratio = data.measuredTps / data.targetRate;
        return ratio >= 0.95F
                ? EnumChatFormatting.GREEN
                : ratio >= 0.75F ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED;
    }

    /** Green within the tick budget (1000 / target ms), yellow up to 1.5x, red beyond. */
    private static EnumChatFormatting msptColor(TickOverlayMessage data) {
        if (data.sprinting) {
            return EnumChatFormatting.WHITE;
        }
        float budget = 1000.0F / data.targetRate;
        return data.millisPerTick <= budget
                ? EnumChatFormatting.GREEN
                : data.millisPerTick <= budget * 1.5F ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED;
    }

    private static String format(float value) {
        return String.format("%.1f", value);
    }
}
