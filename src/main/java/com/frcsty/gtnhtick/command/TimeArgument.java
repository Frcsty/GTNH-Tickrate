package com.frcsty.gtnhtick.command;

import java.util.Locale;

import net.minecraft.command.CommandException;

import com.frcsty.gtnhtick.util.Messages;

/** Vanilla-style time argument: a number with an optional unit, t (ticks), s (seconds = 20 t) or d (days = 24000 t). */
public final class TimeArgument {

    private TimeArgument() {}

    public static int parse(String input, int min) {
        String number = input;
        int multiplier = 1;
        if (!input.isEmpty()) {
            char unit = Character.toLowerCase(input.charAt(input.length() - 1));
            if (unit == 't' || unit == 's' || unit == 'd') {
                number = input.substring(0, input.length() - 1);
                multiplier = unit == 's' ? 20 : unit == 'd' ? 24000 : 1;
            }
        }

        double value;
        try {
            value = Double.parseDouble(number);
        } catch (NumberFormatException e) {
            throw error("command.tick.time.invalid", input);
        }
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw error("command.tick.time.invalid", input);
        }
        if (value < 0) {
            throw error("command.tick.time.negative", input);
        }

        double ticks = Math.rint(value * multiplier);
        if (ticks > Integer.MAX_VALUE) {
            throw error("command.tick.time.tooLarge", input);
        }
        if (ticks < min) {
            throw error("command.tick.time.tooSmall", min, (long) ticks);
        }
        return (int) ticks;
    }

    private static CommandException error(String key, Object... args) {
        return new CommandException(Messages.asKey(Messages.translate(key, args)));
    }

    static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
