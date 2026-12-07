#!/usr/bin/env python3
"""Code coverage of all JDK builds, published with GitHub features only (no external service).

  jam_coverage.py summary [--baseline history.json] <coverage-jdkN/jacoco.xml>...
      Markdown table per JDK + merged over all JDKs (+ change against the baseline), for the job
      summary and the pull request comment.
  jam_coverage.py pages <site/coverage> <coverage-jdkN/jacoco.xml>...
      Appends the merged result to history.json and writes index.html, badge.svg and trend.svg
      for GitHub Pages.

Report paths must contain 'jdk<N>'. .exec files cannot be merged across JDKs (each javac emits
different bytecode, so JaCoCo class IDs differ), therefore reports are merged by repository source
file and line number. A merged line is covered when any JDK covered it; merged branches take the
best JDK per line (an approximation).
"""
import html
import json
import os
import re
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
HISTORY_LIMIT = 500


def jdk_of(path):
    m = re.search(r'jdk(\d+)', str(path))
    if not m:
        sys.exit(f'Cannot detect JDK version from path: {path}')
    return int(m.group(1))


def resolve(module, package, file, jdk):
    """Repository path of a source file; JDK-specific roots (java-jdk8 / java-jdk11plus) follow the Maven profiles."""
    candidates = sorted(ROOT.glob(f'{module}/src/main/java*/{package}/{file}'))
    variant = 'java-jdk8' if jdk == 8 else 'java-jdk11plus'
    preferred = [c for c in candidates if c.parent.parts[len(ROOT.parts) + 3] == variant]
    chosen = (preferred or candidates or [ROOT / module / 'src/main/java' / package / file])[0]
    return chosen.relative_to(ROOT).as_posix()


def load(path):
    """{(module, repository path, line): (covered, covered branches, branches)}"""
    jdk = jdk_of(path)
    lines = {}
    for group in ET.parse(path).getroot().iter('group'):
        module = group.get('name')
        for package in group.iter('package'):
            for source in package.iter('sourcefile'):
                file = resolve(module, package.get('name'), source.get('name'), jdk)
                for line in source.iter('line'):
                    cb, mb = int(line.get('cb')), int(line.get('mb'))
                    lines[(module, file, int(line.get('nr')))] = (int(line.get('ci')) > 0, cb, cb + mb)
    return lines


def merge(reports):
    merged = {}
    for lines in reports:
        for key, (covered, cb, tb) in lines.items():
            covered0, cb0, tb0 = merged.get(key, (False, 0, 0))
            merged[key] = (covered0 or covered, max(cb0, cb), max(tb0, tb))
    return merged


def stats(lines):
    per_module = defaultdict(lambda: [0, 0, 0, 0])  # covered lines, lines, covered branches, branches
    for (module, _, _), (covered, cb, tb) in lines.items():
        s = per_module[module]
        s[0] += covered
        s[1] += 1
        s[2] += cb
        s[3] += tb
    total = [sum(col) for col in zip(*per_module.values())] if per_module else [0] * 4
    return dict(per_module), total


def collect(paths):
    """[(column name, per-module counters, total counters)] per JDK, the last column is merged over all JDKs."""
    paths = sorted((p for p in paths if Path(p).is_file()), key=jdk_of)  # failed JDK jobs upload no report
    reports = [(f'JDK {jdk_of(p)}', load(p)) for p in paths]
    if not reports:
        return []
    reports.append(('All JDKs', merge(lines for _, lines in reports)))
    return [(name, *stats(lines)) for name, lines in reports]


def pct(covered, all_):
    return round(100.0 * covered / all_, 2) if all_ else None


def fmt(counters):
    text = lambda v: 'n/a' if v is None else f'{v:.1f} %'
    return f'{text(pct(counters[0], counters[1]))} / {text(pct(counters[2], counters[3]))}'


def delta(counters, base):
    lines, branches = pct(counters[0], counters[1]), pct(counters[2], counters[3])
    if not base or None in (lines, branches, base.get('lines'), base.get('branches')):
        return '–'
    diff = lambda now, before: round(now - before, 1) + 0.0  # + 0.0 turns -0.0 into 0.0
    return f'{diff(lines, base["lines"]):+.1f} / {diff(branches, base["branches"]):+.1f} pp'


def read_history(path):
    path = Path(path)
    return json.loads(path.read_text()) if path.is_file() else []


def summary(paths, baseline_path=None):
    columns = collect(paths)
    if not columns:
        print('No coverage reports found.')
        return
    history = read_history(baseline_path) if baseline_path else []
    base = history[-1] if history else None
    modules = sorted(columns[-1][1])

    head = [name if name != 'All JDKs' else '**All JDKs**' for name, _, _ in columns]
    print('| Module (lines / branches) | ' + ' | '.join(head) + (' | Δ vs `master`' if base else '') + ' |')
    print('|---' * (len(columns) + 1 + bool(base)) + '|')
    for module in modules:
        cells = [fmt(per_module.get(module, [0] * 4)) for _, per_module, _ in columns]
        if base:
            cells.append(delta(columns[-1][1][module], base.get('modules', {}).get(module)))
        print(f'| {module} | ' + ' | '.join(cells) + ' |')
    cells = [fmt(total) for _, _, total in columns]
    if base:
        cells.append(delta(columns[-1][2], base))
    print('| **Total** | ' + ' | '.join(cells) + ' |')
    if base:
        print(f'\nΔ = change of the merged coverage against `master` ({base["commit"][:7]}), pp = percentage points.')


def badge(label, value):
    text = 'n/a' if value is None else f'{value:.1f}%'
    color = '#9f9f9f' if value is None else '#4c1' if value >= 80 else '#dfb317' if value >= 60 else '#e05d44'
    lw, vw = 6 * len(label) + 12, 7 * len(text) + 12  # approximate Verdana 11px widths
    w = lw + vw
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="20" role="img" aria-label="{label}: {text}">
<title>{label}: {text}</title>
<linearGradient id="s" x2="0" y2="100%"><stop offset="0" stop-color="#bbb" stop-opacity=".1"/><stop offset="1" stop-opacity=".1"/></linearGradient>
<clipPath id="r"><rect width="{w}" height="20" rx="3" fill="#fff"/></clipPath>
<g clip-path="url(#r)"><rect width="{lw}" height="20" fill="#555"/><rect x="{lw}" width="{vw}" height="20" fill="{color}"/><rect width="{w}" height="20" fill="url(#s)"/></g>
<g fill="#fff" text-anchor="middle" font-family="Verdana,Geneva,DejaVu Sans,sans-serif" font-size="11">
<text x="{lw / 2}" y="14">{label}</text><text x="{lw + vw / 2}" y="14">{text}</text></g>
</svg>
'''


def trend(history):
    width, height, left, right, top, bottom = 800, 300, 50, 20, 40, 40
    series = [('Lines', '#1f77b4', 'lines'), ('Branches', '#ff7f0e', 'branches')]
    values = [e[key] for e in history for _, _, key in series if e.get(key) is not None]
    lo, hi = (max(0, int(min(values)) // 5 * 5 - 5) if values else 0), 100
    step = 5 if hi - lo <= 40 else 10
    n = len(history)
    x = lambda i: left + (width - left - right) * (i / (n - 1) if n > 1 else 0.5)
    y = lambda v: top + (height - top - bottom) * (hi - v) / (hi - lo)

    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" '
           f'font-family="Verdana,Geneva,DejaVu Sans,sans-serif" font-size="11">',
           f'<rect width="{width}" height="{height}" fill="#fff"/>',
           '<text x="50" y="20" font-size="13" font-weight="bold">Code coverage – merged over all JDKs</text>']
    for v in range(lo, hi + 1, step):
        out.append(f'<line x1="{left}" x2="{width - right}" y1="{y(v):.1f}" y2="{y(v):.1f}" stroke="#e5e5e5"/>'
                   f'<text x="{left - 6}" y="{y(v) + 4:.1f}" text-anchor="end" fill="#666">{v}%</text>')
    for i in sorted({0, n // 2, n - 1}) if n else []:
        anchor = 'middle' if n == 1 or 0 < i < n - 1 else 'start' if i == 0 else 'end'  # keep edge labels inside
        out.append(f'<text x="{x(i):.1f}" y="{height - bottom + 18}" text-anchor="{anchor}" fill="#666">'
                   f'{html.escape(history[i]["date"][:10])}</text>')
    for idx, (name, color, key) in enumerate(series):
        points = [(x(i), y(e[key]), e) for i, e in enumerate(history) if e.get(key) is not None]
        if len(points) > 1:
            out.append(f'<polyline fill="none" stroke="{color}" stroke-width="2" '
                       f'points="{" ".join(f"{px:.1f},{py:.1f}" for px, py, _ in points)}"/>')
        for px, py, e in points:
            out.append(f'<circle cx="{px:.1f}" cy="{py:.1f}" r="3" fill="{color}"><title>{name} {e[key]:.1f}% – '
                       f'{html.escape(e["commit"][:7])} ({html.escape(e["date"][:10])})</title></circle>')
        lx = width - right - 180 + idx * 90
        out.append(f'<rect x="{lx}" y="10" width="12" height="12" fill="{color}"/>'
                   f'<text x="{lx + 16}" y="20">{name}</text>')
    out.append('</svg>\n')
    return '\n'.join(out)


def index_html(columns, history, trend_svg):
    server = os.environ.get('GITHUB_SERVER_URL', 'https://github.com')
    repo = os.environ.get('GITHUB_REPOSITORY', '')

    def commit_link(sha):
        short = html.escape(sha[:7])
        return f'<a href="{server}/{repo}/commit/{html.escape(sha)}">{short}</a>' if repo else short

    def report_link(name):
        if name == 'All JDKs':
            return '<b>All JDKs</b>'
        return f'<a href="{name.replace(" ", "").lower()}/index.html">{name}</a>'

    head = ''.join(f'<th>{report_link(name)}</th>' for name, _, _ in columns)
    rows = ''.join(f'<tr><td>{html.escape(m)}</td>' + ''.join(f'<td>{fmt(pm.get(m, [0] * 4))}</td>' for _, pm, _ in columns) + '</tr>'
                   for m in sorted(columns[-1][1]))
    rows += '<tr><th>Total</th>' + ''.join(f'<th>{fmt(total)}</th>' for _, _, total in columns) + '</tr>'
    hist = ''.join(f'<tr><td>{html.escape(e["date"][:16].replace("T", " "))}</td><td>{commit_link(e["commit"])}</td>'
                   f'<td>{e["lines"]:.1f} %</td><td>{e["branches"]:.1f} %</td></tr>'
                   for e in reversed(history[-30:]) if e.get('lines') is not None and e.get('branches') is not None)
    return f'''<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>JAM – code coverage</title>
<style>
body {{ font-family: -apple-system, Segoe UI, Helvetica, Arial, sans-serif; margin: 2em; color: #24292f; }}
table {{ border-collapse: collapse; margin: 1em 0; }}
th, td {{ border: 1px solid #d0d7de; padding: 4px 10px; text-align: right; }}
th:first-child, td:first-child {{ text-align: left; }}
</style>
</head>
<body>
<h1>JAM – code coverage</h1>
<p><img src="badge.svg" alt="coverage"> Latest <code>master</code> build {commit_link(history[-1]["commit"])},
<code>jam-processor</code> and <code>jam-common</code> without annotations. Values: lines / branches.</p>
{trend_svg}
<h2>Latest build</h2>
<table><tr><th>Module</th>{head}</tr>{rows}</table>
<p>The JDK columns link to the JaCoCo HTML report of that JDK. <i>All JDKs</i> is merged per source line
(a line is covered if any JDK covered it).</p>
<h2>History</h2>
<table><tr><th>Date (UTC)</th><th>Commit</th><th>Lines</th><th>Branches</th></tr>{hist}</table>
</body>
</html>
'''


def pages(site, paths):
    columns = collect(paths)
    if not columns:
        sys.exit('No coverage reports found.')
    site = Path(site)
    site.mkdir(parents=True, exist_ok=True)
    _, per_module, total = columns[-1]
    sha = os.environ.get('GITHUB_SHA', 'local')
    entry = {
        'commit': sha,
        'date': datetime.now(timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ'),
        'lines': pct(total[0], total[1]),
        'branches': pct(total[2], total[3]),
        'modules': {m: {'lines': pct(c[0], c[1]), 'branches': pct(c[2], c[3])} for m, c in sorted(per_module.items())},
        'jdks': {name: {'lines': pct(t[0], t[1]), 'branches': pct(t[2], t[3])} for name, _, t in columns[:-1]},
    }
    history_file = site / 'history.json'
    history = [e for e in read_history(history_file) if e['commit'] != sha] + [entry]
    history = history[-HISTORY_LIMIT:]
    history_file.write_text(json.dumps(history, indent=1) + '\n')
    trend_svg = trend(history)
    (site / 'trend.svg').write_text(trend_svg)
    (site / 'badge.svg').write_text(badge('coverage', entry['lines']))
    (site / 'index.html').write_text(index_html(columns, history, trend_svg))


def main(args):
    if len(args) >= 1 and args[0] == 'summary':
        if len(args) >= 3 and args[1] == '--baseline':
            summary(args[3:], args[2])
        else:
            summary(args[1:])
    elif len(args) >= 2 and args[0] == 'pages':
        pages(args[1], args[2:])
    else:
        sys.exit(__doc__)


if __name__ == '__main__':
    main(sys.argv[1:])
