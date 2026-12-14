package org.example;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Day7 {
    private static final String TARGET = "X";
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final Comparator<String> PIVOT_ORDER =
            Comparator.comparing((String name) -> TARGET.equals(name)).thenComparing(Comparator.naturalOrder());

    private record Point(BigDecimal x, BigDecimal y) {
        private static final Point ZERO = new Point(BigDecimal.ZERO, BigDecimal.ZERO);

        Point add(Point other) {
            return new Point(x.add(other.x), y.add(other.y));
        }

        Point divide(BigDecimal divisor) {
            return new Point(x.divide(divisor), y.divide(divisor));
        }

        Point scale(BigDecimal factor) {
            return new Point(x.multiply(factor), y.multiply(factor));
        }

        @Override
        public String toString() {
            return x.stripTrailingZeros().toPlainString() + "," + y.stripTrailingZeros().toPlainString();
        }
    }

    private record Rule(Point offset, List<String> references) {
    }

    private record Equation(Map<String, BigDecimal> coefficients, Point result) {
        Equation eliminate(String pivot, Equation other) {
            BigDecimal leftFactor = other.coefficients.get(pivot);
            BigDecimal rightFactor = coefficients.get(pivot).negate();
            Map<String, BigDecimal> remaining = new HashMap<>();
            coefficients.forEach((name, value) -> addCoefficient(remaining, name, value.multiply(leftFactor)));
            other.coefficients.forEach((name, value) ->
                    addCoefficient(remaining, name, value.multiply(rightFactor)));
            return new Equation(remaining, result.scale(leftFactor).add(other.result.scale(rightFactor)));
        }
    }

    public String shovelPosition(List<String> instructions) {
        return resolve("SHOVEL", parseRules(instructions), new HashMap<>(), new HashSet<>()).toString();
    }

    public String buriedPosition(List<String> instructions) {
        Map<String, Equation> pivots = new HashMap<>();
        for (var location : parseRules(instructions).entrySet()) {
            for (String definition : location.getValue()) {
                Rule rule = parseRule(definition);
                Map<String, BigDecimal> coefficients = new HashMap<>();
                coefficients.put(location.getKey(), rule.references.size() == 2 ? TWO : BigDecimal.ONE);
                for (String reference : rule.references) {
                    addCoefficient(coefficients, reference, BigDecimal.ONE.negate());
                }

                Equation equation = new Equation(coefficients, rule.offset);
                while (!equation.coefficients.isEmpty()) {
                    // Eliminate every other location before X so its pivot gives X directly.
                    String pivot = equation.coefficients.keySet().stream().min(PIVOT_ORDER).orElseThrow();
                    Equation previous = pivots.putIfAbsent(pivot, equation);
                    if (previous == null) {
                        break;
                    }
                    equation = equation.eliminate(pivot, previous);
                }
                if (equation.coefficients.isEmpty()
                        && (equation.result.x.signum() != 0 || equation.result.y.signum() != 0)) {
                    throw new IllegalArgumentException("Inconsistent location instructions");
                }
            }
        }

        Equation target = pivots.get(TARGET);
        if (target == null) {
            throw new IllegalArgumentException("The instructions do not uniquely locate X");
        }
        return target.result.divide(target.coefficients.get(TARGET)).toString();
    }

    private static void addCoefficient(Map<String, BigDecimal> coefficients, String name, BigDecimal value) {
        BigDecimal total = coefficients.getOrDefault(name, BigDecimal.ZERO).add(value);
        if (total.signum() == 0) {
            coefficients.remove(name);
        } else {
            coefficients.put(name, total);
        }
    }

    private Map<String, List<String>> parseRules(List<String> instructions) {
        Map<String, List<String>> rules = new HashMap<>();
        for (String line : instructions) {
            String[] parts = line.split(" is ", 2);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid location instruction: " + line);
            }
            rules.computeIfAbsent(parts[0], key -> new ArrayList<>()).add(parts[1]);
        }
        return rules;
    }

    private Point resolve(String name, Map<String, List<String>> rules, Map<String, Point> known,
                          Set<String> visiting) {
        Point point = known.get(name);
        if (point != null) {
            return point;
        }

        List<String> definitions = rules.get(name);
        if (definitions == null) {
            throw new IllegalArgumentException("Unknown location: " + name);
        }
        if (definitions.size() != 1) {
            throw new IllegalArgumentException("Duplicate location: " + name);
        }
        if (!visiting.add(name)) {
            throw new IllegalArgumentException("Circular location reference: " + name);
        }

        Rule rule = parseRule(definitions.getFirst());
        if (rule.references.size() == 2) {
            Point first = resolve(rule.references.getFirst(), rules, known, visiting);
            Point second = resolve(rule.references.getLast(), rules, known, visiting);
            point = first.add(second).divide(TWO);
        } else if (rule.references.size() == 1) {
            Point origin = resolve(rule.references.getFirst(), rules, known, visiting);
            point = origin.add(rule.offset);
        } else {
            point = rule.offset;
        }

        visiting.remove(name);
        known.put(name, point);
        return point;
    }

    private Rule parseRule(String rule) {
        if (rule.startsWith("at ")) {
            return new Rule(parsePoint(rule.substring(3)), List.of());
        }
        if (rule.startsWith("between ")) {
            String[] references = rule.substring(8).split(" and ", 2);
            if (references.length != 2) {
                throw new IllegalArgumentException("Invalid midpoint instruction: " + rule);
            }
            return new Rule(Point.ZERO, List.of(references));
        }
        String[] offset = rule.split(" from ", 2);
        if (offset.length != 2) {
            throw new IllegalArgumentException("Invalid offset instruction: " + rule);
        }
        return new Rule(parsePoint(offset[0]), List.of(offset[1]));
    }

    private Point parsePoint(String text) {
        String[] coordinates = text.split(",", 2);
        if (coordinates.length != 2) {
            throw new IllegalArgumentException("Invalid coordinates: " + text);
        }
        return new Point(new BigDecimal(coordinates[0]), new BigDecimal(coordinates[1]));
    }
}
