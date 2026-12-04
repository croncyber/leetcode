package challenge.week1.task7;

/**
 * Mark which values are present (0..1000), then count the elements whose x + 1 is marked.
 * Time O(n), extra space O(1) (fixed-size array).
 */
public class CountingElements {
    public int countElements(int[] arr) {
        boolean[] present = new boolean[1002];
        for (int x : arr) {
            present[x] = true;
        }
        int count = 0;
        for (int x : arr) {
            if (present[x + 1]) {
                count++;
            }
        }
        return count;
    }
}
