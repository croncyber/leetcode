package common;

/** Singly-linked list node, as LeetCode defines it. */
public class ListNode {
    public int val;
    public ListNode next;

    public ListNode() {
    }

    public ListNode(int val) {
        this.val = val;
    }

    public ListNode(int val, ListNode next) {
        this.val = val;
        this.next = next;
    }

    /** Builds a list from values, e.g. {@code ListNode.of(1, 2, 3)}; returns null for no values. */
    public static ListNode of(int... values) {
        ListNode dummy = new ListNode();
        ListNode tail = dummy;
        for (int v : values) {
            tail.next = new ListNode(v);
            tail = tail.next;
        }
        return dummy.next;
    }

    /** Values from this node to the end of the list. */
    public int[] toArray() {
        int size = 0;
        for (ListNode n = this; n != null; n = n.next) {
            size++;
        }
        int[] out = new int[size];
        int i = 0;
        for (ListNode n = this; n != null; n = n.next) {
            out[i++] = n.val;
        }
        return out;
    }
}
