import org.example.Day1;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Day1Test {
    @Test
    void multipliesTheThreeMostFrequentIdsNotTheLargestIds() {
        Day1 day1 = new Day1();
        List<String> ids = List.of("99", "2", "7", "3", "2", "7", "2", "3", "2", "7");

        assertEquals(42L, day1.multiplyThreeMostCommonIds(ids));
    }

    @Test
    void multipliesTheThreeLeastFrequentIdsNotTheSmallestIds() {
        Day1 day1 = new Day1();
        List<String> ids = List.of("99", "2", "7", "3", "2", "7", "2", "3", "2", "7");

        assertEquals(2079L, day1.multiplyThreeLeastCommonIds(ids));
    }

    @Test
    void rejectsInputWithFewerThanThreeDistinctIds() {
        Day1 day1 = new Day1();

        assertThrows(IllegalArgumentException.class,
                () -> day1.multiplyThreeMostCommonIds(List.of("2", "3", "2")));
    }
}
