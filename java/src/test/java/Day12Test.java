import org.example.Day12;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Day12Test {
    @Test
    void crossesTheWorkshopAfterEightExpansions() {
        List<String> schematic = List.of(
                "Room \"T\":", "", "BBB", "TTT", "BBB", "", "##.##", "#####", ".....", "#####", "##.##",
                "Room \"B\":", "", "BBB", "BBB", "BBB", "", "##.##", "#####", ".###.", "#####", "##.##");

        assertEquals(98_414L, new Day12().minimumSteps(schematic, 8));
    }

    @Test
    void findsAPathThatChangesRowsToBypassABlockedRoom() {
        List<String> schematic = List.of(
                "Room \"T\":", "BAA", "AAB", "BBB", "#.#", "...", "#.#",
                "Room \"A\":", "AAA", "AAA", "AAA", "#.#", "...", "#.#",
                "Room \"B\":", "BBB", "BBB", "BBB", "#.#", ".#.", "#.#");

        assertEquals(11L, new Day12().minimumSteps(schematic, 0));
    }
}
