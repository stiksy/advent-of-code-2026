// Day 12: Unfathomable Workshop.
#include "days.hpp"

#include <optional>
#include <queue>
#include <stdexcept>
#include <string_view>
#include <memory>
#include <memory_resource>
#include <unordered_map>
#include <unordered_set>

namespace {

using Grid = std::vector<std::string_view>;

struct Room {
    Grid template_rows;
    Grid floor;
};

struct Position {
    std::int64_t row;
    std::int64_t col;

    bool operator==(const Position&) const = default;

    Position shift(std::int64_t down, std::int64_t right) const {
        return {row + down, col + right};
    }
};

struct PositionHash {
    std::size_t operator()(const Position& position) const {
        return static_cast<std::size_t>(position.row * 31 + position.col);
    }
};

struct Link {
    Position from;
    Position to;
    std::int64_t steps;
};

struct Doors {
    std::vector<Position> openings;
    std::vector<Link> links;
};

bool on_edge(std::int64_t index, std::int64_t width) {
    return index == 0 || index == width - 1;
}

class Graph {
public:
    void add(Position position) {
        edges_.try_emplace(position);
    }

    void connect(Position from, Position to, std::int64_t steps) {
        edges_.at(from).push_back({to, steps});
        edges_.at(to).push_back({from, steps});
    }

    void connect_across_tiles(std::int64_t width) {
        for (const auto& entry : edges_) {
            Position position = entry.first;
            Position below = position.shift(1, 0);
            Position right = position.shift(0, 1);
            if (position.row % width == width - 1 && edges_.contains(below)) {
                connect(position, below, 1);
            }
            if (position.col % width == width - 1 && edges_.contains(right)) {
                connect(position, right, 1);
            }
        }
    }

    // Returns the useful boundary openings and the shortest links between them.
    Doors doors(std::int64_t width) const {
        std::vector<Position> boundary;
        for (const auto& entry : edges_) {
            if (on_edge(entry.first.row, width) || on_edge(entry.first.col, width)) {
                boundary.push_back(entry.first);
            }
        }

        Doors doors;
        std::pmr::monotonic_buffer_resource seen_arena;
        std::pmr::unordered_set<Position, PositionHash> seen(&seen_arena);
        for (const Position& start : boundary) {
            if (seen.contains(start)) {
                continue;
            }
            // Each search gets its own arena, which releases all its memory at once.
            std::pmr::monotonic_buffer_resource first_arena;
            Distances first_distances = distances_from(start, &first_arena);
            std::vector<Position> connected;
            for (const Position& position : boundary) {
                if (first_distances.contains(position)) {
                    connected.push_back(position);
                }
            }
            seen.insert(connected.begin(), connected.end());
            // A lone boundary tile is a dead end unless it can connect outward on two sides.
            if (connected.size() == 1 && !(on_edge(start.row, width) && on_edge(start.col, width))) {
                continue;
            }
            doors.openings.insert(doors.openings.end(), connected.begin(), connected.end());
            for (std::size_t i = 0; i + 1 < connected.size(); ++i) {
                const Position& from = connected[i];
                std::pmr::monotonic_buffer_resource other_arena;
                Distances other_distances(&other_arena);
                if (from != start) {
                    other_distances = distances_from(from, &other_arena);
                }
                const Distances& distances = from == start ? first_distances : other_distances;
                for (std::size_t j = i + 1; j < connected.size(); ++j) {
                    doors.links.push_back({from, connected[j], distances.at(connected[j])});
                }
            }
        }
        return doors;
    }

private:
    struct Move {
        Position to;
        std::int64_t steps;
    };

    using Distances = std::pmr::unordered_map<Position, std::int64_t, PositionHash>;

    Distances distances_from(Position start, std::pmr::memory_resource* memory) const {
        Distances distances(memory);
        auto later = [](const Move& a, const Move& b) { return a.steps > b.steps; };
        std::priority_queue<Move, std::pmr::vector<Move>, decltype(later)> queue(
            later, std::pmr::vector<Move>(memory));
        queue.push({start, 0});
        distances[start] = 0;
        while (!queue.empty()) {
            Move current = queue.top();
            queue.pop();
            if (current.steps != distances.at(current.to)) {
                continue;
            }
            for (const Move& edge : edges_.at(current.to)) {
                std::int64_t steps = current.steps + edge.steps;
                auto [known, inserted] = distances.try_emplace(edge.to, steps);
                if (inserted || steps < known->second) {
                    known->second = steps;
                    queue.push({edge.to, steps});
                }
            }
        }
        return distances;
    }

    // The arena owns the memory of the whole graph. It is declared first so that it outlives the edges.
    std::unique_ptr<std::pmr::monotonic_buffer_resource> arena_ =
        std::make_unique<std::pmr::monotonic_buffer_resource>();
    std::pmr::unordered_map<Position, std::pmr::vector<Move>, PositionHash> edges_{arena_.get()};
};

Graph floor_graph(const Grid& floor) {
    Graph graph;
    for (std::size_t row = 0; row < floor.size(); ++row) {
        for (std::size_t col = 0; col < floor.size(); ++col) {
            switch (floor[row][col]) {
                case '.':
                    graph.add({static_cast<std::int64_t>(row), static_cast<std::int64_t>(col)});
                    break;
                case '#':
                    break;
                default:
                    throw std::invalid_argument("Invalid mundane room tile");
            }
        }
    }
    graph.connect_across_tiles(1);
    return graph;
}

Graph combine(const Grid& template_rows, const std::unordered_map<char, Doors>& summaries, std::int64_t width) {
    Graph graph;
    for (std::size_t row = 0; row < template_rows.size(); ++row) {
        for (std::size_t col = 0; col < template_rows.size(); ++col) {
            char name = template_rows[row][col];
            auto doors = summaries.find(name);
            if (doors == summaries.end()) {
                throw std::invalid_argument(std::string("Unknown room: ") + name);
            }
            std::int64_t down = static_cast<std::int64_t>(row) * width;
            std::int64_t right = static_cast<std::int64_t>(col) * width;
            for (const Position& opening : doors->second.openings) {
                graph.add(opening.shift(down, right));
            }
            for (const Link& link : doors->second.links) {
                graph.connect(link.from.shift(down, right), link.to.shift(down, right), link.steps);
            }
        }
    }
    graph.connect_across_tiles(width);
    return graph;
}

Grid read_square(const Grid& lines, std::size_t start) {
    if (start >= lines.size() || lines[start].size() > lines.size() - start) {
        throw std::invalid_argument("Incomplete room diagram");
    }
    std::size_t size = lines[start].size();
    Grid square(lines.begin() + start, lines.begin() + start + size);
    for (std::string_view row : square) {
        if (row.size() != size) {
            throw std::invalid_argument("Expected a square room diagram");
        }
    }
    return square;
}

std::unordered_map<char, Room> read_rooms(const Lines& schematic) {
    Grid lines;
    for (const std::string& line : schematic) {
        if (line.find_first_not_of(" \t") != std::string::npos) {
            lines.push_back(line);
        }
    }

    std::unordered_map<char, Room> rooms;
    std::size_t index = 0;
    while (index < lines.size()) {
        std::string_view header = lines[index++];
        if (header.size() != 9 || !header.starts_with("Room \"") || !header.ends_with("\":")) {
            throw std::invalid_argument("Expected a room header");
        }
        char name = header[6];
        Grid template_rows = read_square(lines, index);
        index += template_rows.size();
        Grid floor = read_square(lines, index);
        index += floor.size();
        if (!rooms.try_emplace(name, Room{std::move(template_rows), std::move(floor)}).second) {
            throw std::invalid_argument(std::string("Duplicate room: ") + name);
        }
    }
    return rooms;
}

}  // namespace

namespace day12 {

std::int64_t minimum_steps(const Lines& schematic, int expansions) {
    std::unordered_map<char, Room> rooms = read_rooms(schematic);
    if (expansions < 0 || !rooms.contains('T')) {
        throw std::invalid_argument("Expected room T and a nonnegative expansion count");
    }
    const Room& start = rooms.at('T');
    std::int64_t rooms_per_side = static_cast<std::int64_t>(start.template_rows.size());
    std::int64_t width = static_cast<std::int64_t>(start.floor.size());
    std::unordered_map<char, Doors> summaries;
    for (const auto& [name, room] : rooms) {
        if (room.floor.size() != start.floor.size() || room.template_rows.size() != start.template_rows.size()) {
            throw std::invalid_argument("Room sizes must match");
        }
        summaries.emplace(name, floor_graph(room.floor).doors(width));
    }

    for (int level = 0; level < expansions; ++level) {
        std::int64_t next_width = width * rooms_per_side;
        std::unordered_map<char, Doors> expanded;
        for (const auto& [name, room] : rooms) {
            expanded.emplace(name, combine(room.template_rows, summaries, width).doors(next_width));
        }
        summaries = std::move(expanded);
        width = next_width;
    }

    std::int64_t last_column = width * rooms_per_side - 1;
    Doors doors = combine(start.template_rows, summaries, width).doors(last_column + 1);
    std::optional<std::int64_t> fewest;
    for (const Link& link : doors.links) {
        bool crosses = (link.from.col == 0 && link.to.col == last_column)
                       || (link.to.col == 0 && link.from.col == last_column);
        if (crosses && (!fewest || link.steps < *fewest)) {
            fewest = link.steps;
        }
    }
    if (!fewest) {
        throw std::invalid_argument("No route across the workshop");
    }
    return *fewest;
}

}  // namespace day12
