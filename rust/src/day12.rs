//! Day 12: Unfathomable Workshop.

use crate::fast_hash::{HashMap, HashSet};
use std::cmp::Reverse;
use std::collections::BinaryHeap;

type Position = (i64, i64);
type Link = (Position, Position, i64);

struct Room<'a> {
    template: Vec<&'a str>,
    floor: Vec<&'a str>,
}

struct Doors {
    openings: Vec<Position>,
    links: Vec<Link>,
}

pub fn minimum_steps(schematic: &[String], expansions: usize) -> i64 {
    let rooms = read_rooms(schematic);
    let start = rooms.get(&b'T').expect("Expected room T");
    let rooms_per_side = start.template.len() as i64;
    let mut width = start.floor.len() as i64;
    let mut summaries: HashMap<u8, Doors> = HashMap::default();
    for (&name, room) in &rooms {
        assert!(
            room.floor.len() == start.floor.len() && room.template.len() == start.template.len(),
            "Room sizes must match"
        );
        summaries.insert(name, floor_graph(&room.floor).doors(width));
    }

    for _ in 0..expansions {
        let next_width = width * rooms_per_side;
        summaries = rooms
            .iter()
            .map(|(&name, room)| {
                let doors = combine(&room.template, &summaries, width).doors(next_width);
                (name, doors)
            })
            .collect();
        width = next_width;
    }

    let last_column = width * rooms_per_side - 1;
    combine(&start.template, &summaries, width)
        .doors(last_column + 1)
        .links
        .iter()
        .filter(|&&(from, to, _)| {
            (from.1 == 0 && to.1 == last_column) || (to.1 == 0 && from.1 == last_column)
        })
        .map(|&(_, _, steps)| steps)
        .min()
        .expect("No route across the workshop")
}

fn shift(position: Position, down: i64, right: i64) -> Position {
    (position.0 + down, position.1 + right)
}

fn on_edge(index: i64, width: i64) -> bool {
    index == 0 || index == width - 1
}

fn floor_graph(floor: &[&str]) -> Graph {
    let mut graph = Graph::default();
    for (row, line) in floor.iter().enumerate() {
        for col in 0..floor.len() {
            match line.as_bytes()[col] {
                b'.' => graph.add((row as i64, col as i64)),
                b'#' => {}
                _ => panic!("Invalid mundane room tile"),
            }
        }
    }
    graph.connect_across_tiles(1);
    graph
}

fn combine(template: &[&str], summaries: &HashMap<u8, Doors>, width: i64) -> Graph {
    let mut graph = Graph::default();
    for (row, line) in template.iter().enumerate() {
        for col in 0..template.len() {
            let name = line.as_bytes()[col];
            let doors = summaries
                .get(&name)
                .unwrap_or_else(|| panic!("Unknown room: {}", name as char));
            let down = row as i64 * width;
            let right = col as i64 * width;
            for &opening in &doors.openings {
                graph.add(shift(opening, down, right));
            }
            for &(from, to, steps) in &doors.links {
                graph.connect(shift(from, down, right), shift(to, down, right), steps);
            }
        }
    }
    graph.connect_across_tiles(width);
    graph
}

fn read_rooms(schematic: &[String]) -> HashMap<u8, Room<'_>> {
    let lines: Vec<&str> = schematic
        .iter()
        .map(String::as_str)
        .filter(|line| !line.trim().is_empty())
        .collect();

    let mut rooms = HashMap::default();
    let mut index = 0;
    while index < lines.len() {
        let name = lines[index]
            .strip_prefix("Room \"")
            .and_then(|rest| rest.strip_suffix("\":"))
            .filter(|name| name.len() == 1)
            .expect("Expected a room header")
            .as_bytes()[0];
        index += 1;
        let template = read_square(&lines, index);
        index += template.len();
        let floor = read_square(&lines, index);
        index += floor.len();
        let previous = rooms.insert(name, Room { template, floor });
        assert!(previous.is_none(), "Duplicate room: {}", name as char);
    }
    rooms
}

fn read_square<'a>(lines: &[&'a str], start: usize) -> Vec<&'a str> {
    assert!(
        start < lines.len() && lines[start].len() <= lines.len() - start,
        "Incomplete room diagram"
    );
    let size = lines[start].len();
    let square = lines[start..start + size].to_vec();
    assert!(
        square.iter().all(|row| row.len() == size),
        "Expected a square room diagram"
    );
    square
}

#[derive(Default)]
struct Graph {
    edges: HashMap<Position, Vec<(Position, i64)>>,
}

impl Graph {
    fn add(&mut self, position: Position) {
        self.edges.entry(position).or_default();
    }

    fn connect(&mut self, from: Position, to: Position, steps: i64) {
        self.edges.get_mut(&from).unwrap().push((to, steps));
        self.edges.get_mut(&to).unwrap().push((from, steps));
    }

    fn connect_across_tiles(&mut self, width: i64) {
        let mut neighbors = Vec::new();
        for &position in self.edges.keys() {
            let below = shift(position, 1, 0);
            let right = shift(position, 0, 1);
            if position.0 % width == width - 1 && self.edges.contains_key(&below) {
                neighbors.push((position, below));
            }
            if position.1 % width == width - 1 && self.edges.contains_key(&right) {
                neighbors.push((position, right));
            }
        }
        for (from, to) in neighbors {
            self.connect(from, to, 1);
        }
    }

    /// Returns the useful boundary openings and the shortest links between them.
    fn doors(&self, width: i64) -> Doors {
        let boundary: Vec<Position> = self
            .edges
            .keys()
            .copied()
            .filter(|&(row, col)| on_edge(row, width) || on_edge(col, width))
            .collect();

        let mut doors = Doors {
            openings: Vec::new(),
            links: Vec::new(),
        };
        let mut seen = HashSet::default();
        for &start in &boundary {
            if seen.contains(&start) {
                continue;
            }
            let first_distances = self.distances_from(start);
            let connected: Vec<Position> = boundary
                .iter()
                .copied()
                .filter(|position| first_distances.contains_key(position))
                .collect();
            seen.extend(connected.iter().copied());
            // A lone boundary tile is a dead end unless it can connect outward on two sides.
            if connected.len() == 1 && !(on_edge(start.0, width) && on_edge(start.1, width)) {
                continue;
            }
            doors.openings.extend(&connected);
            for i in 0..connected.len() - 1 {
                let from = connected[i];
                let other_distances;
                let distances = if from == start {
                    &first_distances
                } else {
                    other_distances = self.distances_from(from);
                    &other_distances
                };
                for &to in &connected[i + 1..] {
                    doors.links.push((from, to, distances[&to]));
                }
            }
        }
        doors
    }

    fn distances_from(&self, start: Position) -> HashMap<Position, i64> {
        let mut distances = HashMap::from_iter([(start, 0)]);
        let mut queue = BinaryHeap::from([Reverse((0, start))]);
        while let Some(Reverse((steps, position))) = queue.pop() {
            if steps != distances[&position] {
                continue;
            }
            for &(to, cost) in &self.edges[&position] {
                let total = steps + cost;
                if distances.get(&to).is_none_or(|&known| total < known) {
                    distances.insert(to, total);
                    queue.push(Reverse((total, to)));
                }
            }
        }
        distances
    }
}
