import org.example.Day10;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Day10Test {
    @Test
    void addsRobotDistancesWithinARegionAndMultipliesAcrossRegions() {
        List<String> map = List.of(
                "@#S#@..S",
                "...#####",
                "",
                "@.S");

        assertEquals(14L, new Day10().minimumMovesProduct(map));
    }

    @Test
    void rejectsARobotThatCannotReachAShelter() {
        assertThrows(IllegalArgumentException.class,
                () -> new Day10().minimumMovesProduct(List.of("@#S")));
    }

    @Test
    void robotsCanLeaveSheltersBeforeTheyAllFinish() {
        assertEquals(3L, new Day10().minimumBroadcastsProduct(List.of("@S.#.S@")));
    }

    @Test
    void oneBroadcastMovesMultipleRobotsAtOnce() {
        assertEquals(2L, new Day10().minimumBroadcastsProduct(List.of("@.S#@.S")));
    }
}
