// Package day10 solves Day 10: Icy Expanse.
package day10

import (
	"encoding/binary"
	"strings"

	"aoc2026/pq"
)

var (
	rowStep = [4]int{-1, 1, 0, 0}
	colStep = [4]int{0, 0, -1, 1}
)

type region struct {
	moves            [][4]int
	starts           []int
	shelterDistances []int
}

type searchStep struct {
	positions []byte // four bytes per robot, so that the positions can be a map key
	commands  int
	estimate  int
}

func MinimumMovesProduct(lines []string) int64 {
	return regionProduct(lines, func(r region) int64 {
		var moves int64
		for _, start := range r.starts {
			moves += int64(r.shelterDistances[start])
		}
		return moves
	})
}

func MinimumBroadcastsProduct(lines []string) int64 {
	return regionProduct(lines, minimumBroadcasts)
}

func regionProduct(lines []string, solve func(region) int64) int64 {
	product := int64(1)
	start := 0
	for end := 0; end <= len(lines); end++ {
		if end == len(lines) || strings.TrimSpace(lines[end]) == "" {
			if start < end {
				product *= solve(readRegion(lines[start:end]))
			}
			start = end + 1
		}
	}
	return product
}

func readRegion(rows []string) region {
	height := len(rows)
	width := len(rows[0])
	for _, line := range rows {
		if len(line) != width {
			panic("expected a rectangular region")
		}
	}

	r := region{moves: make([][4]int, height*width)}
	var shelters []int
	for row := 0; row < height; row++ {
		for col := 0; col < width; col++ {
			cell := row*width + col
			tile := rows[row][col]
			if tile == '#' {
				continue
			}
			if tile == '@' {
				r.starts = append(r.starts, cell)
			} else if tile == 'S' {
				shelters = append(shelters, cell)
			}

			for direction := 0; direction < 4; direction++ {
				nextRow := row + rowStep[direction]
				nextCol := col + colStep[direction]
				canMove := nextRow >= 0 && nextRow < height && nextCol >= 0 && nextCol < width &&
					rows[nextRow][nextCol] != '#'
				if canMove {
					r.moves[cell][direction] = nextRow*width + nextCol
				} else {
					r.moves[cell][direction] = cell
				}
			}
		}
	}

	r.shelterDistances = distancesFrom(r.moves, shelters)
	checkIsolatedRobots(r.moves, r.starts)
	for _, start := range r.starts {
		if r.shelterDistances[start] < 0 {
			panic("robot cannot reach a shelter")
		}
	}
	return r
}

func distancesFrom(moves [][4]int, queue []int) []int {
	distances := make([]int, len(moves))
	for cell := range distances {
		distances[cell] = -1
	}
	for _, start := range queue {
		distances[start] = 0
	}

	for len(queue) > 0 {
		cell := queue[0]
		queue = queue[1:]
		for _, next := range moves[cell] {
			if distances[next] < 0 {
				distances[next] = distances[cell] + 1
				queue = append(queue, next)
			}
		}
	}
	return distances
}

func checkIsolatedRobots(moves [][4]int, starts []int) {
	visited := make([]bool, len(moves))
	var queue []int
	for _, start := range starts {
		if visited[start] {
			panic("expected robots to be in separate areas")
		}
		visited[start] = true
		queue = append(queue, start)
		for len(queue) > 0 {
			cell := queue[0]
			queue = queue[1:]
			for _, next := range moves[cell] {
				if !visited[next] {
					visited[next] = true
					queue = append(queue, next)
				}
			}
		}
	}
}

func minimumBroadcasts(r region) int64 {
	// The queue gives the lowest estimate first, then the most commands sent.
	queue := pq.New(func(a, b searchStep) bool {
		if a.estimate != b.estimate {
			return a.estimate < b.estimate
		}
		return a.commands > b.commands
	})
	start := make([]byte, 0, 4*len(r.starts))
	for _, cell := range r.starts {
		start = binary.LittleEndian.AppendUint32(start, uint32(cell))
	}
	best := map[string]int{string(start): 0}
	queue.Push(searchStep{start, 0, remainingMoves(r, start)})

	for queue.Len() > 0 {
		step := queue.Pop()
		if step.commands != best[string(step.positions)] {
			continue
		}
		if step.estimate == step.commands {
			return int64(step.commands)
		}

		commands := step.commands + 1
		for direction := 0; direction < 4; direction++ {
			next := make([]byte, 0, len(step.positions))
			for robot := 0; robot < len(step.positions); robot += 4 {
				cell := binary.LittleEndian.Uint32(step.positions[robot:])
				next = binary.LittleEndian.AppendUint32(next, uint32(r.moves[cell][direction]))
			}
			if known, found := best[string(next)]; !found || commands < known {
				best[string(next)] = commands
				queue.Push(searchStep{next, commands, commands + remainingMoves(r, next)})
			}
		}
	}
	panic("no broadcast sequence brings every robot to shelter")
}

func remainingMoves(r region, positions []byte) int {
	// Each broadcast can bring a robot at most one step closer to its nearest shelter.
	farthest := 0
	for robot := 0; robot < len(positions); robot += 4 {
		cell := binary.LittleEndian.Uint32(positions[robot:])
		farthest = max(farthest, r.shelterDistances[cell])
	}
	return farthest
}
