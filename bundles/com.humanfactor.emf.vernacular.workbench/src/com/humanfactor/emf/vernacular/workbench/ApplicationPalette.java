/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.icons.ColorNames;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.icons.KnownPalette;
import com.humanfactor.emf.vernacular.icons.KnownPalette.NamedColor;
import com.humanfactor.emf.vernacular.icons.PaletteGenerator;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/**
 * The palette of an application whose model files are open, and commands that
 * change it as a whole. Its icons follow: designs name the palette's colors, so
 * they change with a color's value, and with its name.
 */
public final class ApplicationPalette {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private static final List<EAttribute> USES = List.of(P.getShapeDesign_Fill(), P.getShapeDesign_Stroke(),
			P.getFigureDesign_Color(), P.getBadgeDesign_Color());

	private ApplicationPalette() {
	}

	/** The palette that the commands change: that of the first file with one, or {@code null}. */
	public static Palette of(Application application) {
		return ApplicationIcons.filesOf(application).stream().map(VernacularModel::getPalette).filter(Objects::nonNull)
				.findFirst().orElse(null);
	}

	/** The colors of the palettes of all the application's files. */
	public static List<PaletteColor> colors(Application application) {
		return ApplicationIcons.filesOf(application).stream().map(VernacularModel::getPalette).filter(Objects::nonNull)
				.flatMap(palette -> palette.getColors().stream()).toList();
	}

	/** The icons whose designs name a color. */
	public static List<IconHolder> uses(Application application, String color) {
		return ApplicationIcons.of(application).designed().stream()
				.filter(holder -> parts(holder.getDesign()).stream()
						.anyMatch(part -> USES.stream().anyMatch(use -> uses(part, use) && color.equals(part.eGet(use)))))
				.toList();
	}

	/**
	 * A command that makes up new colors for the palette, or makes one if there
	 * is none. The colors get names for how they look, and the icons with a color
	 * that was replaced have the new one.
	 *
	 * @param kept  the colors to leave as they are
	 * @param count how many to have, at least 1; without the last of those not kept if there are more
	 */
	public static Command generate(Application application, PaletteGenerator generator, Set<PaletteColor> kept,
			int count, RandomGenerator random) {
		List<PaletteColor> now = remaining(application, kept, count);
		Set<Integer> places = places(now, kept);
		List<String> values = generator.generate(now.stream().map(PaletteColor::getValue).toList(), places,
				Math.max(count, now.size()), random);
		return replace(application, "Generate Palette", now, places, values.stream().map(value -> new NamedColor(null, value)).toList());
	}

	/** A command that gives the application a known palette, but for the colors to keep, which stay in their places. */
	public static Command use(Application application, KnownPalette palette, Set<PaletteColor> kept) {
		List<PaletteColor> now = remaining(application, kept, palette.getColors().size());
		return replace(application, "Use " + palette.getLabel(), now, places(now, kept), palette.getColors());
	}

	/** The palette's colors without the last ones not kept, down to a count. */
	private static List<PaletteColor> remaining(Application application, Set<PaletteColor> kept, int count) {
		Palette palette = of(application);
		List<PaletteColor> remaining = palette == null ? new ArrayList<>() : new ArrayList<>(palette.getColors());
		for (int i = remaining.size() - 1; i >= 0 && remaining.size() > count; i--) {
			if (!keeps(kept, remaining.get(i))) {
				remaining.remove(i);
			}
		}
		return remaining;
	}

	private static boolean keeps(Set<PaletteColor> kept, PaletteColor color) {
		return kept.contains(color) && color.getValue() != null && color.getValue().matches("#[0-9a-fA-F]{6}");
	}

	private static Set<Integer> places(List<PaletteColor> now, Set<PaletteColor> kept) {
		Set<Integer> places = new HashSet<>();
		for (int i = 0; i < now.size(); i++) {
			if (keeps(kept, now.get(i))) {
				places.add(i);
			}
		}
		return places;
	}

	/** @param colors the new ones; those without a name get one */
	private static Command replace(Application application, String text, List<PaletteColor> now, Set<Integer> kept,
			List<NamedColor> colors) {
		// Names have to differ from those of other files' palettes too, and of colors that are kept.
		Set<String> taken = new HashSet<>();
		Palette palette = of(application);
		colors(application).stream().filter(each -> each.eContainer() != palette).forEach(each -> taken.add(each.getName()));
		kept.forEach(place -> taken.add(now.get(place).getName()));
		List<NamedColor> named = new ArrayList<>();
		for (int i = 0; i < Math.max(colors.size(), now.size()); i++) {
			if (kept.contains(i)) {
				named.add(new NamedColor(now.get(i).getName(), now.get(i).getValue()));
			} else if (i < colors.size()) {
				NamedColor color = colors.get(i);
				String name = color.name() == null ? ColorNames.name(color.value(), taken)
						: ColorNames.unused(color.name(), taken);
				taken.add(name);
				named.add(new NamedColor(name, color.value()));
			}
		}
		if (palette != null && named.equals(palette.getColors().stream()
				.map(each -> new NamedColor(each.getName(), each.getValue())).toList())) {
			return UnexecutableCommand.INSTANCE;
		}
		return ApplicationIcons.change(application, text, () -> set(application, now, named));
	}

	private static void set(Application application, List<PaletteColor> now, List<NamedColor> named) {
		Palette palette = of(application);
		if (palette == null) {
			palette = VernacularFactory.eINSTANCE.createPalette();
			ApplicationIcons.filesOf(application).getFirst().setPalette(palette);
		}
		palette.getColors().removeIf(each -> !now.contains(each));
		Map<String, String> renamed = new HashMap<>();
		for (int i = 0; i < named.size(); i++) {
			PaletteColor color;
			if (i < now.size()) {
				color = now.get(i);
				if (color.getName() != null) {
					renamed.putIfAbsent(color.getName(), named.get(i).name());
				}
			} else {
				color = VernacularFactory.eINSTANCE.createPaletteColor();
				palette.getColors().add(color);
			}
			color.setName(named.get(i).name());
			color.setValue(named.get(i).value());
		}
		rename(application, renamed);
		// Generated designs take the palette's colors in turn, so they follow when there are more or fewer.
		IconSet icons = ApplicationIcons.of(application);
		if (icons.designed().stream().anyMatch(holder -> holder.getDesign().isGenerated())) {
			icons.addDesigns();
		}
	}

	/** Has the designs that name colors use their new names, all at once, so two can swap theirs. */
	private static void rename(Application application, Map<String, String> renamed) {
		for (IconHolder holder : ApplicationIcons.of(application).designed()) {
			IconDesign design = EcoreUtil.copy(holder.getDesign());
			for (EObject part : parts(design)) {
				for (EAttribute use : USES) {
					if (uses(part, use) && part.eGet(use) != null && renamed.containsKey(part.eGet(use))) {
						part.eSet(use, renamed.get(part.eGet(use)));
					}
				}
			}
			if (EcoreUtil.equals(design, holder.getDesign())) {
				continue;
			}
			if (design.isGenerated()) {
				// Changing it in place would make it look like somebody's own design.
				holder.settings().eSet(holder.design(), design);
			} else {
				replaceUses(parts(holder.getDesign()), parts(design));
			}
		}
	}

	private static void replaceUses(List<EObject> parts, List<EObject> renamed) {
		for (int i = 0; i < parts.size(); i++) {
			for (EAttribute use : USES) {
				if (uses(parts.get(i), use) && !Objects.equals(parts.get(i).eGet(use), renamed.get(i).eGet(use))) {
					parts.get(i).eSet(use, renamed.get(i).eGet(use));
				}
			}
		}
	}

	private static List<EObject> parts(IconDesign design) {
		return design.eContents();
	}

	private static boolean uses(EObject part, EAttribute use) {
		return use.getEContainingClass().isInstance(part);
	}

	/** Has designs follow when a color is renamed, in the same command. */
	static void addTo(Behavior behavior) {
		behavior.react(P.getPaletteColor_Name(), (domain, object, change) -> {
			Application application = EcoreUtil.getRootContainer(object) instanceof VernacularModel file
					? ApplicationDesign.of(file) : null;
			String before = change.getOldStringValue(), after = ((PaletteColor) object).getName();
			if (application == null || before == null || before.isBlank() || after == null || after.isBlank()
					|| uses(application, before).isEmpty() || colors(application).stream().anyMatch(each -> each != object
							&& (before.equals(each.getName()) || after.equals(each.getName())))) {
				return null; // with two of a name, the designs could mean the other
			}
			return ApplicationIcons.change(application, "Rename Color", () -> rename(application, Map.of(before, after)));
		});
	}
}
