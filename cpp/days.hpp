#pragma once

#include <cstdint>
#include <string>
#include <vector>

using Lines = std::vector<std::string>;

namespace day1 {
std::int64_t multiply_three_most_common_ids(const Lines& lines);
std::int64_t multiply_three_least_common_ids(const Lines& lines);
}  // namespace day1

namespace day2 {
int total_distance(const std::string& program);
int rearranged_distance(const std::string& program);
}  // namespace day2

namespace day3 {
int count_squares(const Lines& map);
int count_squares_including_rotated(const Lines& map);
}  // namespace day3

namespace day4 {
int total_instructions(const Lines& barcodes);
int instructions_for_joined_barcode(const Lines& lines);
}  // namespace day4

namespace day5 {
std::int64_t sum_reachable_values(const std::string& labels);
std::int64_t sum_reachable_four_digit_values(const std::string& labels);
}  // namespace day5

namespace day6 {
struct Point {
    int x;
    int y;
    bool operator==(const Point&) const = default;
};

int center_light(const Lines& manual);
std::string light_position(const Lines& manual, int target, Point light1, Point light2, Point light3);
}  // namespace day6

namespace day7 {
std::string shovel_position(const Lines& instructions);
std::string buried_position(const Lines& instructions);
}  // namespace day7

namespace day8 {
std::string password(const Lines& input);
std::string distant_password(const Lines& input);
}  // namespace day8

namespace day9 {
std::int64_t partial_print_time(const Lines& layout);
std::int64_t full_print_time(const Lines& layout);
}  // namespace day9

namespace day10 {
std::int64_t minimum_moves_product(const Lines& map);
std::int64_t minimum_broadcasts_product(const Lines& map);
}  // namespace day10

namespace day11 {
std::int64_t location_id(const Lines& program, std::int64_t item);
std::int64_t count_matching_locations(const Lines& program, std::int64_t item);
}  // namespace day11

namespace day12 {
std::int64_t minimum_steps(const Lines& schematic, int expansions);
}  // namespace day12
