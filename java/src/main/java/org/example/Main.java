package org.example;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public class Main {
    public static void main(String[] args) {
        Map<String, Supplier<?>> parts = new LinkedHashMap<>();

        List<String> ids = PuzzleInput.readLines("day1.txt");
        Day1 day1 = new Day1();
        parts.put("Day 1 part 1", () -> day1.multiplyThreeMostCommonIds(ids));
        parts.put("Day 1 part 2", () -> day1.multiplyThreeLeastCommonIds(ids));

        String program = PuzzleInput.readLines("day2.txt").getFirst();
        Day2 day2 = new Day2();
        parts.put("Day 2 part 1", () -> day2.totalDistance(program));
        parts.put("Day 2 part 2", () -> day2.rearrangedDistance(program));

        List<String> forest = PuzzleInput.readLines("day3.txt");
        Day3 day3 = new Day3();
        parts.put("Day 3 part 1", () -> day3.countSquares(forest));
        parts.put("Day 3 part 2", () -> day3.countSquaresIncludingRotated(forest));

        List<String> barcodes = PuzzleInput.readLines("day4.txt");
        Day4 day4 = new Day4();
        parts.put("Day 4 part 1", () -> day4.totalInstructions(barcodes));
        parts.put("Day 4 part 2", () -> day4.instructionsForJoinedBarcode(barcodes));

        String buttons = String.join(" ", PuzzleInput.readLines("day5.txt"));
        Day5 day5 = new Day5();
        parts.put("Day 5 part 1", () -> day5.sumReachableValues(buttons));
        parts.put("Day 5 part 2", () -> day5.sumReachableFourDigitValues(buttons));

        List<String> wires = PuzzleInput.readLines("day6.txt");
        Day6 day6 = new Day6();
        parts.put("Day 6 part 1", () -> day6.centerLight(wires));
        parts.put("Day 6 part 2", () -> day6.lightPosition(wires, 2026,
                new Day6.Point(47, 30), new Day6.Point(29, 59), new Day6.Point(56, 35)));

        List<String> instructions = PuzzleInput.readLines("day7.txt");
        Day7 day7 = new Day7();
        parts.put("Day 7 part 1", () -> day7.shovelPosition(instructions));
        parts.put("Day 7 part 2", () -> day7.buriedPosition(instructions));

        List<String> passwordInput = PuzzleInput.readLines("day8.txt");
        Day8 day8 = new Day8();
        parts.put("Day 8 part 1", () -> day8.password(passwordInput));
        parts.put("Day 8 part 2", () -> day8.distantPassword(passwordInput));

        List<String> mainboard = PuzzleInput.readLines("day9.txt");
        Day9 day9 = new Day9();
        parts.put("Day 9 part 1", () -> day9.partialPrintTime(mainboard));
        parts.put("Day 9 part 2", () -> day9.fullPrintTime(mainboard));

        List<String> regions = PuzzleInput.readLines("day10.txt");
        Day10 day10 = new Day10();
        parts.put("Day 10 part 1", () -> day10.minimumMovesProduct(regions));
        parts.put("Day 10 part 2", () -> day10.minimumBroadcastsProduct(regions));

        List<String> logistics = PuzzleInput.readLines("day11.txt");
        Day11 day11 = new Day11();
        parts.put("Day 11 part 1", () -> day11.locationId(logistics, 2026));
        parts.put("Day 11 part 2", () -> day11.countMatchingLocations(logistics, 2026));

        List<String> workshop = PuzzleInput.readLines("day12.txt");
        Day12 day12 = new Day12();
        parts.put("Day 12 part 1", () -> day12.minimumSteps(workshop, 8));

        if (args.length == 0) {
            parts.forEach(Main::runTimed);
        } else {
            benchmark(parts, Integer.parseInt(args[0]));
        }
    }

    private static void runTimed(String label, Supplier<?> solve) {
        long start = System.nanoTime();
        Object answer = solve.get();
        double elapsedMillis = (System.nanoTime() - start) / 1_000_000.0;
        System.out.printf(Locale.ROOT, "%s: %s in %.3fms%n", label, answer, elapsedMillis);
    }

    // Prints one line per part: label, answer, and the time of each run in nanoseconds.
    private static void benchmark(Map<String, Supplier<?>> parts, int iterations) {
        List<String> labels = List.copyOf(parts.keySet());
        List<Supplier<?>> solvers = List.copyOf(parts.values());
        String[] answers = new String[labels.size()];
        long[][] samples = new long[labels.size()][iterations];

        for (int iteration = 0; iteration < iterations; iteration++) {
            for (int part = 0; part < solvers.size(); part++) {
                Supplier<?> solve = solvers.get(part);
                long start = System.nanoTime();
                String answer = String.valueOf(solve.get());
                long elapsed = System.nanoTime() - start;

                samples[part][iteration] = elapsed;
                if (answers[part] == null) {
                    answers[part] = answer;
                } else if (!answers[part].equals(answer)) {
                    throw new IllegalStateException(labels.get(part) + " changed its answer to " + answer);
                }
            }
            if ((iteration + 1) % 100 == 0) {
                System.err.println("java: " + (iteration + 1) + "/" + iterations);
            }
        }

        StringBuilder output = new StringBuilder();
        for (int part = 0; part < labels.size(); part++) {
            output.append(labels.get(part)).append('\t').append(answers[part]).append('\t');
            for (int iteration = 0; iteration < iterations; iteration++) {
                output.append(iteration == 0 ? "" : " ").append(samples[part][iteration]);
            }
            output.append('\n');
        }
        System.out.print(output);
    }
}
