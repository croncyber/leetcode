package challenge.week2.task4;

import common.TreeNode;

/**
 * Depth-first search: the longest path through a node is the depth of its left subtree
 * plus the depth of its right subtree. Time O(n), extra space O(height).
 */
public class DiameterOfBinaryTree {
    private int diameter;

    public int diameterOfBinaryTree(TreeNode root) {
        diameter = 0;
        depth(root);
        return diameter;
    }

    private int depth(TreeNode node) {
        if (node == null) {
            return 0;
        }
        int left = depth(node.left);
        int right = depth(node.right);
        diameter = Math.max(diameter, left + right);
        return 1 + Math.max(left, right);
    }
}
