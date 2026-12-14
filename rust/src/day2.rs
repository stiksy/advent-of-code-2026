//! Day 2: Fulminating Farmland.

const COLORS: &[u8] = b"roygbv";

pub fn total_distance(program: &str) -> usize {
    let mut current = color_index(b'r');
    let mut distance = 0;

    for color in program.bytes() {
        let next = color_index(color);

        distance += if next > current {
            next - current
        } else {
            next + COLORS.len() - current
        };
        current = next;
    }

    distance
}

pub fn rearranged_distance(program: &str) -> usize {
    let mut remaining = [0usize; COLORS.len()];
    for color in program.bytes() {
        remaining[color_index(color)] += 1;
    }

    let mut current = color_index(b'r');
    let mut distance = 0;
    for _ in 0..program.len() {
        for steps in (1..=COLORS.len()).rev() {
            let next = (current + steps) % COLORS.len();
            if remaining[next] > 0 {
                remaining[next] -= 1;
                distance += steps;
                current = next;
                break;
            }
        }
    }
    distance
}

fn color_index(color: u8) -> usize {
    COLORS
        .iter()
        .position(|&candidate| candidate == color)
        .unwrap_or_else(|| panic!("Unknown waypoint color: {}", color as char))
}
