package challenge.week1.task7;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CountingElementsTest {

    private final CountingElements solution = new CountingElements();

    @Test
    void examples() {
        assertEquals(2, solution.countElements(new int[]{1, 2, 3}));
        assertEquals(0, solution.countElements(new int[]{1, 1, 3, 3, 5, 5, 7, 7}));
        assertEquals(3, solution.countElements(new int[]{1, 3, 2, 3, 5, 0}));
        assertEquals(2, solution.countElements(new int[]{1, 1, 2, 2}));
    }

    @Test
    void maxValue() {
        assertEquals(1, solution.countElements(new int[]{999, 1000}));
    }
}
