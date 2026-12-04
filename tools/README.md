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

## Content tab of the LeetCode Editor plugin (Pro and free)

Neither plugin has a template for the **Content** tab (in Pro, *Custom → Content* only has
FileName). The tab shows a Markdown file the plugin writes once and never overwrites:

```
<TempFilePath>/leetcode/editor/en/doc/content/<Content FileName>.md
```

`newTask --plugin-content` writes the README to that file, so the Content tab shows the README
layout (number, difficulty badge, topic tags, examples in code blocks, no 👍/👎).

### One-time setup

1. In the plugin: *Settings → Tools → LeetCode Plugin (Pro) → Custom → Content → FileName*:
   ```
   $!velocityTool.camelCaseName(${question.titleSlug})
   ```
   so the file is `TwoSum.md`, the name the generator uses.
2. In *Basic → TempFilePath* point the plugin at this repository, e.g.
   `/Users/you/IdeaProjects/leetcode/src/com/croncyber`. The plugin then creates
   `src/com/croncyber/leetcode/editor/en`, and `newTask` finds that folder by itself:
   no environment variable is needed.

### For each problem

Run in this repository (not in the plugin's project), **before** opening the problem in the plugin:

```bash
./gradlew newTask --args="two-sum"
```

It prints the full path of the file it wrote. For a problem the plugin has already opened,
add `--force`, then close and reopen the problem. With a task folder
(`--args="two-sum src/challenge/week3/task1"`) it also writes the README, Java stub and test here.

- TempFilePath is looked up as the folder in `src` that holds `leetcode/editor/en`; if there is
  none, `LEETCODE_PLUGIN_DIR` is used. `--plugin-content <TempFilePath>` overrides both; `~` is allowed.
- The folders `leetcode/editor/en/doc/content` are created when missing; TempFilePath itself must
  exist (a typo stops with an error).
- `--plugin-file-name <name>` if the Content FileName setting is something else.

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
