package org.example;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongUnaryOperator;

public class Day5 {
    private static final int MAX_DISPLAY_VALUE = 9999;

    public long sumReachableValues(String labels) {
        return sumReachableValues(labels, 3, Long.MAX_VALUE);
    }

    public long sumReachableFourDigitValues(String labels) {
        // A shortest path cannot revisit a display value, so at most 9999 presses are needed.
        return sumReachableValues(labels, MAX_DISPLAY_VALUE, MAX_DISPLAY_VALUE);
    }

    private long sumReachableValues(String labels, int maxPresses, long maxValue) {
        List<LongUnaryOperator> buttons = Arrays.stream(labels.strip().split("\\s+"))
                .map(this::parseButton)
                .toList();

        Set<Long> frontier = Set.of(0L);
        Set<Long> seen = new HashSet<>(frontier);
        long sum = 0;

        for (int presses = 0; presses < maxPresses && !frontier.isEmpty(); presses++) {
            Set<Long> next = new HashSet<>();
            for (long value : frontier) {
                for (LongUnaryOperator button : buttons) {
                    long result = button.applyAsLong(value);
                    if (result <= maxValue && seen.add(result)) {
                        next.add(result);
                        sum = Math.addExact(sum, result);
                    }
                }
            }
            frontier = next;
        }

        return sum;
    }

    private LongUnaryOperator parseButton(String label) {
        if (!label.startsWith("[") || !label.endsWith("]")) {
            throw new IllegalArgumentException("Invalid button: " + label);
        }

        String button = label.substring(1, label.length() - 1);
        return switch (button) {
            case "oct" -> value -> Long.parseLong(Long.toOctalString(value));
            case "bksp" -> value -> value / 10;
            default -> parseNumericButton(button);
        };
    }

    private LongUnaryOperator parseNumericButton(String button) {
        if (button.matches("[0-9]+")) {
            return value -> Long.parseLong(value + button);
        }
        if (button.matches("\\*[0-9]+")) {
            long factor = Long.parseLong(button.substring(1));
            return value -> Math.multiplyExact(value, factor);
        }
        if (button.matches("/[1-9][0-9]*")) {
            long divisor = Long.parseLong(button.substring(1));
            return value -> value / divisor;
        }
        if (button.matches("[0-9]->[0-9]")) {
            char from = button.charAt(0);
            char to = button.charAt(3);
            return value -> Long.parseLong(Long.toString(value).replace(from, to));
        }
        throw new IllegalArgumentException("Invalid button: [" + button + "]");
    }
}
