// Package day12 solves Day 12: Unfathomable Workshop.
package day12

import (
	"fmt"
	"strings"

	"aoc2026/pq"
)

type room struct {
	template []string
	floor    []string
}

type position struct {
	row, col int64
}

func (p position) shift(down, right int64) position {
	return position{p.row + down, p.col + right}
}

type move struct {
	to    position
	steps int64
}

type link struct {
	from, to position
	steps    int64
}

type doors struct {
	openings []position
	links    []link
}

func MinimumSteps(schematic []string, expansions int) int64 {
	rooms := readRooms(schematic)
	start, found := rooms['T']
	if expansions < 0 || !found {
		panic("expected room T and a nonnegative expansion count")
	}
	roomsPerSide := int64(len(start.template))
	width := int64(len(start.floor))
	summaries := make(map[byte]doors, len(rooms))
	for name, room := range rooms {
		if len(room.floor) != len(start.floor) || len(room.template) != len(start.template) {
			panic("room sizes must match")
		}
		summaries[name] = floorGraph(room.floor).doors(width)
	}

	for range expansions {
		nextWidth := width * roomsPerSide
		expanded := make(map[byte]doors, len(rooms))
		for name, room := range rooms {
			expanded[name] = combine(room.template, summaries, width).doors(nextWidth)
		}
		summaries = expanded
		width = nextWidth
	}

	lastColumn := width*roomsPerSide - 1
	fewest := int64(-1)
	for _, link := range combine(start.template, summaries, width).doors(lastColumn + 1).links {
		crosses := (link.from.col == 0 && link.to.col == lastColumn) ||
			(link.to.col == 0 && link.from.col == lastColumn)
		if crosses && (fewest < 0 || link.steps < fewest) {
			fewest = link.steps
		}
	}
	if fewest < 0 {
		panic("no route across the workshop")
	}
	return fewest
}

func floorGraph(floor []string) *graph {
	g := newGraph()
	for row := range floor {
		for col := range len(floor) {
			switch floor[row][col] {
			case '.':
				g.add(position{int64(row), int64(col)})
			case '#':
			default:
				panic("invalid mundane room tile")
			}
		}
	}
	g.connectAcrossTiles(1)
	return g
}

func combine(template []string, summaries map[byte]doors, width int64) *graph {
	g := newGraph()
	for row := range template {
		for col := range len(template) {
			name := template[row][col]
			doors, found := summaries[name]
			if !found {
				panic(fmt.Sprintf("unknown room: %c", name))
			}
			down := int64(row) * width
			right := int64(col) * width
			for _, opening := range doors.openings {
				g.add(opening.shift(down, right))
			}
			for _, link := range doors.links {
				g.connect(link.from.shift(down, right), link.to.shift(down, right), link.steps)
			}
		}
	}
	g.connectAcrossTiles(width)
	return g
}

func readRooms(schematic []string) map[byte]room {
	var lines []string
	for _, line := range schematic {
		if strings.TrimSpace(line) != "" {
			lines = append(lines, line)
		}
	}

	rooms := make(map[byte]room)
	index := 0
	for index < len(lines) {
		header := lines[index]
		index++
		if len(header) != 9 || !strings.HasPrefix(header, `Room "`) || !strings.HasSuffix(header, `":`) {
			panic("expected a room header")
		}
		name := header[6]
		template := readSquare(lines, index)
		index += len(template)
		floor := readSquare(lines, index)
		index += len(floor)
		if _, duplicate := rooms[name]; duplicate {
			panic(fmt.Sprintf("duplicate room: %c", name))
		}
		rooms[name] = room{template, floor}
	}
	return rooms
}

func readSquare(lines []string, start int) []string {
	if start >= len(lines) || len(lines[start]) > len(lines)-start {
		panic("incomplete room diagram")
	}
	size := len(lines[start])
	square := lines[start : start+size]
	for _, row := range square {
		if len(row) != size {
			panic("expected a square room diagram")
		}
	}
	return square
}

func onEdge(index, width int64) bool {
	return index == 0 || index == width-1
}

type graph struct {
	edges map[position][]move
}

func newGraph() *graph {
	return &graph{edges: make(map[position][]move)}
}

func (g *graph) add(p position) {
	if !g.has(p) {
		g.edges[p] = nil
	}
}

func (g *graph) connect(from, to position, steps int64) {
	g.edges[from] = append(g.edges[from], move{to, steps})
	g.edges[to] = append(g.edges[to], move{from, steps})
}

func (g *graph) connectAcrossTiles(width int64) {
	for p := range g.edges {
		below := p.shift(1, 0)
		right := p.shift(0, 1)
		if p.row%width == width-1 && g.has(below) {
			g.connect(p, below, 1)
		}
		if p.col%width == width-1 && g.has(right) {
			g.connect(p, right, 1)
		}
	}
}

func (g *graph) has(p position) bool {
	_, found := g.edges[p]
	return found
}

// doors returns the useful boundary openings and the shortest links between them.
func (g *graph) doors(width int64) doors {
	var boundary []position
	for p := range g.edges {
		if onEdge(p.row, width) || onEdge(p.col, width) {
			boundary = append(boundary, p)
		}
	}

	var result doors
	seen := make(map[position]bool)
	for _, start := range boundary {
		if seen[start] {
			continue
		}
		firstDistances := g.distancesFrom(start)
		var connected []position
		for _, p := range boundary {
			if _, reached := firstDistances[p]; reached {
				connected = append(connected, p)
				seen[p] = true
			}
		}
		// A lone boundary tile is a dead end unless it can connect outward on two sides.
		if len(connected) == 1 && !(onEdge(start.row, width) && onEdge(start.col, width)) {
			continue
		}
		result.openings = append(result.openings, connected...)
		for i := 0; i+1 < len(connected); i++ {
			from := connected[i]
			distances := firstDistances
			if from != start {
				distances = g.distancesFrom(from)
			}
			for _, to := range connected[i+1:] {
				result.links = append(result.links, link{from, to, distances[to]})
			}
		}
	}
	return result
}

func (g *graph) distancesFrom(start position) map[position]int64 {
	distances := map[position]int64{start: 0}
	queue := pq.New(func(a, b move) bool { return a.steps < b.steps })
	queue.Push(move{start, 0})
	for queue.Len() > 0 {
		current := queue.Pop()
		if current.steps != distances[current.to] {
			continue
		}
		for _, edge := range g.edges[current.to] {
			steps := current.steps + edge.steps
			if known, found := distances[edge.to]; !found || steps < known {
				distances[edge.to] = steps
				queue.Push(move{edge.to, steps})
			}
		}
	}
	return distances
}
