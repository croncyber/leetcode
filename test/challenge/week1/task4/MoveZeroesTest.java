package challenge.week1.task4;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MoveZeroesTest {

    private final MoveZeroes solution = new MoveZeroes();

    private int[] moved(int... nums) {
        solution.moveZeroes(nums);
        return nums;
    }

    @Test
    void examples() {
        assertArrayEquals(new int[]{1, 3, 12, 0, 0}, moved(0, 1, 0, 3, 12));
        assertArrayEquals(new int[]{0}, moved(0));
    }

    @Test
    void noZeroes() {
        assertArrayEquals(new int[]{1, 2, 3}, moved(1, 2, 3));
    }
}
