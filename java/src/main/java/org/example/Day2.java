package org.example;

public class Day2 {
    private static final String COLORS = "roygbv";

    public int totalDistance(String program) {
        int current = COLORS.indexOf('r');
        int distance = 0;

        for (int i = 0; i < program.length(); i++) {
            int next = colorIndex(program.charAt(i));

            int steps = next - current;
            if (steps <= 0) {
                steps += COLORS.length();
            }
            distance += steps;
            current = next;
        }

        return distance;
    }

    public int rearrangedDistance(String program) {
        int colorCount = COLORS.length();
        int[] remaining = new int[colorCount];
        for (int i = 0; i < program.length(); i++) {
            remaining[colorIndex(program.charAt(i))]++;
        }

        int current = COLORS.indexOf('r');
        int distance = 0;
        for (int i = 0; i < program.length(); i++) {
            for (int steps = colorCount; steps > 0; steps--) {
                int next = (current + steps) % colorCount;
                if (remaining[next] > 0) {
                    remaining[next]--;
                    distance += steps;
                    current = next;
                    break;
                }
            }
        }
        return distance;
    }

    private int colorIndex(char color) {
        int index = COLORS.indexOf(color);
        if (index < 0) {
            throw new IllegalArgumentException("Unknown waypoint color: " + color);
        }
        return index;
    }
}
