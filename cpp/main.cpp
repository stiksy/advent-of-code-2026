// Runs every Advent of Code 2026 solution.
//
// Usage: aoc [inputs_dir] [iterations]
//
// With iterations, it runs the whole suite that many times and prints one line
// per part: label, answer, and the time of each run in nanoseconds.
#include "days.hpp"

#include <chrono>
#include <cstdio>
#include <exception>
#include <fstream>
#include <functional>
#include <stdexcept>

namespace {

struct Part {
    std::string label;
    std::function<std::string()> solve;
};

Lines read_lines(const std::string& directory, const std::string& name) {
    std::ifstream file(directory + "/" + name);
    if (!file) {
        throw std::runtime_error("Cannot read " + directory + "/" + name);
    }
    Lines lines;
    for (std::string line; std::getline(file, line);) {
        lines.push_back(line);
    }
    return lines;
}

std::string join(const Lines& lines, const std::string& separator) {
    std::string joined;
    for (std::size_t i = 0; i < lines.size(); ++i) {
        joined += (i == 0 ? "" : separator) + lines[i];
    }
    return joined;
}

std::int64_t elapsed_nanos(std::chrono::steady_clock::time_point start) {
    return std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::steady_clock::now() - start).count();
}

void run_once(const std::vector<Part>& parts) {
    for (const Part& part : parts) {
        auto start = std::chrono::steady_clock::now();
        std::string answer = part.solve();
        double elapsed_millis = elapsed_nanos(start) / 1'000'000.0;
        std::printf("%s: %s in %.3fms\n", part.label.c_str(), answer.c_str(), elapsed_millis);
    }
}

void benchmark(const std::vector<Part>& parts, int iterations) {
    std::vector<std::string> answers(parts.size());
    std::vector<std::vector<std::int64_t>> samples(parts.size(), std::vector<std::int64_t>(iterations));

    for (int iteration = 0; iteration < iterations; ++iteration) {
        for (std::size_t part = 0; part < parts.size(); ++part) {
            auto start = std::chrono::steady_clock::now();
            std::string answer = parts[part].solve();
            std::int64_t elapsed = elapsed_nanos(start);

            samples[part][iteration] = elapsed;
            if (iteration == 0) {
                answers[part] = answer;
            } else if (answers[part] != answer) {
                throw std::runtime_error(parts[part].label + " changed its answer to " + answer);
            }
        }
        if ((iteration + 1) % 100 == 0) {
            std::fprintf(stderr, "cpp: %d/%d\n", iteration + 1, iterations);
        }
    }

    for (std::size_t part = 0; part < parts.size(); ++part) {
        std::printf("%s\t%s\t", parts[part].label.c_str(), answers[part].c_str());
        for (int iteration = 0; iteration < iterations; ++iteration) {
            std::printf(iteration == 0 ? "%lld" : " %lld", static_cast<long long>(samples[part][iteration]));
        }
        std::printf("\n");
    }
}

int run(int argc, char** argv) {
    std::string inputs = argc > 1 ? argv[1] : "inputs";
    Lines ids = read_lines(inputs, "day1.txt");
    std::string program = read_lines(inputs, "day2.txt").at(0);
    Lines forest = read_lines(inputs, "day3.txt");
    Lines barcodes = read_lines(inputs, "day4.txt");
    std::string buttons = join(read_lines(inputs, "day5.txt"), " ");
    Lines wires = read_lines(inputs, "day6.txt");
    Lines instructions = read_lines(inputs, "day7.txt");
    Lines password_input = read_lines(inputs, "day8.txt");
    Lines mainboard = read_lines(inputs, "day9.txt");
    Lines regions = read_lines(inputs, "day10.txt");
    Lines logistics = read_lines(inputs, "day11.txt");
    Lines workshop = read_lines(inputs, "day12.txt");

    using std::to_string;
    std::vector<Part> parts = {
            {"Day 1 part 1", [&] { return to_string(day1::multiply_three_most_common_ids(ids)); }},
            {"Day 1 part 2", [&] { return to_string(day1::multiply_three_least_common_ids(ids)); }},
            {"Day 2 part 1", [&] { return to_string(day2::total_distance(program)); }},
            {"Day 2 part 2", [&] { return to_string(day2::rearranged_distance(program)); }},
            {"Day 3 part 1", [&] { return to_string(day3::count_squares(forest)); }},
            {"Day 3 part 2", [&] { return to_string(day3::count_squares_including_rotated(forest)); }},
            {"Day 4 part 1", [&] { return to_string(day4::total_instructions(barcodes)); }},
            {"Day 4 part 2", [&] { return to_string(day4::instructions_for_joined_barcode(barcodes)); }},
            {"Day 5 part 1", [&] { return to_string(day5::sum_reachable_values(buttons)); }},
            {"Day 5 part 2", [&] { return to_string(day5::sum_reachable_four_digit_values(buttons)); }},
            {"Day 6 part 1", [&] { return to_string(day6::center_light(wires)); }},
            {"Day 6 part 2", [&] { return day6::light_position(wires, 2026, {47, 30}, {29, 59}, {56, 35}); }},
            {"Day 7 part 1", [&] { return day7::shovel_position(instructions); }},
            {"Day 7 part 2", [&] { return day7::buried_position(instructions); }},
            {"Day 8 part 1", [&] { return day8::password(password_input); }},
            {"Day 8 part 2", [&] { return day8::distant_password(password_input); }},
            {"Day 9 part 1", [&] { return to_string(day9::partial_print_time(mainboard)); }},
            {"Day 9 part 2", [&] { return to_string(day9::full_print_time(mainboard)); }},
            {"Day 10 part 1", [&] { return to_string(day10::minimum_moves_product(regions)); }},
            {"Day 10 part 2", [&] { return to_string(day10::minimum_broadcasts_product(regions)); }},
            {"Day 11 part 1", [&] { return to_string(day11::location_id(logistics, 2026)); }},
            {"Day 11 part 2", [&] { return to_string(day11::count_matching_locations(logistics, 2026)); }},
            {"Day 12 part 1", [&] { return to_string(day12::minimum_steps(workshop, 8)); }},
    };

    if (argc > 2) {
        benchmark(parts, std::stoi(argv[2]));
    } else {
        run_once(parts);
    }
    return 0;
}

}  // namespace

int main(int argc, char** argv) {
    try {
        return run(argc, argv);
    } catch (const std::exception& error) {
        std::fprintf(stderr, "error: %s\n", error.what());
        return 1;
    }
}
