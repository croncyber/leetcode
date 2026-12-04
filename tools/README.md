# Tools for adding tasks

## README for a task (for GitHub)

The `newTask` Gradle task downloads a problem from LeetCode with
[lc-sdk](https://github.com/shuzijun/lc-sdk) and writes `README.md` (number,
difficulty badge, topic tags, description, examples in code blocks) plus a Java
stub in the package that matches the folder. It needs JDK 17 or newer.

```bash
./gradlew newTask --args="two-sum src/challenge/week2/task1"
```

```bash
./gradlew newTask --args="https://leetcode.com/problems/two-sum/ src/challenge/week2/task1"
```

It also creates `test/<package>/<Name>Test.java`: a JUnit test skeleton, disabled until you
write the examples from the README into it. Problems with linked lists or trees get
`common.ListNode` / `common.TreeNode` (`src/common/`), which have `ListNode.of(1, 2, 3)` and
`TreeNode.of(1, 2, null, 3)` helpers for tests.

Existing files are skipped; add `--force` to overwrite them, `--readme-only` to skip the Java file.
The code is in `generator/src/tools/` (separate Gradle source set, so lc-sdk is not on the
solutions' classpath).

## LeetCode Editor plugin template (for the IDE)

`leetcode-editor/Template.java.vm` is a template for
*Settings → Tools → leetcode plugin → Custom → Java → Template*
(FileName stays `$!velocityTool.camelCaseName(${question.titleSlug})`).

The plugin wraps `${question.content}` in its own `/** ... */` comment (with **Multiline** on),
so the template strips that wrapper and puts the description inside its own Javadoc.
Keep **Multiline** and **HtmlContent** on.

The template only changes the generated code file, not the plugin's **Content** tab.
Every generated class gets a Javadoc with the number, title, coloured difficulty,
a link and the description. Keep **HtmlContent** on: IntelliJ renders that Javadoc
as formatted HTML in Quick Documentation (F1 on macOS, Ctrl+Q on Windows/Linux)
and in reader mode.
The template has no topic tags: older plugin versions do not pass them. If your version
does, this line in the Javadoc adds them (untested):
`#foreach($t in $question.topicTags)<code>${t.name}</code> #end`
