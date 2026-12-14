// Package day8 solves Day 8: Word Pass.
package day8

import (
	"fmt"
	"strings"

	"aoc2026/text"
)

const partTwoOffset = 100_000_000_000_000

func Password(input []string) string {
	return password(input, 0)
}

func DistantPassword(input []string) string {
	return password(input, partTwoOffset)
}

func password(input []string, offset int64) string {
	if len(input) != 3 {
		panic("expected a seed, password start, and password length")
	}

	seed := readValue(input[0], "Seed: ")
	start := text.ToInt(readValue(input[1], "Password start: "))
	length := text.ToInt(readValue(input[2], "Password length: "))
	if start < 1 || length < 1 {
		panic("password start and length must be positive")
	}

	first := start + offset
	last := first + length - 1
	if len(seed) == 1 && last > 2 {
		panic("seed is too short for step 2")
	}

	word := make([]byte, length)
	for i := range word {
		word[i] = letterAt(seed, first+int64(i))
	}
	return string(word)
}

func letterAt(seed string, position int64) byte {
	seedLength := int64(len(seed))
	for position > seedLength {
		appendedPosition := position - seedLength
		step := stepFor(appendedPosition)
		positionInBlock := appendedPosition - triangular(step-1)
		// Step N appends source positions 2N-1 down to N.
		position = 2*step - positionInBlock
	}
	return seed[position-1]
}

func stepFor(appendedPosition int64) int64 {
	low := int64(1)
	// The first 2^32 steps append more letters than a 64-bit integer can index.
	high := min(appendedPosition, 1<<32)
	for low < high {
		middle := (low + high + 1) / 2
		if triangular(middle-1) < appendedPosition {
			low = middle
		} else {
			high = middle - 1
		}
	}
	return low
}

func triangular(n int64) int64 {
	if n%2 == 0 {
		return (n / 2) * (n + 1)
	}
	return n * ((n + 1) / 2)
}

func readValue(line, prefix string) string {
	value, found := strings.CutPrefix(line, prefix)
	if !found || value == "" {
		panic(fmt.Sprintf("expected a value for %s", strings.TrimSpace(prefix)))
	}
	return value
}
