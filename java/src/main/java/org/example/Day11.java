package org.example;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

public class Day11 {
    private static final Pattern INSTRUCTION = Pattern.compile(
            "acc = (?:acc \\+ (-?\\d+)|(-?\\d+) - acc)(?: if acc ([<>]) (-?\\d+))?");

    private record Instruction(boolean adds, long value, char comparison, long threshold) {
        boolean appliesTo(long acc) {
            return switch (comparison) {
                case '<' -> acc < threshold;
                case '>' -> acc > threshold;
                default -> true;
            };
        }
    }

    private record Range(BigInteger first, BigInteger last) {
    }

    private record LongRange(long first, long last) {
    }

    public long locationId(List<String> program, long item) {
        long acc = item;
        for (String line : program) {
            Instruction instruction = parse(line);
            if (instruction.appliesTo(acc)) {
                acc = instruction.adds()
                        ? Math.addExact(acc, instruction.value())
                        : Math.subtractExact(instruction.value(), acc);
            }
        }
        return acc;
    }

    public BigInteger countMatchingLocations(List<String> program, long item) {
        try {
            return BigInteger.valueOf(countWithLongs(program, item));
        } catch (ArithmeticException tooLarge) {
            // A location does not fit in 64 bits. BigInteger is slower, but it has no size limit.
            return countWithBigIntegers(program, item);
        }
    }

    // Does the same steps as countWithBigIntegers. Each operation that can overflow throws ArithmeticException.
    private long countWithLongs(List<String> program, long item) {
        List<LongRange> ranges = List.of(new LongRange(item, item));
        for (String line : program.reversed()) {
            Instruction instruction = parse(line);
            long value = instruction.value();
            long threshold = instruction.threshold();
            List<LongRange> predecessors = new ArrayList<>();

            for (LongRange range : ranges) {
                long first = instruction.adds()
                        ? Math.subtractExact(range.first(), value) : Math.subtractExact(value, range.last());
                long last = instruction.adds()
                        ? Math.subtractExact(range.last(), value) : Math.subtractExact(value, range.first());

                switch (instruction.comparison()) {
                    case '<' -> {
                        addLongRange(predecessors, first, Math.min(last, Math.subtractExact(threshold, 1)));
                        addLongRange(predecessors, Math.max(range.first(), threshold), range.last());
                    }
                    case '>' -> {
                        addLongRange(predecessors, Math.max(first, Math.addExact(threshold, 1)), last);
                        addLongRange(predecessors, range.first(), Math.min(range.last(), threshold));
                    }
                    default -> addLongRange(predecessors, first, last);
                }
            }
            ranges = mergeLongRanges(predecessors);
        }

        long count = 0;
        for (LongRange range : ranges) {
            count = Math.addExact(count, Math.addExact(Math.subtractExact(range.last(), range.first()), 1));
        }
        return count;
    }

    private void addLongRange(List<LongRange> ranges, long first, long last) {
        if (first <= last) {
            ranges.add(new LongRange(first, last));
        }
    }

    private List<LongRange> mergeLongRanges(List<LongRange> ranges) {
        ranges.sort(Comparator.comparingLong(LongRange::first));
        List<LongRange> merged = new ArrayList<>();
        for (LongRange range : ranges) {
            if (merged.isEmpty() || range.first() > Math.addExact(merged.getLast().last(), 1)) {
                merged.add(range);
            } else {
                LongRange previous = merged.getLast();
                merged.set(merged.size() - 1, new LongRange(previous.first(), Math.max(previous.last(), range.last())));
            }
        }
        return merged;
    }

    private BigInteger countWithBigIntegers(List<String> program, long item) {
        BigInteger target = BigInteger.valueOf(item);
        List<Range> ranges = List.of(new Range(target, target));
        for (String line : program.reversed()) {
            Instruction instruction = parse(line);
            BigInteger value = BigInteger.valueOf(instruction.value());
            BigInteger threshold = BigInteger.valueOf(instruction.threshold());
            BigInteger belowThreshold = threshold.subtract(BigInteger.ONE);
            BigInteger aboveThreshold = threshold.add(BigInteger.ONE);
            List<Range> predecessors = new ArrayList<>();

            for (Range range : ranges) {
                BigInteger first = instruction.adds() ? range.first().subtract(value) : value.subtract(range.last());
                BigInteger last = instruction.adds() ? range.last().subtract(value) : value.subtract(range.first());

                // The inverse must satisfy the condition; an unchanged predecessor must fail it.
                switch (instruction.comparison()) {
                    case '<' -> {
                        addRange(predecessors, first, last.min(belowThreshold));
                        addRange(predecessors, range.first().max(threshold), range.last());
                    }
                    case '>' -> {
                        addRange(predecessors, first.max(aboveThreshold), last);
                        addRange(predecessors, range.first(), range.last().min(threshold));
                    }
                    default -> addRange(predecessors, first, last);
                }
            }
            ranges = mergeRanges(predecessors);
        }

        BigInteger count = BigInteger.ZERO;
        for (Range range : ranges) {
            count = count.add(range.last().subtract(range.first()).add(BigInteger.ONE));
        }
        return count;
    }

    private Instruction parse(String line) {
        var match = INSTRUCTION.matcher(line);
        if (!match.matches()) {
            throw new IllegalArgumentException("Invalid accumulator instruction: " + line);
        }

        String addend = match.group(1);
        String comparison = match.group(3);
        return new Instruction(addend != null, Long.parseLong(addend != null ? addend : match.group(2)),
                comparison == null ? '\0' : comparison.charAt(0),
                comparison == null ? 0 : Long.parseLong(match.group(4)));
    }

    private void addRange(List<Range> ranges, BigInteger first, BigInteger last) {
        if (first.compareTo(last) <= 0) {
            ranges.add(new Range(first, last));
        }
    }

    private List<Range> mergeRanges(List<Range> ranges) {
        ranges.sort(Comparator.comparing(Range::first));
        List<Range> merged = new ArrayList<>();
        for (Range range : ranges) {
            if (merged.isEmpty()
                    || range.first().compareTo(merged.getLast().last().add(BigInteger.ONE)) > 0) {
                merged.add(range);
            } else {
                Range previous = merged.getLast();
                merged.set(merged.size() - 1, new Range(previous.first(), previous.last().max(range.last())));
            }
        }
        return merged;
    }
}
