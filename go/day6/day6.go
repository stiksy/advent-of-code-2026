// Package day6 solves Day 6: Obscured Airfield.
package day6

import (
	"fmt"
	"math"
	"strings"

	"aoc2026/text"
)

type Point struct {
	X, Y int
}

type wires map[int]map[int]struct{}

func CenterLight(manual []string) int {
	wires := parseWires(manual)
	side := int(math.Sqrt(float64(len(wires))))
	if side*side != len(wires) || side%2 == 0 {
		panic("expected an odd square grid of lights")
	}

	var queue []int
	for light, neighbors := range wires {
		if len(neighbors) < 4 {
			queue = append(queue, light)
		}
	}
	if len(queue) == 0 {
		panic("the grid has no perimeter lights")
	}

	visited := make(map[int]struct{}, len(wires))
	for _, light := range queue {
		visited[light] = struct{}{}
	}
	light := queue[0]
	// Starting at the entire perimeter leaves the center as the last light visited.
	for len(queue) > 0 {
		light = queue[0]
		queue = queue[1:]
		for neighbor := range wires[light] {
			if _, known := visited[neighbor]; !known {
				visited[neighbor] = struct{}{}
				queue = append(queue, neighbor)
			}
		}
	}
	if len(visited) != len(wires) {
		panic("the grid contains unreachable lights")
	}
	return light
}

func LightPosition(manual []string, target int, light1, light2, light3 Point) string {
	wires := parseWires(manual)
	corner, found := 0, false
	for light, neighbors := range wires {
		if len(neighbors) == 2 {
			corner, found = light, true
			break
		}
	}
	if !found {
		panic("the grid has no corners")
	}
	fromCorner := distancesFrom(wires, corner)

	adjacentCorner, span := corner, -1
	for light, distance := range fromCorner {
		if light != corner && len(wires[light]) == 2 && (span < 0 || distance < span) {
			adjacentCorner, span = light, distance
		}
	}
	if span < 0 {
		panic("no adjacent corner found")
	}
	fromAdjacent := distancesFrom(wires, adjacentCorner)

	origin := localPosition(1, span, fromCorner, fromAdjacent)
	second := localPosition(2, span, fromCorner, fromAdjacent)
	third := localPosition(3, span, fromCorner, fromAdjacent)
	result := localPosition(target, span, fromCorner, fromAdjacent)
	for _, swap := range []bool{false, true} {
		for _, xSign := range []int{-1, 1} {
			for _, ySign := range []int{-1, 1} {
				if orient(second, origin, light1, swap, xSign, ySign) == light2 &&
					orient(third, origin, light1, swap, xSign, ySign) == light3 {
					position := orient(result, origin, light1, swap, xSign, ySign)
					return fmt.Sprintf("%d,%d", position.X, position.Y)
				}
			}
		}
	}
	panic("the anchor positions do not match the grid")
}

func localPosition(light, span int, fromCorner, fromAdjacent map[int]int) Point {
	distance, known := fromCorner[light]
	adjacentDistance, adjacentKnown := fromAdjacent[light]
	if !known || !adjacentKnown {
		panic(fmt.Sprintf("missing or unreachable light: %d", light))
	}
	// The two corner distances are x + y and (span - x) + y.
	x := (distance - adjacentDistance + span) / 2
	return Point{x, distance - x}
}

func orient(point, origin, anchor Point, swap bool, xSign, ySign int) Point {
	dx := point.X - origin.X
	dy := point.Y - origin.Y
	if swap {
		dx, dy = dy, dx
	}
	return Point{anchor.X + xSign*dx, anchor.Y + ySign*dy}
}

func distancesFrom(wires wires, start int) map[int]int {
	distances := map[int]int{start: 0}
	queue := []int{start}
	for len(queue) > 0 {
		light := queue[0]
		queue = queue[1:]
		nextDistance := distances[light] + 1
		for neighbor := range wires[light] {
			if _, known := distances[neighbor]; !known {
				distances[neighbor] = nextDistance
				queue = append(queue, neighbor)
			}
		}
	}
	return distances
}

func parseWires(manual []string) wires {
	wires := make(wires)
	connect := func(from, to int) {
		if wires[from] == nil {
			wires[from] = make(map[int]struct{})
		}
		wires[from][to] = struct{}{}
	}

	for _, line := range manual {
		source, targets, found := strings.Cut(line, "-")
		if !found {
			panic(fmt.Sprintf("invalid wire entry: %s", line))
		}
		light := int(text.ToInt(source))
		for _, target := range strings.Split(targets, ",") {
			neighbor := int(text.ToInt(target))
			connect(light, neighbor)
			connect(neighbor, light)
		}
	}
	return wires
}
