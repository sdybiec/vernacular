#!/bin/bash
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0/
#
# SPDX-License-Identifier: EPL-2.0

# Builds the documentation site into site/ (or the folder given): the MkDocs pages, the Java API, the TypeScript
# API and Librarian running in the browser. It needs what the build needs (docs/contributing/building.md): Bindery
# checked out and built beside this repository, web/'s packages installed (npm ci), and MkDocs Material
# (pip install -r docs/requirements.txt). It compiles Vernacular's bundles first, which leaves the bundles the
# Java API links to in the local Maven repository.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
out=$(realpath -m "${1:-"$root/site"}")
cd "$root"

mkdocs build --strict --site-dir "$out"

modules="releng/com.humanfactor.emf.vernacular.target,$(ls -d bundles/* | paste -sd,)"
mvn -B -ntp -q -DskipTests -pl "$modules" compile
releng/site/javadoc.sh "$out/api/java"

(cd web && npx typedoc --out "$out/api/typescript" --logLevel Warn)
(cd web && node examples/librarian/build.mjs "$out/demo/librarian")
(cd web && node examples/athenaeum/build.mjs "$out/demo/athenaeum")
echo "The site is in $out"
