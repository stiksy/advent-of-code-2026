//! Day 3: Foggy Forest.

pub fn count_squares(map: &[String]) -> usize {
    count(map, false)
}

pub fn count_squares_including_rotated(map: &[String]) -> usize {
    count(map, true)
}

fn count(map: &[String], include_rotated: bool) -> usize {
    let grid: Vec<&[u8]> = map.iter().map(|line| line.as_bytes()).collect();
    let height = grid.len();
    let width = grid[0].len();
    let mut squares = 0;

    for row in 0..height {
        let top = grid[row];
        for col in 0..width {
            if top[col] != b'#' {
                continue;
            }

            // Start at the topmost corner (leftmost if tied) and take the rightward edge.
            for right in 1..(height - row).min(width - col) {
                let max_down = if include_rotated {
                    col.min(height - row - right - 1)
                } else {
                    0
                };
                for down in 0..=max_down {
                    if grid[row + down][col + right] == b'#'
                        && grid[row + right][col - down] == b'#'
                        && grid[row + down + right][col + right - down] == b'#'
                    {
                        squares += 1;
                    }
                }
            }
        }
    }

    squares
}
