# 202. Happy Number

![Easy](https://img.shields.io/badge/Easy-00b8a3?style=for-the-badge) &nbsp; `Hash Table` · `Math` · `Two Pointers`

Write an algorithm to determine if a number `n` is "happy".

A **happy number** is a number defined by the following process:

- Starting with any positive integer, replace the number by the sum of the squares of its digits.
- Repeat the process until the number equals 1 (where it will stay), or it **loops endlessly in a cycle** which does not include 1.
- Those numbers for which this process **ends in 1** are happy numbers.

Return `true` if `n` is a happy number, and `false` if not.

### Example 1:

```text
Input: n = 19
Output: true
Explanation:
1² + 9² = 82
8² + 2² = 68
6² + 8² = 100
1² + 0² + 0² = 1
```
