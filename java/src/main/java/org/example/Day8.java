package org.example;

import java.util.List;

public class Day8 {
    private static final long PART_TWO_OFFSET = 100_000_000_000_000L;

    public String password(List<String> input) {
        return password(input, 0);
    }

    public String distantPassword(List<String> input) {
        return password(input, PART_TWO_OFFSET);
    }

    private String password(List<String> input, long offset) {
        if (input.size() != 3) {
            throw new IllegalArgumentException("Expected a seed, password start, and password length");
        }

        String seed = readValue(input.get(0), "Seed: ");
        long start = Long.parseLong(readValue(input.get(1), "Password start: "));
        int length = Integer.parseInt(readValue(input.get(2), "Password length: "));
        if (start < 1 || length < 1) {
            throw new IllegalArgumentException("Password start and length must be positive");
        }

        long first = Math.addExact(start, offset);
        long last = Math.addExact(first, length - 1L);
        if (seed.length() == 1 && last > 2) {
            throw new IllegalArgumentException("Seed is too short for step 2");
        }

        StringBuilder word = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            word.append(letterAt(seed, first + i));
        }
        return word.toString();
    }

    private char letterAt(String seed, long position) {
        while (position > seed.length()) {
            long appendedPosition = position - seed.length();
            long step = stepFor(appendedPosition);
            long positionInBlock = appendedPosition - triangular(step - 1);
            // Step N appends source positions 2N-1 down to N.
            position = 2 * step - positionInBlock;
        }
        return seed.charAt((int) position - 1);
    }

    private long stepFor(long appendedPosition) {
        long low = 1;
        // The first 2^32 steps append more letters than a long can index.
        long high = Math.min(appendedPosition, 1L << 32);
        while (low < high) {
            long middle = (low + high + 1) / 2;
            if (triangular(middle - 1) < appendedPosition) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return low;
    }

    private long triangular(long n) {
        return n % 2 == 0 ? (n / 2) * (n + 1) : n * ((n + 1) / 2);
    }

    private String readValue(String line, String prefix) {
        if (!line.startsWith(prefix) || line.length() == prefix.length()) {
            throw new IllegalArgumentException("Expected a value for " + prefix.stripTrailing());
        }
        return line.substring(prefix.length());
    }
}
