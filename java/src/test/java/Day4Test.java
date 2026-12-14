import org.example.Day4;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day4Test {
    @Test
    void allowsTheLastRepeatToBeCutShort() {
        assertEquals(3, new Day4().totalInstructions(List.of("bvrbv")));
    }

    @Test
    void wildcardsDoNotHideConflictsBetweenKnownColors() {
        assertEquals(4, new Day4().totalInstructions(List.of("r?????v")));
    }

    @Test
    void addsTheMinimumForEachBarcodeSeparately() {
        assertEquals(6, new Day4().totalInstructions(List.of("????", "?g?g", "royg")));
    }

    @Test
    void findsTheShortestPatternAcrossLineBreaks() {
        assertEquals(3, new Day4().instructionsForJoinedBarcode(List.of("r?", "b", "r?b", "r")));
    }
}
