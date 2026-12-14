"""Day 12: Unfathomable Workshop."""
import heapq


def minimum_steps(schematic, expansions):
    rooms = _read_rooms(schematic)
    if expansions < 0 or "T" not in rooms:
        raise ValueError("Expected room T and a nonnegative expansion count")
    start_template, start_floor = rooms["T"]
    width = len(start_floor)
    summaries = {}
    for name, (template, floor) in rooms.items():
        if len(floor) != width or len(template) != len(start_template):
            raise ValueError("Room sizes must match")
        summaries[name] = _floor_graph(floor).doors(width)

    for _ in range(expansions):
        next_width = width * len(start_template)
        summaries = {name: _combine(template, summaries, width).doors(next_width)
                     for name, (template, _) in rooms.items()}
        width = next_width

    last_column = width * len(start_template) - 1
    _, links = _combine(start_template, summaries, width).doors(last_column + 1)
    crossings = [steps for source, target, steps in links
                 if (source[1] == 0 and target[1] == last_column)
                 or (target[1] == 0 and source[1] == last_column)]
    if not crossings:
        raise ValueError("No route across the workshop")
    return min(crossings)


def _floor_graph(floor):
    graph = _Graph()
    for row in range(len(floor)):
        for col in range(len(floor)):
            tile = floor[row][col]
            if tile == ".":
                graph.add((row, col))
            elif tile != "#":
                raise ValueError("Invalid mundane room tile")
    graph.connect_across_tiles(1)
    return graph


def _combine(template, summaries, width):
    graph = _Graph()
    for row in range(len(template)):
        for col in range(len(template)):
            name = template[row][col]
            doors = summaries.get(name)
            if doors is None:
                raise ValueError(f"Unknown room: {name}")
            openings, links = doors
            down = row * width
            right = col * width
            for opening_row, opening_col in openings:
                graph.add((opening_row + down, opening_col + right))
            for (from_row, from_col), (to_row, to_col), steps in links:
                graph.connect((from_row + down, from_col + right), (to_row + down, to_col + right), steps)
    graph.connect_across_tiles(width)
    return graph


def _read_rooms(schematic):
    lines = [line for line in schematic if line.strip()]
    rooms = {}
    index = 0
    while index < len(lines):
        header = lines[index]
        index += 1
        if len(header) != 9 or not header.startswith('Room "') or not header.endswith('":'):
            raise ValueError("Expected a room header")
        name = header[6]
        template = _read_square(lines, index)
        index += len(template)
        floor = _read_square(lines, index)
        index += len(floor)
        if name in rooms:
            raise ValueError(f"Duplicate room: {name}")
        rooms[name] = (template, floor)
    return rooms


def _read_square(lines, start):
    if start >= len(lines) or len(lines[start]) > len(lines) - start:
        raise ValueError("Incomplete room diagram")
    size = len(lines[start])
    square = lines[start:start + size]
    if any(len(row) != size for row in square):
        raise ValueError("Expected a square room diagram")
    return square


def _on_edge(index, width):
    return index == 0 or index == width - 1


class _Graph:
    def __init__(self):
        self.edges = {}

    def add(self, position):
        self.edges.setdefault(position, [])

    def connect(self, source, target, steps):
        self.edges[source].append((target, steps))
        self.edges[target].append((source, steps))

    def connect_across_tiles(self, width):
        edges = self.edges
        for position in edges:
            row, col = position
            below = (row + 1, col)
            right = (row, col + 1)
            if row % width == width - 1 and below in edges:
                self.connect(position, below, 1)
            if col % width == width - 1 and right in edges:
                self.connect(position, right, 1)

    def doors(self, width):
        """Returns the useful boundary openings and the shortest links between them."""
        boundary = [position for position in self.edges
                    if _on_edge(position[0], width) or _on_edge(position[1], width)]
        openings = []
        links = []
        seen = set()
        for start in boundary:
            if start in seen:
                continue
            first_distances = self._distances_from(start)
            connected = [position for position in boundary if position in first_distances]
            seen.update(connected)
            # A lone boundary tile is a dead end unless it can connect outward on two sides.
            if len(connected) == 1 and not (_on_edge(start[0], width) and _on_edge(start[1], width)):
                continue
            openings.extend(connected)
            for i in range(len(connected) - 1):
                source = connected[i]
                distances = first_distances if source == start else self._distances_from(source)
                for target in connected[i + 1:]:
                    links.append((source, target, distances[target]))
        return openings, links

    def _distances_from(self, start):
        edges = self.edges
        distances = {start: 0}
        queue = [(0, start)]
        while queue:
            steps, position = heapq.heappop(queue)
            if steps != distances[position]:
                continue
            for target, cost in edges[position]:
                total = steps + cost
                if target not in distances or total < distances[target]:
                    distances[target] = total
                    heapq.heappush(queue, (total, target))
        return distances
