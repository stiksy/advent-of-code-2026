package org.example;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.regex.Pattern;

public class Day12 {
    private static final Pattern ROOM_HEADER = Pattern.compile("Room \"(.)\":");

    private record Room(List<String> template, List<String> floor) {
    }

    private record Position(long row, long col) {
        Position shift(long down, long right) {
            return new Position(row + down, col + right);
        }
    }

    private record Link(Position from, Position to, long steps) {
    }

    private record Doors(List<Position> openings, List<Link> links) {
    }

    public long minimumSteps(List<String> schematic, int expansions) {
        Map<Character, Room> rooms = readRooms(schematic);
        if (expansions < 0 || !rooms.containsKey('T')) {
            throw new IllegalArgumentException("Expected room T and a nonnegative expansion count");
        }
        Room start = rooms.get('T');
        long width = start.floor().size();
        Map<Character, Doors> summaries = new HashMap<>();
        for (var entry : rooms.entrySet()) {
            Room room = entry.getValue();
            if (room.floor().size() != width || room.template().size() != start.template().size()) {
                throw new IllegalArgumentException("Room sizes must match");
            }
            summaries.put(entry.getKey(), floorGraph(room.floor()).doors(width));
        }

        for (int level = 0; level < expansions; level++) {
            long nextWidth = Math.multiplyExact(width, start.template().size());
            Map<Character, Doors> expanded = new HashMap<>();
            for (var entry : rooms.entrySet()) {
                Graph graph = combine(entry.getValue().template(), summaries, width);
                expanded.put(entry.getKey(), graph.doors(nextWidth));
            }
            summaries = expanded;
            width = nextWidth;
        }

        long lastColumn = Math.multiplyExact(width, start.template().size()) - 1;
        return combine(start.template(), summaries, width).doors(lastColumn + 1).links().stream()
                .filter(link -> (link.from().col() == 0 && link.to().col() == lastColumn)
                        || (link.to().col() == 0 && link.from().col() == lastColumn))
                .mapToLong(Link::steps)
                .min()
                .orElseThrow(() -> new IllegalArgumentException("No route across the workshop"));
    }

    private Graph floorGraph(List<String> floor) {
        Graph graph = new Graph();
        for (int row = 0; row < floor.size(); row++) {
            for (int col = 0; col < floor.size(); col++) {
                switch (floor.get(row).charAt(col)) {
                    case '.' -> graph.add(new Position(row, col));
                    case '#' -> { }
                    default -> throw new IllegalArgumentException("Invalid mundane room tile");
                }
            }
        }
        graph.connectAcrossTiles(1);
        return graph;
    }

    private Graph combine(List<String> template, Map<Character, Doors> summaries, long width) {
        Graph graph = new Graph();
        for (int row = 0; row < template.size(); row++) {
            for (int col = 0; col < template.size(); col++) {
                char name = template.get(row).charAt(col);
                Doors doors = summaries.get(name);
                if (doors == null) {
                    throw new IllegalArgumentException("Unknown room: " + name);
                }
                long down = row * width;
                long right = col * width;
                for (Position opening : doors.openings()) {
                    graph.add(opening.shift(down, right));
                }
                for (Link link : doors.links()) {
                    graph.connect(link.from().shift(down, right), link.to().shift(down, right), link.steps());
                }
            }
        }
        graph.connectAcrossTiles(width);
        return graph;
    }

    private Map<Character, Room> readRooms(List<String> schematic) {
        List<String> lines = schematic.stream().filter(line -> !line.isBlank()).toList();
        Map<Character, Room> rooms = new HashMap<>();
        int index = 0;
        while (index < lines.size()) {
            var header = ROOM_HEADER.matcher(lines.get(index++));
            if (!header.matches()) {
                throw new IllegalArgumentException("Expected a room header");
            }
            char name = header.group(1).charAt(0);
            List<String> template = readSquare(lines, index);
            index += template.size();
            List<String> floor = readSquare(lines, index);
            index += floor.size();
            if (rooms.putIfAbsent(name, new Room(template, floor)) != null) {
                throw new IllegalArgumentException("Duplicate room: " + name);
            }
        }
        return rooms;
    }

    private List<String> readSquare(List<String> lines, int start) {
        if (start >= lines.size() || lines.get(start).length() > lines.size() - start) {
            throw new IllegalArgumentException("Incomplete room diagram");
        }
        int size = lines.get(start).length();
        List<String> square = lines.subList(start, start + size);
        if (square.stream().anyMatch(row -> row.length() != size)) {
            throw new IllegalArgumentException("Expected a square room diagram");
        }
        return square;
    }

    private static class Graph {
        private record Move(Position to, long steps) {
        }

        private final Map<Position, List<Move>> edges = new HashMap<>();

        void add(Position position) {
            edges.putIfAbsent(position, new ArrayList<>());
        }

        void connect(Position from, Position to, long steps) {
            edges.get(from).add(new Move(to, steps));
            edges.get(to).add(new Move(from, steps));
        }

        void connectAcrossTiles(long width) {
            for (Position position : edges.keySet()) {
                Position below = position.shift(1, 0);
                Position right = position.shift(0, 1);
                if (position.row() % width == width - 1 && edges.containsKey(below)) {
                    connect(position, below, 1);
                }
                if (position.col() % width == width - 1 && edges.containsKey(right)) {
                    connect(position, right, 1);
                }
            }
        }

        Doors doors(long width) {
            List<Position> boundary = edges.keySet().stream()
                    .filter(p -> onEdge(p.row(), width) || onEdge(p.col(), width)).toList();
            List<Position> openings = new ArrayList<>();
            List<Link> links = new ArrayList<>();
            Set<Position> seen = new HashSet<>();
            for (Position start : boundary) {
                if (seen.contains(start)) {
                    continue;
                }
                Map<Position, Long> firstDistances = distancesFrom(start);
                List<Position> connected = boundary.stream().filter(firstDistances::containsKey).toList();
                seen.addAll(connected);
                // A lone boundary tile is a dead end unless it can connect outward on two sides.
                if (connected.size() == 1 && !(onEdge(start.row(), width) && onEdge(start.col(), width))) {
                    continue;
                }
                openings.addAll(connected);
                for (int i = 0; i + 1 < connected.size(); i++) {
                    Position from = connected.get(i);
                    Map<Position, Long> distances = from.equals(start) ? firstDistances : distancesFrom(from);
                    for (int j = i + 1; j < connected.size(); j++) {
                        Position to = connected.get(j);
                        links.add(new Link(from, to, distances.get(to)));
                    }
                }
            }
            return new Doors(openings, links);
        }

        private boolean onEdge(long index, long width) {
            return index == 0 || index == width - 1;
        }

        private Map<Position, Long> distancesFrom(Position start) {
            Map<Position, Long> distances = new HashMap<>();
            PriorityQueue<Move> queue = new PriorityQueue<>(Comparator.comparingLong(Move::steps));
            queue.add(new Move(start, 0));
            distances.put(start, 0L);
            while (!queue.isEmpty()) {
                Move current = queue.remove();
                if (current.steps() != distances.get(current.to())) {
                    continue;
                }
                for (Move edge : edges.get(current.to())) {
                    long steps = Math.addExact(current.steps(), edge.steps());
                    if (steps < distances.getOrDefault(edge.to(), Long.MAX_VALUE)) {
                        distances.put(edge.to(), steps);
                        queue.add(new Move(edge.to(), steps));
                    }
                }
            }
            return distances;
        }
    }
}
