// Package day3 solves Day 3: Foggy Forest.
package day3

func CountSquares(grid []string) int {
	return countSquares(grid, false)
}

func CountSquaresIncludingRotated(grid []string) int {
	return countSquares(grid, true)
}

func countSquares(grid []string, includeRotated bool) int {
	height := len(grid)
	width := len(grid[0])
	squares := 0

	for row := 0; row < height; row++ {
		top := grid[row]
		for col := 0; col < width; col++ {
			if top[col] != '#' {
				continue
			}

			// Start at the topmost corner (leftmost if tied) and take the rightward edge.
			for right := 1; row+right < height && col+right < width; right++ {
				maxDown := 0
				if includeRotated {
					maxDown = min(col, height-row-right-1)
				}
				for down := 0; down <= maxDown; down++ {
					if grid[row+down][col+right] == '#' &&
						grid[row+right][col-down] == '#' &&
						grid[row+down+right][col+right-down] == '#' {
						squares++
					}
				}
			}
		}
	}

	return squares
}
