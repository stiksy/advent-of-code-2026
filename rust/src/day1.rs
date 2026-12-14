//! Day 1: Dusty Shed.

use std::cmp::Reverse;
use std::collections::HashMap;

use crate::text::to_int;

pub fn multiply_three_most_common_ids(lines: &[String]) -> i64 {
    multiply_three_ids(lines, true)
}

pub fn multiply_three_least_common_ids(lines: &[String]) -> i64 {
    multiply_three_ids(lines, false)
}

fn multiply_three_ids(lines: &[String], most_common: bool) -> i64 {
    let mut counts: HashMap<i64, u32> = HashMap::new();
    for line in lines {
        *counts.entry(to_int(line)).or_default() += 1;
    }

    assert!(counts.len() >= 3, "Expected at least three distinct IDs");

    let mut entries: Vec<(i64, u32)> = counts.into_iter().collect();
    if most_common {
        entries.sort_by_key(|&(_, count)| Reverse(count));
    } else {
        entries.sort_by_key(|&(_, count)| count);
    }

    entries[..3].iter().map(|&(id, _)| id).product()
}
