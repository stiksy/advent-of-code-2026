// Day 11: Sprawling Warehouse.
#include "days.hpp"
#include "text.hpp"

#include <algorithm>
#include <stdexcept>

namespace {

using Range = std::pair<std::int64_t, std::int64_t>;

struct Instruction {
    bool adds = false;
    std::int64_t value = 0;
    char comparison = '\0';
    std::int64_t threshold = 0;

    bool applies_to(std::int64_t acc) const {
        switch (comparison) {
            case '<': return acc < threshold;
            case '>': return acc > threshold;
            default: return true;
        }
    }
};

Instruction parse(const std::string& line) {
    std::vector<std::string_view> tokens = split_words(line);
    bool conditional = tokens.size() == 9 && tokens[5] == "if" && tokens[6] == "acc"
                       && (tokens[7] == "<" || tokens[7] == ">");
    if (!(tokens.size() == 5 || conditional) || tokens[0] != "acc" || tokens[1] != "=") {
        throw std::invalid_argument("Invalid accumulator instruction: " + line);
    }

    Instruction instruction;
    if (tokens[2] == "acc" && tokens[3] == "+") {
        instruction.adds = true;
        instruction.value = to_int(tokens[4]);
    } else if (tokens[3] == "-" && tokens[4] == "acc") {
        instruction.value = to_int(tokens[2]);
    } else {
        throw std::invalid_argument("Invalid accumulator instruction: " + line);
    }

    if (conditional) {
        instruction.comparison = tokens[7].front();
        instruction.threshold = to_int(tokens[8]);
    }
    return instruction;
}

void add_range(std::vector<Range>& ranges, std::int64_t first, std::int64_t last) {
    if (first <= last) {
        ranges.emplace_back(first, last);
    }
}

std::vector<Range> merge_ranges(std::vector<Range> ranges) {
    std::sort(ranges.begin(), ranges.end(), [](const Range& a, const Range& b) { return a.first < b.first; });
    std::vector<Range> merged;
    for (const Range& range : ranges) {
        if (merged.empty() || range.first > merged.back().second + 1) {
            merged.push_back(range);
        } else {
            merged.back().second = std::max(merged.back().second, range.second);
        }
    }
    return merged;
}

}  // namespace

namespace day11 {

std::int64_t location_id(const Lines& program, std::int64_t item) {
    std::int64_t acc = item;
    for (const std::string& line : program) {
        Instruction instruction = parse(line);
        if (instruction.applies_to(acc)) {
            acc = instruction.adds ? acc + instruction.value : instruction.value - acc;
        }
    }
    return acc;
}

std::int64_t count_matching_locations(const Lines& program, std::int64_t item) {
    std::vector<Range> ranges{{item, item}};
    for (auto line = program.rbegin(); line != program.rend(); ++line) {
        Instruction instruction = parse(*line);
        std::int64_t value = instruction.value;
        std::int64_t threshold = instruction.threshold;
        std::vector<Range> predecessors;

        for (const auto& [range_first, range_last] : ranges) {
            std::int64_t first = instruction.adds ? range_first - value : value - range_last;
            std::int64_t last = instruction.adds ? range_last - value : value - range_first;

            // The inverse must satisfy the condition; an unchanged predecessor must fail it.
            switch (instruction.comparison) {
                case '<':
                    add_range(predecessors, first, std::min(last, threshold - 1));
                    add_range(predecessors, std::max(range_first, threshold), range_last);
                    break;
                case '>':
                    add_range(predecessors, std::max(first, threshold + 1), last);
                    add_range(predecessors, range_first, std::min(range_last, threshold));
                    break;
                default:
                    add_range(predecessors, first, last);
            }
        }
        ranges = merge_ranges(std::move(predecessors));
    }

    std::int64_t count = 0;
    for (const auto& [first, last] : ranges) {
        count += last - first + 1;
    }
    return count;
}

}  // namespace day11
