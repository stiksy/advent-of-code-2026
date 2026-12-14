"""Day 2: Fulminating Farmland."""

COLORS = "roygbv"


def total_distance(program):
    current = COLORS.index("r")
    distance = 0

    for color in program:
        target = _color_index(color)

        steps = target - current
        if steps <= 0:
            steps += len(COLORS)
        distance += steps
        current = target

    return distance


def rearranged_distance(program):
    color_count = len(COLORS)
    remaining = [0] * color_count
    for color in program:
        remaining[_color_index(color)] += 1

    current = COLORS.index("r")
    distance = 0
    for _ in program:
        for steps in range(color_count, 0, -1):
            target = (current + steps) % color_count
            if remaining[target] > 0:
                remaining[target] -= 1
                distance += steps
                current = target
                break
    return distance


def _color_index(color):
    index = COLORS.find(color)
    if index < 0:
        raise ValueError(f"Unknown waypoint color: {color}")
    return index
