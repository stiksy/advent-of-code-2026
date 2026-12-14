// Day 9: Peaceful Parlor.
#include "days.hpp"

#include <array>
#include <bit>
#include <stdexcept>

namespace {

constexpr int NORTH = 1, EAST = 2, SOUTH = 4, WEST = 8;
constexpr int ROW_STEP[] = {-1, 0, 1, 0};
constexpr int COL_STEP[] = {0, 1, 0, -1};
constexpr int DAMAGED = -1;

using Board = std::vector<std::vector<int>>;

int bit_count(int mask) {
    return std::popcount(static_cast<unsigned>(mask));
}

int lowest_bit(int mask) {
    return std::countr_zero(static_cast<unsigned>(mask));
}

int tile_for(char tile) {
    switch (tile) {
        case '.': return DAMAGED;
        case '#': return 0;
        case '|': return NORTH | SOUTH;
        case '-': return EAST | WEST;
        case 'F': return EAST | SOUTH;
        case '7': return SOUTH | WEST;
        case 'L': return NORTH | EAST;
        case 'J': return NORTH | WEST;
        default: throw std::invalid_argument(std::string("Unknown tile: ") + tile);
    }
}

int base_time(int trace) {
    switch (trace) {
        case 0:
        case DAMAGED: return 0;
        case NORTH | SOUTH: return 2;
        case EAST | WEST: return 3;
        case EAST | SOUTH: return 5;
        case SOUTH | WEST: return 7;
        case NORTH | EAST: return 11;
        case NORTH | WEST: return 13;
        default: throw std::invalid_argument("Unknown trace: " + std::to_string(trace));
    }
}

Board read_board(const Lines& layout) {
    std::size_t width = layout.front().size();
    Board board;
    board.reserve(layout.size());
    for (const std::string& line : layout) {
        if (line.size() != width) {
            throw std::invalid_argument("Expected a rectangular mainboard");
        }
        std::vector<int> row;
        row.reserve(width);
        for (char tile : line) {
            row.push_back(tile_for(tile));
        }
        board.push_back(std::move(row));
    }
    return board;
}

std::int64_t print_time(const Board& board) {
    std::int64_t time = 0;
    for (std::size_t row = 0; row < board.size(); ++row) {
        for (std::size_t col = 0; col < board[row].size(); ++col) {
            time += base_time(board[row][col]) * static_cast<std::int64_t>(1 + row + 1000 * col);
        }
    }
    return time;
}

int deduce_trace(const Board& board, int row, int col) {
    int height = static_cast<int>(board.size());
    int width = static_cast<int>(board[row].size());
    int required = 0;
    int available = 0;
    for (int direction = 0; direction < 4; ++direction) {
        int next_row = row + ROW_STEP[direction];
        int next_col = col + COL_STEP[direction];
        if (next_row < 0 || next_row >= height || next_col < 0 || next_col >= width) {
            continue;
        }

        int neighbor = board[next_row][next_col];
        int opposite = 1 << ((direction + 2) % 4);
        if (neighbor == DAMAGED) {
            available |= 1 << direction;
        } else if ((neighbor & opposite) != 0) {
            available |= 1 << direction;
            required |= 1 << direction;
        }
    }

    int required_count = bit_count(required);
    int available_count = bit_count(available);
    if (required_count > 2 || available_count < 2) {
        throw std::invalid_argument("No possible trace at row " + std::to_string(row) + ", column "
                                    + std::to_string(col));
    }
    if (required_count == 2) {
        return required;
    }
    return available_count == 2 ? available : DAMAGED;
}

class Circuit {
public:
    explicit Circuit(const Board& board)
            : width_(static_cast<int>(board.front().size())),
              connected_(board.size() * board.front().size()),
              undecided_(connected_.size()),
              components_(connected_.size(), -1),
              step_{-width_, 1, width_, -1} {
        for (const std::vector<int>& row : board) {
            for (int tile : row) {
                if (tile != 0) {
                    ++trace_count_;
                }
            }
        }
        if (trace_count_ == 0) {
            throw std::invalid_argument("The board has no traces");
        }

        int height = static_cast<int>(board.size());
        for (int row = 0; row < height; ++row) {
            for (int col = 0; col < width_; ++col) {
                int cell = row * width_ + col;
                int tile = board[row][col];
                if (col + 1 < width_) {
                    add_edge(cell, 1, tile, board[row][col + 1]);
                }
                if (row + 1 < height) {
                    add_edge(cell, 2, tile, board[row + 1][col]);
                }
            }
        }
    }

    void complete(Board& board) {
        int cells = static_cast<int>(connected_.size());
        bool changed;
        do {
            changed = false;
            for (int cell = 0; cell < cells; ++cell) {
                int tile = board[cell / width_][cell % width_];
                if (tile != DAMAGED) {
                    if (connected_[cell] != tile) {
                        throw std::invalid_argument("Undamaged trace has a missing connection");
                    }
                    continue;
                }

                for (int edges = undecided_[cell]; edges != 0; edges &= edges - 1) {
                    int direction = lowest_bit(edges);
                    int cell_root = root(cell);
                    if (cell_root == root(cell + step_[direction]) && -components_[cell_root] < trace_count_) {
                        remove_option(cell, direction);
                        changed = true;
                    }
                }

                int degree = bit_count(connected_[cell]);
                int available = degree + bit_count(undecided_[cell]);
                if (degree > 2 || available < 2) {
                    throw std::invalid_argument("Cannot give every trace two connections");
                }
                if (degree == 2 || available == 2) {
                    for (int edges = undecided_[cell]; edges != 0; edges &= edges - 1) {
                        int direction = lowest_bit(edges);
                        remove_option(cell, direction);
                        if (degree < 2) {
                            connect(cell, direction);
                        }
                        changed = true;
                    }
                }
            }
        } while (changed);

        for (int cell = 0; cell < cells; ++cell) {
            int& tile = board[cell / width_][cell % width_];
            if (tile != 0 && (bit_count(connected_[cell]) != 2 || -components_[root(cell)] != trace_count_)) {
                throw std::invalid_argument("Could not deduce a single complete circuit");
            }
            tile = connected_[cell];
        }
    }

private:
    void add_edge(int cell, int direction, int tile, int neighbor) {
        int bit = 1 << direction;
        int opposite = 1 << ((direction + 2) % 4);
        if ((tile & bit) == 0 || (neighbor & opposite) == 0) {
            return;
        }

        int next = cell + step_[direction];
        if (tile == DAMAGED && neighbor == DAMAGED) {
            undecided_[cell] |= bit;
            undecided_[next] |= opposite;
        } else {
            connect(cell, direction);
        }
    }

    void remove_option(int cell, int direction) {
        undecided_[cell] &= ~(1 << direction);
        undecided_[cell + step_[direction]] &= ~(1 << ((direction + 2) % 4));
    }

    void connect(int cell, int direction) {
        int next = cell + step_[direction];
        int a = root(cell);
        int b = root(next);
        if (a == b) {
            if (-components_[a] != trace_count_) {
                throw std::invalid_argument("Connections close a loop before including every trace");
            }
        } else {
            // Roots store negative component sizes; attach the smaller component to the larger one.
            if (components_[a] > components_[b]) {
                std::swap(a, b);
            }
            components_[a] += components_[b];
            components_[b] = a;
        }
        connected_[cell] |= 1 << direction;
        connected_[next] |= 1 << ((direction + 2) % 4);
    }

    int root(int cell) const {
        while (components_[cell] >= 0) {
            cell = components_[cell];
        }
        return cell;
    }

    int width_;
    std::vector<int> connected_;
    std::vector<int> undecided_;
    std::vector<int> components_;
    std::array<int, 4> step_;
    int trace_count_ = 0;
};

}  // namespace

namespace day9 {

std::int64_t partial_print_time(const Lines& layout) {
    Board board = read_board(layout);
    int height = static_cast<int>(board.size());
    bool changed;
    do {
        changed = false;
        for (int row = 0; row < height; ++row) {
            int width = static_cast<int>(board[row].size());
            for (int col = 0; col < width; ++col) {
                if (board[row][col] == DAMAGED) {
                    int trace = deduce_trace(board, row, col);
                    if (trace != DAMAGED) {
                        board[row][col] = trace;
                        changed = true;
                    }
                }
            }
        }
    } while (changed);

    return print_time(board);
}

std::int64_t full_print_time(const Lines& layout) {
    Board board = read_board(layout);
    Circuit(board).complete(board);
    return print_time(board);
}

}  // namespace day9
