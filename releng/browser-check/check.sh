#!/usr/bin/env bash
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
#
# Checks Librarian's generated browser application, as stage 16's application check does for the desktop
# (docs/customization.md, Stage 28):
#
# 1. vernacular-generate, from web/, writes the same files from Librarian's GenModel as ModelForge did
#    (examples/modelforge-librarian/generate.sh, run first);
# 2. that copy of the application (ModelForge's is left as it was) installs Vernacular's and Bindery's browser
#    packages from the tarballs npm would publish (web/scripts/stage-npm.mjs and Bindery's releng/npm/stage.mjs, run
#    first), and everything else from npm;
# 3. it type-checks and builds;
# 4. it starts in Chromium, makes and saves its document, and opens it again on the next visit (open.mjs).
#
# Usage: releng/browser-check/check.sh [bindery-checkout], by default the Bindery checkout beside this one.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
bindery=$(cd "${1:-$root/../bindery}" && pwd)
example="$root/examples/modelforge-librarian"
generated="$example/target/generated"
app="$generated/librarian.web"

[ -d "$app" ] || { echo "No browser application in $generated: run examples/modelforge-librarian/generate.sh first" >&2; exit 1; }

# 1. The npm script against ModelForge, in a folder as deep as ModelForge's, so relative paths come out the same.
npm_generated="$example/target/npm-generated"
rm -rf "$npm_generated"
mkdir -p "$npm_generated"
cp -r "$generated/librarian.app" "$npm_generated/"
node "$root/web/src/generate/cli.ts" "$example/model/library.genmodel" --workspace "$npm_generated" \
	--out "$npm_generated/librarian.web"
if ! diff -r "$app" "$npm_generated/librarian.web"; then
	echo "vernacular-generate and ModelForge generated different files for Librarian's browser application." >&2
	exit 1
fi
echo "vernacular-generate generated the same files for Librarian's browser application as ModelForge."

# 2. The packages as npm would publish them.
tarballs="$example/target/tarballs"
rm -rf "$tarballs"
mkdir -p "$tarballs"
for folder in "$bindery/target/npm/web" "$root/web/target/npm"; do
	[ -f "$folder/package.json" ] || { echo "$folder isn't built for npm: run the npm staging scripts first" >&2; exit 1; }
	(cd "$folder" && npm pack --silent --ignore-scripts --pack-destination "$tarballs" >/dev/null)
done
cd "$npm_generated/librarian.web"
npm install --no-audit --no-fund --loglevel=error "$tarballs"/*.tgz

# 3. Type-check and build.
npm run check
npm run build

# 4. Open it.
node "$here/open.mjs" "$npm_generated/librarian.web/dist"
