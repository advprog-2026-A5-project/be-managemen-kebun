package id.ac.ui.cs.advprog.kebun.model;

import id.ac.ui.cs.advprog.kebun.model.Kebun.Point;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KebunTest {

    @Test
    void rejectsMissingData() {
        List<Point> corners = square(0, 0, 1);

        assertInvalid("Kebun name is required", () -> new Kebun(" ", "KB1", 1, corners));
        assertInvalid("Kebun code is required", () -> new Kebun("Kebun", null, 1, corners));
        assertInvalid("Kebun luas must be greater than 0", () -> new Kebun("Kebun", "KB1", 0, corners));
        assertInvalid("Kebun coordinates are required", () -> new Kebun("Kebun", "KB1", 1, null));
    }

    @Test
    void needsExactlyFourPoints() {
        assertInvalid("Kebun must have exactly 4 coordinate points",
                () -> kebun(List.of(new Point(0, 0), new Point(0, 1), new Point(1, 1))));
        assertInvalid("Kebun coordinate points are required",
                () -> kebun(Arrays.asList(new Point(0, 0), new Point(0, 1), new Point(1, 1), null)));
    }

    @Test
    void rejectsPointsThatDoNotFormFourCorners() {
        String message = "Kebun coordinates must form a valid 4-sided polygon";

        assertInvalid(message, () -> kebun(
                List.of(new Point(0, 0), new Point(1, 1), new Point(2, 2), new Point(3, 3))));
        assertInvalid(message, () -> kebun(
                List.of(new Point(0, 0), new Point(0, 0), new Point(1, 1), new Point(1, 0))));
        assertInvalid(message, () -> kebun(
                List.of(new Point(0, 0), new Point(1, 0), new Point(2, 0), new Point(1, 1))));
    }

    @Test
    void rejectsInfiniteCoordinates() {
        assertInvalid("Kebun point coordinates must be finite numbers", () -> new Point(Double.NaN, 0));
    }

    @Test
    void acceptsSmallKebunInRealCoordinates() {
        // about 100 x 100 meters in Riau
        assertDoesNotThrow(() -> kebun(square(0.5071, 101.4478, 0.0009)));
    }

    @Test
    void detectsPartialAndFullOverlap() {
        Kebun kebun = kebun(square(0, 0, 10));

        assertTrue(kebun.overlaps(kebun(square(5, 5, 10))));
        assertTrue(kebun.overlaps(kebun(square(2, 2, 1))));
        assertTrue(kebun.overlaps(kebun(square(0, 0, 10))));
        assertFalse(kebun.overlaps(kebun(square(20, 20, 5))));
    }

    @Test
    void neighboursMaySharePartOfABorder() {
        Kebun kebun = kebun(square(0, 0, 10));

        assertFalse(kebun.overlaps(kebun(square(10, 0, 10))));
        assertFalse(kebun.overlaps(kebun(square(10, 10, 10))));
    }

    @Test
    void cornerOrderDoesNotMatter() {
        // Listed in this order the lines cross each other like a bow tie.
        Kebun crossed = kebun(List.of(new Point(0, 0), new Point(10, 10), new Point(10, 0), new Point(0, 10)));

        assertTrue(crossed.overlaps(kebun(square(1, 4, 1))));
    }

    private static Kebun kebun(List<Point> corners) {
        return new Kebun("Kebun", "KB1", 1, corners);
    }

    private static List<Point> square(double x, double y, double size) {
        return List.of(new Point(x, y), new Point(x + size, y), new Point(x + size, y + size), new Point(x, y + size));
    }

    private static void assertInvalid(String message, org.junit.jupiter.api.function.Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }
}
