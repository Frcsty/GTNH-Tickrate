package com.frcsty.gtnhtick.tick;

import com.frcsty.gtnhtick.GTNHTick;
import java.lang.reflect.Field;

/**
 * Vanilla autosaves every 900 ticks (Hodgepodge makes that configurable). Counted in ticks, a high rate or a sprint
 * would save every second or so; while the rate is not 20 the interval is measured in real time instead.
 */
public final class AutosaveClock {

    private static final int VANILLA_INTERVAL_TICKS = 900;

    private static long lastSaveNanos = System.nanoTime();
    private static int intervalTicks = -1;

    private AutosaveClock() {}

    public static void reset() {
        lastSaveNanos = System.nanoTime();
    }

    /**
     * The tick counter as seen by the autosave check {@code counter % interval == 0}. At 20 TPS the real counter
     * (vanilla
     * behaviour); otherwise 0 when the real-time interval has passed (a save) and 1 when not (no save).
     */
    public static int counterForAutosaveCheck(int counter) {
        long now = System.nanoTime();
        if (ServerTickState.getRate() == ServerTickState.DEFAULT_RATE && !ServerTickState.isSprinting()) {
            if (counter % intervalTicks() == 0) {
                lastSaveNanos = now;
            }
            return counter;
        }
        if (now - lastSaveNanos >= intervalTicks() * 50_000_000L) {
            lastSaveNanos = now;
            return 0;
        }
        return 1;
    }

    private static int intervalTicks() {
        if (intervalTicks < 0) {
            intervalTicks = VANILLA_INTERVAL_TICKS;
            try {
                Field field = Class.forName("com.mitchej123.hodgepodge.config.TweaksConfig")
                        .getField("autoSaveInterval");
                int configured = field.getInt(null);
                if (configured > 0) {
                    intervalTicks = configured;
                }
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // No Hodgepodge: vanilla interval
            }
            GTNHTick.LOG.info(
                    "Autosave interval: {} ticks ({} s real time while the tick rate is not 20)",
                    intervalTicks,
                    intervalTicks / 20.0);
        }
        return intervalTicks;
    }
}
