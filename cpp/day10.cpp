// Day 10: Icy Expanse.
#include "days.hpp"

#include <algorithm>
#include <array>
#include <deque>
#include <limits>
#include <memory_resource>
#include <queue>
#include <span>
#include <stdexcept>
#include <unordered_map>

namespace {

constexpr int ROW_STEP[] = {-1, 1, 0, 0};
constexpr int COL_STEP[] = {0, 0, -1, 1};

using Positions = std::vector<int>;

struct Region {
    std::vector<std::array<int, 4>> moves;
    Positions starts;
    std::vector<int> shelter_distances;
};

// The search keeps the robot positions in memory from an arena.
using SearchPositions = std::pmr::vector<int>;

struct SearchStep {
    SearchPositions positions;
    int commands;
    int estimate;
};

struct SearchPositionsHash {
    std::size_t operator()(const SearchPositions& positions) const {
        std::size_t hash = 0;
        for (int position : positions) {
            hash = hash * 31 + static_cast<std::size_t>(position);
        }
        return hash;
    }
};

std::vector<int> distances_from(const std::vector<std::array<int, 4>>& moves, std::deque<int> queue) {
    std::vector<int> distances(moves.size(), -1);
    for (int start : queue) {
        distances[start] = 0;
    }

    while (!queue.empty()) {
        int cell = queue.front();
        queue.pop_front();
        for (int next : moves[cell]) {
            if (distances[next] < 0) {
                distances[next] = distances[cell] + 1;
                queue.push_back(next);
            }
        }
    }
    return distances;
}

void check_isolated_robots(const std::vector<std::array<int, 4>>& moves, const Positions& starts) {
    std::vector<bool> visited(moves.size(), false);
    std::deque<int> queue;
    for (int start : starts) {
        if (visited[start]) {
            throw std::invalid_argument("Expected robots to be in separate areas");
        }
        visited[start] = true;
        queue.push_back(start);
        while (!queue.empty()) {
            int cell = queue.front();
            queue.pop_front();
            for (int next : moves[cell]) {
                if (!visited[next]) {
                    visited[next] = true;
                    queue.push_back(next);
                }
            }
        }
    }
}

Region read_region(std::span<const std::string> rows) {
    int height = static_cast<int>(rows.size());
    int width = static_cast<int>(rows.front().size());
    for (const std::string& line : rows) {
        if (static_cast<int>(line.size()) != width) {
            throw std::invalid_argument("Expected a rectangular region");
        }
    }

    Region region;
    region.moves.resize(static_cast<std::size_t>(height) * width);
    std::deque<int> shelters;
    for (int row = 0; row < height; ++row) {
        for (int col = 0; col < width; ++col) {
            int cell = row * width + col;
            char tile = rows[row][col];
            if (tile == '#') {
                continue;
            }
            if (tile == '@') {
                region.starts.push_back(cell);
            } else if (tile == 'S') {
                shelters.push_back(cell);
            }

            for (int direction = 0; direction < 4; ++direction) {
                int next_row = row + ROW_STEP[direction];
                int next_col = col + COL_STEP[direction];
                bool can_move = next_row >= 0 && next_row < height && next_col >= 0 && next_col < width
                                && rows[next_row][next_col] != '#';
                region.moves[cell][direction] = can_move ? next_row * width + next_col : cell;
            }
        }
    }

    region.shelter_distances = distances_from(region.moves, std::move(shelters));
    check_isolated_robots(region.moves, region.starts);
    for (int start : region.starts) {
        if (region.shelter_distances[start] < 0) {
            throw std::invalid_argument("Robot cannot reach a shelter");
        }
    }
    return region;
}

template <typename Solve>
std::int64_t region_product(const Lines& map, Solve solve) {
    std::int64_t product = 1;
    std::size_t start = 0;
    for (std::size_t end = 0; end <= map.size(); ++end) {
        if (end == map.size() || map[end].find_first_not_of(" \t") == std::string::npos) {
            if (start < end) {
                product *= solve(read_region(std::span(map).subspan(start, end - start)));
            }
            start = end + 1;
        }
    }
    return product;
}

template <typename Cells>
int remaining_moves(const Region& region, const Cells& positions) {
    // Each broadcast can bring a robot at most one step closer to its nearest shelter.
    int farthest = 0;
    for (int position : positions) {
        farthest = std::max(farthest, region.shelter_distances[position]);
    }
    return farthest;
}

int minimum_broadcasts(const Region& region) {
    // All memory of the search comes from this arena and is released at once at the end.
    std::pmr::monotonic_buffer_resource arena;
    // The heap gives the lowest estimate first, then the most commands sent.
    auto later = [](const SearchStep& a, const SearchStep& b) {
        return a.estimate != b.estimate ? a.estimate > b.estimate : a.commands < b.commands;
    };
    std::pmr::vector<SearchStep> queue(&arena);
    std::pmr::unordered_map<SearchPositions, int, SearchPositionsHash> best(&arena);
    SearchPositions starts(region.starts.begin(), region.starts.end(), &arena);
    best.try_emplace(starts, 0);
    int first_estimate = remaining_moves(region, starts);
    queue.push_back({std::move(starts), 0, first_estimate});

    while (!queue.empty()) {
        std::pop_heap(queue.begin(), queue.end(), later);
        SearchStep step = std::move(queue.back());
        queue.pop_back();
        if (step.commands != best.at(step.positions)) {
            continue;
        }
        if (step.estimate == step.commands) {
            return step.commands;
        }

        int commands = step.commands + 1;
        for (int direction = 0; direction < 4; ++direction) {
            SearchPositions next(&arena);
            next.reserve(step.positions.size());
            for (int position : step.positions) {
                next.push_back(region.moves[position][direction]);
            }
            auto [known, inserted] = best.try_emplace(next, std::numeric_limits<int>::max());
            if (commands < known->second) {
                known->second = commands;
                int estimate = commands + remaining_moves(region, next);
                queue.push_back({std::move(next), commands, estimate});
                std::push_heap(queue.begin(), queue.end(), later);
            }
        }
    }
    throw std::invalid_argument("No broadcast sequence brings every robot to shelter");
}

}  // namespace

namespace day10 {

std::int64_t minimum_moves_product(const Lines& map) {
    return region_product(map, [](const Region& region) {
        std::int64_t moves = 0;
        for (int start : region.starts) {
            moves += region.shelter_distances[start];
        }
        return moves;
    });
}

std::int64_t minimum_broadcasts_product(const Lines& map) {
    return region_product(map, minimum_broadcasts);
}

}  // namespace day10
