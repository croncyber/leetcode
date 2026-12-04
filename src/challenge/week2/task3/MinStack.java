package challenge.week2.task3;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Each entry stores its value and the minimum of the stack at that point,
 * so every operation is O(1).
 */
public class MinStack {

    private final Deque<int[]> stack = new ArrayDeque<>();   // {value, minimum so far}

    public MinStack() {
    }

    public void push(int value) {
        int min = stack.isEmpty() ? value : Math.min(value, stack.peek()[1]);
        stack.push(new int[]{value, min});
    }

    public void pop() {
        stack.pop();
    }

    public int top() {
        return stack.peek()[0];
    }

    public int getMin() {
        return stack.peek()[1];
    }
}
