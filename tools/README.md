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

`newTask` writes the README to that file, so the Content tab shows the README layout
(number, difficulty badge, topic tags, examples in code blocks, no 👍/👎).

### One-time setup

1. In the plugin: *Settings → Tools → LeetCode Plugin (Pro) → Custom → Content → FileName*:
   ```
   $!velocityTool.camelCaseName(${question.titleSlug})
   ```
   so the file is `TwoSum.md`, the name the generator uses.
2. Fill every problem's Content tab once (run in this repository; takes a while, about
   3,000 free problems; premium ones have no public description and are skipped):
   ```bash
   ./gradlew newTask --args="--all"
   ```
   Run it again later to add new problems: files already in this layout are skipped, so only
   new ones and ones the plugin wrote itself are fetched. Failed downloads are listed; rerun to retry.

Then close and reopen a problem that is already open in the plugin.

With TempFilePath inside this repository (`src/com/croncyber`), `.gitignore` keeps the plugin's
`leetcode/editor/*/doc/` folder (Content files and other plugin data) out of git; the solutions
the plugin creates next to it are committed as usual.

### TempFilePath

`newTask` reads the plugin's **TempFilePath** from the IDE settings
(`~/Library/Application Support/JetBrains/<IDE>/options/*leetcode*.xml` on macOS), so it always
writes where the plugin reads, and prints it:

```
plugin TempFilePath: /Users/you/IdeaProjects/leetcode-question/src/main/java/com/croncyber  (from .../options/....xml)
```

If that path is not the one in *Basic → TempFilePath*, press OK in the plugin settings (the IDE
saves them) and run again. Other sources, in order: `--plugin-content <TempFilePath>` (wins over
everything; `~` is allowed), the IDE settings, `LEETCODE_PLUGIN_DIR`, a folder in `src` that holds
`leetcode/editor/en`.

### One problem

```bash
./gradlew newTask --args="two-sum"
```

replaces the plugin's own Content file of that problem (no `--force` needed). With a task folder
(`--args="two-sum src/challenge/week3/task1"`) it also writes the README, Java stub and test here.
`--plugin-file-name <name>` if the Content FileName setting is something else.

### Ukrainian translation

A problem with a translation in `translations/uk/<Name>.md` (`# <Ukrainian title>`, then the
description) is shown in Ukrainian, with the English original folded under **English** below it.
This applies to the Content tab and to task READMEs; `--all` picks up new translations by itself.

Two ways to get a translation:

- Ask Claude in chat ("переклади two-sum"): it writes `translations/uk/TwoSum.md` and commits it.
- Translate with the Claude API yourself (about 5 cents per problem, model `claude-opus-5-5`):
  ```bash
  ant auth login   # once; or set ANTHROPIC_API_KEY
  ./gradlew newTask --args="two-sum --uk"
  ```
  The translation is saved to `translations/uk/` (commit it to keep it) and reused next time;
  delete the file to translate again. Code, data and names in the examples stay as they are.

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
