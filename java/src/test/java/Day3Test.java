import org.example.Day3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day3Test {
    @Test
    void countsOverlappingSquaresOfDifferentSizes() {
        List<String> map = List.of("###", "###", "###");

        assertEquals(5, new Day3().countSquares(map));
    }

    @Test
    void countsSquaresButNotWiderRectangles() {
        List<String> map = List.of("#.#.#", ".....", "#.#.#");

        assertEquals(2, new Day3().countSquares(map));
    }

    @Test
    void countsAlignedAndRotatedSquaresOnceEach() {
        List<String> map = List.of("###", "###", "###");

        assertEquals(6, new Day3().countSquaresIncludingRotated(map));
    }

    @Test
    void countsSquaresWithUnequalRowAndColumnSteps() {
        List<String> map = List.of("..#...", ".....#", "......", ".#....", "....#.");

        assertEquals(1, new Day3().countSquaresIncludingRotated(map));
    }
}
