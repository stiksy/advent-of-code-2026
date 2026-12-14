package org.example;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Day6 {
    public record Point(int x, int y) {
        @Override
        public String toString() {
            return x + "," + y;
        }
    }

    public int centerLight(List<String> manual) {
        Map<Integer, Set<Integer>> wires = parseWires(manual);
        int side = (int) Math.sqrt(wires.size());
        if (side * side != wires.size() || side % 2 == 0) {
            throw new IllegalArgumentException("Expected an odd square grid of lights");
        }

        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (var light : wires.entrySet()) {
            if (light.getValue().size() < 4) {
                queue.addLast(light.getKey());
            }
        }
        if (queue.isEmpty()) {
            throw new IllegalArgumentException("The grid has no perimeter lights");
        }

        Set<Integer> visited = new HashSet<>(queue);
        int light = queue.getFirst();
        // Starting at the entire perimeter leaves the center as the last light visited.
        while (!queue.isEmpty()) {
            light = queue.removeFirst();
            for (int neighbor : wires.get(light)) {
                if (visited.add(neighbor)) {
                    queue.addLast(neighbor);
                }
            }
        }
        if (visited.size() != wires.size()) {
            throw new IllegalArgumentException("The grid contains unreachable lights");
        }
        return light;
    }

    public Point lightPosition(List<String> manual, int target, Point light1, Point light2, Point light3) {
        Map<Integer, Set<Integer>> wires = parseWires(manual);
        int corner = wires.entrySet().stream()
                .filter(light -> light.getValue().size() == 2)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("The grid has no corners"));
        Map<Integer, Integer> fromCorner = distancesFrom(wires, corner);
        int adjacentCorner = fromCorner.entrySet().stream()
                .filter(light -> light.getKey() != corner && wires.get(light.getKey()).size() == 2)
                .min(Map.Entry.comparingByValue())
                .orElseThrow(() -> new IllegalArgumentException("No adjacent corner found"))
                .getKey();
        int span = fromCorner.get(adjacentCorner);
        Map<Integer, Integer> fromAdjacent = distancesFrom(wires, adjacentCorner);

        Point origin = localPosition(1, span, fromCorner, fromAdjacent);
        Point second = localPosition(2, span, fromCorner, fromAdjacent);
        Point third = localPosition(3, span, fromCorner, fromAdjacent);
        Point result = localPosition(target, span, fromCorner, fromAdjacent);
        for (boolean swap : new boolean[] {false, true}) {
            for (int xSign : new int[] {-1, 1}) {
                for (int ySign : new int[] {-1, 1}) {
                    if (orient(second, origin, light1, swap, xSign, ySign).equals(light2)
                            && orient(third, origin, light1, swap, xSign, ySign).equals(light3)) {
                        return orient(result, origin, light1, swap, xSign, ySign);
                    }
                }
            }
        }
        throw new IllegalArgumentException("The anchor positions do not match the grid");
    }

    private Point localPosition(int light, int span, Map<Integer, Integer> fromCorner,
                                Map<Integer, Integer> fromAdjacent) {
        Integer distance = fromCorner.get(light);
        Integer adjacentDistance = fromAdjacent.get(light);
        if (distance == null || adjacentDistance == null) {
            throw new IllegalArgumentException("Missing or unreachable light: " + light);
        }
        // The two corner distances are x + y and (span - x) + y.
        int x = (distance - adjacentDistance + span) / 2;
        return new Point(x, distance - x);
    }

    private Point orient(Point point, Point origin, Point anchor, boolean swap, int xSign, int ySign) {
        int dx = point.x() - origin.x();
        int dy = point.y() - origin.y();
        return new Point(anchor.x() + xSign * (swap ? dy : dx), anchor.y() + ySign * (swap ? dx : dy));
    }

    private Map<Integer, Integer> distancesFrom(Map<Integer, Set<Integer>> wires, int start) {
        Map<Integer, Integer> distances = new HashMap<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        distances.put(start, 0);
        queue.addLast(start);
        while (!queue.isEmpty()) {
            int light = queue.removeFirst();
            int nextDistance = distances.get(light) + 1;
            for (int neighbor : wires.get(light)) {
                if (distances.putIfAbsent(neighbor, nextDistance) == null) {
                    queue.addLast(neighbor);
                }
            }
        }
        return distances;
    }

    private Map<Integer, Set<Integer>> parseWires(List<String> manual) {
        Map<Integer, Set<Integer>> wires = new HashMap<>();
        for (String line : manual) {
            String[] sides = line.split("-", 2);
            if (sides.length != 2) {
                throw new IllegalArgumentException("Invalid wire entry: " + line);
            }
            int light = Integer.parseInt(sides[0]);
            for (String target : sides[1].split(",", -1)) {
                int neighbor = Integer.parseInt(target);
                wires.computeIfAbsent(light, key -> new HashSet<>()).add(neighbor);
                wires.computeIfAbsent(neighbor, key -> new HashSet<>()).add(light);
            }
        }
        return wires;
    }
}
