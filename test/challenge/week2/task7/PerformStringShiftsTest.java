package challenge.week2.task7;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PerformStringShiftsTest {

    private final PerformStringShifts solution = new PerformStringShifts();

    @Test
    void examples() {
        assertEquals("cab", solution.stringShift("abc", new int[][]{{0, 1}, {1, 2}}));
        assertEquals("efgabcd", solution.stringShift("abcdefg", new int[][]{{1, 1}, {1, 1}, {0, 2}, {1, 3}}));
    }

    @Test
    void shiftLongerThanString() {
        assertEquals("bca", solution.stringShift("abc", new int[][]{{0, 100}}));
        assertEquals("abc", solution.stringShift("abc", new int[][]{{1, 3}}));
    }
}
