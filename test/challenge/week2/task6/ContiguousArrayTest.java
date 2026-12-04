package challenge.week2.task6;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContiguousArrayTest {

    private final ContiguousArray solution = new ContiguousArray();

    @Test
    void examples() {
        assertEquals(2, solution.findMaxLength(new int[]{0, 1}));
        assertEquals(2, solution.findMaxLength(new int[]{0, 1, 0}));
        assertEquals(6, solution.findMaxLength(new int[]{0, 1, 1, 1, 1, 1, 0, 0, 0}));
    }

    @Test
    void noBalancedSubarray() {
        assertEquals(0, solution.findMaxLength(new int[]{1, 1, 1}));
    }
}
