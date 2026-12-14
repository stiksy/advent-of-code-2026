// Package day1 solves Day 1: Dusty Shed.
package day1

import (
	"cmp"
	"slices"

	"aoc2026/text"
)

func MultiplyThreeMostCommonIDs(lines []string) int64 {
	return multiplyThreeIDs(lines, true)
}

func MultiplyThreeLeastCommonIDs(lines []string) int64 {
	return multiplyThreeIDs(lines, false)
}

func multiplyThreeIDs(lines []string, mostCommon bool) int64 {
	counts := make(map[int64]int)
	for _, line := range lines {
		counts[text.ToInt(line)]++
	}

	if len(counts) < 3 {
		panic("expected at least three distinct IDs")
	}

	ids := make([]int64, 0, len(counts))
	for id := range counts {
		ids = append(ids, id)
	}
	slices.SortFunc(ids, func(a, b int64) int {
		if mostCommon {
			return cmp.Compare(counts[b], counts[a])
		}
		return cmp.Compare(counts[a], counts[b])
	})

	return ids[0] * ids[1] * ids[2]
}
