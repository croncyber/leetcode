package challenge.week2.task4;

import common.TreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiameterOfBinaryTreeTest {

    private final DiameterOfBinaryTree solution = new DiameterOfBinaryTree();

    @Test
    void examples() {
        assertEquals(3, solution.diameterOfBinaryTree(TreeNode.of(1, 2, 3, 4, 5)));
        assertEquals(1, solution.diameterOfBinaryTree(TreeNode.of(1, 2)));
    }

    @Test
    void pathNotThroughRoot() {
        // The longest path (8 - 6 - 4 - 2 - 5 - 7 - 9) skips the root.
        TreeNode root = TreeNode.of(1, 2, 3, 4, 5, null, null, 6, null, null, 7, 8, null, null, 9);
        assertEquals(6, solution.diameterOfBinaryTree(root));
    }
}
