package challenge.week2.task6;

import java.util.HashMap;
import java.util.Map;

/**
 * Count 0 as -1 and 1 as +1; a subarray is balanced when the running sum repeats.
 * Remember the first index of each running sum. Time O(n), extra space O(n).
 */
public class ContiguousArray {
    public int findMaxLength(int[] nums) {
        Map<Integer, Integer> firstIndex = new HashMap<>();
        firstIndex.put(0, -1);
        int sum = 0;
        int best = 0;
        for (int i = 0; i < nums.length; i++) {
            sum += nums[i] == 1 ? 1 : -1;
            Integer first = firstIndex.putIfAbsent(sum, i);
            if (first != null) {
                best = Math.max(best, i - first);
            }
        }
        return best;
    }
}
