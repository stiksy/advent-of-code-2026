// Day 4: Perilous Pier.
#include "days.hpp"

#include <stdexcept>

namespace {

bool can_repeat(const std::string& barcode, std::size_t length) {
    std::vector<char> instructions(length, 0);
    for (std::size_t i = 0; i < barcode.size(); ++i) {
        char color = barcode[i];
        if (color == '?') {
            continue;
        }

        std::size_t slot = i % length;
        if (instructions[slot] != 0 && instructions[slot] != color) {
            return false;
        }
        instructions[slot] = color;
    }
    return true;
}

int minimum_instructions(const std::string& barcode) {
    if (barcode.empty()) {
        throw std::invalid_argument("Barcode must not be empty");
    }

    for (std::size_t length = 1; length < barcode.size(); ++length) {
        if (can_repeat(barcode, length)) {
            return static_cast<int>(length);
        }
    }
    return static_cast<int>(barcode.size());
}

}  // namespace

namespace day4 {

int total_instructions(const Lines& barcodes) {
    int total = 0;
    for (const std::string& barcode : barcodes) {
        total += minimum_instructions(barcode);
    }
    return total;
}

int instructions_for_joined_barcode(const Lines& lines) {
    std::string joined;
    for (const std::string& line : lines) {
        joined += line;
    }
    return minimum_instructions(joined);
}

}  // namespace day4
