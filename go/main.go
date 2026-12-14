// Runs every Advent of Code 2026 solution.
//
// Usage: aoc [inputs_dir] [iterations]
//
// With iterations, it runs the whole suite that many times and prints one line
// per part: label, answer, and the time of each run in nanoseconds.
package main

import (
	"bufio"
	"fmt"
	"os"
	"path/filepath"
	"runtime/debug"
	"strconv"
	"strings"
	"time"

	"aoc2026/day1"
	"aoc2026/day10"
	"aoc2026/day11"
	"aoc2026/day12"
	"aoc2026/day2"
	"aoc2026/day3"
	"aoc2026/day4"
	"aoc2026/day5"
	"aoc2026/day6"
	"aoc2026/day7"
	"aoc2026/day8"
	"aoc2026/day9"
)

type part struct {
	label string
	solve func() string
}

func main() {
	// The searches make much short-lived memory. With a higher target, the
	// garbage collector runs less often. An explicit GOGC value stays in effect.
	if os.Getenv("GOGC") == "" {
		debug.SetGCPercent(400)
	}

	inputs := "inputs"
	if len(os.Args) > 1 {
		inputs = os.Args[1]
	}
	parts := buildParts(inputs)

	if len(os.Args) > 2 {
		iterations, err := strconv.Atoi(os.Args[2])
		if err != nil {
			fail(err)
		}
		benchmark(parts, iterations)
	} else {
		runOnce(parts)
	}
}

func buildParts(inputs string) []part {
	ids := readLines(inputs, "day1.txt")
	program := readLines(inputs, "day2.txt")[0]
	forest := readLines(inputs, "day3.txt")
	barcodes := readLines(inputs, "day4.txt")
	buttons := strings.Join(readLines(inputs, "day5.txt"), " ")
	wires := readLines(inputs, "day6.txt")
	instructions := readLines(inputs, "day7.txt")
	passwordInput := readLines(inputs, "day8.txt")
	mainboard := readLines(inputs, "day9.txt")
	regions := readLines(inputs, "day10.txt")
	logistics := readLines(inputs, "day11.txt")
	workshop := readLines(inputs, "day12.txt")

	number := func(value int64) string { return strconv.FormatInt(value, 10) }
	return []part{
		{"Day 1 part 1", func() string { return number(day1.MultiplyThreeMostCommonIDs(ids)) }},
		{"Day 1 part 2", func() string { return number(day1.MultiplyThreeLeastCommonIDs(ids)) }},
		{"Day 2 part 1", func() string { return strconv.Itoa(day2.TotalDistance(program)) }},
		{"Day 2 part 2", func() string { return strconv.Itoa(day2.RearrangedDistance(program)) }},
		{"Day 3 part 1", func() string { return strconv.Itoa(day3.CountSquares(forest)) }},
		{"Day 3 part 2", func() string { return strconv.Itoa(day3.CountSquaresIncludingRotated(forest)) }},
		{"Day 4 part 1", func() string { return strconv.Itoa(day4.TotalInstructions(barcodes)) }},
		{"Day 4 part 2", func() string { return strconv.Itoa(day4.InstructionsForJoinedBarcode(barcodes)) }},
		{"Day 5 part 1", func() string { return number(day5.SumReachableValues(buttons)) }},
		{"Day 5 part 2", func() string { return number(day5.SumReachableFourDigitValues(buttons)) }},
		{"Day 6 part 1", func() string { return strconv.Itoa(day6.CenterLight(wires)) }},
		{"Day 6 part 2", func() string {
			return day6.LightPosition(wires, 2026, day6.Point{X: 47, Y: 30}, day6.Point{X: 29, Y: 59}, day6.Point{X: 56, Y: 35})
		}},
		{"Day 7 part 1", func() string { return day7.ShovelPosition(instructions) }},
		{"Day 7 part 2", func() string { return day7.BuriedPosition(instructions) }},
		{"Day 8 part 1", func() string { return day8.Password(passwordInput) }},
		{"Day 8 part 2", func() string { return day8.DistantPassword(passwordInput) }},
		{"Day 9 part 1", func() string { return number(day9.PartialPrintTime(mainboard)) }},
		{"Day 9 part 2", func() string { return number(day9.FullPrintTime(mainboard)) }},
		{"Day 10 part 1", func() string { return number(day10.MinimumMovesProduct(regions)) }},
		{"Day 10 part 2", func() string { return number(day10.MinimumBroadcastsProduct(regions)) }},
		{"Day 11 part 1", func() string { return number(day11.LocationID(logistics, 2026)) }},
		{"Day 11 part 2", func() string { return number(day11.CountMatchingLocations(logistics, 2026)) }},
		{"Day 12 part 1", func() string { return number(day12.MinimumSteps(workshop, 8)) }},
	}
}

func runOnce(parts []part) {
	for _, part := range parts {
		start := time.Now()
		answer := part.solve()
		elapsedMillis := float64(time.Since(start).Nanoseconds()) / 1_000_000
		fmt.Printf("%s: %s in %.3fms\n", part.label, answer, elapsedMillis)
	}
}

func benchmark(parts []part, iterations int) {
	answers := make([]string, len(parts))
	samples := make([][]int64, len(parts))
	for index := range samples {
		samples[index] = make([]int64, iterations)
	}

	for iteration := range iterations {
		for index, part := range parts {
			start := time.Now()
			answer := part.solve()
			elapsed := time.Since(start)

			samples[index][iteration] = elapsed.Nanoseconds()
			if iteration == 0 {
				answers[index] = answer
			} else if answers[index] != answer {
				fail(fmt.Errorf("%s changed its answer to %s", part.label, answer))
			}
		}
		if (iteration+1)%100 == 0 {
			fmt.Fprintf(os.Stderr, "go: %d/%d\n", iteration+1, iterations)
		}
	}

	output := bufio.NewWriter(os.Stdout)
	defer output.Flush()
	for index, part := range parts {
		fmt.Fprintf(output, "%s\t%s\t", part.label, answers[index])
		for iteration, sample := range samples[index] {
			if iteration > 0 {
				output.WriteByte(' ')
			}
			output.WriteString(strconv.FormatInt(sample, 10))
		}
		output.WriteByte('\n')
	}
}

func readLines(directory, name string) []string {
	data, err := os.ReadFile(filepath.Join(directory, name))
	if err != nil {
		fail(err)
	}
	return strings.Split(strings.TrimSuffix(string(data), "\n"), "\n")
}

func fail(err error) {
	fmt.Fprintln(os.Stderr, "error:", err)
	os.Exit(1)
}
