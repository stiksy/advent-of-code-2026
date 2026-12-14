package org.example;

import java.util.List;

public class Day3 {
    public int countSquares(List<String> map) {
        return countSquares(map, false);
    }

    public int countSquaresIncludingRotated(List<String> map) {
        return countSquares(map, true);
    }

    private int countSquares(List<String> map, boolean includeRotated) {
        int height = map.size();
        int width = map.getFirst().length();
        int squares = 0;

        for (int row = 0; row < height; row++) {
            String top = map.get(row);
            for (int col = 0; col < width; col++) {
                if (top.charAt(col) != '#') {
                    continue;
                }

                // Start at the topmost corner (leftmost if tied) and take the rightward edge.
                for (int right = 1; row + right < height && col + right < width; right++) {
                    int maxDown = includeRotated ? Math.min(col, height - row - right - 1) : 0;
                    for (int down = 0; down <= maxDown; down++) {
                        if (map.get(row + down).charAt(col + right) == '#'
                                && map.get(row + right).charAt(col - down) == '#'
                                && map.get(row + down + right).charAt(col + right - down) == '#') {
                            squares++;
                        }
                    }
                }
            }
        }

        return squares;
    }
}
