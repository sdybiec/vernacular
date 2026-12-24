#!/usr/bin/env bash
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
#
# Generates Librarian's validation and application plug-ins and its browser application with ModelForge,
# outside Eclipse, from Vernacular's generator jars in a built p2 repository, into target/generated.
#
# Usage: examples/modelforge-librarian/generate.sh [repository]
#   repository  a built p2 repository; by default releng/com.humanfactor.emf.vernacular.repository/target/repository
# Set MODELFORGE_VERSION to generate with that ModelForge version.
set -euo pipefail

example=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$example/../.." && pwd)
repository=${1:-$root/releng/com.humanfactor.emf.vernacular.repository/target/repository}

rm -rf "$example/target"
mkdir -p "$example/target/generators"
for bundle in com.humanfactor.emf.vernacular.validation com.humanfactor.emf.vernacular.validation.codegen com.humanfactor.emf.vernacular.app.codegen \
	com.humanfactor.emf.vernacular.icons com.humanfactor.emf.vernacular.edit com.humanfactor.emf.vernacular.expression com.humanfactor.emf.vernacular.model; do
	jars=("$repository/plugins/${bundle}_"*.jar)
	if [ ${#jars[@]} -ne 1 ] || [ ! -f "${jars[0]}" ]; then
		echo "Expected one $bundle jar in $repository/plugins; build the repository first." >&2
		exit 1
	fi
	cp "${jars[0]}" "$example/target/generators/$bundle.jar"
done

mvn -B -ntp -q -f "$example/pom.xml" ${MODELFORGE_VERSION:+-Dmodelforge.version="$MODELFORGE_VERSION"} generate-sources

generated="$example/target/generated"
package=com/humanfactor/emf/vernacular/examples/generated/library
missing=0
for file in \
	librarian.validation/META-INF/MANIFEST.MF \
	librarian.validation/build.properties \
	"librarian.validation/src/$package/validation/LibraryValidators.java" \
	librarian.app/plugin.xml \
	librarian.app/META-INF/MANIFEST.MF \
	librarian.app/build.properties \
	librarian.app/model/icons/Book.svg \
	librarian.app/model/icons/Book-disabled.svg \
	"librarian.app/src/$package/app/LibraryApplication.java" \
	"librarian.app/src/$package/app/LibraryNavigator.java" \
	librarian.web/package.json \
	librarian.web/build.mjs \
	librarian.web/index.html \
	librarian.web/src/main.ts \
	librarian.web/src/behavior.ts; do
	if [ ! -f "$generated/$file" ]; then
		echo "Not generated: $file" >&2
		missing=1
	fi
done
[ "$missing" -eq 0 ]
# The browser application reads the desktop application's model file, and the model's Ecore file where it is.
web="$generated/librarian.web"
grep -q '^const MODEL_FILES = "../librarian.app/model";$' "$web/build.mjs" || {
	echo "The browser application doesn't read the application's model file:" >&2
	grep '^const MODEL_FILES' "$web/build.mjs" >&2
	exit 1
}
ecore=$(sed -n '/^const ECORE = \[$/{n;s/^  "\(.*\)",$/\1/p;}' "$web/build.mjs")
[ -f "$web/$ecore" ] || { echo "The browser application names an Ecore file that isn't there: $ecore" >&2; exit 1; }
echo "Generated Librarian's validation and application plug-ins and browser application with ModelForge into $generated."
