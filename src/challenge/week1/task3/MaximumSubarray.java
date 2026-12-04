package challenge.week1.task3;

/**
 * Kadane's algorithm: the best subarray ending at i either extends the one ending at i - 1
 * or starts again at i. Time O(n), extra space O(1).
 */
public class MaximumSubarray {
    public int maxSubArray(int[] nums) {
        int current = nums[0];
        int best = nums[0];
        for (int i = 1; i < nums.length; i++) {
            current = Math.max(nums[i], current + nums[i]);
            best = Math.max(best, current);
        }
        return best;
    }
}
