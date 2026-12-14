import org.example.Day11;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Day11Test {
    @Test
    void evaluatesEachConditionAgainstTheCurrentAccumulator() {
        List<String> program = List.of(
                "acc = acc + -3 if acc < 11",
                "acc = 20 - acc if acc > 6",
                "acc = acc + 100 if acc < 13",
                "acc = 0 - acc if acc > 13",
                "acc = 30 - acc");

        assertEquals(17L, new Day11().locationId(program, 10));
    }

    @Test
    void rejectsAnUnrecognizedInstruction() {
        assertThrows(IllegalArgumentException.class,
                () -> new Day11().locationId(List.of("acc = acc * 3"), 10));
    }

    @Test
    void invertsBothBranchesUsingTheValueBeforeEachInstruction() {
        List<String> program = List.of("acc = 10 - acc if acc > 4", "acc = acc + 3 if acc < 5");

        assertEquals(BigInteger.valueOf(3), new Day11().countMatchingLocations(program, 5));
    }

    @Test
    void countsNegativeLocations() {
        assertEquals(BigInteger.TWO,
                new Day11().countMatchingLocations(List.of("acc = acc + 5 if acc < 0"), 3));
    }

    @Test
    void countsLocationsOutsideTheLongRange() {
        assertEquals(BigInteger.TWO, new Day11().countMatchingLocations(
                List.of("acc = acc + -1 if acc > 9223372036854775807"), Long.MAX_VALUE));
    }
}
