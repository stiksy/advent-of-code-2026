// Package day2 solves Day 2: Fulminating Farmland.
package day2

import (
	"fmt"
	"strings"
)

const colors = "roygbv"

func TotalDistance(program string) int {
	current := colorIndex('r')
	distance := 0

	for i := 0; i < len(program); i++ {
		next := colorIndex(program[i])

		steps := next - current
		if steps <= 0 {
			steps += len(colors)
		}
		distance += steps
		current = next
	}

	return distance
}

func RearrangedDistance(program string) int {
	var remaining [len(colors)]int
	for i := 0; i < len(program); i++ {
		remaining[colorIndex(program[i])]++
	}

	current := colorIndex('r')
	distance := 0
	for range len(program) {
		for steps := len(colors); steps > 0; steps-- {
			next := (current + steps) % len(colors)
			if remaining[next] > 0 {
				remaining[next]--
				distance += steps
				current = next
				break
			}
		}
	}
	return distance
}

func colorIndex(color byte) int {
	index := strings.IndexByte(colors, color)
	if index < 0 {
		panic(fmt.Sprintf("unknown waypoint color: %c", color))
	}
	return index
}
