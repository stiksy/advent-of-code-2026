#pragma once

#include <charconv>
#include <cstdint>
#include <optional>
#include <stdexcept>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

// Parses a whole decimal integer. A leading plus sign is permitted.
inline std::int64_t to_int(std::string_view text) {
    std::string_view digits = text;
    if (!digits.empty() && digits.front() == '+') {
        digits.remove_prefix(1);
    }
    std::int64_t value = 0;
    const char* end = digits.data() + digits.size();
    auto [parsed_end, error] = std::from_chars(digits.data(), end, value);
    if (error != std::errc{} || parsed_end != end) {
        throw std::invalid_argument("Invalid number: " + std::string(text));
    }
    return value;
}

// Splits the text at the first separator.
inline std::optional<std::pair<std::string_view, std::string_view>> split_once(std::string_view text,
                                                                               std::string_view separator) {
    std::size_t position = text.find(separator);
    if (position == std::string_view::npos) {
        return std::nullopt;
    }
    return std::pair{text.substr(0, position), text.substr(position + separator.size())};
}

// Splits the text at every separator and keeps empty fields.
inline std::vector<std::string_view> split(std::string_view text, char separator) {
    std::vector<std::string_view> fields;
    std::size_t start = 0;
    while (true) {
        std::size_t end = text.find(separator, start);
        if (end == std::string_view::npos) {
            fields.push_back(text.substr(start));
            return fields;
        }
        fields.push_back(text.substr(start, end - start));
        start = end + 1;
    }
}

// Splits the text at runs of spaces.
inline std::vector<std::string_view> split_words(std::string_view text) {
    std::vector<std::string_view> words;
    std::size_t start = text.find_first_not_of(' ');
    while (start != std::string_view::npos) {
        std::size_t end = text.find(' ', start);
        if (end == std::string_view::npos) {
            end = text.size();
        }
        words.push_back(text.substr(start, end - start));
        start = text.find_first_not_of(' ', end);
    }
    return words;
}
