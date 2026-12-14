"""Day 6: Obscured Airfield."""
from collections import deque
from math import isqrt


def center_light(manual):
    wires = _parse_wires(manual)
    side = isqrt(len(wires))
    if side * side != len(wires) or side % 2 == 0:
        raise ValueError("Expected an odd square grid of lights")

    queue = deque(light for light, neighbors in wires.items() if len(neighbors) < 4)
    if not queue:
        raise ValueError("The grid has no perimeter lights")

    visited = set(queue)
    light = queue[0]
    # Starting at the entire perimeter leaves the center as the last light visited.
    while queue:
        light = queue.popleft()
        for neighbor in wires[light]:
            if neighbor not in visited:
                visited.add(neighbor)
                queue.append(neighbor)
    if len(visited) != len(wires):
        raise ValueError("The grid contains unreachable lights")
    return light


def light_position(manual, target, light1, light2, light3):
    wires = _parse_wires(manual)
    corner = next((light for light, neighbors in wires.items() if len(neighbors) == 2), None)
    if corner is None:
        raise ValueError("The grid has no corners")
    from_corner = _distances_from(wires, corner)
    other_corners = [light for light in from_corner if light != corner and len(wires[light]) == 2]
    if not other_corners:
        raise ValueError("No adjacent corner found")
    adjacent_corner = min(other_corners, key=from_corner.get)
    span = from_corner[adjacent_corner]
    from_adjacent = _distances_from(wires, adjacent_corner)

    origin = _local_position(1, span, from_corner, from_adjacent)
    second = _local_position(2, span, from_corner, from_adjacent)
    third = _local_position(3, span, from_corner, from_adjacent)
    result = _local_position(target, span, from_corner, from_adjacent)
    for swap in (False, True):
        for x_sign in (-1, 1):
            for y_sign in (-1, 1):
                if (_orient(second, origin, light1, swap, x_sign, y_sign) == light2
                        and _orient(third, origin, light1, swap, x_sign, y_sign) == light3):
                    x, y = _orient(result, origin, light1, swap, x_sign, y_sign)
                    return f"{x},{y}"
    raise ValueError("The anchor positions do not match the grid")


def _local_position(light, span, from_corner, from_adjacent):
    distance = from_corner.get(light)
    adjacent_distance = from_adjacent.get(light)
    if distance is None or adjacent_distance is None:
        raise ValueError(f"Missing or unreachable light: {light}")
    # The two corner distances are x + y and (span - x) + y.
    x = (distance - adjacent_distance + span) // 2
    return x, distance - x


def _orient(point, origin, anchor, swap, x_sign, y_sign):
    dx = point[0] - origin[0]
    dy = point[1] - origin[1]
    return anchor[0] + x_sign * (dy if swap else dx), anchor[1] + y_sign * (dx if swap else dy)


def _distances_from(wires, start):
    distances = {start: 0}
    queue = deque([start])
    while queue:
        light = queue.popleft()
        next_distance = distances[light] + 1
        for neighbor in wires[light]:
            if neighbor not in distances:
                distances[neighbor] = next_distance
                queue.append(neighbor)
    return distances


def _parse_wires(manual):
    wires = {}
    for line in manual:
        sides = line.split("-", 1)
        if len(sides) != 2:
            raise ValueError(f"Invalid wire entry: {line}")
        light = int(sides[0])
        for target in sides[1].split(","):
            neighbor = int(target)
            wires.setdefault(light, set()).add(neighbor)
            wires.setdefault(neighbor, set()).add(light)
    return wires
