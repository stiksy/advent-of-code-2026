// Package day5 solves Day 5: Rhythmic Factory.
package day5

import (
	"fmt"
	"math"
	"strconv"
	"strings"

	"aoc2026/text"
)

const maxDisplayValue = 9999

type button func(value int64) int64

func SumReachableValues(labels string) int64 {
	return sumReachableValues(labels, 3, math.MaxInt64)
}

func SumReachableFourDigitValues(labels string) int64 {
	// A shortest path cannot revisit a display value, so at most 9999 presses are needed.
	return sumReachableValues(labels, maxDisplayValue, maxDisplayValue)
}

func sumReachableValues(labels string, maxPresses int, maxValue int64) int64 {
	var buttons []button
	for _, label := range strings.Fields(labels) {
		buttons = append(buttons, parseButton(label))
	}

	frontier := map[int64]struct{}{0: {}}
	seen := map[int64]struct{}{0: {}}
	var sum int64

	for presses := 0; presses < maxPresses && len(frontier) > 0; presses++ {
		next := make(map[int64]struct{})
		for value := range frontier {
			for _, press := range buttons {
				result := press(value)
				if result > maxValue {
					continue
				}
				if _, known := seen[result]; !known {
					seen[result] = struct{}{}
					next[result] = struct{}{}
					sum += result
				}
			}
		}
		frontier = next
	}

	return sum
}

func parseButton(label string) button {
	if len(label) < 2 || label[0] != '[' || label[len(label)-1] != ']' {
		panic(fmt.Sprintf("invalid button: %s", label))
	}

	name := label[1 : len(label)-1]
	switch {
	case name == "oct":
		return func(value int64) int64 { return text.ToInt(strconv.FormatInt(value, 8)) }
	case name == "bksp":
		return func(value int64) int64 { return value / 10 }
	case isNumber(name):
		return func(value int64) int64 { return text.ToInt(strconv.FormatInt(value, 10) + name) }
	case strings.HasPrefix(name, "*") && isNumber(name[1:]):
		factor := text.ToInt(name[1:])
		return func(value int64) int64 { return value * factor }
	case strings.HasPrefix(name, "/") && isNumber(name[1:]) && name[1] != '0':
		divisor := text.ToInt(name[1:])
		return func(value int64) int64 { return value / divisor }
	case len(name) == 4 && name[1:3] == "->" && isNumber(name[:1]) && isNumber(name[3:]):
		from, to := name[:1], name[3:]
		return func(value int64) int64 {
			return text.ToInt(strings.ReplaceAll(strconv.FormatInt(value, 10), from, to))
		}
	}
	panic(fmt.Sprintf("invalid button: [%s]", name))
}

func isNumber(text string) bool {
	if text == "" {
		return false
	}
	for i := 0; i < len(text); i++ {
		if text[i] < '0' || text[i] > '9' {
			return false
		}
	}
	return true
}
