"""Day 5: Rhythmic Factory."""
import sys

MAX_DISPLAY_VALUE = 9999


def sum_reachable_values(labels):
    return _sum_reachable_values(labels, 3, sys.maxsize)


def sum_reachable_four_digit_values(labels):
    # A shortest path cannot revisit a display value, so at most 9999 presses are needed.
    return _sum_reachable_values(labels, MAX_DISPLAY_VALUE, MAX_DISPLAY_VALUE)


def _sum_reachable_values(labels, max_presses, max_value):
    buttons = [_parse_button(label) for label in labels.split()]

    frontier = {0}
    seen = {0}
    total = 0

    presses = 0
    while presses < max_presses and frontier:
        reached = set()
        for value in frontier:
            for button in buttons:
                result = button(value)
                if result <= max_value and result not in seen:
                    seen.add(result)
                    reached.add(result)
                    total += result
        frontier = reached
        presses += 1

    return total


def _parse_button(label):
    if not (label.startswith("[") and label.endswith("]")):
        raise ValueError(f"Invalid button: {label}")

    button = label[1:-1]
    if button == "oct":
        return lambda value: int(format(value, "o"))
    if button == "bksp":
        return lambda value: value // 10
    if _is_number(button):
        return lambda value: int(f"{value}{button}")
    if button.startswith("*") and _is_number(button[1:]):
        factor = int(button[1:])
        return lambda value: value * factor
    if button.startswith("/") and _is_number(button[1:]) and button[1] != "0":
        divisor = int(button[1:])
        return lambda value: value // divisor
    if len(button) == 4 and button[1:3] == "->" and _is_number(button[0]) and _is_number(button[3]):
        source, target = button[0], button[3]
        return lambda value: int(str(value).replace(source, target))
    raise ValueError(f"Invalid button: [{button}]")


def _is_number(text):
    return text.isascii() and text.isdigit()
