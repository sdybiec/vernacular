/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.draw2d.geometry.Rectangle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramLayouter;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramLayout;

class DiagramLayouterTest {

	private static DiagramLayouter<String> tree() {
		DiagramLayouter<String> layouter = new DiagramLayouter<>();
		for (String node : List.of("root", "a", "b", "c", "a1", "a2")) {
			layouter.node(node, new Dimension(80, 30));
		}
		return layouter.link("root", "a").link("root", "b").link("root", "c").link("a", "a1").link("a", "a2")
				.link("a", "elsewhere");
	}

	@ParameterizedTest
	@EnumSource(DiagramLayout.class)
	void everyLayoutPlacesEveryNodeApartFromTheMargin(DiagramLayout layout) {
		Map<String, Point> placed = tree().arrange(layout);

		assertEquals(List.of("root", "a", "b", "c", "a1", "a2"), new ArrayList<>(placed.keySet()));
		int left = placed.values().stream().mapToInt(p -> p.x).min().orElseThrow();
		int top = placed.values().stream().mapToInt(p -> p.y).min().orElseThrow();
		assertEquals(DiagramLayouter.MARGIN, left, layout + " starts at the margin");
		assertEquals(DiagramLayouter.MARGIN, top, layout + " starts at the margin");
		List<Rectangle> boxes = placed.values().stream().map(p -> new Rectangle(p, new Dimension(80, 30))).toList();
		for (int i = 0; i < boxes.size(); i++) {
			for (int j = i + 1; j < boxes.size(); j++) {
				assertFalse(boxes.get(i).intersects(boxes.get(j)), layout + ": nodes " + i + " and " + j + " overlap");
			}
		}
	}

	@ParameterizedTest
	@EnumSource(DiagramLayout.class)
	void separatePairsDoNotCoverEachOther(DiagramLayout layout) {
		Dimension size = new Dimension(145, 38);
		DiagramLayouter<String> layouter = new DiagramLayouter<>();
		for (int i = 1; i <= 5; i++) {
			layouter.node("writer" + i, size);
		}
		for (int i = 1; i <= 5; i++) {
			layouter.node("book" + i, size);
			if (i != 4) {
				layouter.link("book" + i, "writer" + i);
			}
		}
		List<Rectangle> boxes = layouter.arrange(layout).values().stream().map(p -> new Rectangle(p, size)).toList();
		for (int i = 0; i < boxes.size(); i++) {
			for (int j = i + 1; j < boxes.size(); j++) {
				assertFalse(boxes.get(i).intersects(boxes.get(j)), layout + ": nodes " + i + " and " + j + " overlap");
			}
		}
	}

	@Test
	void aTreePutsEachNodeBelowTheOneLinkingToIt() {
		Map<String, Point> placed = tree().arrange(DiagramLayout.TREE);

		assertTrue(placed.get("root").y < placed.get("a").y);
		assertTrue(placed.get("a").y < placed.get("a1").y);
		assertEquals(placed.get("a").y, placed.get("b").y);
	}

	@Test
	void nothingToPlaceIsNothingPlaced() {
		assertTrue(new DiagramLayouter<String>().arrange(DiagramLayout.SPRING).isEmpty());
		assertEquals(Map.of("only", new Point(DiagramLayouter.MARGIN, DiagramLayouter.MARGIN)),
				new DiagramLayouter<String>().node("only", new Dimension(10, 10)).arrange(DiagramLayout.RADIAL));
	}
}
