// Day 5: Rhythmic Factory.
#include "days.hpp"
#include "text.hpp"

#include <algorithm>
#include <charconv>
#include <functional>
#include <limits>
#include <stdexcept>
#include <unordered_set>

namespace {

using Button = std::function<std::int64_t(std::int64_t)>;

constexpr std::int64_t MAX_DISPLAY_VALUE = 9999;

bool is_number(std::string_view text) {
    return !text.empty() && std::all_of(text.begin(), text.end(), [](char c) { return c >= '0' && c <= '9'; });
}

Button parse_button(std::string_view label) {
    if (label.size() < 2 || label.front() != '[' || label.back() != ']') {
        throw std::invalid_argument("Invalid button: " + std::string(label));
    }

    std::string button(label.substr(1, label.size() - 2));
    std::string_view operand = std::string_view(button).substr(button.empty() ? 0 : 1);
    if (button == "oct") {
        return [](std::int64_t value) {
            char digits[32];
            const char* end = std::to_chars(digits, digits + sizeof digits, value, 8).ptr;
            return to_int(std::string_view(digits, end - digits));
        };
    }
    if (button == "bksp") {
        return [](std::int64_t value) { return value / 10; };
    }
    if (is_number(button)) {
        return [button](std::int64_t value) { return to_int(std::to_string(value) + button); };
    }
    if (button.starts_with('*') && is_number(operand)) {
        std::int64_t factor = to_int(operand);
        return [factor](std::int64_t value) { return value * factor; };
    }
    if (button.starts_with('/') && is_number(operand) && operand.front() != '0') {
        std::int64_t divisor = to_int(operand);
        return [divisor](std::int64_t value) { return value / divisor; };
    }
    if (button.size() == 4 && button.substr(1, 2) == "->" && is_number(button.substr(0, 1))
            && is_number(button.substr(3))) {
        char from = button[0];
        char to = button[3];
        return [from, to](std::int64_t value) {
            std::string digits = std::to_string(value);
            std::replace(digits.begin(), digits.end(), from, to);
            return to_int(digits);
        };
    }
    throw std::invalid_argument("Invalid button: [" + button + "]");
}

std::int64_t sum_reachable_values(const std::string& labels, int max_presses, std::int64_t max_value) {
    std::vector<Button> buttons;
    for (std::string_view label : split_words(labels)) {
        buttons.push_back(parse_button(label));
    }

    std::unordered_set<std::int64_t> frontier{0};
    std::unordered_set<std::int64_t> seen{0};
    std::int64_t sum = 0;

    for (int presses = 0; presses < max_presses && !frontier.empty(); ++presses) {
        std::unordered_set<std::int64_t> next;
        for (std::int64_t value : frontier) {
            for (const Button& button : buttons) {
                std::int64_t result = button(value);
                if (result <= max_value && seen.insert(result).second) {
                    next.insert(result);
                    sum += result;
                }
            }
        }
        frontier = std::move(next);
    }

    return sum;
}

}  // namespace

namespace day5 {

std::int64_t sum_reachable_values(const std::string& labels) {
    return ::sum_reachable_values(labels, 3, std::numeric_limits<std::int64_t>::max());
}

std::int64_t sum_reachable_four_digit_values(const std::string& labels) {
    // A shortest path cannot revisit a display value, so at most 9999 presses are needed.
    return ::sum_reachable_values(labels, MAX_DISPLAY_VALUE, MAX_DISPLAY_VALUE);
}

}  // namespace day5
