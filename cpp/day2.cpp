// Day 2: Fulminating Farmland.
#include "days.hpp"

#include <stdexcept>
#include <string_view>

namespace {

constexpr std::string_view COLORS = "roygbv";
constexpr int COLOR_COUNT = static_cast<int>(COLORS.size());

int color_index(char color) {
    std::size_t index = COLORS.find(color);
    if (index == std::string_view::npos) {
        throw std::invalid_argument(std::string("Unknown waypoint color: ") + color);
    }
    return static_cast<int>(index);
}

}  // namespace

namespace day2 {

int total_distance(const std::string& program) {
    int current = color_index('r');
    int distance = 0;

    for (char color : program) {
        int next = color_index(color);

        int steps = next - current;
        if (steps <= 0) {
            steps += COLOR_COUNT;
        }
        distance += steps;
        current = next;
    }

    return distance;
}

int rearranged_distance(const std::string& program) {
    int remaining[COLOR_COUNT] = {};
    for (char color : program) {
        ++remaining[color_index(color)];
    }

    int current = color_index('r');
    int distance = 0;
    for (std::size_t i = 0; i < program.size(); ++i) {
        for (int steps = COLOR_COUNT; steps > 0; --steps) {
            int next = (current + steps) % COLOR_COUNT;
            if (remaining[next] > 0) {
                --remaining[next];
                distance += steps;
                current = next;
                break;
            }
        }
    }
    return distance;
}

}  // namespace day2
