import org.example.Day2;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Day2Test {
    @Test
    void travelsToTheNextMatchingWaypoint() {
        assertEquals(12, new Day2().totalDistance("rvr"));
        assertEquals(3, new Day2().totalDistance("og"));
    }

    @Test
    void rearrangesInstructionsToTakeTheFarthestAvailableMove() {
        assertEquals(20, new Day2().rearrangedDistance("brry"));
        assertEquals(19, new Day2().rearrangedDistance("obbo"));
    }

    @Test
    void rejectsUnknownWaypointColors() {
        Day2 day2 = new Day2();
        assertThrows(IllegalArgumentException.class, () -> day2.totalDistance("rx"));
        assertThrows(IllegalArgumentException.class, () -> day2.rearrangedDistance("rx"));
    }
}
