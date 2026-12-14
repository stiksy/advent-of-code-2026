//! Day 8: Word Pass.

use crate::text::to_int;

const PART_TWO_OFFSET: i64 = 100_000_000_000_000;

pub fn password(input: &[String]) -> String {
    build_password(input, 0)
}

pub fn distant_password(input: &[String]) -> String {
    build_password(input, PART_TWO_OFFSET)
}

fn build_password(input: &[String], offset: i64) -> String {
    let [seed, start, length] = input else {
        panic!("Expected a seed, password start, and password length");
    };

    let seed = read_value(seed, "Seed: ").as_bytes();
    let start = to_int(read_value(start, "Password start: "));
    let length = to_int(read_value(length, "Password length: "));
    assert!(
        start >= 1 && length >= 1,
        "Password start and length must be positive"
    );

    let first = start + offset;
    let last = first + length - 1;
    assert!(seed.len() != 1 || last <= 2, "Seed is too short for step 2");

    (0..length)
        .map(|i| letter_at(seed, first + i) as char)
        .collect()
}

fn letter_at(seed: &[u8], mut position: i64) -> u8 {
    let seed_length = seed.len() as i64;
    while position > seed_length {
        let appended_position = position - seed_length;
        let step = step_for(appended_position);
        let position_in_block = appended_position - triangular(step - 1);
        // Step N appends source positions 2N-1 down to N.
        position = 2 * step - position_in_block;
    }
    seed[position as usize - 1]
}

fn step_for(appended_position: i64) -> i64 {
    let mut low = 1;
    // The first 2^32 steps append more letters than a 64-bit integer can index.
    let mut high = appended_position.min(1 << 32);
    while low < high {
        let middle = (low + high + 1) / 2;
        if triangular(middle - 1) < appended_position {
            low = middle;
        } else {
            high = middle - 1;
        }
    }
    low
}

fn triangular(n: i64) -> i64 {
    if n % 2 == 0 {
        (n / 2) * (n + 1)
    } else {
        n * ((n + 1) / 2)
    }
}

fn read_value<'a>(line: &'a str, prefix: &str) -> &'a str {
    line.strip_prefix(prefix)
        .filter(|value| !value.is_empty())
        .unwrap_or_else(|| panic!("Expected a value for {}", prefix.trim_end()))
}
