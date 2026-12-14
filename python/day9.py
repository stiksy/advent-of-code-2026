"""Day 9: Peaceful Parlor."""

NORTH, EAST, SOUTH, WEST = 1, 2, 4, 8
ROW_STEP = (-1, 0, 1, 0)
COL_STEP = (0, 1, 0, -1)
DAMAGED = -1

TILES = {
    ".": DAMAGED,
    "#": 0,
    "|": NORTH | SOUTH,
    "-": EAST | WEST,
    "F": EAST | SOUTH,
    "7": SOUTH | WEST,
    "L": NORTH | EAST,
    "J": NORTH | WEST,
}
BASE_TIME = {
    0: 0,
    DAMAGED: 0,
    NORTH | SOUTH: 2,
    EAST | WEST: 3,
    EAST | SOUTH: 5,
    SOUTH | WEST: 7,
    NORTH | EAST: 11,
    NORTH | WEST: 13,
}


def partial_print_time(layout):
    board = _read_board(layout)
    changed = True
    while changed:
        changed = False
        for row in range(len(board)):
            for col in range(len(board[row])):
                if board[row][col] == DAMAGED:
                    trace = _deduce_trace(board, row, col)
                    if trace != DAMAGED:
                        board[row][col] = trace
                        changed = True

    return _print_time(board)


def full_print_time(layout):
    board = _read_board(layout)
    _Circuit(board).complete(board)
    return _print_time(board)


def _print_time(board):
    return sum(BASE_TIME[trace] * (1 + row + 1000 * col)
               for row, line in enumerate(board)
               for col, trace in enumerate(line))


class _Circuit:
    def __init__(self, board):
        width = len(board[0])
        cells = len(board) * width
        self.connected = [0] * cells
        self.undecided = [0] * cells
        self.components = [-1] * cells
        self.step = (-width, 1, width, -1)
        self.trace_count = sum(tile != 0 for line in board for tile in line)
        if self.trace_count == 0:
            raise ValueError("The board has no traces")

        for row in range(len(board)):
            for col in range(width):
                cell = row * width + col
                tile = board[row][col]
                if col + 1 < width:
                    self._add_edge(cell, 1, tile, board[row][col + 1])
                if row + 1 < len(board):
                    self._add_edge(cell, 2, tile, board[row + 1][col])

    def _add_edge(self, cell, direction, tile, neighbor):
        bit = 1 << direction
        opposite = 1 << ((direction + 2) % 4)
        if tile & bit == 0 or neighbor & opposite == 0:
            return

        target = cell + self.step[direction]
        if tile == DAMAGED and neighbor == DAMAGED:
            self.undecided[cell] |= bit
            self.undecided[target] |= opposite
        else:
            self._connect(cell, direction)

    def complete(self, board):
        width = len(board[0])
        changed = True
        while changed:
            changed = False
            for cell in range(len(self.connected)):
                tile = board[cell // width][cell % width]
                if tile != DAMAGED:
                    if self.connected[cell] != tile:
                        raise ValueError("Undamaged trace has a missing connection")
                    continue

                edges = self.undecided[cell]
                while edges:
                    direction = _lowest_bit(edges)
                    root = self._root(cell)
                    if (root == self._root(cell + self.step[direction])
                            and -self.components[root] < self.trace_count):
                        self._remove_option(cell, direction)
                        changed = True
                    edges &= edges - 1

                degree = self.connected[cell].bit_count()
                available = degree + self.undecided[cell].bit_count()
                if degree > 2 or available < 2:
                    raise ValueError("Cannot give every trace two connections")
                if degree == 2 or available == 2:
                    edges = self.undecided[cell]
                    while edges:
                        direction = _lowest_bit(edges)
                        self._remove_option(cell, direction)
                        if degree < 2:
                            self._connect(cell, direction)
                        changed = True
                        edges &= edges - 1

        for cell in range(len(self.connected)):
            row, col = divmod(cell, width)
            if board[row][col] != 0 and (self.connected[cell].bit_count() != 2
                                         or -self.components[self._root(cell)] != self.trace_count):
                raise ValueError("Could not deduce a single complete circuit")
            board[row][col] = self.connected[cell]

    def _remove_option(self, cell, direction):
        self.undecided[cell] &= ~(1 << direction)
        self.undecided[cell + self.step[direction]] &= ~(1 << ((direction + 2) % 4))

    def _connect(self, cell, direction):
        target = cell + self.step[direction]
        components = self.components
        a = self._root(cell)
        b = self._root(target)
        if a == b:
            if -components[a] != self.trace_count:
                raise ValueError("Connections close a loop before including every trace")
        else:
            # Roots store negative component sizes; attach the smaller component to the larger one.
            if components[a] > components[b]:
                a, b = b, a
            components[a] += components[b]
            components[b] = a
        self.connected[cell] |= 1 << direction
        self.connected[target] |= 1 << ((direction + 2) % 4)

    def _root(self, cell):
        components = self.components
        while components[cell] >= 0:
            cell = components[cell]
        return cell


def _lowest_bit(mask):
    return (mask & -mask).bit_length() - 1


def _deduce_trace(board, row, col):
    required = 0
    available = 0
    for direction in range(4):
        next_row = row + ROW_STEP[direction]
        next_col = col + COL_STEP[direction]
        if not (0 <= next_row < len(board) and 0 <= next_col < len(board[row])):
            continue

        neighbor = board[next_row][next_col]
        opposite = 1 << ((direction + 2) % 4)
        if neighbor == DAMAGED:
            available |= 1 << direction
        elif neighbor & opposite:
            available |= 1 << direction
            required |= 1 << direction

    required_count = required.bit_count()
    available_count = available.bit_count()
    if required_count > 2 or available_count < 2:
        raise ValueError(f"No possible trace at row {row}, column {col}")
    if required_count == 2:
        return required
    return available if available_count == 2 else DAMAGED


def _read_board(layout):
    width = len(layout[0])
    board = []
    for line in layout:
        if len(line) != width:
            raise ValueError("Expected a rectangular mainboard")
        for tile in line:
            if tile not in TILES:
                raise ValueError(f"Unknown tile: {tile}")
        board.append([TILES[tile] for tile in line])
    return board
