"""Day 3: Foggy Forest."""


def count_squares(grid):
    return _count_squares(grid, include_rotated=False)


def count_squares_including_rotated(grid):
    return _count_squares(grid, include_rotated=True)


def _count_squares(grid, include_rotated):
    height = len(grid)
    width = len(grid[0])
    squares = 0

    for row in range(height):
        top = grid[row]
        for col in range(width):
            if top[col] != "#":
                continue

            # Start at the topmost corner (leftmost if tied) and take the rightward edge.
            for right in range(1, min(height - row, width - col)):
                max_down = min(col, height - row - right - 1) if include_rotated else 0
                for down in range(max_down + 1):
                    if (grid[row + down][col + right] == "#"
                            and grid[row + right][col - down] == "#"
                            and grid[row + down + right][col + right - down] == "#"):
                        squares += 1

    return squares
