package com.frcsty.gtnhtick.tick;

import com.frcsty.gtnhtick.GTNHTick;
import com.frcsty.gtnhtick.network.TickNetwork;
import com.frcsty.gtnhtick.util.Messages;

/**
 * Server-side tick state: target rate, freeze, step and sprint. Mirrors vanilla's ServerTickRateManager.
 * <p>
 * Only touched from the server thread (commands run there too).
 */
public final class ServerTickState {

    public static final float DEFAULT_RATE = 20.0F;
    public static final float MIN_RATE = 1.0F;
    public static final float MAX_RATE = 10000.0F;

    private static float rate = DEFAULT_RATE;
    private static boolean frozen;
    private static int stepTicksLeft;

    private static boolean sprinting;
    /** Sprint started with /tick sprint start: runs until /tick sprint stop. */
    private static boolean sprintUnlimited;

    private static long sprintTicksLeft;
    private static long sprintTicksDone;
    private static long sprintNanos;
    private static boolean frozenBeforeSprint;

    private static boolean inTick;
    private static boolean tickRunsNormally = true;
    private static boolean tickIsSprint;
    private static boolean stepEndsThisTick;
    private static long tickStartNanos;

    private ServerTickState() {}

    public static void reset() {
        rate = DEFAULT_RATE;
        frozen = false;
        stepTicksLeft = 0;
        sprinting = false;
        sprintUnlimited = false;
        sprintTicksLeft = 0;
        sprintTicksDone = 0;
        sprintNanos = 0;
        frozenBeforeSprint = false;
        inTick = false;
        tickRunsNormally = true;
        tickIsSprint = false;
        stepEndsThisTick = false;
        TickClock.reset();
        AutosaveClock.reset();
    }

    // region Queries

    public static float getRate() {
        return rate;
    }

    public static double getMillisPerTick() {
        return 1000.0 / rate;
    }

    public static boolean isFrozen() {
        return frozen;
    }

    public static boolean isStepping() {
        return frozen && stepTicksLeft > 0;
    }

    public static int getStepTicksLeft() {
        return stepTicksLeft;
    }

    public static boolean isSprinting() {
        return sprinting;
    }

    public static long getSprintTicksLeft() {
        return sprintTicksLeft;
    }

    public static boolean isSprintUnlimited() {
        return sprintUnlimited;
    }

    public static long getSprintTicksDone() {
        return sprintTicksDone;
    }

    /**
     * Whether world simulation runs this tick. False while frozen, except for ticks being stepped.
     * Players and their mounts/riders are handled separately and always tick.
     */
    public static boolean runsNormally() {
        if (inTick) {
            return tickRunsNormally;
        }
        return !frozen || stepTicksLeft > 0;
    }

    // endregion

    // region Commands

    public static void setRate(float newRate) {
        TickClock.setScale(newRate / DEFAULT_RATE);
        rate = newRate;
        TickNetwork.broadcastState();
    }

    public static void setFrozen(boolean freeze) {
        if (freeze) {
            // Like vanilla: freezing ends a sprint and a step in progress
            if (sprinting) {
                finishSprint();
            }
            stepTicksLeft = 0;
            frozen = true;
        } else {
            stepTicksLeft = 0;
            frozen = false;
            if (sprinting) {
                // Don't re-freeze when the sprint finishes
                frozenBeforeSprint = false;
            }
        }
        TickNetwork.broadcastState();
    }

    /** @return false when the game is not frozen */
    public static boolean step(int ticks) {
        if (!frozen) {
            return false;
        }
        stepTicksLeft = ticks;
        TickNetwork.broadcastState();
        return true;
    }

    /** @return false when no step was in progress */
    public static boolean stopStep() {
        if (stepTicksLeft <= 0) {
            return false;
        }
        stepTicksLeft = 0;
        TickNetwork.broadcastState();
        return true;
    }

    /** Sprint until {@link #stopSprint()}. @return true when a sprint in progress was replaced */
    public static boolean startUnlimitedSprint() {
        boolean interrupted = startSprint(0);
        sprintUnlimited = true;
        return interrupted;
    }

    /** @return true when a sprint in progress was replaced */
    public static boolean startSprint(long ticks) {
        boolean interrupted = sprinting;
        sprintUnlimited = false;
        if (!sprinting) {
            frozenBeforeSprint = frozen;
        }
        stepTicksLeft = 0;
        frozen = false;
        sprinting = true;
        sprintTicksLeft = ticks;
        sprintTicksDone = 0;
        sprintNanos = 0;
        TickNetwork.broadcastState();
        return interrupted;
    }

    /** @return false when no sprint was in progress */
    public static boolean stopSprint() {
        if (!sprinting) {
            return false;
        }
        finishSprint();
        return true;
    }

    // endregion

    // region Tick lifecycle (called from mixins)

    /** Start of the world/entity part of a server tick. */
    public static void beginTick() {
        inTick = true;
        tickStartNanos = System.nanoTime();

        tickIsSprint = sprinting && (sprintUnlimited || sprintTicksLeft > 0);
        if (tickIsSprint && !sprintUnlimited) {
            sprintTicksLeft--;
        }

        if (frozen && stepTicksLeft > 0) {
            stepTicksLeft--;
            stepEndsThisTick = stepTicksLeft == 0;
            tickRunsNormally = true;
        } else {
            tickRunsNormally = !frozen;
        }
    }

    /** End of a server tick. */
    public static void endTick() {
        if (!inTick) {
            return;
        }
        inTick = false;

        if (stepEndsThisTick) {
            // Clients run the stepped ticks until told the step is over
            stepEndsThisTick = false;
            TickNetwork.broadcastState();
        }

        if (tickIsSprint) {
            tickIsSprint = false;
            sprintNanos += System.nanoTime() - tickStartNanos;
            sprintTicksDone++;
            if (sprinting && !sprintUnlimited && sprintTicksLeft <= 0) {
                finishSprint();
            }
        }
    }

    // endregion

    private static void finishSprint() {
        long ticks = sprintTicksDone;
        double millis = Math.max(1.0, (double) sprintNanos) / 1_000_000.0;
        long ticksPerSecond = (long) (1000.0 * ticks / millis);
        double millisPerTick = ticks == 0 ? getMillisPerTick() : millis / ticks;

        sprinting = false;
        sprintUnlimited = false;
        sprintTicksLeft = 0;
        sprintTicksDone = 0;
        sprintNanos = 0;
        frozen = frozenBeforeSprint;
        frozenBeforeSprint = false;
        TickNetwork.broadcastState();

        String report =
                Messages.translate("command.tick.sprint.report", ticksPerSecond, String.format("%.2f", millisPerTick));
        GTNHTick.LOG.info(report);
        Messages.broadcastToOps(report);
    }
}
