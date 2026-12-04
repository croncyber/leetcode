package challenge.week1.task2;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HappyNumberTest {

    private final HappyNumber solution = new HappyNumber();

    @Test
    void examples() {
        assertTrue(solution.isHappy(19));
        assertFalse(solution.isHappy(2));
    }

    @Test
    void edgeCases() {
        assertTrue(solution.isHappy(1));
        assertTrue(solution.isHappy(7));
        assertFalse(solution.isHappy(Integer.MAX_VALUE));
    }
}
