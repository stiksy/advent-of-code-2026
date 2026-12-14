// Package day11 solves Day 11: Sprawling Warehouse.
package day11

import (
	"cmp"
	"fmt"
	"slices"
	"strings"

	"aoc2026/text"
)

type instruction struct {
	adds       bool
	value      int64
	comparison byte
	threshold  int64
}

func (i instruction) appliesTo(acc int64) bool {
	switch i.comparison {
	case '<':
		return acc < i.threshold
	case '>':
		return acc > i.threshold
	}
	return true
}

type span struct {
	first, last int64
}

func LocationID(program []string, item int64) int64 {
	acc := item
	for _, line := range program {
		instruction := parse(line)
		if instruction.appliesTo(acc) {
			if instruction.adds {
				acc += instruction.value
			} else {
				acc = instruction.value - acc
			}
		}
	}
	return acc
}

func CountMatchingLocations(program []string, item int64) int64 {
	ranges := []span{{item, item}}
	for _, line := range slices.Backward(program) {
		instruction := parse(line)
		value, threshold := instruction.value, instruction.threshold
		var predecessors []span

		for _, r := range ranges {
			first, last := r.first-value, r.last-value
			if !instruction.adds {
				first, last = value-r.last, value-r.first
			}

			// The inverse must satisfy the condition; an unchanged predecessor must fail it.
			switch instruction.comparison {
			case '<':
				predecessors = addRange(predecessors, first, min(last, threshold-1))
				predecessors = addRange(predecessors, max(r.first, threshold), r.last)
			case '>':
				predecessors = addRange(predecessors, max(first, threshold+1), last)
				predecessors = addRange(predecessors, r.first, min(r.last, threshold))
			default:
				predecessors = addRange(predecessors, first, last)
			}
		}
		ranges = mergeRanges(predecessors)
	}

	var count int64
	for _, r := range ranges {
		count += r.last - r.first + 1
	}
	return count
}

func parse(line string) instruction {
	tokens := strings.Fields(line)
	conditional := len(tokens) == 9 && tokens[5] == "if" && tokens[6] == "acc" &&
		(tokens[7] == "<" || tokens[7] == ">")
	if !(len(tokens) == 5 || conditional) || tokens[0] != "acc" || tokens[1] != "=" {
		panic(fmt.Sprintf("invalid accumulator instruction: %s", line))
	}

	var parsed instruction
	switch {
	case tokens[2] == "acc" && tokens[3] == "+":
		parsed.adds = true
		parsed.value = text.ToInt(tokens[4])
	case tokens[3] == "-" && tokens[4] == "acc":
		parsed.value = text.ToInt(tokens[2])
	default:
		panic(fmt.Sprintf("invalid accumulator instruction: %s", line))
	}

	if conditional {
		parsed.comparison = tokens[7][0]
		parsed.threshold = text.ToInt(tokens[8])
	}
	return parsed
}

func addRange(ranges []span, first, last int64) []span {
	if first <= last {
		ranges = append(ranges, span{first, last})
	}
	return ranges
}

func mergeRanges(ranges []span) []span {
	slices.SortFunc(ranges, func(a, b span) int { return cmp.Compare(a.first, b.first) })
	var merged []span
	for _, r := range ranges {
		if len(merged) == 0 || r.first > merged[len(merged)-1].last+1 {
			merged = append(merged, r)
		} else {
			previous := &merged[len(merged)-1]
			previous.last = max(previous.last, r.last)
		}
	}
	return merged
}
