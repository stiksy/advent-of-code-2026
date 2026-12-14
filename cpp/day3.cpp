// Day 3: Foggy Forest.
#include "days.hpp"

#include <algorithm>

namespace {

int count_squares(const Lines& map, bool include_rotated) {
    int height = static_cast<int>(map.size());
    int width = static_cast<int>(map.front().size());
    int squares = 0;

    for (int row = 0; row < height; ++row) {
        const std::string& top = map[row];
        for (int col = 0; col < width; ++col) {
            if (top[col] != '#') {
                continue;
            }

            // Start at the topmost corner (leftmost if tied) and take the rightward edge.
            for (int right = 1; row + right < height && col + right < width; ++right) {
                int max_down = include_rotated ? std::min(col, height - row - right - 1) : 0;
                for (int down = 0; down <= max_down; ++down) {
                    if (map[row + down][col + right] == '#'
                            && map[row + right][col - down] == '#'
                            && map[row + down + right][col + right - down] == '#') {
                        ++squares;
                    }
                }
            }
        }
    }

    return squares;
}

}  // namespace

namespace day3 {

int count_squares(const Lines& map) {
    return ::count_squares(map, false);
}

int count_squares_including_rotated(const Lines& map) {
    return ::count_squares(map, true);
}

}  // namespace day3
