package challenge.week2.task7;

/**
 * Left and right shifts cancel out: add up the net right shift, then rotate once.
 * Time O(n + number of shifts).
 */
public class PerformStringShifts {
    public String stringShift(String s, int[][] shift) {
        int right = 0;
        for (int[] op : shift) {
            right += op[0] == 1 ? op[1] : -op[1];
        }
        int n = s.length();
        int k = Math.floorMod(right, n);
        return s.substring(n - k) + s.substring(0, n - k);
    }
}
