package com.frcsty.gtnhtick.command;

import com.frcsty.gtnhtick.tick.ServerTickState;
import com.frcsty.gtnhtick.tick.TickOverlay;
import com.frcsty.gtnhtick.util.Messages;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

/**
 * /tick (alias /tickrate), modelled on vanilla 1.20.3+: query [dimensions], rate, freeze, unfreeze,
 * step [time|stop], sprint (time|start|stop), and overlay.
 */
public class CommandTick extends CommandBase {

    private static final int DIMENSIONS_SHOWN = 10;

    private static final List<String> SUBCOMMANDS =
            Arrays.asList("query", "rate", "freeze", "unfreeze", "step", "sprint", "overlay");

    @Override
    public String getCommandName() {
        return "tick";
    }

    @Override
    public List<String> getCommandAliases() {
        return Collections.singletonList("tickrate");
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 3;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return Messages.asKey(Messages.translate("command.tick.usage"));
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "query" -> {
                if (args.length >= 2 && "dimensions".equalsIgnoreCase(args[1])) {
                    queryDimensions(sender);
                } else {
                    query(sender);
                }
            }
            case "rate" -> rate(sender, args);
            case "freeze" -> {
                ServerTickState.setFrozen(true);
                notify(sender, "command.tick.status.frozen");
            }
            case "unfreeze" -> {
                ServerTickState.setFrozen(false);
                notify(sender, "command.tick.status.running");
            }
            case "step" -> step(sender, args);
            case "sprint" -> sprint(sender, args);
            case "overlay" -> overlay(sender);
            default -> throw new WrongUsageException(getCommandUsage(sender));
        }
    }

    private void rate(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        float rate;
        try {
            rate = Float.parseFloat(args[1]);
        } catch (NumberFormatException e) {
            throw error("command.tick.rate.invalid", args[1]);
        }
        if (Float.isNaN(rate) || rate < ServerTickState.MIN_RATE || rate > ServerTickState.MAX_RATE) {
            throw error(
                    "command.tick.rate.outOfRange",
                    args[1],
                    formatRate(ServerTickState.MIN_RATE),
                    formatRate(ServerTickState.MAX_RATE));
        }
        ServerTickState.setRate(rate);
        notify(sender, "command.tick.rate.success", formatRate(rate));
    }

    private void step(ICommandSender sender, String[] args) {
        if (args.length >= 2 && "stop".equalsIgnoreCase(args[1])) {
            if (!ServerTickState.stopStep()) {
                throw error("command.tick.step.stop.fail");
            }
            notify(sender, "command.tick.step.stop.success");
            return;
        }
        int ticks = args.length >= 2 ? TimeArgument.parse(args[1], 1) : 1;
        if (!ServerTickState.step(ticks)) {
            throw error("command.tick.step.fail");
        }
        notify(sender, "command.tick.step.success", ticks);
    }

    private void sprint(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        if ("stop".equalsIgnoreCase(args[1])) {
            // The sprint report is broadcast by ServerTickState when the sprint ends
            if (!ServerTickState.stopSprint()) {
                throw error("command.tick.sprint.stop.fail");
            }
            notify(sender, "command.tick.sprint.stop.success");
            return;
        }
        if ("start".equalsIgnoreCase(args[1])) {
            if (ServerTickState.startUnlimitedSprint()) {
                notify(sender, "command.tick.sprint.stop.success");
            }
            notify(sender, "command.tick.sprint.start.success");
            return;
        }
        int ticks = TimeArgument.parse(args[1], 1);
        if (ServerTickState.startSprint(ticks)) {
            notify(sender, "command.tick.sprint.stop.success");
        }
        notify(sender, "command.tick.status.sprinting");
    }

    /** Toggles the live TPS HUD for the player who runs it. */
    private void overlay(ICommandSender sender) {
        if (!(sender instanceof EntityPlayerMP player)) {
            throw error("command.tick.overlay.playerOnly");
        }
        boolean enabled = TickOverlay.toggle(player);
        send(sender, Messages.translate(enabled ? "command.tick.overlay.enabled" : "command.tick.overlay.disabled"));
    }

    private void query(ICommandSender sender) {
        long[] samples = sampleTickTimes();
        double averageMillis = average(samples) / 1_000_000.0;
        double targetMillis = ServerTickState.getMillisPerTick();

        String status;
        if (ServerTickState.isSprinting()) {
            status = "command.tick.status.sprinting";
        } else if (ServerTickState.isFrozen()) {
            status = "command.tick.status.frozen";
        } else if (averageMillis > targetMillis) {
            status = "command.tick.status.lagging";
        } else {
            status = "command.tick.status.running";
        }
        send(sender, Messages.translate(status));

        String rate = formatRate(ServerTickState.getRate());
        if (ServerTickState.isSprinting()) {
            send(sender, Messages.translate("command.tick.query.rate.sprinting", rate));
            send(sender, Messages.translate("command.tick.query.average.sprinting", formatMillis(averageMillis)));
            if (ServerTickState.isSprintUnlimited()) {
                send(
                        sender,
                        Messages.translate(
                                "command.tick.query.sprint.unlimited", ServerTickState.getSprintTicksDone()));
            } else {
                send(sender, Messages.translate("command.tick.query.sprint", ServerTickState.getSprintTicksLeft()));
            }
        } else {
            send(sender, Messages.translate("command.tick.query.rate.running", rate));
            send(
                    sender,
                    Messages.translate(
                            "command.tick.query.average.running",
                            formatMillis(averageMillis),
                            formatMillis(targetMillis)));
        }
        if (ServerTickState.isStepping()) {
            send(sender, Messages.translate("command.tick.query.step", ServerTickState.getStepTicksLeft()));
        }

        if (samples.length > 0) {
            long[] sorted = samples.clone();
            Arrays.sort(sorted);
            send(
                    sender,
                    Messages.translate(
                            "command.tick.query.percentiles",
                            formatMillis(percentile(sorted, 0.50)),
                            formatMillis(percentile(sorted, 0.95)),
                            formatMillis(percentile(sorted, 0.99)),
                            sorted.length));
        }
    }

    /** Slowest dimensions by average tick time over the last 100 ticks (Forge's per-dimension samples). */
    private void queryDimensions(ICommandSender sender) {
        List<long[]> rows = new ArrayList<>();
        for (Map.Entry<Integer, long[]> entry :
                MinecraftServer.getServer().worldTickTimes.entrySet()) {
            if (DimensionManager.getWorld(entry.getKey()) != null) {
                long[] samples =
                        Arrays.stream(entry.getValue()).filter(t -> t > 0).toArray();
                rows.add(new long[] {entry.getKey(), (long) average(samples)});
            }
        }
        rows.sort((a, b) -> Long.compare(b[1], a[1]));

        send(sender, Messages.translate("command.tick.query.dimensions.header", rows.size()));
        int shown = Math.min(rows.size(), DIMENSIONS_SHOWN);
        for (int i = 0; i < shown; i++) {
            int id = (int) rows.get(i)[0];
            WorldServer world = DimensionManager.getWorld(id);
            String name = world.provider.getDimensionName();
            send(
                    sender,
                    Messages.translate(
                            "command.tick.query.dimensions.entry",
                            id,
                            name,
                            formatMillis(rows.get(i)[1] / 1_000_000.0)));
        }
        if (rows.size() > shown) {
            send(sender, Messages.translate("command.tick.query.dimensions.more", rows.size() - shown));
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUBCOMMANDS.toArray(new String[0]));
        }
        if (args.length != 2) {
            return null;
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "query" -> getListOfStringsMatchingLastWord(args, "dimensions");
            case "rate" -> getListOfStringsMatchingLastWord(args, "20");
            case "step" -> getListOfStringsMatchingLastWord(args, "stop", "1t", "1s");
            case "sprint" -> getListOfStringsMatchingLastWord(args, "start", "stop", "1s", "1d");
            default -> null;
        };
    }

    // region Helpers

    /** The server's last 100 tick times in nanoseconds, without slots that have not been filled yet. */
    private static long[] sampleTickTimes() {
        long[] all = MinecraftServer.getServer().tickTimeArray;
        return Arrays.stream(all).filter(t -> t > 0).toArray();
    }

    private static double average(long[] values) {
        if (values.length == 0) {
            return 0;
        }
        double sum = 0;
        for (long v : values) {
            sum += v;
        }
        return sum / values.length;
    }

    private static double percentile(long[] sorted, double p) {
        int index = Math.min(sorted.length - 1, (int) (sorted.length * p));
        return sorted[index] / 1_000_000.0;
    }

    private static String formatRate(float rate) {
        return String.format("%.1f", rate);
    }

    private static String formatMillis(double millis) {
        return String.format("%.1f", millis);
    }

    private static void send(ICommandSender sender, String text) {
        sender.addChatMessage(new ChatComponentText(text));
    }

    /** Sends to the sender and broadcasts to ops and the console, like vanilla's sendSuccess(..., true). */
    private void notify(ICommandSender sender, String key, Object... args) {
        func_152373_a(sender, this, Messages.asKey(Messages.translate(key, args)));
    }

    private static CommandException error(String key, Object... args) {
        return new CommandException(Messages.asKey(Messages.translate(key, args)));
    }

    // endregion
}
