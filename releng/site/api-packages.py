# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0/
#
# SPDX-License-Identifier: EPL-2.0

"""Prints Vernacular's API packages, one per line: those a bundle under bundles/ exports without x-internal or x-friends
(docs/api.md). Javadoc for the site documents these and no others."""
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[2]


def manifest_header(text, name):
    # Continuation lines start with one space.
    joined = re.sub(r"\r?\n ", "", text)
    for line in joined.splitlines():
        if line.startswith(name + ":"):
            return line[len(name) + 1:].strip()
    return ""


def split_clauses(value):
    # Commas inside quotes (version ranges, friends lists) don't separate clauses.
    clauses, current, quoted = [], "", False
    for ch in value:
        if ch == '"':
            quoted = not quoted
        if ch == "," and not quoted:
            clauses.append(current.strip())
            current = ""
        else:
            current += ch
    if current.strip():
        clauses.append(current.strip())
    return clauses


packages = []
for manifest in sorted(root.glob("bundles/*/META-INF/MANIFEST.MF")):
    for clause in split_clauses(manifest_header(manifest.read_text(encoding="utf-8"), "Export-Package")):
        name, *directives = [part.strip() for part in clause.split(";")]
        if any(d.startswith("x-internal") or d.startswith("x-friends") for d in directives):
            continue
        packages.append(name)
if not packages:
    sys.exit("no API packages found")
print("\n".join(packages))
