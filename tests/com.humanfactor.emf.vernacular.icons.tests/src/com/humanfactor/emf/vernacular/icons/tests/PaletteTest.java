/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.icons.ColorNames;
import com.humanfactor.emf.vernacular.icons.Hsl;
import com.humanfactor.emf.vernacular.icons.KnownPalette;
import com.humanfactor.emf.vernacular.icons.PaletteAdvice;
import com.humanfactor.emf.vernacular.icons.PaletteGenerator;
import com.humanfactor.emf.vernacular.icons.Vision;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.VernacularFactory;

/** Colors, and what makes some of them a good palette. */
class PaletteTest {

	private static PaletteColor color(String name, String value) {
		PaletteColor color = VernacularFactory.eINSTANCE.createPaletteColor();
		color.setName(name);
		color.setValue(value);
		return color;
	}

	private static List<String> advice(PaletteColor... colors) {
		return PaletteAdvice.of(List.of(colors)).stream().map(PaletteAdvice::message).toList();
	}

	private static List<PaletteColor> colors(List<String> values) {
		return values.stream().map(value -> color(value, value)).toList();
	}

	@Test
	void hueSaturationAndLightness() {
		assertEquals(new Hsl(0, 1, 0.5), Hsl.of("#ff0000"));
		assertEquals(new Hsl(120, 1, 0.5), Hsl.of("#00ff00"));
		assertEquals(new Hsl(300, 1, 0.5), Hsl.of("#ff00ff"));
		assertEquals(new Hsl(0, 0, 1), Hsl.of("#ffffff"));
		assertEquals("#bf4040", new Hsl(0, 0.5, 0.5).toColor());
		assertEquals("#ff0000", new Hsl(360, 1, 0.5).toColor());
		Random random = new Random(1);
		for (int i = 0; i < 5000; i++) {
			String color = String.format("#%06x", random.nextInt(0x1000000));
			assertEquals(color, Hsl.of(color).toColor());
		}
	}

	@Test
	void seesFewerColors() {
		for (Vision vision : Vision.values()) {
			assertEquals("#ffffff", vision.see("#ffffff"), vision.getLabel());
			assertEquals("#000000", vision.see("#000000"), vision.getLabel());
		}
		assertEquals("#d95f02", Vision.NORMAL.see("#d95f02"));
		String gray = Vision.GRAYS.see("#d95f02");
		assertEquals(gray.substring(1, 3), gray.substring(3, 5));
		// Red and green, as light as each other, are the ones to mix up.
		Hsl red = Hsl.of(Vision.DEUTERANOPIA.see("#c84040")), green = Hsl.of(Vision.DEUTERANOPIA.see("#648c28"));
		assertTrue(Math.abs(red.hue() - green.hue()) < 15, red + " " + green);
	}

	@Test
	void warnsOfColorsThatAreHardToSee() {
		assertEquals(List.of(), advice(color("teal", "#1b9e77"), color("orange", "#d95f02")));
		assertEquals(List.of("teal and jade are hard to tell apart (ΔE 3)"),
				advice(color("teal", "#1b9e77"), color("jade", "#1ea882")));
		assertEquals(List.of("orange and brown look alike with protanopia (ΔE 2)"),
				advice(color("orange", "#d95f02"), color("brown", "#a6761d")));
		assertEquals(List.of("yellow is faint on a light background (2.0:1)"), advice(color("yellow", "#e6ab02")));
		assertEquals(List.of("navy is faint on a dark background (1.2:1)"), advice(color("navy", "#203a80")));
		assertEquals(List.of(), advice(color("wrong", "blue"), color("none", null)));
	}

	@Test
	void theSpectrumIsEven() {
		List<String> colors = PaletteGenerator.SPECTRUM.generate(List.of(), Set.of(), 6, new Random(1));
		assertEquals(List.of("#bf4040", "#bfbf40", "#40bf40", "#40bfbf", "#4040bf", "#bf40bf"), colors);
		assertEquals(colors, PaletteGenerator.SPECTRUM.generate(colors, Set.of(), 6, new Random(2)));
	}

	@Test
	void makesColorsThatAreEasyToTellApart() {
		for (PaletteGenerator generator : List.of(PaletteGenerator.BALANCED, PaletteGenerator.VIBRANT,
				PaletteGenerator.SUBTLE)) {
			for (int seed = 0; seed < 50; seed++) {
				List<String> colors = generator.generate(List.of(), Set.of(), 8, new Random(seed));
				assertEquals(8, colors.size());
				assertTrue(PaletteAdvice.of(colors(colors)).stream().noneMatch(each -> each.message().contains("tell apart")),
						generator + " " + colors);
			}
		}
		assertEquals(PaletteGenerator.MOST, PaletteGenerator.SPECTRUM
				.generate(List.of(), Set.of(), PaletteGenerator.MOST, new Random(1)).size());
	}

	@Test
	void keepsColorsInTheirPlaces() {
		List<String> now = List.of("#1b9e77", "#d95f02", "#7570b3", "#e7298a");
		List<String> colors = PaletteGenerator.VIBRANT.generate(now, Set.of(1, 3), 5, new Random(1));
		assertEquals("#d95f02", colors.get(1));
		assertEquals("#e7298a", colors.get(3));
		assertNotEquals("#1b9e77", colors.get(0));
		assertEquals(5, colors.size());
		// The even wheel has a color right beside one that is kept, so another is found.
		colors = PaletteGenerator.SPECTRUM.generate(List.of("#bf4040", "#40bf40"), Set.of(0, 1), 3, new Random(1));
		assertTrue(PaletteAdvice.of(colors(colors)).stream().noneMatch(each -> each.message().contains("tell apart")),
				colors.toString());
	}

	@Test
	void namesColors() {
		assertEquals("teal", ColorNames.name("#1b9e77", Set.of()));
		assertEquals("navy", ColorNames.name("#1f3a7f", Set.of()));
		assertEquals("gray", ColorNames.name("#7f7f7f", Set.of()));
		assertNotEquals("teal", ColorNames.name("#1b9e77", Set.of("teal")));
		List<String> taken = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			taken.add(ColorNames.name("#ffffff", taken));
		}
		assertEquals(5, Set.copyOf(taken).size());
		assertEquals("white", taken.getFirst());
		assertEquals("white2", ColorNames.unused("white", List.of("white")));
	}

	@Test
	void knownPalettes() {
		for (KnownPalette palette : KnownPalette.values()) {
			List<String> names = palette.getColors().stream().map(KnownPalette.NamedColor::name).toList();
			assertEquals(names.size(), Set.copyOf(names).size(), palette.getLabel());
			palette.getColors().forEach(each -> assertTrue(each.value().matches("#[0-9a-f]{6}"), each.toString()));
			assertTrue(PaletteAdvice.of(colors(palette.getColors().stream().map(KnownPalette.NamedColor::value).toList()))
					.stream().noneMatch(each -> each.message().contains("tell apart")), palette.getLabel());
		}
	}
}
