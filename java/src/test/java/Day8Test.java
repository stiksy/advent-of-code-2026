import org.example.Day8;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day8Test {
    @Test
    void extractsLettersAcrossAppendedBlocks() {
        assertEquals("acbadc", new Day8().password(List.of(
                "Seed: abcd", "Password start: 5", "Password length: 6")));
    }

    @Test
    void usesOneBasedPositionsEvenWhenTheSeedIsLongEnough() {
        assertEquals("bc", new Day8().password(List.of(
                "Seed: abcd", "Password start: 2", "Password length: 2")));
    }

    @Test
    void extractsLettersAtPositionsTooLargeToBuildTheString() {
        assertEquals("ddabcadd", new Day8().distantPassword(List.of(
                "Seed: abcd", "Password start: 1", "Password length: 8")));
    }
}
