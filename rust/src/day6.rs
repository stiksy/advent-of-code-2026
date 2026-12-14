//! Day 6: Obscured Airfield.

use crate::fast_hash::{HashMap, HashSet};
use std::collections::VecDeque;
use std::collections::hash_map::Entry;

use crate::text::to_int;

pub type Point = (i32, i32);

type Wires = HashMap<i32, HashSet<i32>>;
type Distances = HashMap<i32, i32>;

pub fn center_light(manual: &[String]) -> i32 {
    let wires = parse_wires(manual);
    let side = wires.len().isqrt();
    assert!(
        side * side == wires.len() && side % 2 == 1,
        "Expected an odd square grid of lights"
    );

    let mut queue: VecDeque<i32> = wires
        .iter()
        .filter(|(_, neighbors)| neighbors.len() < 4)
        .map(|(&light, _)| light)
        .collect();
    assert!(!queue.is_empty(), "The grid has no perimeter lights");

    let mut visited: HashSet<i32> = queue.iter().copied().collect();
    let mut light = queue[0];
    // Starting at the entire perimeter leaves the center as the last light visited.
    while let Some(current) = queue.pop_front() {
        light = current;
        for &neighbor in &wires[&light] {
            if visited.insert(neighbor) {
                queue.push_back(neighbor);
            }
        }
    }
    assert!(
        visited.len() == wires.len(),
        "The grid contains unreachable lights"
    );
    light
}

pub fn light_position(
    manual: &[String],
    target: i32,
    light1: Point,
    light2: Point,
    light3: Point,
) -> String {
    let wires = parse_wires(manual);
    let (&corner, _) = wires
        .iter()
        .find(|(_, neighbors)| neighbors.len() == 2)
        .expect("The grid has no corners");
    let from_corner = distances_from(&wires, corner);
    let (&adjacent_corner, &span) = from_corner
        .iter()
        .filter(|&(&light, _)| light != corner && wires[&light].len() == 2)
        .min_by_key(|&(_, &distance)| distance)
        .expect("No adjacent corner found");
    let from_adjacent = distances_from(&wires, adjacent_corner);

    let origin = local_position(1, span, &from_corner, &from_adjacent);
    let second = local_position(2, span, &from_corner, &from_adjacent);
    let third = local_position(3, span, &from_corner, &from_adjacent);
    let result = local_position(target, span, &from_corner, &from_adjacent);
    for swap in [false, true] {
        for x_sign in [-1, 1] {
            for y_sign in [-1, 1] {
                if orient(second, origin, light1, swap, x_sign, y_sign) == light2
                    && orient(third, origin, light1, swap, x_sign, y_sign) == light3
                {
                    let (x, y) = orient(result, origin, light1, swap, x_sign, y_sign);
                    return format!("{x},{y}");
                }
            }
        }
    }
    panic!("The anchor positions do not match the grid");
}

fn local_position(
    light: i32,
    span: i32,
    from_corner: &Distances,
    from_adjacent: &Distances,
) -> Point {
    let (Some(&distance), Some(&adjacent_distance)) =
        (from_corner.get(&light), from_adjacent.get(&light))
    else {
        panic!("Missing or unreachable light: {light}");
    };
    // The two corner distances are x + y and (span - x) + y.
    let x = (distance - adjacent_distance + span) / 2;
    (x, distance - x)
}

fn orient(
    point: Point,
    origin: Point,
    anchor: Point,
    swap: bool,
    x_sign: i32,
    y_sign: i32,
) -> Point {
    let dx = point.0 - origin.0;
    let dy = point.1 - origin.1;
    (
        anchor.0 + x_sign * if swap { dy } else { dx },
        anchor.1 + y_sign * if swap { dx } else { dy },
    )
}

fn distances_from(wires: &Wires, start: i32) -> Distances {
    let mut distances = HashMap::from_iter([(start, 0)]);
    let mut queue = VecDeque::from([start]);
    while let Some(light) = queue.pop_front() {
        let next_distance = distances[&light] + 1;
        for &neighbor in &wires[&light] {
            if let Entry::Vacant(entry) = distances.entry(neighbor) {
                entry.insert(next_distance);
                queue.push_back(neighbor);
            }
        }
    }
    distances
}

fn parse_wires(manual: &[String]) -> Wires {
    let mut wires = Wires::default();
    for line in manual {
        let (light, targets) = line
            .split_once('-')
            .unwrap_or_else(|| panic!("Invalid wire entry: {line}"));
        let light = to_int(light) as i32;
        for target in targets.split(',') {
            let neighbor = to_int(target) as i32;
            wires.entry(light).or_default().insert(neighbor);
            wires.entry(neighbor).or_default().insert(light);
        }
    }
    wires
}
