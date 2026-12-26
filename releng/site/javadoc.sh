#!/bin/bash
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0/
#
# SPDX-License-Identifier: EPL-2.0

# Writes one Javadoc for Vernacular's API packages, from every bundle under bundles/, into the folder given (site/api/java unless one is given).
# Run it after a build (mvn package), which leaves the target platform's bundles in the local Maven repository's p2
# cache and Bindery's in its repository: their jars make the class path, so links to EMF, Eclipse and Bindery types
# resolve. Javadoc's own maven plugin can't do this for a Tycho reactor: its aggregate goal leaves out bundles that
# arrive through another bundle's re-export.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
out=${1:-"$root/site/api/java"}
m2=${MAVEN_REPOSITORY:-"$HOME/.m2/repository"}
bindery=${BINDERY_REPOSITORY:-"$root/../bindery/releng/com.humanfactor.emf.bindery.repository/target/repository"}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# Every jar a bundle could need, except sources; the p2 cache keeps a few bundles as folders, which go on as is.
# The caches keep every version they ever held, and javac takes a class from the first jar that has it: so the Bindery
# built beside this repository comes first, then the newest version of each bundle.
find "$bindery/plugins" -name '*.jar' ! -name '*.source_*' -print | sort > "$work/classpath.txt"
{
  find "$m2/p2/osgi/bundle" -mindepth 2 -maxdepth 3 \( -name '*.jar' -o -type d -path '*/[0-9]*' \) ! -path '*.source/*' ! -name '*-sources.jar' -print
  find "$m2/com/humanfactor" -name '*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' -print
} | sort -rV >> "$work/classpath.txt"
paste -sd: "$work/classpath.txt" > "$work/classpath"

sources=()
for bundle in "$root"/bundles/*/; do
  [ -d "$bundle/src" ] && sources+=("$bundle/src")
done
# The API packages only (docs/api.md); internal ones still resolve from the source path.
packages=$(python3 -I "$root/releng/site/api-packages.py")

rm -rf "$out"
mkdir -p "$out"
# Options go in a file: the class path alone is longer than a command line may be.
{
  printf '%s\n' -quiet -Xdoclint:none --release 21 -d "'$out'"
  printf -- '-classpath\n"%s"\n' "$(cat "$work/classpath")"
  printf -- '-sourcepath\n"%s"\n' "$(IFS=:; echo "${sources[*]}")"
  printf '%s\n' -doctitle "'Vernacular Java API'" -windowtitle "'Vernacular Java API'" \
    -link https://docs.oracle.com/en/java/javase/21/docs/api/ \
    -group "'Model and presentation'" "'com.humanfactor.emf.vernacular.model*:com.humanfactor.emf.vernacular.expression*:com.humanfactor.emf.vernacular.edit*'" \
    -group "'Validation'" "'com.humanfactor.emf.vernacular.validation*'" \
    -group "'Applications'" "'com.humanfactor.emf.vernacular.app*:com.humanfactor.emf.vernacular.file*:com.humanfactor.emf.vernacular.transaction*:com.humanfactor.emf.vernacular.diagram*'" \
    -group "'Shared and offline models'" "'com.humanfactor.emf.vernacular.cdo*:com.humanfactor.emf.vernacular.vellum*:com.humanfactor.emf.vernacular.emfstore*'" \
    -bottom "'Copyright &copy; 2026 Vernacular contributors. Made available under the Eclipse Public License 2.0.'"
  printf '%s\n' $packages
} > "$work/options"
javadoc "@$work/options"
echo "Javadoc is in $out"
