package challenge.week1.task2;

/**
 * Floyd's cycle detection: the digit-square sequence either reaches 1 or loops.
 * "slow" moves one step, "fast" two; they meet inside a loop, or fast reaches 1.
 * Time O(log n), extra space O(1).
 */
public class HappyNumber {
    public boolean isHappy(int n) {
        int slow = n;
        int fast = next(n);
        while (fast != 1 && slow != fast) {
            slow = next(slow);
            fast = next(next(fast));
        }
        return fast == 1;
    }

    private int next(int n) {
        int sum = 0;
        while (n > 0) {
            int digit = n % 10;
            sum += digit * digit;
            n /= 10;
        }
        return sum;
    }
}
