package com.frcsty.gtnhtick.tick;

/**
 * The tick state the client got from the server. Plain data, safe to reference from common code
 * (World mixins check it for client worlds). Only touched from the client thread.
 */
public final class ClientTickState {

    private static float rate = ServerTickState.DEFAULT_RATE;
    private static boolean frozen;
    private static boolean stepping;
    private static boolean sprinting;

    private ClientTickState() {}

    public static void apply(float newRate, boolean newFrozen, boolean newStepping, boolean newSprinting) {
        rate = newRate;
        frozen = newFrozen;
        stepping = newStepping;
        sprinting = newSprinting;
    }

    public static void reset() {
        apply(ServerTickState.DEFAULT_RATE, false, false, false);
    }

    public static float getRate() {
        return rate;
    }

    /**
     * The client follows the server's rate in both directions, so the player speeds up too (vanilla caps the client at
     * 20). Sprints are server-only; the client keeps the target rate.
     */
    public static float getClientTicksPerSecond() {
        return rate;
    }

    public static boolean isFrozen() {
        return frozen;
    }

    public static boolean isSprinting() {
        return sprinting;
    }

    /** F3 line, or null while running normally at 20 TPS. */
    public static String describe() {
        if (rate == ServerTickState.DEFAULT_RATE && !frozen && !sprinting) {
            return null;
        }
        StringBuilder line = new StringBuilder("Tick rate: ")
                .append(String.format("%.1f", rate))
                .append(" TPS");
        if (sprinting) {
            line.append(", sprinting");
        } else if (frozen) {
            line.append(stepping ? ", frozen - stepping" : ", frozen");
        }
        return line.toString();
    }

    /** False while frozen, except while the server steps. */
    public static boolean runsNormally() {
        return !frozen || stepping;
    }
}
