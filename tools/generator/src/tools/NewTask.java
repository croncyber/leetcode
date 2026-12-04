package tools;

import com.shuzijun.lc.LcClient;
import com.shuzijun.lc.http.HttpClient;
import com.shuzijun.lc.model.CodeSnippet;
import com.shuzijun.lc.model.Question;
import com.shuzijun.lc.model.Tag;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Downloads a LeetCode problem and creates README.md and a Java stub in a task folder.
 *
 * <pre>
 * ./gradlew newTask --args="two-sum src/challenge/week2/task1"
 * ./gradlew newTask --args="https://leetcode.com/problems/two-sum/ src/challenge/week2/task1 --force"
 * </pre>
 *
 * Options: {@code --force} overwrites existing files, {@code --readme-only} skips the Java file,
 * {@code --all} writes the plugin's Content tab file of every free problem,
 * {@code --plugin-content <TempFilePath>} sets where the LeetCode Editor plugin keeps its files
 * (by default read from the IDE settings, see {@link #resolvePluginDir}),
 * {@code --plugin-file-name <name>} overrides the Content file name.
 */
public final class NewTask {

    private static final Map<String, String> BADGES = Map.of(
            "Easy", "![Easy](https://img.shields.io/badge/Easy-00b8a3?style=for-the-badge)",
            "Medium", "![Medium](https://img.shields.io/badge/Medium-ffc01e?style=for-the-badge)",
            "Hard", "![Hard](https://img.shields.io/badge/Hard-ff375f?style=for-the-badge)");

    private static final String[] DIFFICULTY = {"", "Easy", "Medium", "Hard"};

    private NewTask() {
    }

    public static void main(String[] args) throws Exception {
        List<String> positional = new ArrayList<>();
        boolean force = false;
        boolean readmeOnly = false;
        boolean all = false;
        boolean uk = false;
        String pluginDir = null;
        String pluginFileName = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--force" -> force = true;
                case "--readme-only" -> readmeOnly = true;
                case "--all" -> all = true;
                case "--uk" -> uk = true;
                case "--plugin-content" -> pluginDir = optionValue(args, ++i, "--plugin-content");
                case "--plugin-file-name" -> pluginFileName = optionValue(args, ++i, "--plugin-file-name");
                default -> positional.add(args[i]);
            }
        }
        Path tempFilePath = resolvePluginDir(pluginDir);
        boolean usage = all ? !positional.isEmpty() || tempFilePath == null
                : positional.size() != 2 && !(positional.size() == 1 && tempFilePath != null);
        if (usage) {
            System.err.println("Usage: ./gradlew newTask --args=\"<slug-or-url> [<task-dir>] [--force] [--readme-only]"
                    + " [--uk] [--plugin-content <TempFilePath>] [--plugin-file-name <name>]\"\n"
                    + "       ./gradlew newTask --args=\"--all [--force] [--plugin-content <TempFilePath>]\"");
            if (tempFilePath == null && positional.size() <= 1) {
                System.err.println("The plugin's TempFilePath was not found: open the plugin settings once"
                        + " (Settings -> Tools -> LeetCode Plugin) and press OK, or pass --plugin-content.");
            }
            System.exit(2);
        }
        if (all && uk) {
            System.err.println("--uk translates one problem at a time; --all already uses every saved translation.");
            System.exit(2);
        }
        if (all) {
            writeAllPluginContent(tempFilePath, force);
            return;
        }

        Question question = fetch(parseSlug(positional.get(0)));
        if (uk) {
            translate(question);
        }
        Map<Path, String> files = new LinkedHashMap<>();

        if (positional.size() == 2) {
            Path taskDir = expandHome(positional.get(1));
            files.put(taskDir.resolve("README.md"), readme(question));
            if (!readmeOnly) {
                String name = stubClassName(question);
                files.put(taskDir.resolve(name + ".java"), javaStub(question, name, taskDir));
                String pkg = packageFor(taskDir);
                if (pkg != null) {
                    Path testDir = testRoot(taskDir).resolve(pkg.replace('.', '/'));
                    files.put(testDir.resolve(name + "Test.java"), testStub(pkg, name));
                }
            }
        }
        Path contentFile = null;
        if (tempFilePath != null) {
            String name = pluginFileName != null ? pluginFileName : pluginCamelCase(question.getTitleSlug());
            contentFile = pluginContentFile(tempFilePath, name);
            files.put(contentFile, readme(question));
        }

        for (Map.Entry<Path, String> file : files.entrySet()) {
            // the plugin's own Content file is always replaced; our files only with --force
            // (and after --uk, so the new translation shows up)
            boolean replaceable = file.getKey().equals(contentFile) && (uk || !isOurContent(file.getKey())
                    || needsTranslation(file.getKey(), question.getTitleSlug()));
            if (Files.exists(file.getKey()) && !force && !replaceable) {
                System.out.println("skip  " + display(file.getKey()) + " (exists, use --force to overwrite)");
                continue;
            }
            Files.createDirectories(file.getKey().getParent());
            Files.writeString(file.getKey(), file.getValue(), StandardCharsets.UTF_8);
            System.out.println("write " + display(file.getKey()));
        }
    }

    // -- LeetCode Editor plugin ---------------------------------------------------

    /**
     * The plugin's TempFilePath: {@code --plugin-content}, else the value saved in the IDE's
     * plugin settings, else LEETCODE_PLUGIN_DIR, else the folder in {@code src} holding
     * {@code leetcode/editor/en}. Null when none is found.
     */
    static Path resolvePluginDir(String option) throws IOException {
        String source;
        String value;
        java.util.Optional<String[]> ide;
        if (option != null) {
            value = option;
            source = "--plugin-content";
        } else if ((ide = PluginSettings.find()).isPresent()) {
            value = ide.get()[0];
            source = ide.get()[1];
        } else if (System.getenv("LEETCODE_PLUGIN_DIR") != null && !System.getenv("LEETCODE_PLUGIN_DIR").isBlank()) {
            value = System.getenv("LEETCODE_PLUGIN_DIR");
            source = "LEETCODE_PLUGIN_DIR";
        } else {
            java.util.Optional<Path> local = findPluginDir(Path.of("src"));
            if (local.isEmpty()) {
                return null;
            }
            value = local.get().toString();
            source = "src";
        }
        Path path = expandHome(value.strip());
        if (!Files.isDirectory(path)) {
            System.err.println("TempFilePath does not exist: " + path.toAbsolutePath() + " (from " + source + ")"
                    + "\nUse the TempFilePath from the plugin's Basic settings.");
            System.exit(2);
        }
        System.out.println("plugin TempFilePath: " + path + "  (from " + source + ")");
        return path;
    }

    /** True if the Content file was written by this generator (starts with "# N. Title"). */
    static boolean isOurContent(Path file) throws IOException {
        if (!Files.exists(file)) {
            return false;
        }
        try (var lines = Files.lines(file, StandardCharsets.UTF_8)) {
            return lines.findFirst().map(l -> l.matches("# \\d+\\. .*")).orElse(false);
        }
    }

    /** Writes the Content tab file of every free problem, replacing the plugin's own files. */
    static void writeAllPluginContent(Path tempFilePath, boolean force) throws Exception {
        LcClient client = LcClient.builder(HttpClient.SiteEnum.EN).build();
        List<com.shuzijun.lc.model.QuestionView> views = client.api().questions().all(null);
        List<String> slugs = new ArrayList<>();
        int premium = 0;
        int done = 0;
        for (var view : views) {
            if (view.isPaidOnly()) {
                premium++;
            } else if (force || !isOurContent(pluginContentFile(tempFilePath, pluginCamelCase(view.getTitleSlug())))
                    || needsTranslation(pluginContentFile(tempFilePath, pluginCamelCase(view.getTitleSlug())),
                            view.getTitleSlug())) {
                slugs.add(view.getTitleSlug());
            } else {
                done++;
            }
        }
        System.out.println(views.size() + " problems: " + slugs.size() + " to write, " + done
                + " already done, " + premium + " premium (skipped, no public description)");

        java.util.concurrent.atomic.AtomicInteger written = new java.util.concurrent.atomic.AtomicInteger();
        List<String> failed = java.util.Collections.synchronizedList(new ArrayList<>());
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(4);
        for (String slug : slugs) {
            pool.submit(() -> {
                try {
                    Question q = null;
                    for (int attempt = 1; q == null; attempt++) {
                        try {
                            q = fetch(slug);
                        } catch (Exception e) {
                            if (attempt == 3) {
                                throw e;
                            }
                            Thread.sleep(2000L * attempt);
                        }
                    }
                    Path file = pluginContentFile(tempFilePath, pluginCamelCase(slug));
                    Files.createDirectories(file.getParent());
                    Files.writeString(file, readme(q), StandardCharsets.UTF_8);
                    int n = written.incrementAndGet();
                    if (n % 100 == 0 || n == slugs.size()) {
                        System.out.println("  " + n + " / " + slugs.size());
                    }
                } catch (Exception e) {
                    failed.add(slug + ": " + e.getMessage());
                }
                return null;
            });
        }
        pool.shutdown();
        pool.awaitTermination(7, java.util.concurrent.TimeUnit.DAYS);
        System.out.println("written " + written.get() + " files to " + pluginContentFile(tempFilePath, "x").getParent());
        if (!failed.isEmpty()) {
            System.out.println(failed.size() + " failed (run the same command again to retry):");
            failed.forEach(f -> System.out.println("  " + f));
        }
    }

    /** "~" and "~/..." mean the home folder; Gradle passes them to the program unexpanded. */
    static Path expandHome(String path) {
        if (path.equals("~")) {
            return Path.of(System.getProperty("user.home"));
        }
        if (path.startsWith("~/")) {
            return Path.of(System.getProperty("user.home"), path.substring(2));
        }
        return Path.of(path);
    }

    /**
     * The plugin's TempFilePath inside this project: the folder that holds the
     * {@code leetcode/editor/en} folder the plugin creates, e.g. {@code src/com/croncyber}.
     */
    static java.util.Optional<Path> findPluginDir(Path root) throws java.io.IOException {
        if (!Files.isDirectory(root)) {
            return java.util.Optional.empty();
        }
        try (var paths = Files.walk(root, 12)) {
            return paths.filter(Files::isDirectory)
                    .filter(p -> p.endsWith(Path.of("leetcode", "editor", "en")))
                    .map(p -> p.getParent().getParent().getParent())
                    .sorted()
                    .findFirst();
        }
    }

    private static String optionValue(String[] args, int i, String option) {
        if (i >= args.length) {
            System.err.println(option + " needs a value");
            System.exit(2);
        }
        return args[i];
    }

    private static Path display(Path path) {
        Path cwd = Path.of("").toAbsolutePath();
        Path abs = path.toAbsolutePath().normalize();
        return abs.startsWith(cwd) ? cwd.relativize(abs) : abs;
    }

    /**
     * File the LeetCode Editor plugin shows in its Content tab:
     * {@code <TempFilePath>/leetcode/editor/en/doc/content/<FileName>.md}.
     */
    static Path pluginContentFile(Path tempFilePath, String fileName) {
        return tempFilePath.resolve("leetcode").resolve("editor").resolve("en")
                .resolve("doc").resolve("content").resolve(fileName + ".md");
    }

    private static final String[] DIGITS =
            {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine"};

    /** Same result as the plugin's {@code $!velocityTool.camelCaseName(${question.titleSlug})}. */
    static String pluginCamelCase(String slug) {
        String s = slug.replace(' ', '_');
        if (!s.isEmpty() && Character.isDigit(s.charAt(0))) {
            s = DIGITS[s.charAt(0) - '0'] + "-" + s.substring(1);
        }
        StringBuilder out = new StringBuilder();
        boolean upper = true;
        for (char ch : s.toCharArray()) {
            if (ch == '_' || ch == '-') {
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(ch) : ch);
                upper = false;
            }
        }
        return out.toString();
    }

    static String parseSlug(String value) {
        Matcher m = Pattern.compile("leetcode\\.com/problems/([^/?#]+)").matcher(value);
        return m.find() ? m.group(1) : value.strip().replaceAll("^/+|/+$", "");
    }

    private static Question fetch(String slug) throws Exception {
        LcClient client = LcClient.builder(HttpClient.SiteEnum.EN).build();
        Question question = client.api().questions().get(slug, null);
        if (question == null || question.getTitle() == null) {
            throw new IOException("Problem '" + slug + "' not found on LeetCode.");
        }
        if (question.getContent() == null || question.getContent().isBlank()) {
            throw new IOException("Problem '" + slug + "' has no public description (premium-only?).");
        }
        return question;
    }

    static String readme(Question q) {
        String difficulty = q.getLevel() != null && q.getLevel() > 0 && q.getLevel() < DIFFICULTY.length
                ? DIFFICULTY[q.getLevel()] : "";
        String badge = BADGES.getOrDefault(difficulty, difficulty);
        List<Tag> topicTags = q.getTopicTags() == null ? List.of() : q.getTopicTags();
        String tags = topicTags.stream()
                .map(t -> "`" + t.getName() + "`")
                .collect(Collectors.joining(" · "));
        String badgeLine = tags.isEmpty() ? badge : badge + " &nbsp; " + tags;
        String english = description(q);
        String title = "# " + q.getFrontendQuestionId() + ". " + q.getTitle();

        String uk = savedTranslation(q.getTitleSlug());
        if (uk == null) {
            return title + "\n\n" + badgeLine + "\n\n" + english + "\n";
        }
        // Ukrainian first, the English original folded below it
        String ukTitle = uk.lines().findFirst().orElse("").replaceFirst("^#\\s*", "").strip();
        String ukBody = uk.substring(uk.indexOf('\n') + 1).strip();
        return title + (ukTitle.isEmpty() ? "" : " · " + ukTitle) + "\n\n" + badgeLine + "\n\n" + ukBody
                + "\n\n<details>\n<summary>English</summary>\n\n" + english + "\n\n</details>\n";
    }

    /** The description as Markdown (without title and badges). */
    static String description(Question q) {
        return String.join("\n\n", HtmlToMarkdown.convert(q.getContent()));
    }

    // -- Ukrainian translations ---------------------------------------------------

    /** Saved translation of a problem: tools/translations/uk/<Name>.md ("# <title>" + description). */
    static Path translationFile(String slug) {
        return Path.of("tools", "translations", "uk", pluginCamelCase(slug) + ".md");
    }

    static String savedTranslation(String slug) {
        try {
            Path file = translationFile(slug);
            return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** True if the problem has a translation that the Content file does not show yet. */
    static boolean needsTranslation(Path contentFile, String slug) throws IOException {
        return Files.exists(translationFile(slug))
                && (!Files.exists(contentFile) || !Files.readString(contentFile, StandardCharsets.UTF_8).contains("<details>"));
    }

    /** Translates the problem with Claude unless a translation is already saved. */
    static void translate(Question q) throws IOException {
        Path file = translationFile(q.getTitleSlug());
        if (Files.exists(file)) {
            System.out.println("skip  " + display(file) + " (translation exists; delete it to translate again)");
            return;
        }
        System.out.println("translating to Ukrainian with Claude ...");
        String uk;
        try {
            uk = Translator.toUkrainian(q.getTitle(), description(q));
        } catch (com.anthropic.errors.UnauthorizedException | com.anthropic.errors.PermissionDeniedException e) {
            System.err.println("No Claude API access: run `ant auth login`, or set ANTHROPIC_API_KEY. (" + e.getMessage() + ")");
            System.exit(2);
            return;
        } catch (com.anthropic.errors.AnthropicServiceException e) {
            System.err.println("Claude API error, try again later: " + e.getMessage());
            System.exit(2);
            return;
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, uk, StandardCharsets.UTF_8);
        System.out.println("write " + display(file));
    }

    static String className(String title) {
        StringBuilder name = new StringBuilder();
        Matcher m = Pattern.compile("[A-Za-z0-9]+").matcher(title);
        while (m.find()) {
            String word = m.group();
            name.append(word.equals(word.toUpperCase())
                    ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1));
        }
        return Character.isLetter(name.charAt(0)) ? name.toString() : "Task" + name;
    }

    private static String javaSnippet(Question q) {
        return q.getCodeSnippets() == null ? null : q.getCodeSnippets().stream()
                .filter(s -> "java".equals(s.getLangSlug()))
                .map(CodeSnippet::getCode)
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
    }

    /**
     * Class name for the stub: named after the problem when LeetCode uses "Solution",
     * otherwise LeetCode's own name (design problems such as MinStack, whose constructor has that name).
     */
    static String stubClassName(Question q) {
        String snippet = javaSnippet(q);
        Matcher m = Pattern.compile("(?m)^class (\\w+)").matcher(snippet == null ? "" : snippet);
        if (m.find() && !m.group(1).equals("Solution")) {
            return m.group(1);
        }
        return className(q.getTitle());
    }

    static String javaStub(Question q, String name, Path taskDir) {
        String snippet = javaSnippet(q);
        String code = snippet == null ? "class Solution {\n\n}" : snippet;
        code = code.replaceFirst("(?m)^class \\w+\\b", "public class " + name);
        code = addDefaultReturns(code);

        StringBuilder out = new StringBuilder();
        String pkg = packageFor(taskDir);
        if (pkg != null) {
            out.append("package ").append(pkg).append(";\n\n");
        }
        List<String> imports = new ArrayList<>();
        for (String type : List.of("ListNode", "TreeNode")) {
            if (Pattern.compile("\\b" + type + "\\b").matcher(code).find()) {
                imports.add("import common." + type + ";\n");
            }
        }
        if (Pattern.compile("\\b(List|Map|Set|Queue|Deque|ArrayList|HashMap|HashSet)\\b").matcher(code).find()) {
            imports.add("import java.util.*;\n");
        }
        if (!imports.isEmpty()) {
            out.append(String.join("", imports)).append("\n");
        }
        return out.append(code.stripTrailing()).append("\n").toString();
    }

    /** LeetCode stubs have empty bodies; add a default return so the project compiles. */
    static String addDefaultReturns(String code) {
        Pattern method = Pattern.compile(
                "(?m)^([ \\t]*)(public\\s+(?:static\\s+)?([\\w<>\\[\\],.? ]+?)\\s+\\w+\\s*\\([^)]*\\)\\s*)\\{\\s*}");
        Matcher m = method.matcher(code);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String indent = m.group(1);
            String value = switch (m.group(3).strip()) {
                case "void" -> null;
                case "int", "long", "short", "byte", "double", "float" -> "0";
                case "boolean" -> "false";
                case "char" -> "' '";
                default -> "null";
            };
            String body = value == null ? "\n" : indent + "    return " + value + ";\n";
            m.appendReplacement(out, Matcher.quoteReplacement(
                    indent + m.group(2).stripTrailing() + " {\n" + body + indent + "}"));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Test class skeleton; disabled until the checks from README.md are written. */
    static String testStub(String pkg, String name) {
        return "package " + pkg + ";\n\n"
                + "import org.junit.jupiter.api.Disabled;\n"
                + "import org.junit.jupiter.api.Test;\n\n"
                + "import static org.junit.jupiter.api.Assertions.*;\n\n"
                + "class " + name + "Test {\n\n"
                + "    @Test\n"
                + "    @Disabled(\"TODO: add the examples from README.md\")\n"
                + "    void examples() {\n"
                + "    }\n"
                + "}\n";
    }

    /** "test" folder next to the "src" folder that holds the task. */
    static Path testRoot(Path taskDir) {
        Path path = taskDir.toAbsolutePath().normalize();
        while (path != null && !path.getFileName().toString().equals("src")) {
            path = path.getParent();
        }
        return path.resolveSibling("test");
    }

    /** Package from the folder path under "src", e.g. src/challenge/week2/task1 -> challenge.week2.task1. */
    static String packageFor(Path taskDir) {
        List<String> parts = new ArrayList<>();
        taskDir.toAbsolutePath().normalize().forEach(p -> parts.add(p.toString()));
        int src = parts.lastIndexOf("src");
        if (src < 0 || src == parts.size() - 1) {
            return null;
        }
        return String.join(".", parts.subList(src + 1, parts.size()));
    }
}
