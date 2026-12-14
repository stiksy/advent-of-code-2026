// Day 7: Lava Flows.
#include "days.hpp"
#include "text.hpp"

#include <algorithm>
#include <format>
#include <numeric>
#include <stdexcept>
#include <unordered_map>
#include <unordered_set>

namespace {

constexpr std::string_view TARGET = "X";

struct Offset {
    std::int64_t x = 0;
    std::int64_t y = 0;
};

struct Point {
    double x = 0;
    double y = 0;
};

struct Rule {
    Offset offset;
    std::vector<std::string_view> references;
};

using Coefficients = std::unordered_map<std::string_view, std::int64_t>;
using Rules = std::unordered_map<std::string_view, std::vector<std::string_view>>;

struct Equation {
    Coefficients coefficients;
    Offset result;
};

std::string format_point(Point point) {
    return std::format("{},{}", point.x, point.y);
}

std::pair<std::string_view, std::string_view> split_instruction(std::string_view line) {
    auto parts = split_once(line, " is ");
    if (!parts) {
        throw std::invalid_argument("Invalid location instruction: " + std::string(line));
    }
    return *parts;
}

Offset parse_offset(std::string_view text) {
    auto coordinates = split_once(text, ",");
    if (!coordinates) {
        throw std::invalid_argument("Invalid coordinates: " + std::string(text));
    }
    return {to_int(coordinates->first), to_int(coordinates->second)};
}

Rule parse_rule(std::string_view rule) {
    if (rule.starts_with("at ")) {
        return {parse_offset(rule.substr(3)), {}};
    }
    if (rule.starts_with("between ")) {
        auto references = split_once(rule.substr(8), " and ");
        if (!references) {
            throw std::invalid_argument("Invalid midpoint instruction: " + std::string(rule));
        }
        return {{}, {references->first, references->second}};
    }
    auto offset = split_once(rule, " from ");
    if (!offset) {
        throw std::invalid_argument("Invalid offset instruction: " + std::string(rule));
    }
    return {parse_offset(offset->first), {offset->second}};
}

Rules parse_rules(const Lines& instructions) {
    Rules rules;
    for (const std::string& line : instructions) {
        auto [name, definition] = split_instruction(line);
        rules[name].push_back(definition);
    }
    return rules;
}

Point resolve(std::string_view name, const Rules& rules, std::unordered_map<std::string_view, Point>& known,
              std::unordered_set<std::string_view>& visiting) {
    if (auto found = known.find(name); found != known.end()) {
        return found->second;
    }

    auto definitions = rules.find(name);
    if (definitions == rules.end()) {
        throw std::invalid_argument("Unknown location: " + std::string(name));
    }
    if (definitions->second.size() != 1) {
        throw std::invalid_argument("Duplicate location: " + std::string(name));
    }
    if (!visiting.insert(name).second) {
        throw std::invalid_argument("Circular location reference: " + std::string(name));
    }

    Rule rule = parse_rule(definitions->second.front());
    Point point;
    if (rule.references.size() == 2) {
        Point first = resolve(rule.references[0], rules, known, visiting);
        Point second = resolve(rule.references[1], rules, known, visiting);
        point = {(first.x + second.x) / 2, (first.y + second.y) / 2};
    } else if (rule.references.size() == 1) {
        Point origin = resolve(rule.references[0], rules, known, visiting);
        point = {origin.x + rule.offset.x, origin.y + rule.offset.y};
    } else {
        point = {static_cast<double>(rule.offset.x), static_cast<double>(rule.offset.y)};
    }

    visiting.erase(name);
    known.emplace(name, point);
    return point;
}

void add_coefficient(Coefficients& coefficients, std::string_view name, std::int64_t value) {
    auto entry = coefficients.try_emplace(name, 0).first;
    entry->second += value;
    if (entry->second == 0) {
        coefficients.erase(entry);
    }
}

Equation eliminate(const Equation& equation, std::string_view pivot, const Equation& other) {
    std::int64_t left_factor = other.coefficients.at(pivot);
    std::int64_t right_factor = -equation.coefficients.at(pivot);
    // Dividing both factors by their GCD keeps every number inside 64 bits.
    std::int64_t divisor = std::gcd(left_factor, right_factor);
    left_factor /= divisor;
    right_factor /= divisor;

    Equation remaining;
    for (const auto& [name, value] : equation.coefficients) {
        add_coefficient(remaining.coefficients, name, value * left_factor);
    }
    for (const auto& [name, value] : other.coefficients) {
        add_coefficient(remaining.coefficients, name, value * right_factor);
    }
    remaining.result = {equation.result.x * left_factor + other.result.x * right_factor,
                        equation.result.y * left_factor + other.result.y * right_factor};
    return remaining;
}

// Orders the names so that the target comes last.
bool pivot_before(std::string_view a, std::string_view b) {
    if ((a == TARGET) != (b == TARGET)) {
        return b == TARGET;
    }
    return a < b;
}

}  // namespace

namespace day7 {

std::string shovel_position(const Lines& instructions) {
    std::unordered_map<std::string_view, Point> known;
    std::unordered_set<std::string_view> visiting;
    return format_point(resolve("SHOVEL", parse_rules(instructions), known, visiting));
}

std::string buried_position(const Lines& instructions) {
    std::unordered_map<std::string_view, Equation> pivots;
    for (const std::string& line : instructions) {
        auto [name, definition] = split_instruction(line);
        Rule rule = parse_rule(definition);
        Equation equation;
        equation.coefficients[name] = rule.references.size() == 2 ? 2 : 1;
        for (std::string_view reference : rule.references) {
            add_coefficient(equation.coefficients, reference, -1);
        }
        equation.result = rule.offset;

        while (!equation.coefficients.empty()) {
            // Eliminate every other location before X so its pivot gives X directly.
            std::string_view pivot =
                    std::min_element(equation.coefficients.begin(), equation.coefficients.end(),
                                     [](const auto& a, const auto& b) { return pivot_before(a.first, b.first); })
                            ->first;
            auto [previous, inserted] = pivots.try_emplace(pivot, equation);
            if (inserted) {
                break;
            }
            equation = eliminate(equation, pivot, previous->second);
        }
        if (equation.coefficients.empty() && (equation.result.x != 0 || equation.result.y != 0)) {
            throw std::invalid_argument("Inconsistent location instructions");
        }
    }

    auto target = pivots.find(TARGET);
    if (target == pivots.end()) {
        throw std::invalid_argument("The instructions do not uniquely locate X");
    }
    double divisor = static_cast<double>(target->second.coefficients.at(TARGET));
    return format_point({target->second.result.x / divisor, target->second.result.y / divisor});
}

}  // namespace day7
