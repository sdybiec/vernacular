# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
"""Checks that a GenModel names every classifier, feature and literal of its Ecore model.

ModelForge generates from the GenModel as it is and does not reload it, so a class or feature
added to the .ecore needs the GenModel reloaded first (Reload in Eclipse's GenModel editor).
Usage: genmodel-in-step.py <.genmodel> <.ecore>
"""
import re
import sys
import xml.etree.ElementTree as ET

XSI_TYPE = '{http://www.w3.org/2001/XMLSchema-instance}type'


def ecore_elements(path):
    root = ET.parse(path).getroot()
    found = set()
    for classifier in root.findall('eClassifiers'):
        name = classifier.get('name')
        found.add(name)
        for feature in classifier.findall('eStructuralFeatures'):
            found.add(f'{name}/{feature.get("name")}')
        for literal in classifier.findall('eLiterals'):
            found.add(f'{name}/{literal.get("name")}')
    return found


def genmodel_elements(path, ecore_name):
    text = open(path, encoding='utf-8').read()
    pattern = re.escape(ecore_name) + r'#//([A-Za-z0-9_]+(?:/[A-Za-z0-9_]+)?)"'
    return set(re.findall(pattern, text))


def main(genmodel, ecore):
    ecore_name = ecore.rsplit('/', 1)[-1]
    missing = sorted(ecore_elements(ecore) - genmodel_elements(genmodel, ecore_name))
    if missing:
        print(f'{genmodel} does not name these elements of {ecore_name}:', file=sys.stderr)
        for element in missing:
            print(f'  {element}', file=sys.stderr)
        print('Reload the GenModel in Eclipse (Reload in its editor), then regenerate.', file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main(*sys.argv[1:]))
