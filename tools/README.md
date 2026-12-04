# Tools for adding tasks

## README for a task (for GitHub)

`new_task.py` downloads a problem from LeetCode and writes `README.md` (number,
difficulty badge, topic tags, description, examples in code blocks) plus a Java stub.
It needs only Python 3.

```bash
python3 tools/new_task.py two-sum src/challenge/week2/task1
python3 tools/new_task.py https://leetcode.com/problems/two-sum/ src/challenge/week2/task1
```

Existing files are skipped; `--force` overwrites them, `--readme-only` skips the Java file.

## LeetCode Editor plugin template (for the IDE)

`leetcode-editor/Template.java.vm` is a template for
*Settings → Tools → leetcode plugin → Custom → Java → Template*
(FileName stays `$!velocityTool.camelCaseName(${question.titleSlug})`).

Every generated class gets a Javadoc with the number, title, coloured difficulty,
a link and the description. Keep **HtmlContent** on: IntelliJ renders that Javadoc
as formatted HTML in Quick Documentation (F1 on macOS, Ctrl+Q on Windows/Linux)
and in reader mode.
The plugin passes no topic tags to templates, so the Javadoc has none.
