"""Build the offline compiler reference. Uses only Python's standard library."""
from collections import defaultdict
from html import escape
from html.parser import HTMLParser
from pathlib import Path
import argparse
import json
import re
import runpy
import sys
import textwrap

HERE = Path(__file__).resolve().parent
JAVA = HERE.parent / "compiler/src/main/java/kickc"
TEST = HERE.parent / "compiler/src/test/java/kickc"
SOURCES = {}
for root in (TEST, JAVA):
    for source in sorted(root.rglob("*.java")):
        SOURCES[source.stem] = "../" + source.relative_to(HERE.parent).as_posix()

# Slug, navigation label, heading, summary on the overview.
GROUPS = [
    ("driver", "Build", "From command line to compilation unit", "Resolve inputs, set target defaults and coordinate the build."),
    ("pass0", "Pass 0", "Front end and statement sequences", "Preprocess C, parse it and construct symbols and statements."),
    ("pass1", "Pass 1", "Control flow and SSA construction", "Build blocks, lower calls and give each scalar definition a version."),
    ("pass2", "Pass 2", "SSA optimization", "Simplify expressions, control flow, loops and constants to a fixed point."),
    ("pass3", "Pass 3", "Phi edges and liveness", "Plan block order, remove redundant copies and compute live ranges."),
    ("pass4", "Pass 4", "Allocation and code generation", "Choose locations, synthesize fragments and validate clobbers."),
    ("pass5", "Pass 5", "Assembly optimization", "Remove redundant work, simplify jumps and repair branch reach."),
    ("link", "Link", "Objects and the AOT linker", "Resolve procedures, relocate zero page and assemble the program."),
    ("icl", "ICL", "Intermediate Compiler Language", "Read the graph, its types and its traces, and see what survives linking."),
    ("trace", "Walkthrough", "One loop from C to the CPU", "Follow a screen write from the source program to LDX, TXA, STA and INX."),
    ("reference", "Reference", "Compiler source map", "Locate pass constructors, helper classes, tests and diagnostic switches."),
]
INDEX = ("index", "Overview", "KickC compiler design",
         "Follow a compilation unit from C source to a linked 65xx program. Each pass has an overview, focused chapters and links to the implementation.")
META = {row[0]: row for row in [INDEX] + GROUPS}
PIPELINE = GROUPS[:8]


def inline(line):
    """The guide uses a small markup subset plus checked [[JavaClass]] links."""
    def token(match):
        code, source, label, href, bold = match.groups()
        if code is not None:
            return f'<code>{escape(code)}</code>'
        if source:
            return f'<a href="{SOURCES[source]}"><code>{source}</code></a>'
        if label:
            return f'<a href="{escape(href)}">{inline(label)}</a>'
        return f'<strong>{inline(bold)}</strong>'

    parts = []
    pos = 0
    for m in re.finditer(r"`([^`]+)`|\[\[(\w+)\]\]|\[([^\]]+)\]\(([^)]+)\)|\*\*(.+?)\*\*", line):
        parts.extend((escape(line[pos:m.start()]), token(m)))
        pos = m.end()
    return "".join(parts) + escape(line[pos:])


def table(headers, rows):
    def row(items, tag):
        return "<tr>" + "".join(f"<{tag}>{inline(s.strip())}</{tag}>" for s in items) + "</tr>"
    body = "\n".join(row(r, "td") for r in rows)
    return ('<div class="scroll"><table><thead>' + row(headers, "th")
            + '</thead><tbody>\n' + body + '\n</tbody></table></div>')


def render(markup):
    lines = textwrap.dedent(markup).strip().splitlines()
    out, toc = [], {}
    i = 0
    while i < len(lines):
        s = lines[i].strip()
        i += 1
        if not s:
            continue
        if s.startswith("```"):
            start = i
            while i < len(lines) and lines[i].strip() != "```":
                i += 1
            if i == len(lines):
                raise ValueError(f"Unclosed code block at {lines[start]}")
            out.append("<pre><code>" + escape("\n".join(lines[start:i])) + "</code></pre>")
            i += 1
        elif s.startswith("## "):
            name = s[3:]
            anchor = re.sub("[^a-z0-9]+", "-", name.lower()).strip("-")
            if anchor in toc:
                raise ValueError("Duplicate heading " + name)
            toc[anchor] = name
            out.append(f'<h2 id="{anchor}"><a href="#{anchor}">{inline(name)}</a></h2>')
        elif s.startswith("### "):
            out.append(f'<h3>{inline(s[4:])}</h3>')
        elif s.startswith("|"):
            cells = []
            while True:
                cells.append(re.split(r"(?<!\\)\|", s.strip("|")))
                if i == len(lines) or not lines[i].strip().startswith("|"):
                    break
                s = lines[i].strip()
                i += 1
            if len(cells) < 2 or not all(len(r) == len(cells[0]) for r in cells):
                raise ValueError(f"Malformed table {cells}")
            out.append(table(cells[0], cells[2:]))
        elif re.match(r"^(-|\d+\.) ", s):
            kind = "ul" if s[0] == "-" else "ol"
            items = []
            while True:
                items.append(s.split(" ", 1)[1])
                if i == len(lines) or not re.match(r"^(-|\d+\.) ", lines[i].strip()):
                    break
                s = lines[i].strip()
                i += 1
            out.append(f"<{kind}>" + "".join(f"<li>{inline(v)}</li>" for v in items) + f"</{kind}>")
        else:
            while i < len(lines) and lines[i].strip() and not re.match(r"(##|```|\||- |\d+\. )", lines[i].strip()):
                s += " " + lines[i].strip()
                i += 1
            out.append(f'<p>{inline(s)}</p>')
    if len(toc) > 1:
        links = "".join(f'<a href="#{key}">{inline(title)}</a>' for key, title in toc.items())
        out.insert(1 if out[0].startswith("<p>") else 0, f'<div class="toc">{links}</div>')
    keywords = re.findall(r"\[\[(\w+)\]\]", markup)
    return "\n".join(out), " ".join([*toc.values(), *dict.fromkeys(keywords)])


def dispatch():
    """Index construction sites. Keep repeats, conditional steps and subroutines distinct."""
    methods = defaultdict(lambda: defaultdict(list))
    source = (JAVA / "Compiler.java").read_text(encoding="utf-8")
    source = re.sub(r"/\*.*?\*/", lambda m: "\n" * m[0].count("\n"), source, flags=re.S)
    section = None
    for number, line in enumerate(source.splitlines(), 1):
        line = line.partition("//")[0]
        decl = re.match(r"   (?:private|public|protected) [\w<>]+ (\w+)\(", line)
        if decl:
            method = decl[1]
            phase = re.search("pass([0-5])", method, re.I)
            section = "pass" + phase[1] if phase else "pass0" if method == "compile" else None
        for cls in re.findall(r"\bnew (Pass\w+)\(", line):
            if section is None:
                raise ValueError("Classify " + cls)
            methods[section][method].append((number, cls))
    return methods


def construction_sites(groups):
    result = ['<h2 id="dispatch">Construction sites in Compiler.java</h2>',
              '<p>Read each method separately. These are source locations in declaration order. '
              'Loops, conditionals and calls between methods determine which steps run and how often.</p>']
    for method, sites in groups.items():
        result.append(f'<details><summary><code>{method}()</code> · {len(sites)} sites</summary>')
        result.append(table(["Line", "Implementation"], [
            [f"[{n}]({SOURCES['Compiler']}#L{n})", f"[[{cls}]]"] for n, cls in sites]))
        result.append('</details>')
    return "\n".join(result)


def inventory(methods):
    direct = defaultdict(list)
    for section, groups in methods.items():
        for sites in groups.values():
            for n, cls in sites:
                direct[cls].append(f"[{META[section][1]} · {n}]({SOURCES['Compiler']}#L{n})")
    result = ['<h2 id="inventory">Pass package inventory</h2>',
              '<p>Every Java file in <code>kickc.passes</code> and its subpackages appears below. '
              'A line number links to a direct construction in <code>Compiler.java</code>. '
              'The remaining files include analyses requested lazily by the model, helper steps, '
              'base classes and alternatives. Presence in the package alone does not establish execution.</p>']
    groups = defaultdict(list)
    for path in sorted((JAVA / "passes").rglob("*.java"), key=lambda p:p.stem):
        cls = path.stem
        group = re.match(r"Pass([0-5N])", cls)
        groups["Pass " + group[1] if group else "Support"].append(
            [f"[[{cls}]]", ", ".join(direct[cls]) or "No direct construction"])
    for group, rows in groups.items():
        result.append(f"<h3>{group} · {len(rows)} files</h3>")
        result.append(table(["Source", "Direct sites"], rows))
    return "\n".join(result)


def cards(rows):
    items = []
    for path, number, title, caption in rows:
        items.append(f'<a href="{path}.html"><span class="num">{number}</span>'
                     f'<b>{escape(title)}</b><small>{escape(caption)}</small></a>')
    return '<div class="cards">' + "\n".join(items) + '</div>'


def pages():
    methods = dispatch()
    yield "index", "index", INDEX[2], f"""<p>{INDEX[3]}</p>
<div class="flow">{flow("index")}</div>
<h2>Compilation pipeline</h2>
<p>Build runs the six numbered passes for each C file that needs compilation.
The linker consumes their object files. Open any stage to inspect its decisions and output.</p>
{cards(PIPELINE)}
<h2>Follow the data</h2>
{cards(GROUPS[8:] + [('fragment-generator','Interactive guide','Fragment synthesis','Explore a single A* search and the cost of preserving A.')])}
""", "pipeline architecture"
    for slug, label, title, summary in GROUPS:
        data = runpy.run_path(str(HERE / "author" / (slug + ".py")))
        chapters = data["chapters"]
        overview, terms = render(data["intro"])
        if chapters:
            links = [(slug+"-"+key, f"{label} · {i:02}", name, "") for i,(key,name,_) in enumerate(chapters,1)]
            overview += '<h2 id="chapters">Inside this stage</h2>' + cards(links)
        if slug in methods:
            overview += construction_sites(methods[slug])
            terms += " " + " ".join(cls for sites in methods[slug].values() for n,cls in sites)
        if slug == "reference":
            overview += inventory(methods)
            terms += " " + " ".join(sorted(p.stem for p in (JAVA / "passes").rglob("*.java")))
        if slug == "pass4":
            overview += '<p>Explore the <a href="fragment-generator.html#walkthrough">interactive A* walkthrough</a> for a single fragment.</p>'
        yield slug, slug, title, overview, summary + " " + terms
        for key, name, markup in chapters:
            chapter, terms = render(markup)
            yield slug+"-"+key, slug, name, chapter, terms


def flow(section):
    return '<span aria-hidden="true">→</span>'.join(
        '<a href="{}.html"{}>{}</a>'.format(key, ' aria-current="step"' if key == section else "", label)
        for key, label, _, _ in PIPELINE)


def document(all_pages, position):
    path, section, heading, content, _ = all_pages[position]
    menu = []
    for slug, label, name, _ in [INDEX] + GROUPS:
        if slug in ("index", "driver", "icl"):
            menu.append(f'<strong>{dict(index="Guide",driver="Pipeline",icl="Explore")[slug]}</strong>')
        attrs = ' aria-current="page"' if path == slug else ' class="parent"' if section == slug else ''
        menu.append(f'<a href="{slug}.html"{attrs}>{label if slug != "index" else "Overview"}'
                    + (f" · {name}" if slug.startswith("pass") else "") + "</a>")
        if slug == section:
            for chapter, parent, title, _, _ in all_pages:
                if parent == section and chapter != parent:
                    here = ' aria-current="page"' if path == chapter else ''
                    menu.append(f'<a class="sub" href="{chapter}.html"{here}>{escape(title)}</a>')
    menu.append('<a href="fragment-generator.html">Fragment generator ↗</a>')
    prev_next = []
    for i, caption in ((position-1,"← Previous"), (position+1,"Next →")):
        if 0 <= i < len(all_pages):
            key, parent, title, _, _ = all_pages[i]
            prev_next.append(f'<a href="{key}.html"><small>{caption} · {META[parent][1]}</small>{escape(title)}</a>')
    label = META[section][1]
    breadcrumb = 'Architecture guide' if section == "index" else f'<a href="index.html">Design</a> / <a href="{section}.html">{label}</a>'
    trail = f'<div class="flow">{flow(section)}</div>' if path == section and META[section] in PIPELINE else ""
    return f"""<!doctype html>
<!-- Generated by design/generate.py. Edit design/author instead. -->
<html lang="en"><head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{escape(heading)} · {label} · KickC</title>
<link rel="stylesheet" href="compiler.css">
<script defer src="topics.js"></script><script defer src="compiler.js"></script>
</head><body>
<a class="skip" href="#content">Skip to content</a>
<div class="layout">
<aside>
<button id="toggle" hidden aria-controls="guide" aria-expanded="false">Chapters</button>
<a class="brand" href="index.html"><b>K</b> KickC / Design</a>
<div class="search"><input id="find" type="search" aria-label="Search topics" placeholder="Find a topic or pass…">
<div id="matches" aria-live="polite" hidden></div></div>
<nav id="guide" aria-label="Compiler guide">
{chr(10).join(menu)}
</nav>
</aside>
<main id="content">
<div class="kicker">{breadcrumb}</div>
<h1>{escape(heading)}</h1>
{trail}
{content}
<footer>{''.join(prev_next)}</footer>
</main></div>
</body></html>
"""


class Links(HTMLParser):
    def __init__(self):
        super().__init__()
        self.ids, self.hrefs = set(), []

    def handle_starttag(self, tag, attrs):
        for key, value in attrs:
            if key == "id":
                if value in self.ids:
                    raise ValueError("Duplicate id " + value)
                self.ids.add(value)
            if key in ("href", "src"):
                self.hrefs.append(value)


def validate(outputs):
    parsed = {}
    for name, body in outputs.items():
        if name.endswith(".html"):
            parsed[name] = Links()
            parsed[name].feed(body)
    for name, links in parsed.items():
        for url in links.hrefs:
            if url.startswith(("https://", "http://")):
                continue
            path, _, anchor = url.partition("#")
            path = path or name
            if path not in outputs and not (HERE / path).exists():
                raise ValueError(f"{name} links to missing {url}")
            if anchor and path in parsed and anchor not in parsed[path].ids:
                raise ValueError(f"{name} links to missing anchor {url}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Report stale pages without writing them")
    args = parser.parse_args()
    guide = list(pages())
    outputs = {}
    topics = []
    for i, (path, group, title, _, terms) in enumerate(guide):
        name = path + ".html"
        if name in outputs:
            raise ValueError("Duplicate page " + path)
        outputs[name] = document(guide, i)
        topics.append([name, META[group][1] + " · " + title, terms.lower()])
    outputs["topics.js"] = "// Generated by design/generate.py\nconst guideTopics = " + json.dumps(
        topics, indent=2, ensure_ascii=False) + ";\n"
    validate(outputs)
    stale = []
    for path in HERE.glob("*.html"):
        if path.name not in outputs and "Generated by design/generate.py" in path.read_text(encoding="utf-8")[:150]:
            raise ValueError("Obsolete generated page " + path.name)
    for name, body in outputs.items():
        path = HERE / name
        if path.exists() and path.read_text(encoding="utf-8") == body:
            continue
        stale.append(name)
        if not args.check:
            path.write_bytes(body.encode("utf-8"))
    if stale and args.check:
        sys.exit("Out of date: " + ", ".join(stale))
    print(f"Verified {len(guide)} pages and local links. Updated {len(stale)} files.")


if __name__ == "__main__":
    main()
