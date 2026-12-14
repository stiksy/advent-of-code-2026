"""Day 10: Icy Expanse."""
import heapq
import sys
from collections import deque
from typing import NamedTuple

ROW_STEP = (-1, 1, 0, 0)
COL_STEP = (0, 0, -1, 1)


class Region(NamedTuple):
    moves: list
    starts: tuple
    shelter_distances: list


def minimum_moves_product(lines):
    return _region_product(
        lines, lambda region: sum(region.shelter_distances[start] for start in region.starts))


def minimum_broadcasts_product(lines):
    return _region_product(lines, _minimum_broadcasts)


def _region_product(lines, solve):
    product = 1
    start = 0
    for end in range(len(lines) + 1):
        if end == len(lines) or not lines[end].strip():
            if start < end:
                product *= solve(_read_region(lines[start:end]))
            start = end + 1
    return product


def _read_region(rows):
    height = len(rows)
    width = len(rows[0])
    if any(len(line) != width for line in rows):
        raise ValueError("Expected a rectangular region")

    moves = [(0, 0, 0, 0)] * (height * width)
    starts = []
    shelters = deque()
    for row in range(height):
        for col in range(width):
            cell = row * width + col
            tile = rows[row][col]
            if tile == "#":
                continue
            if tile == "@":
                starts.append(cell)
            elif tile == "S":
                shelters.append(cell)

            targets = []
            for direction in range(4):
                next_row = row + ROW_STEP[direction]
                next_col = col + COL_STEP[direction]
                can_move = (0 <= next_row < height and 0 <= next_col < width
                            and rows[next_row][next_col] != "#")
                targets.append(next_row * width + next_col if can_move else cell)
            moves[cell] = tuple(targets)

    shelter_distances = _distances_from(moves, shelters)
    _check_isolated_robots(moves, starts)
    for start in starts:
        if shelter_distances[start] < 0:
            raise ValueError("Robot cannot reach a shelter")
    return Region(moves, tuple(starts), shelter_distances)


def _distances_from(moves, queue):
    distances = [-1] * len(moves)
    for start in queue:
        distances[start] = 0

    while queue:
        cell = queue.popleft()
        for target in moves[cell]:
            if distances[target] < 0:
                distances[target] = distances[cell] + 1
                queue.append(target)
    return distances


def _check_isolated_robots(moves, starts):
    visited = [False] * len(moves)
    queue = deque()
    for start in starts:
        if visited[start]:
            raise ValueError("Expected robots to be in separate areas")
        visited[start] = True
        queue.append(start)
        while queue:
            for target in moves[queue.popleft()]:
                if not visited[target]:
                    visited[target] = True
                    queue.append(target)


def _minimum_broadcasts(region):
    # Entries sort by estimate, then by the most commands sent.
    queue = [(_remaining_moves(region, region.starts), 0, region.starts)]
    best = {region.starts: 0}

    while queue:
        estimate, negative_commands, positions = heapq.heappop(queue)
        commands = -negative_commands
        if commands != best[positions]:
            continue
        if estimate == commands:
            return commands

        commands += 1
        for direction in range(4):
            reached = tuple(region.moves[position][direction] for position in positions)
            if commands < best.get(reached, sys.maxsize):
                best[reached] = commands
                heapq.heappush(
                    queue, (commands + _remaining_moves(region, reached), -commands, reached))
    raise ValueError("No broadcast sequence brings every robot to shelter")


def _remaining_moves(region, positions):
    # Each broadcast can bring a robot at most one step closer to its nearest shelter.
    return max(region.shelter_distances[position] for position in positions)
