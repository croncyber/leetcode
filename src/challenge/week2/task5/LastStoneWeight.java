package challenge.week2.task5;

import java.util.Collections;
import java.util.PriorityQueue;

/**
 * Max-heap: repeatedly smash the two heaviest stones and put back the difference.
 * Time O(n log n).
 */
public class LastStoneWeight {
    public int lastStoneWeight(int[] stones) {
        PriorityQueue<Integer> heap = new PriorityQueue<>(Collections.reverseOrder());
        for (int stone : stones) {
            heap.add(stone);
        }
        while (heap.size() > 1) {
            int y = heap.remove();
            int x = heap.remove();
            if (y != x) {
                heap.add(y - x);
            }
        }
        return heap.isEmpty() ? 0 : heap.remove();
    }
}
