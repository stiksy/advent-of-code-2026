//! Day 11: Sprawling Warehouse.

use crate::text::to_int;

type Range = (i64, i64);

struct Instruction {
    adds: bool,
    value: i64,
    comparison: Option<char>,
    threshold: i64,
}

impl Instruction {
    fn applies_to(&self, acc: i64) -> bool {
        match self.comparison {
            Some('<') => acc < self.threshold,
            Some('>') => acc > self.threshold,
            _ => true,
        }
    }
}

pub fn location_id(program: &[String], item: i64) -> i64 {
    let mut acc = item;
    for line in program {
        let instruction = parse(line);
        if instruction.applies_to(acc) {
            acc = if instruction.adds {
                acc + instruction.value
            } else {
                instruction.value - acc
            };
        }
    }
    acc
}

pub fn count_matching_locations(program: &[String], item: i64) -> i64 {
    let mut ranges: Vec<Range> = vec![(item, item)];
    for line in program.iter().rev() {
        let instruction = parse(line);
        let value = instruction.value;
        let threshold = instruction.threshold;
        let mut predecessors = Vec::new();

        for &(range_first, range_last) in &ranges {
            let (first, last) = if instruction.adds {
                (range_first - value, range_last - value)
            } else {
                (value - range_last, value - range_first)
            };

            // The inverse must satisfy the condition; an unchanged predecessor must fail it.
            match instruction.comparison {
                Some('<') => {
                    add_range(&mut predecessors, first, last.min(threshold - 1));
                    add_range(&mut predecessors, range_first.max(threshold), range_last);
                }
                Some('>') => {
                    add_range(&mut predecessors, first.max(threshold + 1), last);
                    add_range(&mut predecessors, range_first, range_last.min(threshold));
                }
                _ => add_range(&mut predecessors, first, last),
            }
        }
        ranges = merge_ranges(predecessors);
    }

    ranges.iter().map(|&(first, last)| last - first + 1).sum()
}

fn parse(line: &str) -> Instruction {
    let tokens: Vec<&str> = line.split_whitespace().collect();
    let (adds, value, condition) = match tokens[..] {
        ["acc", "=", "acc", "+", value, ref condition @ ..] => (true, value, condition),
        ["acc", "=", value, "-", "acc", ref condition @ ..] => (false, value, condition),
        _ => panic!("Invalid accumulator instruction: {line}"),
    };
    let (comparison, threshold) = match *condition {
        [] => (None, 0),
        ["if", "acc", "<", threshold] => (Some('<'), to_int(threshold)),
        ["if", "acc", ">", threshold] => (Some('>'), to_int(threshold)),
        _ => panic!("Invalid accumulator instruction: {line}"),
    };
    Instruction {
        adds,
        value: to_int(value),
        comparison,
        threshold,
    }
}

fn add_range(ranges: &mut Vec<Range>, first: i64, last: i64) {
    if first <= last {
        ranges.push((first, last));
    }
}

fn merge_ranges(mut ranges: Vec<Range>) -> Vec<Range> {
    ranges.sort_unstable_by_key(|&(first, _)| first);
    let mut merged: Vec<Range> = Vec::new();
    for (first, last) in ranges {
        match merged.last_mut() {
            Some(previous) if first <= previous.1 + 1 => previous.1 = previous.1.max(last),
            _ => merged.push((first, last)),
        }
    }
    merged
}
