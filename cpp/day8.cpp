// Day 8: Word Pass.
#include "days.hpp"
#include "text.hpp"

#include <algorithm>
#include <stdexcept>

namespace {

constexpr std::int64_t PART_TWO_OFFSET = 100'000'000'000'000;

std::int64_t triangular(std::int64_t n) {
    return n % 2 == 0 ? (n / 2) * (n + 1) : n * ((n + 1) / 2);
}

std::int64_t step_for(std::int64_t appended_position) {
    std::int64_t low = 1;
    // The first 2^32 steps append more letters than a 64-bit integer can index.
    std::int64_t high = std::min(appended_position, std::int64_t{1} << 32);
    while (low < high) {
        std::int64_t middle = (low + high + 1) / 2;
        if (triangular(middle - 1) < appended_position) {
            low = middle;
        } else {
            high = middle - 1;
        }
    }
    return low;
}

char letter_at(std::string_view seed, std::int64_t position) {
    std::int64_t seed_length = static_cast<std::int64_t>(seed.size());
    while (position > seed_length) {
        std::int64_t appended_position = position - seed_length;
        std::int64_t step = step_for(appended_position);
        std::int64_t position_in_block = appended_position - triangular(step - 1);
        // Step N appends source positions 2N-1 down to N.
        position = 2 * step - position_in_block;
    }
    return seed[position - 1];
}

std::string_view read_value(std::string_view line, std::string_view prefix) {
    if (!line.starts_with(prefix) || line.size() == prefix.size()) {
        throw std::invalid_argument("Expected a value for " + std::string(prefix));
    }
    return line.substr(prefix.size());
}

std::string password(const Lines& input, std::int64_t offset) {
    if (input.size() != 3) {
        throw std::invalid_argument("Expected a seed, password start, and password length");
    }

    std::string_view seed = read_value(input[0], "Seed: ");
    std::int64_t start = to_int(read_value(input[1], "Password start: "));
    std::int64_t length = to_int(read_value(input[2], "Password length: "));
    if (start < 1 || length < 1) {
        throw std::invalid_argument("Password start and length must be positive");
    }

    std::int64_t first = start + offset;
    std::int64_t last = first + length - 1;
    if (seed.size() == 1 && last > 2) {
        throw std::invalid_argument("Seed is too short for step 2");
    }

    std::string word;
    word.reserve(length);
    for (std::int64_t i = 0; i < length; ++i) {
        word += letter_at(seed, first + i);
    }
    return word;
}

}  // namespace

namespace day8 {

std::string password(const Lines& input) {
    return ::password(input, 0);
}

std::string distant_password(const Lines& input) {
    return ::password(input, PART_TWO_OFFSET);
}

}  // namespace day8
