package com.frcsty.gtnhtick.tick;

/**
 * Virtual clock fed to the vanilla server loop instead of real time.
 * <p>
 * The loop in {@code MinecraftServer.run()} runs one tick per 50 elapsed "ms". This clock advances at
 * {@code rate / 20} times real time, so those 50 ms become exactly one tick at the target rate, with nanosecond
 * precision. During a sprint it advances just over one tick per read, so every loop iteration runs one tick.
 * <p>
 * Only touched from the server thread.
 */
public final class TickClock {

    /** Slightly more than one tick, so the loop runs exactly one tick per iteration while sprinting. */
    private static final long SPRINT_STEP_MILLIS = 51L;
    /** Longest real sleep per loop iteration, so low rates and pauses stay responsive. */
    public static final long MAX_SLEEP_NANOS = 50_000_000L;

    private static long baseRealNanos;
    private static long baseVirtualMillis;
    private static double scale = 1.0;
    private static long lastReturned;

    private TickClock() {}

    public static synchronized void reset() {
        baseRealNanos = System.nanoTime();
        baseVirtualMillis = System.currentTimeMillis();
        lastReturned = baseVirtualMillis;
        scale = 1.0;
    }

    /** Virtual milliseconds, as read by the server loop. */
    public static synchronized long virtualMillis() {
        long now = System.nanoTime();
        long value;
        if (ServerTickState.isSprinting()) {
            value = lastReturned + SPRINT_STEP_MILLIS;
            baseRealNanos = now;
            baseVirtualMillis = value;
        } else {
            value = baseVirtualMillis + (long) ((now - baseRealNanos) / 1_000_000.0 * scale);
        }
        if (value < lastReturned) {
            value = lastReturned;
        }
        lastReturned = value;
        return value;
    }

    /** Changes the speed without making the virtual time jump. */
    public static synchronized void setScale(double newScale) {
        long now = System.nanoTime();
        long current = baseVirtualMillis + (long) ((now - baseRealNanos) / 1_000_000.0 * scale);
        baseVirtualMillis = Math.max(current, lastReturned);
        baseRealNanos = now;
        scale = newScale;
    }

    /** Real nanoseconds that correspond to the given virtual milliseconds. */
    public static synchronized long toRealNanos(long virtualMillis) {
        return (long) (virtualMillis * 1_000_000.0 / scale);
    }

    /** Real milliseconds that correspond to the given virtual milliseconds. */
    public static synchronized long toRealMillis(long virtualMillis) {
        return (long) (virtualMillis / scale);
    }
}
