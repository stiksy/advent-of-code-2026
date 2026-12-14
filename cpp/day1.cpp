// Day 1: Dusty Shed.
#include "days.hpp"
#include "text.hpp"

#include <algorithm>
#include <stdexcept>
#include <unordered_map>
#include <utility>

namespace {

std::int64_t multiply_three_ids(const Lines& lines, bool most_common) {
    std::unordered_map<int, int> counts;
    for (const std::string& line : lines) {
        ++counts[static_cast<int>(to_int(line))];
    }

    if (counts.size() < 3) {
        throw std::invalid_argument("Expected at least three distinct IDs");
    }

    std::vector<std::pair<int, int>> entries(counts.begin(), counts.end());
    std::sort(entries.begin(), entries.end(), [most_common](const auto& a, const auto& b) {
        return most_common ? a.second > b.second : a.second < b.second;
    });

    return static_cast<std::int64_t>(entries[0].first) * entries[1].first * entries[2].first;
}

}  // namespace

namespace day1 {

std::int64_t multiply_three_most_common_ids(const Lines& lines) {
    return multiply_three_ids(lines, true);
}

std::int64_t multiply_three_least_common_ids(const Lines& lines) {
    return multiply_three_ids(lines, false);
}

}  // namespace day1
