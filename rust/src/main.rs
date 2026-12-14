//! Runs every Advent of Code 2026 solution.
//!
//! Usage: aoc [inputs_dir] [iterations]
//!
//! With iterations, it runs the whole suite that many times and prints one line
//! per part: label, answer, and the time of each run in nanoseconds.

mod day1;
mod day10;
mod day11;
mod day12;
mod day2;
mod day3;
mod day4;
mod day5;
mod day6;
mod day7;
mod day8;
mod day9;
mod fast_hash;
mod text;

use std::time::Instant;
use std::{env, fs, process};

type Part<'a> = (&'static str, Box<dyn Fn() -> String + 'a>);

fn part<'a>(label: &'static str, solve: impl Fn() -> String + 'a) -> Part<'a> {
    (label, Box::new(solve))
}

fn main() {
    let args: Vec<String> = env::args().collect();
    let inputs = args.get(1).map_or("inputs", String::as_str);

    let ids = read_lines(inputs, "day1.txt");
    let program = read_lines(inputs, "day2.txt").swap_remove(0);
    let forest = read_lines(inputs, "day3.txt");
    let barcodes = read_lines(inputs, "day4.txt");
    let buttons = read_lines(inputs, "day5.txt").join(" ");
    let wires = read_lines(inputs, "day6.txt");
    let instructions = read_lines(inputs, "day7.txt");
    let password_input = read_lines(inputs, "day8.txt");
    let mainboard = read_lines(inputs, "day9.txt");
    let regions = read_lines(inputs, "day10.txt");
    let logistics = read_lines(inputs, "day11.txt");
    let workshop = read_lines(inputs, "day12.txt");

    let parts = vec![
        part("Day 1 part 1", || {
            day1::multiply_three_most_common_ids(&ids).to_string()
        }),
        part("Day 1 part 2", || {
            day1::multiply_three_least_common_ids(&ids).to_string()
        }),
        part("Day 2 part 1", || {
            day2::total_distance(&program).to_string()
        }),
        part("Day 2 part 2", || {
            day2::rearranged_distance(&program).to_string()
        }),
        part("Day 3 part 1", || day3::count_squares(&forest).to_string()),
        part("Day 3 part 2", || {
            day3::count_squares_including_rotated(&forest).to_string()
        }),
        part("Day 4 part 1", || {
            day4::total_instructions(&barcodes).to_string()
        }),
        part("Day 4 part 2", || {
            day4::instructions_for_joined_barcode(&barcodes).to_string()
        }),
        part("Day 5 part 1", || {
            day5::sum_reachable_values(&buttons).to_string()
        }),
        part("Day 5 part 2", || {
            day5::sum_reachable_four_digit_values(&buttons).to_string()
        }),
        part("Day 6 part 1", || day6::center_light(&wires).to_string()),
        part("Day 6 part 2", || {
            day6::light_position(&wires, 2026, (47, 30), (29, 59), (56, 35))
        }),
        part("Day 7 part 1", || day7::shovel_position(&instructions)),
        part("Day 7 part 2", || day7::buried_position(&instructions)),
        part("Day 8 part 1", || day8::password(&password_input)),
        part("Day 8 part 2", || day8::distant_password(&password_input)),
        part("Day 9 part 1", || {
            day9::partial_print_time(&mainboard).to_string()
        }),
        part("Day 9 part 2", || {
            day9::full_print_time(&mainboard).to_string()
        }),
        part("Day 10 part 1", || {
            day10::minimum_moves_product(&regions).to_string()
        }),
        part("Day 10 part 2", || {
            day10::minimum_broadcasts_product(&regions).to_string()
        }),
        part("Day 11 part 1", || {
            day11::location_id(&logistics, 2026).to_string()
        }),
        part("Day 11 part 2", || {
            day11::count_matching_locations(&logistics, 2026).to_string()
        }),
        part("Day 12 part 1", || {
            day12::minimum_steps(&workshop, 8).to_string()
        }),
    ];

    match args.get(2) {
        Some(iterations) => {
            let iterations = iterations.parse().unwrap_or_else(|_| {
                eprintln!("error: iterations must be a number");
                process::exit(1);
            });
            benchmark(&parts, iterations);
        }
        None => run_once(&parts),
    }
}

fn run_once(parts: &[Part]) {
    for (label, solve) in parts {
        let start = Instant::now();
        let answer = solve();
        let elapsed_millis = start.elapsed().as_secs_f64() * 1000.0;
        println!("{label}: {answer} in {elapsed_millis:.3}ms");
    }
}

fn benchmark(parts: &[Part], iterations: usize) {
    let mut answers = vec![String::new(); parts.len()];
    let mut samples = vec![vec![0u128; iterations]; parts.len()];

    for iteration in 0..iterations {
        for (index, (label, solve)) in parts.iter().enumerate() {
            let start = Instant::now();
            let answer = solve();
            let elapsed = start.elapsed();

            samples[index][iteration] = elapsed.as_nanos();
            if iteration == 0 {
                answers[index] = answer;
            } else if answers[index] != answer {
                eprintln!("error: {label} changed its answer to {answer}");
                process::exit(1);
            }
        }
        if (iteration + 1) % 100 == 0 {
            eprintln!("rust: {}/{iterations}", iteration + 1);
        }
    }

    let mut output = String::new();
    for (index, (label, _)) in parts.iter().enumerate() {
        let times: Vec<String> = samples[index].iter().map(u128::to_string).collect();
        output.push_str(&format!(
            "{label}\t{}\t{}\n",
            answers[index],
            times.join(" ")
        ));
    }
    print!("{output}");
}

fn read_lines(directory: &str, name: &str) -> Vec<String> {
    let path = format!("{directory}/{name}");
    match fs::read_to_string(&path) {
        Ok(text) => text.lines().map(String::from).collect(),
        Err(error) => {
            eprintln!("error: cannot read {path}: {error}");
            process::exit(1);
        }
    }
}
