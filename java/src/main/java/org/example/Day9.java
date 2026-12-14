package org.example;

import java.util.Arrays;
import java.util.List;

public class Day9 {
    private static final int NORTH = 1, EAST = 2, SOUTH = 4, WEST = 8;
    private static final int[] ROW_STEP = {-1, 0, 1, 0};
    private static final int[] COL_STEP = {0, 1, 0, -1};
    private static final int DAMAGED = -1;

    public long partialPrintTime(List<String> layout) {
        int[][] board = readBoard(layout);
        boolean changed;
        do {
            changed = false;
            for (int row = 0; row < board.length; row++) {
                for (int col = 0; col < board[row].length; col++) {
                    if (board[row][col] == DAMAGED) {
                        int trace = deduceTrace(board, row, col);
                        if (trace != DAMAGED) {
                            board[row][col] = trace;
                            changed = true;
                        }
                    }
                }
            }
        } while (changed);

        return printTime(board);
    }

    public long fullPrintTime(List<String> layout) {
        int[][] board = readBoard(layout);
        new Circuit(board).complete(board);
        return printTime(board);
    }

    private long printTime(int[][] board) {
        long time = 0;
        for (int row = 0; row < board.length; row++) {
            for (int col = 0; col < board[row].length; col++) {
                time += baseTime(board[row][col]) * (1 + row + 1000L * col);
            }
        }
        return time;
    }

    private static class Circuit {
        private final int[] connected;
        private final int[] undecided;
        private final int[] components;
        private final int[] step;
        private final int traceCount;

        Circuit(int[][] board) {
            int width = board[0].length;
            int cells = board.length * width;
            connected = new int[cells];
            undecided = new int[cells];
            components = new int[cells];
            Arrays.fill(components, -1);
            step = new int[] {-width, 1, width, -1};
            traceCount = (int) Arrays.stream(board).flatMapToInt(Arrays::stream).filter(tile -> tile != 0).count();
            if (traceCount == 0) {
                throw new IllegalArgumentException("The board has no traces");
            }

            for (int row = 0; row < board.length; row++) {
                for (int col = 0; col < width; col++) {
                    int cell = row * width + col;
                    int tile = board[row][col];
                    if (col + 1 < width) {
                        addEdge(cell, 1, tile, board[row][col + 1]);
                    }
                    if (row + 1 < board.length) {
                        addEdge(cell, 2, tile, board[row + 1][col]);
                    }
                }
            }
        }

        private void addEdge(int cell, int direction, int tile, int neighbor) {
            int bit = 1 << direction;
            int opposite = 1 << ((direction + 2) % 4);
            if ((tile & bit) == 0 || (neighbor & opposite) == 0) {
                return;
            }

            int next = cell + step[direction];
            if (tile == DAMAGED && neighbor == DAMAGED) {
                undecided[cell] |= bit;
                undecided[next] |= opposite;
            } else {
                connect(cell, direction);
            }
        }

        void complete(int[][] board) {
            int width = board[0].length;
            boolean changed;
            do {
                changed = false;
                for (int cell = 0; cell < connected.length; cell++) {
                    int tile = board[cell / width][cell % width];
                    if (tile != DAMAGED) {
                        if (connected[cell] != tile) {
                            throw new IllegalArgumentException("Undamaged trace has a missing connection");
                        }
                        continue;
                    }

                    for (int edges = undecided[cell]; edges != 0; edges &= edges - 1) {
                        int direction = Integer.numberOfTrailingZeros(edges);
                        int root = root(cell);
                        if (root == root(cell + step[direction]) && -components[root] < traceCount) {
                            removeOption(cell, direction);
                            changed = true;
                        }
                    }

                    int degree = Integer.bitCount(connected[cell]);
                    int available = degree + Integer.bitCount(undecided[cell]);
                    if (degree > 2 || available < 2) {
                        throw new IllegalArgumentException("Cannot give every trace two connections");
                    }
                    if (degree == 2 || available == 2) {
                        for (int edges = undecided[cell]; edges != 0; edges &= edges - 1) {
                            int direction = Integer.numberOfTrailingZeros(edges);
                            removeOption(cell, direction);
                            if (degree < 2) {
                                connect(cell, direction);
                            }
                            changed = true;
                        }
                    }
                }
            } while (changed);

            for (int cell = 0; cell < connected.length; cell++) {
                if (board[cell / width][cell % width] != 0
                        && (Integer.bitCount(connected[cell]) != 2 || -components[root(cell)] != traceCount)) {
                    throw new IllegalArgumentException("Could not deduce a single complete circuit");
                }
                board[cell / width][cell % width] = connected[cell];
            }
        }

        private void removeOption(int cell, int direction) {
            undecided[cell] &= ~(1 << direction);
            undecided[cell + step[direction]] &= ~(1 << ((direction + 2) % 4));
        }

        private void connect(int cell, int direction) {
            int next = cell + step[direction];
            int a = root(cell);
            int b = root(next);
            if (a == b) {
                if (-components[a] != traceCount) {
                    throw new IllegalArgumentException("Connections close a loop before including every trace");
                }
            } else {
                // Roots store negative component sizes; attach the smaller component to the larger one.
                if (components[a] > components[b]) {
                    int swap = a;
                    a = b;
                    b = swap;
                }
                components[a] += components[b];
                components[b] = a;
            }
            connected[cell] |= 1 << direction;
            connected[next] |= 1 << ((direction + 2) % 4);
        }

        private int root(int cell) {
            while (components[cell] >= 0) {
                cell = components[cell];
            }
            return cell;
        }
    }

    private int deduceTrace(int[][] board, int row, int col) {
        int required = 0;
        int available = 0;
        for (int direction = 0; direction < ROW_STEP.length; direction++) {
            int nextRow = row + ROW_STEP[direction];
            int nextCol = col + COL_STEP[direction];
            if (nextRow < 0 || nextRow >= board.length || nextCol < 0 || nextCol >= board[row].length) {
                continue;
            }

            int neighbor = board[nextRow][nextCol];
            int opposite = 1 << ((direction + 2) % 4);
            if (neighbor == DAMAGED) {
                available |= 1 << direction;
            } else if ((neighbor & opposite) != 0) {
                available |= 1 << direction;
                required |= 1 << direction;
            }
        }
        int requiredCount = Integer.bitCount(required);
        int availableCount = Integer.bitCount(available);
        if (requiredCount > 2 || availableCount < 2) {
            throw new IllegalArgumentException("No possible trace at row " + row + ", column " + col);
        }
        if (requiredCount == 2) {
            return required;
        }
        return availableCount == 2 ? available : DAMAGED;
    }

    private int[][] readBoard(List<String> layout) {
        int width = layout.getFirst().length();
        int[][] board = new int[layout.size()][width];
        for (int row = 0; row < board.length; row++) {
            String line = layout.get(row);
            if (line.length() != width) {
                throw new IllegalArgumentException("Expected a rectangular mainboard");
            }
            for (int col = 0; col < width; col++) {
                char tile = line.charAt(col);
                board[row][col] = switch (tile) {
                    case '.' -> DAMAGED;
                    case '#' -> 0;
                    case '|' -> NORTH | SOUTH;
                    case '-' -> EAST | WEST;
                    case 'F' -> EAST | SOUTH;
                    case '7' -> SOUTH | WEST;
                    case 'L' -> NORTH | EAST;
                    case 'J' -> NORTH | WEST;
                    default -> throw new IllegalArgumentException("Unknown tile: " + tile);
                };
            }
        }
        return board;
    }

    private int baseTime(int trace) {
        return switch (trace) {
            case 0, DAMAGED -> 0;
            case NORTH | SOUTH -> 2;
            case EAST | WEST -> 3;
            case EAST | SOUTH -> 5;
            case SOUTH | WEST -> 7;
            case NORTH | EAST -> 11;
            case NORTH | WEST -> 13;
            default -> throw new IllegalArgumentException("Unknown trace: " + trace);
        };
    }
}
