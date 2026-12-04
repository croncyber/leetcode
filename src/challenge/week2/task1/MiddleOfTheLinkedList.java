package challenge.week2.task1;

import common.ListNode;

/**
 * Slow and fast pointers: when fast reaches the end, slow is in the middle
 * (the second middle for an even length). Time O(n), extra space O(1).
 */
public class MiddleOfTheLinkedList {
    public ListNode middleNode(ListNode head) {
        ListNode slow = head;
        ListNode fast = head;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
        }
        return slow;
    }
}
