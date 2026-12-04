package challenge.week2.task2;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BackspaceStringCompareTest {

    private final BackspaceStringCompare solution = new BackspaceStringCompare();

    @Test
    void examples() {
        assertTrue(solution.backspaceCompare("ab#c", "ad#c"));
        assertTrue(solution.backspaceCompare("ab##", "c#d#"));
        assertFalse(solution.backspaceCompare("a#c", "b"));
    }

    @Test
    void edgeCases() {
        assertTrue(solution.backspaceCompare("a##c", "#a#c"));
        assertTrue(solution.backspaceCompare("bxj##tw", "bxo#j##tw"));
        assertFalse(solution.backspaceCompare("a#b", "ab#"));
        assertFalse(solution.backspaceCompare("bxj##tw", "bxj###tw"));
    }
}
