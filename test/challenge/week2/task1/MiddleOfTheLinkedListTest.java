package challenge.week2.task1;

import common.ListNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MiddleOfTheLinkedListTest {

    private final MiddleOfTheLinkedList solution = new MiddleOfTheLinkedList();

    @Test
    void examples() {
        assertArrayEquals(new int[]{3, 4, 5}, solution.middleNode(ListNode.of(1, 2, 3, 4, 5)).toArray());
        assertArrayEquals(new int[]{4, 5, 6}, solution.middleNode(ListNode.of(1, 2, 3, 4, 5, 6)).toArray());
    }

    @Test
    void singleNode() {
        assertArrayEquals(new int[]{1}, solution.middleNode(ListNode.of(1)).toArray());
    }
}
