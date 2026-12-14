//! Day 9: Peaceful Parlor.

const NORTH: i32 = 1;
const EAST: i32 = 2;
const SOUTH: i32 = 4;
const WEST: i32 = 8;
const DAMAGED: i32 = -1;

const VERTICAL: i32 = NORTH | SOUTH;
const HORIZONTAL: i32 = EAST | WEST;
const SOUTH_EAST: i32 = EAST | SOUTH;
const SOUTH_WEST: i32 = SOUTH | WEST;
const NORTH_EAST: i32 = NORTH | EAST;
const NORTH_WEST: i32 = NORTH | WEST;

const ROW_STEP: [isize; 4] = [-1, 0, 1, 0];
const COL_STEP: [isize; 4] = [0, 1, 0, -1];

type Board = Vec<Vec<i32>>;

pub fn partial_print_time(layout: &[String]) -> i64 {
    let mut board = read_board(layout);
    let mut changed = true;
    while changed {
        changed = false;
        for row in 0..board.len() {
            for col in 0..board[row].len() {
                if board[row][col] == DAMAGED {
                    let trace = deduce_trace(&board, row, col);
                    if trace != DAMAGED {
                        board[row][col] = trace;
                        changed = true;
                    }
                }
            }
        }
    }

    print_time(&board)
}

pub fn full_print_time(layout: &[String]) -> i64 {
    let mut board = read_board(layout);
    Circuit::new(&board).complete(&mut board);
    print_time(&board)
}

fn print_time(board: &Board) -> i64 {
    let mut time = 0;
    for (row, line) in board.iter().enumerate() {
        for (col, &trace) in line.iter().enumerate() {
            time += base_time(trace) * (1 + row + 1000 * col) as i64;
        }
    }
    time
}

struct Circuit {
    width: usize,
    connected: Vec<i32>,
    undecided: Vec<i32>,
    components: Vec<i32>,
    trace_count: i32,
}

impl Circuit {
    fn new(board: &Board) -> Self {
        let width = board[0].len();
        let cells = board.len() * width;
        let trace_count = board.iter().flatten().filter(|&&tile| tile != 0).count() as i32;
        assert!(trace_count > 0, "The board has no traces");

        let mut circuit = Circuit {
            width,
            connected: vec![0; cells],
            undecided: vec![0; cells],
            components: vec![-1; cells],
            trace_count,
        };
        for row in 0..board.len() {
            for col in 0..width {
                let cell = row * width + col;
                let tile = board[row][col];
                if col + 1 < width {
                    circuit.add_edge(cell, 1, tile, board[row][col + 1]);
                }
                if row + 1 < board.len() {
                    circuit.add_edge(cell, 2, tile, board[row + 1][col]);
                }
            }
        }
        circuit
    }

    fn neighbor(&self, cell: usize, direction: usize) -> usize {
        match direction {
            0 => cell - self.width,
            1 => cell + 1,
            2 => cell + self.width,
            _ => cell - 1,
        }
    }

    fn add_edge(&mut self, cell: usize, direction: usize, tile: i32, neighbor: i32) {
        let bit = 1 << direction;
        let opposite = 1 << ((direction + 2) % 4);
        if tile & bit == 0 || neighbor & opposite == 0 {
            return;
        }

        let next = self.neighbor(cell, direction);
        if tile == DAMAGED && neighbor == DAMAGED {
            self.undecided[cell] |= bit;
            self.undecided[next] |= opposite;
        } else {
            self.connect(cell, direction);
        }
    }

    fn complete(&mut self, board: &mut Board) {
        let width = self.width;
        let mut changed = true;
        while changed {
            changed = false;
            for cell in 0..self.connected.len() {
                let tile = board[cell / width][cell % width];
                if tile != DAMAGED {
                    assert!(
                        self.connected[cell] == tile,
                        "Undamaged trace has a missing connection"
                    );
                    continue;
                }

                let mut edges = self.undecided[cell];
                while edges != 0 {
                    let direction = edges.trailing_zeros() as usize;
                    let root = self.root(cell);
                    if root == self.root(self.neighbor(cell, direction))
                        && -self.components[root] < self.trace_count
                    {
                        self.remove_option(cell, direction);
                        changed = true;
                    }
                    edges &= edges - 1;
                }

                let degree = self.connected[cell].count_ones();
                let available = degree + self.undecided[cell].count_ones();
                assert!(
                    degree <= 2 && available >= 2,
                    "Cannot give every trace two connections"
                );
                if degree == 2 || available == 2 {
                    let mut edges = self.undecided[cell];
                    while edges != 0 {
                        let direction = edges.trailing_zeros() as usize;
                        self.remove_option(cell, direction);
                        if degree < 2 {
                            self.connect(cell, direction);
                        }
                        changed = true;
                        edges &= edges - 1;
                    }
                }
            }
        }

        for cell in 0..self.connected.len() {
            let tile = board[cell / width][cell % width];
            if tile != 0
                && (self.connected[cell].count_ones() != 2
                    || -self.components[self.root(cell)] != self.trace_count)
            {
                panic!("Could not deduce a single complete circuit");
            }
            board[cell / width][cell % width] = self.connected[cell];
        }
    }

    fn remove_option(&mut self, cell: usize, direction: usize) {
        let next = self.neighbor(cell, direction);
        self.undecided[cell] &= !(1 << direction);
        self.undecided[next] &= !(1 << ((direction + 2) % 4));
    }

    fn connect(&mut self, cell: usize, direction: usize) {
        let next = self.neighbor(cell, direction);
        let mut a = self.root(cell);
        let mut b = self.root(next);
        if a == b {
            assert!(
                -self.components[a] == self.trace_count,
                "Connections close a loop before including every trace"
            );
        } else {
            // Roots store negative component sizes; attach the smaller component to the larger one.
            if self.components[a] > self.components[b] {
                std::mem::swap(&mut a, &mut b);
            }
            self.components[a] += self.components[b];
            self.components[b] = a as i32;
        }
        self.connected[cell] |= 1 << direction;
        self.connected[next] |= 1 << ((direction + 2) % 4);
    }

    fn root(&self, mut cell: usize) -> usize {
        while self.components[cell] >= 0 {
            cell = self.components[cell] as usize;
        }
        cell
    }
}

fn deduce_trace(board: &Board, row: usize, col: usize) -> i32 {
    let mut required: i32 = 0;
    let mut available: i32 = 0;
    for direction in 0..4 {
        let Some(next_row) = row.checked_add_signed(ROW_STEP[direction]) else {
            continue;
        };
        let Some(next_col) = col.checked_add_signed(COL_STEP[direction]) else {
            continue;
        };
        if next_row >= board.len() || next_col >= board[row].len() {
            continue;
        }

        let neighbor = board[next_row][next_col];
        let opposite = 1 << ((direction + 2) % 4);
        if neighbor == DAMAGED {
            available |= 1 << direction;
        } else if neighbor & opposite != 0 {
            available |= 1 << direction;
            required |= 1 << direction;
        }
    }

    let required_count = required.count_ones();
    let available_count = available.count_ones();
    assert!(
        required_count <= 2 && available_count >= 2,
        "No possible trace at row {row}, column {col}"
    );
    if required_count == 2 {
        required
    } else if available_count == 2 {
        available
    } else {
        DAMAGED
    }
}

fn read_board(layout: &[String]) -> Board {
    let width = layout[0].len();
    layout
        .iter()
        .map(|line| {
            assert!(line.len() == width, "Expected a rectangular mainboard");
            line.bytes().map(tile_for).collect()
        })
        .collect()
}

fn tile_for(tile: u8) -> i32 {
    match tile {
        b'.' => DAMAGED,
        b'#' => 0,
        b'|' => VERTICAL,
        b'-' => HORIZONTAL,
        b'F' => SOUTH_EAST,
        b'7' => SOUTH_WEST,
        b'L' => NORTH_EAST,
        b'J' => NORTH_WEST,
        _ => panic!("Unknown tile: {}", tile as char),
    }
}

fn base_time(trace: i32) -> i64 {
    match trace {
        0 | DAMAGED => 0,
        VERTICAL => 2,
        HORIZONTAL => 3,
        SOUTH_EAST => 5,
        SOUTH_WEST => 7,
        NORTH_EAST => 11,
        NORTH_WEST => 13,
        _ => panic!("Unknown trace: {trace}"),
    }
}
