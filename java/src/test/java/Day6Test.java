import org.example.Day6;
import org.example.Day6.Point;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Day6Test {
    @Test
    void findsTheCenterEvenWhenItOnlyAppearsAsAWireTarget() {
        List<String> manual = List.of(
                "60-10,30,99", "30-20,70", "20-50,99",
                "10-80,99", "80-40", "40-50,99", "50-70", "60-10");

        assertEquals(99, new Day6().centerLight(manual));
    }

    @Test
    void rejectsAnEvenGridWithoutASingleCenter() {
        assertThrows(IllegalArgumentException.class,
                () -> new Day6().centerLight(List.of("1-2,3", "2-4", "3-4")));
    }

    @Test
    void locatesAnEdgeLightAfterFlippingAndMovingTheGrid() {
        List<String> manual = List.of(
                "1-4,5", "4-2,6", "2-7", "5-6,3", "6-7,8", "7-9", "3-8", "8-9");

        assertEquals(new Point(9, 18), new Day6().lightPosition(manual, 7,
                new Point(10, 20), new Point(10, 18), new Point(8, 20)));
    }
}
