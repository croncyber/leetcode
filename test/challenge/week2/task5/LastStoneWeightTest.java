package challenge.week2.task5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LastStoneWeightTest {

    private final LastStoneWeight solution = new LastStoneWeight();

    @Test
    void examples() {
        assertEquals(1, solution.lastStoneWeight(new int[]{2, 7, 4, 1, 8, 1}));
        assertEquals(1, solution.lastStoneWeight(new int[]{1}));
    }

    @Test
    void allDestroyed() {
        assertEquals(0, solution.lastStoneWeight(new int[]{2, 2}));
    }
}
