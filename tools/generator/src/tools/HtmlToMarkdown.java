package tools;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts a LeetCode problem description (HTML) to Markdown blocks.
 * Every "Example N:" section becomes one {@code text} code block with
 * Input / Output / Explanation lines, whichever HTML layout LeetCode used.
 */
final class HtmlToMarkdown {

    private record Pre(String text) { }

    private record Table(List<List<String>> rows) { }

    private static final Pattern LIST_ITEM = Pattern.compile("^\\s*(- |\\d+\\. )");
    private static final Pattern HEADING =
            Pattern.compile("\\*\\*\\s*(Example(?: \\d+)?|Constraints|Note)\\s*:?\\s*\\*\\*\\s*:?");
    private static final Pattern CALLOUT = Pattern.compile("^\\*\\*(Follow[- ]?up|Note)\\b");
    private static final Pattern LABEL = Pattern.compile("(Input|Output|Explanation)\\s*:");

    private static final String BR = "\u0001";   // placeholder for <br>, becomes a Markdown line break

    private final List<Object> blocks = new ArrayList<>();
    private final StringBuilder line = new StringBuilder();
    private final Deque<int[]> lists = new ArrayDeque<>();   // {ordered ? 1 : 0, counter}
    private int inCode;

    private HtmlToMarkdown() {
    }

    static List<String> convert(String html) {
        HtmlToMarkdown converter = new HtmlToMarkdown();
        Element body = Jsoup.parseBodyFragment(html).body();
        body.childNodes().forEach(converter::walk);
        converter.flush("");
        return tidy(converter.mergedBlocks());
    }

    // -- HTML walk -------------------------------------------------------------

    private void walk(Node node) {
        if (node instanceof TextNode text) {
            String s = text.getWholeText();
            line.append(inCode > 0 ? s : s.replace('\n', ' '));
            return;
        }
        if (!(node instanceof Element el)) {
            return;
        }
        switch (el.tagName()) {
            case "pre" -> {
                flush("");
                Element copy = el.clone();
                copy.select("sup").prepend("^");
                blocks.add(new Pre(copy.wholeText()));
            }
            case "table" -> {
                flush("");
                List<List<String>> rows = new ArrayList<>();
                for (Element tr : el.select("tr")) {
                    List<String> cells = new ArrayList<>();
                    tr.select("td, th").forEach(c -> cells.add(c.text()));
                    if (!cells.isEmpty()) {
                        rows.add(cells);
                    }
                }
                if (!rows.isEmpty()) {
                    blocks.add(new Table(rows));
                }
            }
            case "p", "div" -> {
                flush("");
                children(el);
                flush("");
            }
            case "ul", "ol" -> {
                flush("");
                lists.push(new int[]{el.tagName().equals("ol") ? 1 : 0, 0});
                children(el);
                flush("");
                lists.pop();
                blocks.add("");                       // ends the list
            }
            case "li" -> {
                flush("");
                children(el);
                int[] list = lists.isEmpty() ? new int[]{0, 0} : lists.peek();
                list[1]++;
                String indent = "  ".repeat(Math.max(0, lists.size() - 1));
                flush(indent + (list[0] == 1 ? list[1] + ". " : "- "));
            }
            case "br" -> line.append(BR);
            case "strong", "b" -> wrap(el, "**");
            case "em", "i" -> wrap(el, "*");
            case "code" -> {
                inCode++;
                wrap(el, "`");
                inCode--;
            }
            case "sup" -> {
                line.append('^');
                children(el);
            }
            case "sub" -> {
                line.append('_');
                children(el);
            }
            case "img" -> {
                flush("");
                blocks.add("![](" + el.attr("src") + ")");
            }
            default -> children(el);
        }
    }

    private void children(Element el) {
        el.childNodes().forEach(this::walk);
    }

    private void wrap(Element el, String marker) {
        line.append(marker);
        int start = line.length();
        children(el);
        if (line.length() < start) {             // a block inside the element flushed the line
            line.append(marker);
            return;
        }
        // "**Note: **" is not bold in Markdown: move spaces at the edges outside the markers
        int lead = 0;
        while (start + lead < line.length() && isSpace(line.charAt(start + lead))) {
            lead++;
        }
        line.delete(start, start + lead);
        int end = line.length();
        while (end > start && isSpace(line.charAt(end - 1))) {
            end--;
        }
        String trailing = line.substring(end);
        line.setLength(end);
        line.append(marker).append(trailing);
        if (lead > 0) {
            line.insert(start - marker.length(), " ");
        }
    }

    private static boolean isSpace(char c) {
        return Character.isWhitespace(c) || c == '\u00a0';
    }

    private void flush(String prefix) {
        String text = line.toString().replaceAll("[ \\t\\u00a0]+", " ")
                .replaceAll(" *" + BR + " *", "  \n").strip();
        line.setLength(0);
        if (!text.isEmpty() && !text.equals("**") && !text.equals("*")) {
            blocks.add(prefix + text);
        }
    }

    private List<Object> mergedBlocks() {
        List<Object> out = new ArrayList<>();
        for (Object block : blocks) {
            if (block instanceof String s && !out.isEmpty() && out.get(out.size() - 1) instanceof String last
                    && LIST_ITEM.matcher(s).find() && LIST_ITEM.matcher(last).find()) {
                out.set(out.size() - 1, last + "\n" + s);   // keep list items together
            } else if (!"".equals(block)) {
                out.add(block);
            }
        }
        return out;
    }

    // -- Markdown layout -------------------------------------------------------

    private static List<String> tidy(List<Object> blocks) {
        List<String> result = new ArrayList<>();
        List<Object> example = null;
        for (Object block : blocks) {
            if (block instanceof String s) {
                Matcher heading = HEADING.matcher(s);
                if (heading.matches()) {
                    closeExample(example, result);
                    example = heading.group(1).startsWith("Example") ? new ArrayList<>() : null;
                    result.add("### " + heading.group(1) + ":");
                    continue;
                }
                if (CALLOUT.matcher(s).find()) {
                    closeExample(example, result);
                    example = null;
                    result.add("> " + s.replace("\n", "\n> "));
                    continue;
                }
                block = s;
            }
            if (example != null) {
                example.add(block);
            } else if (block instanceof Pre pre) {
                result.add("```text\n" + preText(pre.text()) + "\n```");
            } else if (block instanceof Table table) {
                result.add(markdownTable(table.rows()));
            } else {
                result.add((String) block);
            }
        }
        closeExample(example, result);
        return result;
    }

    /** Merges everything in one example section into a single text block. */
    private static void closeExample(List<Object> example, List<String> result) {
        if (example == null) {
            return;
        }
        List<String> lines = new ArrayList<>();
        for (Object block : example) {
            if (block instanceof Pre pre) {
                lines.add(preText(pre.text()));
            } else if (block instanceof Table table) {
                lines.add(textTable(table.rows()));
            } else if (((String) block).startsWith("![")) {
                result.add((String) block);
            } else {
                String text = plain((String) block);
                int last = lines.size() - 1;
                if (last >= 0 && LABEL.matcher(lines.get(last)).matches() && !text.contains("\n")) {
                    lines.set(last, lines.get(last).strip() + " " + text);   // "Explanation:" + its text
                } else {
                    lines.add(text);
                }
            }
        }
        lines.removeIf(String::isBlank);
        if (!lines.isEmpty()) {
            result.add("```text\n" + String.join("\n", lines) + "\n```");
        }
    }

    /** Inline Markdown -> plain text for a code block. */
    private static String plain(String text) {
        return text.replace("  \n", "\n")
                .replaceAll("\\*\\*|`", "")
                .replaceAll("(?<![\\w*])\\*(?=\\S)|(?<=\\S)\\*(?![\\w*])", "")
                .strip();
    }

    private static String preText(String text) {
        List<String> lines = new ArrayList<>(text.lines().map(String::stripTrailing).toList());
        while (!lines.isEmpty() && lines.get(0).isBlank()) {
            lines.remove(0);
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isBlank()) {
            lines.remove(lines.size() - 1);
        }
        return String.join("\n", lines);
    }

    private static List<List<String>> padded(List<List<String>> rows) {
        int width = rows.stream().mapToInt(List::size).max().orElse(0);
        List<List<String>> out = new ArrayList<>();
        for (List<String> row : rows) {
            List<String> copy = new ArrayList<>(row);
            while (copy.size() < width) {
                copy.add("");
            }
            out.add(copy);
        }
        return out;
    }

    private static String textTable(List<List<String>> rows) {
        rows = padded(rows);
        int width = rows.get(0).size();
        int[] sizes = new int[width];
        for (List<String> row : rows) {
            for (int i = 0; i < width; i++) {
                sizes[i] = Math.max(sizes[i], row.get(i).length());
            }
        }
        List<String> lines = new ArrayList<>();
        for (List<String> row : rows) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < width; i++) {
                if (i > 0) {
                    sb.append("  ");
                }
                sb.append(String.format("%-" + Math.max(1, sizes[i]) + "s", row.get(i)));
            }
            lines.add(sb.toString().stripTrailing());
        }
        return String.join("\n", lines);
    }

    private static String markdownTable(List<List<String>> rows) {
        rows = padded(rows);
        int width = rows.get(0).size();
        List<String> lines = new ArrayList<>();
        lines.add("| " + String.join(" | ", rows.get(0)) + " |");
        lines.add("|" + "---|".repeat(width));
        for (List<String> row : rows.subList(1, rows.size())) {
            lines.add("| " + String.join(" | ", row) + " |");
        }
        return String.join("\n", lines);
    }
}
