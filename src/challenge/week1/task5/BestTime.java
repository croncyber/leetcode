package challenge.week1.task5;

/**
 * Greedy: with unlimited transactions, take every price increase between consecutive days.
 * Time O(n), extra space O(1).
 */
public class BestTime {
    public int maxProfit(int[] prices) {
        int profit = 0;
        for (int i = 1; i < prices.length; i++) {
            if (prices[i] > prices[i - 1]) {
                profit += prices[i] - prices[i - 1];
            }
        }
        return profit;
    }
}
