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
 * Options: {@code --force} overwrites existing files, {@code --readme-only} skips the Java file.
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
        for (String arg : args) {
            switch (arg) {
                case "--force" -> force = true;
                case "--readme-only" -> readmeOnly = true;
                default -> positional.add(arg);
            }
        }
        if (positional.size() != 2) {
            System.err.println("Usage: ./gradlew newTask --args=\"<slug-or-url> <task-dir> [--force] [--readme-only]\"");
            System.exit(2);
        }

        Question question = fetch(parseSlug(positional.get(0)));
        Path taskDir = Path.of(positional.get(1));
        Files.createDirectories(taskDir);

        Map<Path, String> files = new LinkedHashMap<>();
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

        for (Map.Entry<Path, String> file : files.entrySet()) {
            if (Files.exists(file.getKey()) && !force) {
                System.out.println("skip  " + file.getKey() + " (exists, use --force to overwrite)");
                continue;
            }
            Files.createDirectories(file.getKey().getParent());
            Files.writeString(file.getKey(), file.getValue(), StandardCharsets.UTF_8);
            System.out.println("write " + Path.of("").toAbsolutePath().relativize(file.getKey().toAbsolutePath()));
        }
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

        List<String> parts = new ArrayList<>();
        parts.add("# " + q.getFrontendQuestionId() + ". " + q.getTitle());
        parts.add(tags.isEmpty() ? badge : badge + " &nbsp; " + tags);
        parts.addAll(HtmlToMarkdown.convert(q.getContent()));
        return String.join("\n\n", parts) + "\n";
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
