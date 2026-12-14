import org.example.Day5;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day5Test {
    @Test
    void countsEachValueOnceAcrossUpToThreePresses() {
        assertEquals(123L, new Day5().sumReachableValues("[1] [*1] [/1] [bksp]"));
    }

    @Test
    void appendsAndMultipliesInEitherOrder() {
        assertEquals(597L, new Day5().sumReachableValues("[3] [*3]"));
    }

    @Test
    void combinesOctalConversionReplacementDivisionAndBackspace() {
        assertEquals(1638L, new Day5().sumReachableValues("[8] [/3] [0->2] [oct] [bksp]"));
    }

    @Test
    void exploresBeyondThreePressesWithoutUsingOverflowedValues() {
        assertEquals(1234L, new Day5().sumReachableFourDigitValues("[1] [*10001] [/10]"));
    }
}
