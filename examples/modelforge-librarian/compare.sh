#!/usr/bin/env bash
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
#
#
# Compares what ModelForge generated for Librarian (run generate.sh first) with what Eclipse
# generated for it (the generator tests, run with -Dvernacular.generatedApplication, which CI
# passes). The two must match file for file, apart from the project files that only an Eclipse
# workspace writes, and the parent pom line and build output that releng/application-check adds.
#
# Usage: compare.sh [eclipse-output], by default releng/application-check/generated.
set -euo pipefail

example=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$example/../.." && pwd)
eclipse=${1:-$root/releng/application-check/generated}
maven="$example/target/generated"

workspace_only=(-x .project -x .classpath -x .settings -x bin -x target)
status=0
for project in librarian.validation librarian.app; do
	if [ ! -d "$eclipse/$project" ]; then
		echo "No Eclipse output for $project in $eclipse: build with -Dvernacular.generatedApplication=$eclipse" >&2
		exit 1
	fi
	if [ ! -d "$maven/$project" ]; then
		echo "No ModelForge output for $project in $maven: run generate.sh first" >&2
		exit 1
	fi
	expected=$(mktemp -d)
	cp -r "$eclipse/$project/." "$expected"
	# Undo exactly what releng/application-check/check.sh appends.
	properties="$expected/build.properties"
	suffix=$'\ntycho.pomless.parent = ../..\n'
	if [ -f "$properties" ]; then
		content=$(cat "$properties"; printf x)
		content=${content%x}
		if [[ "$content" == *"$suffix" ]]; then
			printf '%s' "${content%"$suffix"}" > "$properties"
		fi
	fi
	if ! diff -r "${workspace_only[@]}" "$expected" "$maven/$project"; then
		echo "ModelForge and Eclipse generated different files for $project." >&2
		status=1
	fi
	rm -rf "$expected"
done
[ "$status" -eq 0 ]
echo "ModelForge generated the same files for Librarian's validation and application plug-ins as Eclipse."
