//! Day 10: Icy Expanse.

use crate::fast_hash::HashMap;
use std::cmp::Reverse;
use std::collections::{BinaryHeap, VecDeque};

const ROW_STEP: [isize; 4] = [-1, 1, 0, 0];
const COL_STEP: [isize; 4] = [0, 0, -1, 1];

struct Region {
    moves: Vec<[u32; 4]>,
    starts: Vec<u32>,
    shelter_distances: Vec<i32>,
}

pub fn minimum_moves_product(map: &[String]) -> i64 {
    region_product(map, |region| {
        region
            .starts
            .iter()
            .map(|&start| region.shelter_distances[start as usize] as i64)
            .sum()
    })
}

pub fn minimum_broadcasts_product(map: &[String]) -> i64 {
    region_product(map, minimum_broadcasts)
}

fn region_product(map: &[String], solve: impl Fn(&Region) -> i64) -> i64 {
    let mut product = 1;
    let mut start = 0;
    for end in 0..=map.len() {
        if end == map.len() || map[end].trim().is_empty() {
            if start < end {
                product *= solve(&read_region(&map[start..end]));
            }
            start = end + 1;
        }
    }
    product
}

fn read_region(lines: &[String]) -> Region {
    let rows: Vec<&[u8]> = lines.iter().map(|line| line.as_bytes()).collect();
    let height = rows.len();
    let width = rows[0].len();
    assert!(
        rows.iter().all(|line| line.len() == width),
        "Expected a rectangular region"
    );

    let mut moves = vec![[0; 4]; height * width];
    let mut starts = Vec::new();
    let mut shelters = VecDeque::new();
    for row in 0..height {
        for col in 0..width {
            let cell = row * width + col;
            let tile = rows[row][col];
            if tile == b'#' {
                continue;
            }
            if tile == b'@' {
                starts.push(cell as u32);
            } else if tile == b'S' {
                shelters.push_back(cell as u32);
            }

            for direction in 0..4 {
                let target = row
                    .checked_add_signed(ROW_STEP[direction])
                    .zip(col.checked_add_signed(COL_STEP[direction]))
                    .filter(|&(next_row, next_col)| {
                        next_row < height && next_col < width && rows[next_row][next_col] != b'#'
                    });
                moves[cell][direction] = match target {
                    Some((next_row, next_col)) => (next_row * width + next_col) as u32,
                    None => cell as u32,
                };
            }
        }
    }

    let shelter_distances = distances_from(&moves, shelters);
    check_isolated_robots(&moves, &starts);
    for &start in &starts {
        assert!(
            shelter_distances[start as usize] >= 0,
            "Robot cannot reach a shelter"
        );
    }
    Region {
        moves,
        starts,
        shelter_distances,
    }
}

fn distances_from(moves: &[[u32; 4]], mut queue: VecDeque<u32>) -> Vec<i32> {
    let mut distances = vec![-1; moves.len()];
    for &start in &queue {
        distances[start as usize] = 0;
    }

    while let Some(cell) = queue.pop_front() {
        for &next in &moves[cell as usize] {
            if distances[next as usize] < 0 {
                distances[next as usize] = distances[cell as usize] + 1;
                queue.push_back(next);
            }
        }
    }
    distances
}

fn check_isolated_robots(moves: &[[u32; 4]], starts: &[u32]) {
    let mut visited = vec![false; moves.len()];
    let mut queue = VecDeque::new();
    for &start in starts {
        assert!(
            !visited[start as usize],
            "Expected robots to be in separate areas"
        );
        visited[start as usize] = true;
        queue.push_back(start);
        while let Some(cell) = queue.pop_front() {
            for &next in &moves[cell as usize] {
                if !visited[next as usize] {
                    visited[next as usize] = true;
                    queue.push_back(next);
                }
            }
        }
    }
}

fn minimum_broadcasts(region: &Region) -> i64 {
    // The heap gives the lowest estimate first, then the most commands sent.
    let mut queue = BinaryHeap::new();
    let mut best: HashMap<Vec<u32>, i32> = HashMap::default();
    queue.push((
        Reverse(remaining_moves(region, &region.starts)),
        0,
        region.starts.clone(),
    ));
    best.insert(region.starts.clone(), 0);

    while let Some((Reverse(estimate), commands, positions)) = queue.pop() {
        if commands != best[&positions] {
            continue;
        }
        if estimate == commands {
            return commands as i64;
        }

        let commands = commands + 1;
        for direction in 0..4 {
            let next: Vec<u32> = positions
                .iter()
                .map(|&position| region.moves[position as usize][direction])
                .collect();
            if commands < best.get(&next).copied().unwrap_or(i32::MAX) {
                best.insert(next.clone(), commands);
                let estimate = commands + remaining_moves(region, &next);
                queue.push((Reverse(estimate), commands, next));
            }
        }
    }
    panic!("No broadcast sequence brings every robot to shelter");
}

fn remaining_moves(region: &Region, positions: &[u32]) -> i32 {
    // Each broadcast can bring a robot at most one step closer to its nearest shelter.
    positions
        .iter()
        .map(|&position| region.shelter_distances[position as usize])
        .max()
        .unwrap_or(0)
}
