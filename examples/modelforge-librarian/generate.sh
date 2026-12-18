#!/usr/bin/env bash
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
#
# Generates Librarian's validation and application plug-ins with ModelForge, outside Eclipse, from
# Vernacular's generator jars in a built p2 repository, into target/generated.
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
for bundle in com.humanfactor.emf.vernacular.validation com.humanfactor.emf.vernacular.validation.codegen com.humanfactor.emf.vernacular.app.codegen; do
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
	"librarian.app/src/$package/app/LibraryApplication.java" \
	"librarian.app/src/$package/app/LibraryNavigator.java"; do
	if [ ! -f "$generated/$file" ]; then
		echo "Not generated: $file" >&2
		missing=1
	fi
done
[ "$missing" -eq 0 ]
echo "Generated Librarian's validation and application plug-ins with ModelForge into $generated."
