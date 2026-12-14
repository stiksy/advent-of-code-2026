import org.example.Day7;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Day7Test {
    @Test
    void resolvesOffsetsAndMidpointsWithoutFollowingUnrelatedRules() {
        List<String> instructions = List.of(
                "SHOVEL is between FIRST and SECOND",
                "SECOND is +5,-3 from FIRST",
                "EXTRA is +1,+2 from MISSING",
                "EXTRA is at 1000,2000",
                "FIRST is at 100,200");

        assertEquals("102.5,198.5", new Day7().shovelPosition(instructions));
    }

    @Test
    void rejectsCircularReferencesNeededToFindTheShovel() {
        List<String> instructions = List.of("SHOVEL is +1,+2 from BASE", "BASE is -1,-2 from SHOVEL");

        assertThrows(IllegalArgumentException.class, () -> new Day7().shovelPosition(instructions));
    }

    @Test
    void locatesXEvenWhenOtherLocationsAreNotUniquelyDetermined() {
        List<String> instructions = List.of(
                "X is +2,-3 from MID",
                "MID is between A and B",
                "BASE is between A and B",
                "BASE is at 10,20");

        assertEquals("12,17", new Day7().buriedPosition(instructions));
    }

    @Test
    void rejectsInstructionsThatDoNotUniquelyLocateX() {
        List<String> instructions = List.of("X is between A and B", "A is at 10,20");

        assertThrows(IllegalArgumentException.class, () -> new Day7().buriedPosition(instructions));
    }
}
