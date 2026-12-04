package challenge.week1.task4;

/**
 * Two pointers: copy every non-zero number forward to "write", then fill the rest with zeros.
 * Time O(n), in place.
 */
public class MoveZeroes {
    public void moveZeroes(int[] nums) {
        int write = 0;
        for (int num : nums) {
            if (num != 0) {
                nums[write++] = num;
            }
        }
        while (write < nums.length) {
            nums[write++] = 0;
        }
    }
}
