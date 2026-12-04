package challenge.week1.task1;

/**
 * XOR of all numbers: pairs cancel out (a ^ a = 0), only the single number is left.
 * Time O(n), extra space O(1).
 */
public class SingleNumber {
    public int singleNumber(int[] nums) {
        int result = 0;
        for (int num : nums) {
            result ^= num;
        }
        return result;
    }
}
