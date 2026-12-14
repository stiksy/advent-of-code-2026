package org.example;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.ToLongFunction;

public class Day10 {
    private static final int[] ROW_STEP = {-1, 1, 0, 0};
    private static final int[] COL_STEP = {0, 0, -1, 1};

    private record Region(int[][] moves, List<Integer> starts, int[] shelterDistances) {
    }

    private record SearchStep(State positions, int commands, int estimate) {
    }

    // Robot positions as a plain int array, so the search does not box every position.
    private static final class State {
        private final int[] cells;
        private final int hash;

        State(int[] cells) {
            this.cells = cells;
            this.hash = Arrays.hashCode(cells);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof State state && hash == state.hash && Arrays.equals(cells, state.cells);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }

    public long minimumMovesProduct(List<String> map) {
        return regionProduct(map, region -> region.starts().stream()
                .mapToLong(start -> region.shelterDistances()[start]).sum());
    }

    public long minimumBroadcastsProduct(List<String> map) {
        return regionProduct(map, this::minimumBroadcasts);
    }

    private long regionProduct(List<String> map, ToLongFunction<Region> solve) {
        long product = 1;
        int start = 0;
        for (int end = 0; end <= map.size(); end++) {
            if (end == map.size() || map.get(end).isBlank()) {
                if (start < end) {
                    product = Math.multiplyExact(product, solve.applyAsLong(readRegion(map.subList(start, end))));
                }
                start = end + 1;
            }
        }
        return product;
    }

    private Region readRegion(List<String> rows) {
        int width = rows.getFirst().length();
        for (String line : rows) {
            if (line.length() != width) {
                throw new IllegalArgumentException("Expected a rectangular region");
            }
        }

        int[][] moves = new int[rows.size() * width][ROW_STEP.length];
        List<Integer> starts = new ArrayList<>();
        ArrayDeque<Integer> shelters = new ArrayDeque<>();
        for (int row = 0; row < rows.size(); row++) {
            for (int col = 0; col < width; col++) {
                int cell = row * width + col;
                char tile = rows.get(row).charAt(col);
                if (tile == '#') {
                    continue;
                }
                if (tile == '@') {
                    starts.add(cell);
                } else if (tile == 'S') {
                    shelters.addLast(cell);
                }

                for (int direction = 0; direction < ROW_STEP.length; direction++) {
                    int nextRow = row + ROW_STEP[direction];
                    int nextCol = col + COL_STEP[direction];
                    boolean canMove = nextRow >= 0 && nextRow < rows.size() && nextCol >= 0 && nextCol < width
                            && rows.get(nextRow).charAt(nextCol) != '#';
                    moves[cell][direction] = canMove ? nextRow * width + nextCol : cell;
                }
            }
        }

        int[] shelterDistances = distancesFrom(moves, shelters);
        checkIsolatedRobots(moves, starts);
        for (int start : starts) {
            if (shelterDistances[start] < 0) {
                throw new IllegalArgumentException("Robot cannot reach a shelter");
            }
        }
        return new Region(moves, starts, shelterDistances);
    }

    private int[] distancesFrom(int[][] moves, ArrayDeque<Integer> queue) {
        int[] distances = new int[moves.length];
        Arrays.fill(distances, -1);
        for (int start : queue) {
            distances[start] = 0;
        }

        while (!queue.isEmpty()) {
            int cell = queue.removeFirst();
            for (int next : moves[cell]) {
                if (distances[next] < 0) {
                    distances[next] = distances[cell] + 1;
                    queue.addLast(next);
                }
            }
        }
        return distances;
    }

    private void checkIsolatedRobots(int[][] moves, List<Integer> starts) {
        boolean[] visited = new boolean[moves.length];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int start : starts) {
            if (visited[start]) {
                throw new IllegalArgumentException("Expected robots to be in separate areas");
            }
            visited[start] = true;
            queue.addLast(start);
            while (!queue.isEmpty()) {
                for (int next : moves[queue.removeFirst()]) {
                    if (!visited[next]) {
                        visited[next] = true;
                        queue.addLast(next);
                    }
                }
            }
        }
    }

    private int minimumBroadcasts(Region region) {
        PriorityQueue<SearchStep> queue = new PriorityQueue<>(Comparator.comparingInt(SearchStep::estimate)
                .thenComparing(Comparator.comparingInt(SearchStep::commands).reversed()));
        Map<State, Integer> best = new HashMap<>();
        State starts = new State(region.starts().stream().mapToInt(Integer::intValue).toArray());
        queue.add(new SearchStep(starts, 0, remainingMoves(region, starts.cells)));
        best.put(starts, 0);

        while (!queue.isEmpty()) {
            SearchStep step = queue.remove();
            if (step.commands() != best.get(step.positions())) {
                continue;
            }
            if (step.estimate() == step.commands()) {
                return step.commands();
            }

            int commands = step.commands() + 1;
            int[] positions = step.positions().cells;
            for (int direction = 0; direction < ROW_STEP.length; direction++) {
                int[] moved = new int[positions.length];
                for (int robot = 0; robot < positions.length; robot++) {
                    moved[robot] = region.moves()[positions[robot]][direction];
                }
                State next = new State(moved);
                if (commands < best.getOrDefault(next, Integer.MAX_VALUE)) {
                    best.put(next, commands);
                    queue.add(new SearchStep(next, commands, commands + remainingMoves(region, moved)));
                }
            }
        }
        throw new IllegalArgumentException("No broadcast sequence brings every robot to shelter");
    }

    private int remainingMoves(Region region, int[] positions) {
        // Each broadcast can bring a robot at most one step closer to its nearest shelter.
        int farthest = 0;
        for (int position : positions) {
            farthest = Math.max(farthest, region.shelterDistances()[position]);
        }
        return farthest;
    }
}
