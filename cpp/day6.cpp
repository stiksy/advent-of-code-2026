// Day 6: Obscured Airfield.
#include "days.hpp"
#include "text.hpp"

#include <algorithm>
#include <cmath>
#include <deque>
#include <stdexcept>
#include <unordered_map>
#include <unordered_set>

namespace {

using day6::Point;
using Wires = std::unordered_map<int, std::unordered_set<int>>;
using Distances = std::unordered_map<int, int>;

Wires parse_wires(const Lines& manual) {
    Wires wires;
    for (const std::string& line : manual) {
        auto sides = split_once(line, "-");
        if (!sides) {
            throw std::invalid_argument("Invalid wire entry: " + line);
        }
        int light = static_cast<int>(to_int(sides->first));
        for (std::string_view target : split(sides->second, ',')) {
            int neighbor = static_cast<int>(to_int(target));
            wires[light].insert(neighbor);
            wires[neighbor].insert(light);
        }
    }
    return wires;
}

Distances distances_from(const Wires& wires, int start) {
    Distances distances{{start, 0}};
    std::deque<int> queue{start};
    while (!queue.empty()) {
        int light = queue.front();
        queue.pop_front();
        int next_distance = distances.at(light) + 1;
        for (int neighbor : wires.at(light)) {
            if (distances.try_emplace(neighbor, next_distance).second) {
                queue.push_back(neighbor);
            }
        }
    }
    return distances;
}

Point local_position(int light, int span, const Distances& from_corner, const Distances& from_adjacent) {
    auto distance = from_corner.find(light);
    auto adjacent_distance = from_adjacent.find(light);
    if (distance == from_corner.end() || adjacent_distance == from_adjacent.end()) {
        throw std::invalid_argument("Missing or unreachable light: " + std::to_string(light));
    }
    // The two corner distances are x + y and (span - x) + y.
    int x = (distance->second - adjacent_distance->second + span) / 2;
    return {x, distance->second - x};
}

Point orient(Point point, Point origin, Point anchor, bool swap, int x_sign, int y_sign) {
    int dx = point.x - origin.x;
    int dy = point.y - origin.y;
    return {anchor.x + x_sign * (swap ? dy : dx), anchor.y + y_sign * (swap ? dx : dy)};
}

}  // namespace

namespace day6 {

int center_light(const Lines& manual) {
    Wires wires = parse_wires(manual);
    std::size_t side = static_cast<std::size_t>(std::sqrt(static_cast<double>(wires.size())));
    if (side * side != wires.size() || side % 2 == 0) {
        throw std::invalid_argument("Expected an odd square grid of lights");
    }

    std::deque<int> queue;
    for (const auto& [light, neighbors] : wires) {
        if (neighbors.size() < 4) {
            queue.push_back(light);
        }
    }
    if (queue.empty()) {
        throw std::invalid_argument("The grid has no perimeter lights");
    }

    std::unordered_set<int> visited(queue.begin(), queue.end());
    int light = queue.front();
    // Starting at the entire perimeter leaves the center as the last light visited.
    while (!queue.empty()) {
        light = queue.front();
        queue.pop_front();
        for (int neighbor : wires.at(light)) {
            if (visited.insert(neighbor).second) {
                queue.push_back(neighbor);
            }
        }
    }
    if (visited.size() != wires.size()) {
        throw std::invalid_argument("The grid contains unreachable lights");
    }
    return light;
}

std::string light_position(const Lines& manual, int target, Point light1, Point light2, Point light3) {
    Wires wires = parse_wires(manual);
    auto first_corner = std::find_if(wires.begin(), wires.end(),
                                     [](const auto& light) { return light.second.size() == 2; });
    if (first_corner == wires.end()) {
        throw std::invalid_argument("The grid has no corners");
    }
    int corner = first_corner->first;
    Distances from_corner = distances_from(wires, corner);

    int adjacent_corner = corner;
    int span = -1;
    for (const auto& [light, distance] : from_corner) {
        if (light != corner && wires.at(light).size() == 2 && (span < 0 || distance < span)) {
            adjacent_corner = light;
            span = distance;
        }
    }
    if (span < 0) {
        throw std::invalid_argument("No adjacent corner found");
    }
    Distances from_adjacent = distances_from(wires, adjacent_corner);

    Point origin = local_position(1, span, from_corner, from_adjacent);
    Point second = local_position(2, span, from_corner, from_adjacent);
    Point third = local_position(3, span, from_corner, from_adjacent);
    Point result = local_position(target, span, from_corner, from_adjacent);
    for (bool swap : {false, true}) {
        for (int x_sign : {-1, 1}) {
            for (int y_sign : {-1, 1}) {
                if (orient(second, origin, light1, swap, x_sign, y_sign) == light2
                        && orient(third, origin, light1, swap, x_sign, y_sign) == light3) {
                    Point position = orient(result, origin, light1, swap, x_sign, y_sign);
                    return std::to_string(position.x) + "," + std::to_string(position.y);
                }
            }
        }
    }
    throw std::invalid_argument("The anchor positions do not match the grid");
}

}  // namespace day6
