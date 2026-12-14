"""Day 7: Lava Flows."""
from decimal import Decimal
from fractions import Fraction

TARGET = "X"


def shovel_position(instructions):
    return _format_point(_resolve("SHOVEL", _parse_rules(instructions), {}, set()))


def buried_position(instructions):
    pivots = {}
    for line in instructions:
        name, definition = _split_instruction(line)
        result, references = _parse_rule(definition)
        coefficients = {name: 2 if len(references) == 2 else 1}
        for reference in references:
            _add_coefficient(coefficients, reference, -1)

        while coefficients:
            # Eliminate every other location before X so its pivot gives X directly.
            pivot = min(coefficients, key=_pivot_order)
            previous = pivots.get(pivot)
            if previous is None:
                pivots[pivot] = (coefficients, result)
                break
            coefficients, result = _eliminate(coefficients, result, pivot, previous)
        if not coefficients and result != (0, 0):
            raise ValueError("Inconsistent location instructions")

    target = pivots.get(TARGET)
    if target is None:
        raise ValueError("The instructions do not uniquely locate X")
    coefficients, result = target
    return _format_point((result[0] / coefficients[TARGET], result[1] / coefficients[TARGET]))


def _pivot_order(name):
    return name == TARGET, name


def _eliminate(coefficients, result, pivot, other):
    other_coefficients, other_result = other
    left_factor = other_coefficients[pivot]
    right_factor = -coefficients[pivot]
    remaining = {}
    for name, value in coefficients.items():
        _add_coefficient(remaining, name, value * left_factor)
    for name, value in other_coefficients.items():
        _add_coefficient(remaining, name, value * right_factor)
    return remaining, (result[0] * left_factor + other_result[0] * right_factor,
                       result[1] * left_factor + other_result[1] * right_factor)


def _add_coefficient(coefficients, name, value):
    total = coefficients.get(name, 0) + value
    if total == 0:
        coefficients.pop(name, None)
    else:
        coefficients[name] = total


def _parse_rules(instructions):
    rules = {}
    for line in instructions:
        name, definition = _split_instruction(line)
        rules.setdefault(name, []).append(definition)
    return rules


def _split_instruction(line):
    parts = line.split(" is ", 1)
    if len(parts) != 2:
        raise ValueError(f"Invalid location instruction: {line}")
    return parts


def _resolve(name, rules, known, visiting):
    point = known.get(name)
    if point is not None:
        return point

    definitions = rules.get(name)
    if definitions is None:
        raise ValueError(f"Unknown location: {name}")
    if len(definitions) != 1:
        raise ValueError(f"Duplicate location: {name}")
    if name in visiting:
        raise ValueError(f"Circular location reference: {name}")
    visiting.add(name)

    offset, references = _parse_rule(definitions[0])
    if len(references) == 2:
        first = _resolve(references[0], rules, known, visiting)
        second = _resolve(references[1], rules, known, visiting)
        point = ((first[0] + second[0]) / 2, (first[1] + second[1]) / 2)
    elif len(references) == 1:
        origin = _resolve(references[0], rules, known, visiting)
        point = (origin[0] + offset[0], origin[1] + offset[1])
    else:
        point = offset

    visiting.remove(name)
    known[name] = point
    return point


def _parse_rule(rule):
    """Returns the offset and the names of the locations that the rule refers to."""
    if rule.startswith("at "):
        return _parse_point(rule[3:]), ()
    if rule.startswith("between "):
        references = rule[8:].split(" and ", 1)
        if len(references) != 2:
            raise ValueError(f"Invalid midpoint instruction: {rule}")
        return (Fraction(0), Fraction(0)), tuple(references)
    offset = rule.split(" from ", 1)
    if len(offset) != 2:
        raise ValueError(f"Invalid offset instruction: {rule}")
    return _parse_point(offset[0]), (offset[1],)


def _parse_point(text):
    coordinates = text.split(",", 1)
    if len(coordinates) != 2:
        raise ValueError(f"Invalid coordinates: {text}")
    return Fraction(coordinates[0]), Fraction(coordinates[1])


def _format_point(point):
    return ",".join(_format_number(value) for value in point)


def _format_number(value):
    if value.denominator == 1:
        return str(value.numerator)
    return format(Decimal(value.numerator) / Decimal(value.denominator), "f")
