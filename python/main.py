"""Runs every Advent of Code 2026 solution.

Usage: main.py [inputs_dir] [iterations]

With iterations, it runs the whole suite that many times and prints one line
per part: label, answer, and the time of each run in nanoseconds.
"""
import gc
import sys
import time
from pathlib import Path

import day1
import day2
import day3
import day4
import day5
import day6
import day7
import day8
import day9
import day10
import day11
import day12


def read_lines(directory, name):
    return (directory / name).read_text().splitlines()


def build_parts(inputs):
    ids = read_lines(inputs, "day1.txt")
    program = read_lines(inputs, "day2.txt")[0]
    forest = read_lines(inputs, "day3.txt")
    barcodes = read_lines(inputs, "day4.txt")
    buttons = " ".join(read_lines(inputs, "day5.txt"))
    wires = read_lines(inputs, "day6.txt")
    instructions = read_lines(inputs, "day7.txt")
    password_input = read_lines(inputs, "day8.txt")
    mainboard = read_lines(inputs, "day9.txt")
    regions = read_lines(inputs, "day10.txt")
    logistics = read_lines(inputs, "day11.txt")
    workshop = read_lines(inputs, "day12.txt")

    return [
        ("Day 1 part 1", lambda: day1.multiply_three_most_common_ids(ids)),
        ("Day 1 part 2", lambda: day1.multiply_three_least_common_ids(ids)),
        ("Day 2 part 1", lambda: day2.total_distance(program)),
        ("Day 2 part 2", lambda: day2.rearranged_distance(program)),
        ("Day 3 part 1", lambda: day3.count_squares(forest)),
        ("Day 3 part 2", lambda: day3.count_squares_including_rotated(forest)),
        ("Day 4 part 1", lambda: day4.total_instructions(barcodes)),
        ("Day 4 part 2", lambda: day4.instructions_for_joined_barcode(barcodes)),
        ("Day 5 part 1", lambda: day5.sum_reachable_values(buttons)),
        ("Day 5 part 2", lambda: day5.sum_reachable_four_digit_values(buttons)),
        ("Day 6 part 1", lambda: day6.center_light(wires)),
        ("Day 6 part 2", lambda: day6.light_position(wires, 2026, (47, 30), (29, 59), (56, 35))),
        ("Day 7 part 1", lambda: day7.shovel_position(instructions)),
        ("Day 7 part 2", lambda: day7.buried_position(instructions)),
        ("Day 8 part 1", lambda: day8.password(password_input)),
        ("Day 8 part 2", lambda: day8.distant_password(password_input)),
        ("Day 9 part 1", lambda: day9.partial_print_time(mainboard)),
        ("Day 9 part 2", lambda: day9.full_print_time(mainboard)),
        ("Day 10 part 1", lambda: day10.minimum_moves_product(regions)),
        ("Day 10 part 2", lambda: day10.minimum_broadcasts_product(regions)),
        ("Day 11 part 1", lambda: day11.location_id(logistics, 2026)),
        ("Day 11 part 2", lambda: day11.count_matching_locations(logistics, 2026)),
        ("Day 12 part 1", lambda: day12.minimum_steps(workshop, 8)),
    ]


def run_once(parts):
    for label, solve in parts:
        start = time.perf_counter_ns()
        answer = solve()
        elapsed_millis = (time.perf_counter_ns() - start) / 1_000_000
        print(f"{label}: {answer} in {elapsed_millis:.3f}ms")


def benchmark(parts, iterations):
    answers = [None] * len(parts)
    samples = [[0] * iterations for _ in parts]
    clock = time.perf_counter_ns

    for iteration in range(iterations):
        for part, (label, solve) in enumerate(parts):
            start = clock()
            answer = str(solve())
            elapsed = clock() - start

            samples[part][iteration] = elapsed
            if answers[part] is None:
                answers[part] = answer
            elif answers[part] != answer:
                raise RuntimeError(f"{label} changed its answer to {answer}")
        if (iteration + 1) % 100 == 0:
            print(f"python: {iteration + 1}/{iterations}", file=sys.stderr)

    for (label, _), answer, times in zip(parts, answers, samples):
        print(f"{label}\t{answer}\t{' '.join(map(str, times))}")


def main():
    # Reference counts release almost all memory.
    # The cycle collector costs more time than it saves here.
    gc.disable()

    default_inputs = Path(__file__).resolve().parent.parent / "inputs"
    inputs = Path(sys.argv[1]) if len(sys.argv) > 1 else default_inputs
    parts = build_parts(inputs)
    if len(sys.argv) > 2:
        benchmark(parts, int(sys.argv[2]))
    else:
        run_once(parts)


if __name__ == "__main__":
    main()
