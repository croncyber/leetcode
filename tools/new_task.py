#!/usr/bin/env python3
"""Download a LeetCode problem and create README.md + Java stub in a task folder.

Usage:
    python3 tools/new_task.py <slug-or-url> <task-dir> [--force]

Examples:
    python3 tools/new_task.py two-sum src/challenge/week2/task1
    python3 tools/new_task.py https://leetcode.com/problems/two-sum/ src/challenge/week2/task1

The README is written in one layout: numbered title, difficulty badge, topic
tags, description, and examples in code blocks. Only the Python 3 standard
library is used.
"""

import argparse
import json
import re
import sys
import urllib.request
from html.parser import HTMLParser
from pathlib import Path

GRAPHQL_URL = "https://leetcode.com/graphql"
QUERY = """
query question($slug: String!) {
  question(titleSlug: $slug) {
    questionFrontendId
    title
    difficulty
    isPaidOnly
    topicTags { name }
    content
    codeSnippets { langSlug code }
  }
}
"""

BADGES = {
    "Easy": "![Easy](https://img.shields.io/badge/Easy-00b8a3?style=for-the-badge)",
    "Medium": "![Medium](https://img.shields.io/badge/Medium-ffc01e?style=for-the-badge)",
    "Hard": "![Hard](https://img.shields.io/badge/Hard-ff375f?style=for-the-badge)",
}


def parse_slug(value):
    match = re.search(r"leetcode\.com/problems/([^/?#]+)", value)
    return match.group(1) if match else value.strip().strip("/")


def fetch_question(slug):
    body = json.dumps({"query": QUERY, "variables": {"slug": slug}}).encode()
    request = urllib.request.Request(
        GRAPHQL_URL,
        data=body,
        headers={
            "Content-Type": "application/json",
            "Referer": "https://leetcode.com/problems/%s/" % slug,
            "User-Agent": "Mozilla/5.0",
        },
    )
    with urllib.request.urlopen(request, timeout=30) as response:
        data = json.load(response)
    question = (data.get("data") or {}).get("question")
    if not question:
        sys.exit("Problem '%s' not found on LeetCode." % slug)
    if not question.get("content"):
        sys.exit("Problem '%s' has no public description (premium-only?)." % slug)
    return question


class MarkdownConverter(HTMLParser):
    """Small HTML -> Markdown converter for LeetCode problem descriptions.

    Produces a list of blocks. A block is a markdown string, or a tuple
    ("table", rows) / ("pre", text) that tidy() lays out later.
    """

    INLINE = {"strong": "**", "b": "**", "em": "*", "i": "*"}

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.blocks = []
        self.line = []
        self.pre = None         # text of an open <pre>
        self.table = None       # rows of an open <table>
        self.lists = []         # stack of ["ul"|"ol", counter]
        self.in_code = 0

    def flush(self, prefix=""):
        text = re.sub(r"[ \t ]+", " ", "".join(self.line)).strip()
        self.line = []
        if self.table is not None:
            if self.table and text:
                self.table[-1].append(text)
            return
        if text and text not in ("**", "*"):
            self.blocks.append(prefix + text)

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if self.pre is not None:
            if tag == "br":
                self.pre.append("\n")
            elif tag == "sup":
                self.pre.append("^")
            return
        if tag == "pre":
            self.flush()
            self.pre = []
        elif tag == "table":
            self.flush()
            self.table = []
        elif tag == "tr" and self.table is not None:
            self.table.append([])
        elif tag in ("td", "th"):
            self.line = []
        elif tag in ("p", "div"):
            self.flush()
        elif tag in ("ul", "ol"):
            self.flush()
            self.lists.append([tag, 0])
        elif tag == "li":
            self.flush()
        elif tag == "br":
            self.line.append("  \n")
        elif tag in self.INLINE and self.table is None:
            self.line.append(self.INLINE[tag])
        elif tag == "code":
            self.in_code += 1
            if self.table is None:
                self.line.append("`")
        elif tag == "sup":
            self.line.append("^")
        elif tag == "sub":
            self.line.append("_")
        elif tag == "img":
            self.flush()
            self.blocks.append("![](%s)" % attrs.get("src", ""))

    def handle_endtag(self, tag):
        if self.pre is not None:
            if tag == "pre":
                self.blocks.append(("pre", re.sub(r"<[^>]+>", "", "".join(self.pre))))
                self.pre = None
            return
        if tag == "table":
            rows = [r for r in (self.table or []) if r]
            self.table = None
            if rows:
                self.blocks.append(("table", rows))
        elif tag in ("td", "th"):
            self.flush()
        elif tag in ("p", "div"):
            self.flush()
        elif tag == "li":
            kind, count = self.lists[-1] if self.lists else ("ul", 0)
            if self.lists:
                self.lists[-1][1] += 1
            indent = "  " * (len(self.lists) - 1)
            marker = "%d. " % (count + 1) if kind == "ol" else "- "
            self.flush(indent + marker)
        elif tag in ("ul", "ol"):
            self.flush()
            if self.lists:
                self.lists.pop()
            self.blocks.append("")          # ends the list
        elif tag in self.INLINE and self.table is None:
            self.line.append(self.INLINE[tag])
        elif tag == "code":
            self.in_code -= 1
            if self.table is None:
                self.line.append("`")

    def handle_data(self, data):
        if self.pre is not None:
            self.pre.append(data)
        else:
            self.line.append(data if self.in_code else data.replace("\n", " "))

    def result(self):
        self.flush()
        out = []
        item = re.compile(r"\s*(- |\d+\. )")
        for block in self.blocks:
            if (isinstance(block, str) and out and isinstance(out[-1], str)
                    and item.match(block) and item.match(out[-1])):
                out[-1] += "\n" + block     # keep list items together
            else:
                out.append(block)
        return [b for b in out if b != ""]


def plain(text):
    """Markdown inline text -> plain text for a code block."""
    text = text.replace("  \n", "\n")
    text = re.sub(r"\*\*|`", "", text)
    text = re.sub(r"(?<![\w*])\*(?=\S)|(?<=\S)\*(?![\w*])", "", text)
    return text.strip()


def text_table(rows):
    width = max(len(r) for r in rows)
    rows = [r + [""] * (width - len(r)) for r in rows]
    sizes = [max(len(r[i]) for r in rows) for i in range(width)]
    return "\n".join("  ".join(c.ljust(sizes[i]) for i, c in enumerate(r)).rstrip() for r in rows)


def md_table(rows):
    width = max(len(r) for r in rows)
    rows = [r + [""] * (width - len(r)) for r in rows]
    lines = ["| " + " | ".join(rows[0]) + " |", "|" + "---|" * width]
    lines += ["| " + " | ".join(r) + " |" for r in rows[1:]]
    return "\n".join(lines)


def pre_text(text):
    lines = [l.rstrip() for l in text.split("\n")]
    while lines and not lines[0].strip():
        lines.pop(0)
    while lines and not lines[-1].strip():
        lines.pop()
    return "\n".join(lines)


def example_block(blocks):
    """Merge everything in one example section into a single text block."""
    lines, images = [], []
    for block in blocks:
        if isinstance(block, tuple):
            lines.append(pre_text(block[1]) if block[0] == "pre" else text_table(block[1]))
        elif block.startswith("!["):
            images.append(block)
        else:
            text = plain(block)
            if lines and re.fullmatch(r"(Input|Output|Explanation)\s*:", lines[-1]) and "\n" not in text:
                lines[-1] = lines[-1].rstrip() + " " + text   # "Explanation:" + its text
            else:
                lines.append(text)
    lines = [l for l in lines if l]
    code = ["```text\n" + "\n".join(lines) + "\n```"] if lines else []
    return images + code


def tidy(blocks):
    heading = re.compile(r"\*\*\s*(Example \d+|Constraints|Note)\s*:?\s*\*\*\s*:?")
    result, example = [], None

    def close_example():
        if example is not None:
            result.extend(example_block(example))

    for block in blocks:
        if isinstance(block, str):
            block = re.sub(r"\*\*(\S[^*]*?)\s+\*\*", r"**\1** ", block)
            match = heading.fullmatch(block)
            if match:
                close_example()
                example = [] if match.group(1).startswith("Example") else None
                result.append("### %s:" % match.group(1))
                continue
            if re.match(r"\*\*(Follow[- ]?up|Note)\b", block):
                close_example()
                example = None
                result.append("> " + block.replace("\n", "\n> "))
                continue
        if example is not None:
            example.append(block)
        elif isinstance(block, tuple):
            result.append("```text\n%s\n```" % pre_text(block[1]) if block[0] == "pre"
                          else md_table(block[1]))
        else:
            result.append(block)
    close_example()
    return result


def class_name(title):
    words = re.findall(r"[A-Za-z0-9]+", title)
    name = "".join(w if w.isupper() else w[:1].upper() + w[1:] for w in words)
    return name if name[:1].isalpha() else "Task" + name


def package_for(task_dir):
    parts = task_dir.resolve().parts
    if "src" not in parts:
        return None
    rest = parts[len(parts) - parts[::-1].index("src"):]
    return ".".join(rest) if rest else None


def build_readme(q):
    tags = " · ".join("`%s`" % t["name"] for t in q["topicTags"])
    header = [
        "# %s. %s" % (q["questionFrontendId"], q["title"]),
        "%s &nbsp; %s" % (BADGES.get(q["difficulty"], q["difficulty"]), tags) if tags
        else BADGES.get(q["difficulty"], q["difficulty"]),
    ]
    converter = MarkdownConverter()
    converter.feed(q["content"])
    body = tidy(converter.result())
    return "\n\n".join(header + body) + "\n"


def build_java(q, task_dir):
    snippet = next((s["code"] for s in q["codeSnippets"] or [] if s["langSlug"] == "java"), None)
    name = class_name(q["title"])
    if snippet is None:
        snippet = "class Solution {\n\n}"
    code = re.sub(r"^class Solution\b", "public class %s" % name, snippet, count=1, flags=re.M)
    head = []
    pkg = package_for(task_dir)
    if pkg:
        head.append("package %s;\n" % pkg)
    if re.search(r"\b(List|Map|Set|Queue|Deque|ArrayList|HashMap|HashSet)\b", code):
        head.append("import java.util.*;\n")
    return name, "\n".join(head) + ("\n" if head else "") + code.rstrip() + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("problem", help="LeetCode slug (two-sum) or problem URL")
    parser.add_argument("task_dir", help="folder to create, e.g. src/challenge/week2/task1")
    parser.add_argument("--force", action="store_true", help="overwrite existing files")
    parser.add_argument("--readme-only", action="store_true", help="do not create the Java file")
    args = parser.parse_args()

    q = fetch_question(parse_slug(args.problem))
    task_dir = Path(args.task_dir)
    task_dir.mkdir(parents=True, exist_ok=True)

    files = {task_dir / "README.md": build_readme(q)}
    if not args.readme_only:
        name, java = build_java(q, task_dir)
        files[task_dir / ("%s.java" % name)] = java

    for path, text in files.items():
        if path.exists() and not args.force:
            print("skip  %s (exists, use --force to overwrite)" % path)
            continue
        path.write_text(text, encoding="utf-8")
        print("write %s" % path)


if __name__ == "__main__":
    main()
