# Зигзагоподібне перетворення

Рядок `"PAYPALISHIRING"` записано зигзагом у задану кількість рядків ось так (цей візерунок зручніше читати моноширинним шрифтом):

```text
P   A   H   N
A P L S I I G
Y   I   R
```

А потім прочитано рядок за рядком: `"PAHNAPLSIIGYIR"`

Напишіть код, який бере рядок і виконує це перетворення для заданої кількості рядків:

```text
string convert(string s, int numRows);
```

### Приклад 1:

```text
Input: s = "PAYPALISHIRING", numRows = 3
Output: "PAHNAPLSIIGYIR"
```

### Приклад 2:

```text
Input: s = "PAYPALISHIRING", numRows = 4
Output: "PINALSIGYAHRPI"
Explanation:
P     I    N
A   L S  I G
Y A   H R
P     I
```

### Приклад 3:

```text
Input: s = "A", numRows = 1
Output: "A"
```

### Обмеження:

- `1 <= s.length <= 1000`
- `s` складається з англійських літер (малих і великих), `','` та `'.'`.
- `1 <= numRows <= 1000`
