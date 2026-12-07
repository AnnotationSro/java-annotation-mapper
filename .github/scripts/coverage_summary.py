#!/usr/bin/env python3
"""Merges JaCoCo XML reports of several JDK builds (paths must contain 'jdk<N>').

  coverage_summary.py summary <jdkN/jacoco.xml>...   Markdown table per JDK + merged over all JDKs
  coverage_summary.py codecov <jdkN/jacoco.xml>      Codecov custom coverage JSON with repository paths

.exec files cannot be merged across JDKs (each javac emits different bytecode, so JaCoCo class IDs
differ), therefore reports are merged by repository source file and line number. A merged line is
covered when any JDK covered it; merged branches take the best JDK per line (an approximation).
"""
import json
import re
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def jdk_of(path):
    m = re.search(r'jdk(\d+)', path)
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
    return per_module, total


def fmt(s):
    pct = lambda covered, all_: f'{100.0 * covered / all_:.1f} %' if all_ else 'n/a'
    return f'{pct(s[0], s[1])} / {pct(s[2], s[3])}'


def summary(paths):
    paths = [p for p in paths if Path(p).is_file()]  # failed JDK jobs upload no report
    if not paths:
        print('No coverage reports found.')
        return
    columns = [(f'JDK {jdk_of(p)}', load(p)) for p in sorted(paths, key=jdk_of)]
    columns.append(('**All JDKs**', merge(lines for _, lines in columns)))
    computed = [(name, *stats(lines)) for name, lines in columns]
    modules = sorted({m for _, per_module, _ in computed for m in per_module})

    print('| Module (lines / branches) | ' + ' | '.join(name for name, _, _ in computed) + ' |')
    print('|---' * (len(computed) + 1) + '|')
    for module in modules:
        print(f'| {module} | ' + ' | '.join(fmt(per_module.get(module, [0] * 4)) for _, per_module, _ in computed) + ' |')
    print('| **Total** | ' + ' | '.join(fmt(total) for _, _, total in computed) + ' |')


def codecov(path):
    coverage = defaultdict(dict)
    for (_, file, nr), (covered, cb, tb) in sorted(load(path).items()):
        coverage[file][str(nr)] = (f'{cb}/{tb}' if tb and cb < tb else 1) if covered else 0
    print(json.dumps({'coverage': coverage}, indent=1))


if __name__ == '__main__':
    if len(sys.argv) >= 2 and sys.argv[1] == 'summary':
        summary(sys.argv[2:])
    elif len(sys.argv) == 3 and sys.argv[1] == 'codecov':
        codecov(sys.argv[2])
    else:
        sys.exit(__doc__)
