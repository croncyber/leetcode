package challenge.week2.task2;

/**
 * Walk both strings from the end, skipping characters erased by '#'.
 * Time O(n + m), extra space O(1).
 */
public class BackspaceStringCompare {
    public boolean backspaceCompare(String s, String t) {
        int i = s.length() - 1;
        int j = t.length() - 1;
        while (true) {
            i = nextKept(s, i);
            j = nextKept(t, j);
            if (i < 0 || j < 0) {
                return i < 0 && j < 0;
            }
            if (s.charAt(i) != t.charAt(j)) {
                return false;
            }
            i--;
            j--;
        }
    }

    /** Index of the next character at or before i that no '#' erases, or -1. */
    private int nextKept(String str, int i) {
        int skip = 0;
        while (i >= 0) {
            if (str.charAt(i) == '#') {
                skip++;
            } else if (skip > 0) {
                skip--;
            } else {
                return i;
            }
            i--;
        }
        return -1;
    }
}
