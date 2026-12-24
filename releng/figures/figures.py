#!/usr/bin/env python3
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
"""Writes the figure sets of com.humanfactor.emf.vernacular.icons from fonts and folders of SVG icons.

A figure set is a text file with a line for each figure: its name, its bounds (x y width height), how far a letter
after it is moved to the right, and its SVG path, separated by tabs. Lines are sorted by name, y grows downwards.

Usage (needs fontTools):
  figures.py font FONT.ttf OUT.figures            the letters A-Z and a-z and the digits of a font
  figures.py svg FOLDER OUT.figures [SKIP.txt]    each SVG file of one path, but for the names in SKIP.txt
"""
import re
import string
import sys
from pathlib import Path

from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.svgLib.path import parse_path
from fontTools.ttLib import TTFont


def number(value):
    text = f"{value:.2f}".rstrip("0").rstrip(".")
    return "0" if text == "-0" else text


def figure(name, draw, advance, glyphs=None):
    bounds = BoundsPen(glyphs)
    draw(bounds)
    if bounds.bounds is None:
        return None
    path = SVGPathPen(glyphs, ntos=number)
    draw(path)
    left, top, right, bottom = bounds.bounds
    box = " ".join(number(each) for each in (left, top, right - left, bottom - top))
    return "\t".join((name, box, number(advance), path.getCommands()))


def letters(file):
    font = TTFont(file)
    glyphs = font.getGlyphSet()
    names = font.getBestCmap()
    for letter in string.digits + string.ascii_uppercase + string.ascii_lowercase:
        glyph = glyphs[names[ord(letter)]]
        yield figure(letter, lambda pen: glyph.draw(TransformPen(pen, (1, 0, 0, -1, 0, 0))), glyph.width, glyphs)


def icons(folder, skipped):
    for file in Path(folder).glob("*.svg"):
        paths = re.findall(r'<path[^>]*?\sd="([^"]*)"', file.read_text(), re.S)
        if file.stem not in skipped and len(paths) == 1:
            yield figure(file.stem, lambda pen: parse_path(" ".join(paths[0].split()), pen), 0)


def main():
    kind, source, target = sys.argv[1:4]
    figures = letters(source) if kind == "font" else icons(source, set(Path(sys.argv[4]).read_text().split()) if len(sys.argv) > 4 else set())
    lines = sorted(filter(None, figures))
    Path(target).write_text("\n".join(lines) + "\n")
    print(f"{target}: {len(lines)} figures")


main()
