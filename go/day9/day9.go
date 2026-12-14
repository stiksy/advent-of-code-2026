// Package day9 solves Day 9: Peaceful Parlor.
package day9

import (
	"fmt"
	"math/bits"
)

const (
	north = 1 << iota
	east
	south
	west
)

const damaged = -1

var (
	rowStep = [4]int{-1, 0, 1, 0}
	colStep = [4]int{0, 1, 0, -1}
)

func PartialPrintTime(layout []string) int64 {
	board := readBoard(layout)
	for changed := true; changed; {
		changed = false
		for row := range board {
			for col := range board[row] {
				if board[row][col] == damaged {
					if trace := deduceTrace(board, row, col); trace != damaged {
						board[row][col] = trace
						changed = true
					}
				}
			}
		}
	}

	return printTime(board)
}

func FullPrintTime(layout []string) int64 {
	board := readBoard(layout)
	newCircuit(board).complete(board)
	return printTime(board)
}

func printTime(board [][]int) int64 {
	var time int64
	for row := range board {
		for col, trace := range board[row] {
			time += int64(baseTime(trace)) * int64(1+row+1000*col)
		}
	}
	return time
}

type circuit struct {
	connected  []int
	undecided  []int
	components []int
	step       [4]int
	traceCount int
}

func newCircuit(board [][]int) *circuit {
	width := len(board[0])
	cells := len(board) * width
	c := &circuit{
		connected:  make([]int, cells),
		undecided:  make([]int, cells),
		components: make([]int, cells),
		step:       [4]int{-width, 1, width, -1},
	}
	for cell := range c.components {
		c.components[cell] = -1
	}
	for _, line := range board {
		for _, tile := range line {
			if tile != 0 {
				c.traceCount++
			}
		}
	}
	if c.traceCount == 0 {
		panic("the board has no traces")
	}

	for row := range board {
		for col := 0; col < width; col++ {
			cell := row*width + col
			tile := board[row][col]
			if col+1 < width {
				c.addEdge(cell, 1, tile, board[row][col+1])
			}
			if row+1 < len(board) {
				c.addEdge(cell, 2, tile, board[row+1][col])
			}
		}
	}
	return c
}

func (c *circuit) addEdge(cell, direction, tile, neighbor int) {
	bit := 1 << direction
	opposite := 1 << ((direction + 2) % 4)
	if tile&bit == 0 || neighbor&opposite == 0 {
		return
	}

	next := cell + c.step[direction]
	if tile == damaged && neighbor == damaged {
		c.undecided[cell] |= bit
		c.undecided[next] |= opposite
	} else {
		c.connect(cell, direction)
	}
}

func (c *circuit) complete(board [][]int) {
	width := len(board[0])
	for changed := true; changed; {
		changed = false
		for cell := range c.connected {
			tile := board[cell/width][cell%width]
			if tile != damaged {
				if c.connected[cell] != tile {
					panic("undamaged trace has a missing connection")
				}
				continue
			}

			for edges := c.undecided[cell]; edges != 0; edges &= edges - 1 {
				direction := bits.TrailingZeros(uint(edges))
				root := c.root(cell)
				if root == c.root(cell+c.step[direction]) && -c.components[root] < c.traceCount {
					c.removeOption(cell, direction)
					changed = true
				}
			}

			degree := bits.OnesCount(uint(c.connected[cell]))
			available := degree + bits.OnesCount(uint(c.undecided[cell]))
			if degree > 2 || available < 2 {
				panic("cannot give every trace two connections")
			}
			if degree == 2 || available == 2 {
				for edges := c.undecided[cell]; edges != 0; edges &= edges - 1 {
					direction := bits.TrailingZeros(uint(edges))
					c.removeOption(cell, direction)
					if degree < 2 {
						c.connect(cell, direction)
					}
					changed = true
				}
			}
		}
	}

	for cell := range c.connected {
		tile := &board[cell/width][cell%width]
		if *tile != 0 && (bits.OnesCount(uint(c.connected[cell])) != 2 || -c.components[c.root(cell)] != c.traceCount) {
			panic("could not deduce a single complete circuit")
		}
		*tile = c.connected[cell]
	}
}

func (c *circuit) removeOption(cell, direction int) {
	c.undecided[cell] &^= 1 << direction
	c.undecided[cell+c.step[direction]] &^= 1 << ((direction + 2) % 4)
}

func (c *circuit) connect(cell, direction int) {
	next := cell + c.step[direction]
	a := c.root(cell)
	b := c.root(next)
	if a == b {
		if -c.components[a] != c.traceCount {
			panic("connections close a loop before including every trace")
		}
	} else {
		// Roots store negative component sizes; attach the smaller component to the larger one.
		if c.components[a] > c.components[b] {
			a, b = b, a
		}
		c.components[a] += c.components[b]
		c.components[b] = a
	}
	c.connected[cell] |= 1 << direction
	c.connected[next] |= 1 << ((direction + 2) % 4)
}

func (c *circuit) root(cell int) int {
	for c.components[cell] >= 0 {
		cell = c.components[cell]
	}
	return cell
}

func deduceTrace(board [][]int, row, col int) int {
	required := 0
	available := 0
	for direction := 0; direction < 4; direction++ {
		nextRow := row + rowStep[direction]
		nextCol := col + colStep[direction]
		if nextRow < 0 || nextRow >= len(board) || nextCol < 0 || nextCol >= len(board[row]) {
			continue
		}

		neighbor := board[nextRow][nextCol]
		opposite := 1 << ((direction + 2) % 4)
		if neighbor == damaged {
			available |= 1 << direction
		} else if neighbor&opposite != 0 {
			available |= 1 << direction
			required |= 1 << direction
		}
	}

	requiredCount := bits.OnesCount(uint(required))
	availableCount := bits.OnesCount(uint(available))
	if requiredCount > 2 || availableCount < 2 {
		panic(fmt.Sprintf("no possible trace at row %d, column %d", row, col))
	}
	if requiredCount == 2 {
		return required
	}
	if availableCount == 2 {
		return available
	}
	return damaged
}

func readBoard(layout []string) [][]int {
	width := len(layout[0])
	board := make([][]int, len(layout))
	for row, line := range layout {
		if len(line) != width {
			panic("expected a rectangular mainboard")
		}
		board[row] = make([]int, width)
		for col := 0; col < width; col++ {
			board[row][col] = tileFor(line[col])
		}
	}
	return board
}

func tileFor(tile byte) int {
	switch tile {
	case '.':
		return damaged
	case '#':
		return 0
	case '|':
		return north | south
	case '-':
		return east | west
	case 'F':
		return east | south
	case '7':
		return south | west
	case 'L':
		return north | east
	case 'J':
		return north | west
	}
	panic(fmt.Sprintf("unknown tile: %c", tile))
}

func baseTime(trace int) int {
	switch trace {
	case 0, damaged:
		return 0
	case north | south:
		return 2
	case east | west:
		return 3
	case east | south:
		return 5
	case south | west:
		return 7
	case north | east:
		return 11
	case north | west:
		return 13
	}
	panic(fmt.Sprintf("unknown trace: %d", trace))
}
