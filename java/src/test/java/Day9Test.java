import org.example.Day9;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Day9Test {
    @Test
    void propagatesForcedConnectionsUntilTheBoardStopsChanging() {
        assertEquals(46069L, new Day9().partialPrintTime(List.of("...", "...")));
    }

    @Test
    void doesNotCountTracesWithMoreThanOnePossibleShape() {
        assertEquals(60108L, new Day9().partialPrintTime(List.of("....", "....", "....", "....")));
    }

    @Test
    void avoidsClosingSeparateLoopsAtTheEndsOfTheBoard() {
        assertEquals(78078L, new Day9().fullPrintTime(List.of("....", "....")));
    }

    @Test
    void rejectsTwoAlreadyClosedLoops() {
        assertThrows(IllegalArgumentException.class,
                () -> new Day9().fullPrintTime(List.of("F7F7", "LJLJ")));
    }
}
