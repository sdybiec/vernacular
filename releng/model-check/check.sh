#!/usr/bin/env bash
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
#
# Checks that the code generated from Vernacular's own GenModels is up to date: vernacular.genmodel, for
# com.humanfactor.emf.vernacular.model and com.humanfactor.emf.vernacular.model.edit, and workbench.genmodel, for
# com.humanfactor.emf.vernacular.workbench, and athenaeum.genmodel, for the example of that name. Regenerates them with ModelForge (EMF's generator in plain Maven,
# no Eclipse needed) over copies of the bundles, and fails if anything differs from what is checked in. JMerge keeps methods marked @generated NOT, and EMF leaves an
# existing MANIFEST.MF and build.properties alone, so only generated code is compared.
#
# Run from the repository root:
#   releng/model-check/check.sh            # check
#   releng/model-check/check.sh --update   # regenerate the bundles in place
set -euo pipefail

root=$(pwd)
check="$root/releng/model-check"
bundles=(com.humanfactor.emf.vernacular.model com.humanfactor.emf.vernacular.model.edit
	com.humanfactor.emf.vernacular.workbench com.humanfactor.emf.vernacular.examples.athenaeum.model)
# Where a bundle is: an example's model is in examples/.
folder() {
	case "$1" in
		*.examples.*) echo "$root/examples/$1" ;;
		*) echo "$root/bundles/$1" ;;
	esac
}
# What EMF writes for each bundle, besides the code in src/.
files=(plugin.xml plugin.properties build.properties META-INF icons)

update=false
case "${1:-}" in
	--update) update=true ;;
	"") ;;
	*) echo "Usage: $0 [--update]" >&2; exit 2 ;;
esac

model="$root/bundles/com.humanfactor.emf.vernacular.model/model"
python3 -I "$check/genmodel-in-step.py" "$model/vernacular.genmodel" "$model/vernacular.ecore"
workbench="$root/bundles/com.humanfactor.emf.vernacular.workbench/model"
python3 -I "$check/genmodel-in-step.py" "$workbench/workbench.genmodel" "$workbench/workbench.ecore"
python3 -I "$check/genmodel-in-step.py" "$workbench/workbench.genmodel" "$workbench/rules.ecore"
athenaeum="$(folder com.humanfactor.emf.vernacular.examples.athenaeum.model)/model"
for package in athenaeum catalog people circulation; do
	python3 -I "$check/genmodel-in-step.py" "$athenaeum/athenaeum.genmodel" "$athenaeum/$package.ecore"
done

rm -rf "$check/target"
for bundle in "${bundles[@]}"; do
	copy="$check/target/$bundle"
	mkdir -p "$copy"
	cp -r "$(folder "$bundle")/src/." "$copy/"
	for file in "${files[@]}"; do
		if [ -e "$(folder "$bundle")/$file" ]; then
			cp -r "$(folder "$bundle")/$file" "$copy/"
		fi
	done
done

mvn -B -ntp -q -f "$check/pom.xml" ${MODELFORGE_VERSION:+-Dmodelforge.version="$MODELFORGE_VERSION"} generate-sources

status=0
for bundle in "${bundles[@]}"; do
	copy="$check/target/$bundle"
	# Move the plug-in files out, so what is left is the bundle's src/.
	plugin="$check/target/$bundle.plugin"
	mkdir -p "$plugin"
	for file in "${files[@]}"; do
		if [ -e "$copy/$file" ]; then
			mv "$copy/$file" "$plugin/"
		fi
	done
	if $update; then
		rm -rf "$(folder "$bundle")/src"
		cp -r "$copy" "$(folder "$bundle")/src"
		cp -r "$plugin/." "$(folder "$bundle")/"
		continue
	fi
	diff -r "$copy" "$(folder "$bundle")/src" || status=1
	for file in "${files[@]}"; do
		if [ -e "$plugin/$file" ]; then
			diff -r "$plugin/$file" "$(folder "$bundle")/$file" || status=1
		fi
	done
done

if $update; then
	echo "Regenerated ${bundles[*]} from their GenModels."
elif [ $status -ne 0 ]; then
	echo >&2
	echo "The generated code above differs from its GenModel. Regenerate it with" >&2
	echo "  releng/model-check/check.sh --update" >&2
	echo "and mark hand-edited methods @generated NOT." >&2
	exit 1
else
	echo "The generated code matches its GenModels."
fi
