/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.model.ActionSettings;
import com.humanfactor.emf.vernacular.model.ClassActions;
import com.humanfactor.emf.vernacular.model.ClassDiagrams;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage.Literals;

/**
 * A setting that shows an icon: where a model file has its image and the
 * design it is made from.
 *
 * @param what     what it is called in problems, such as {@code Book's icon}
 * @param name     the name its image's file gets, without extension
 * @param settings the entry that has both
 * @param image    the entry's image
 * @param design   the entry's design
 */
public record IconHolder(String what, String name, EObject settings, EStructuralFeature image, EStructuralFeature design) {

	/** The path of its image, or {@code null}. */
	public String getImage() {
		return (String) settings.eGet(image);
	}

	void setImage(String path) {
		settings.eSet(image, path);
	}

	/** Its design, or {@code null}. */
	public IconDesign getDesign() {
		return (IconDesign) settings.eGet(design);
	}

	static IconHolder group(String className, FeatureIcons entry) {
		return new IconHolder(className + "." + entry.getName() + "'s group icon", className + "-" + entry.getName(),
				entry, Literals.FEATURE_ICONS__IMAGE, Literals.FEATURE_ICONS__ICON);
	}

	static IconHolder partition(String className, FeatureIcons entry) {
		return new IconHolder(className + "." + entry.getName() + "'s partition icon",
				className + "-" + entry.getName() + "-partition", entry, Literals.FEATURE_ICONS__PARTITION_IMAGE,
				Literals.FEATURE_ICONS__PARTITION_ICON);
	}

	/** What shows a design, or {@code null} if the design isn't in a file. */
	public static IconHolder of(IconDesign design) {
		return EcoreUtil.getRootContainer(design) instanceof VernacularModel file
				? of(file).stream().filter(holder -> holder.getDesign() == design).findFirst().orElse(null)
				: null;
	}

	/** Every setting of a file that can have an icon, in the file's order. */
	public static List<IconHolder> of(VernacularModel file) {
		List<IconHolder> holders = new ArrayList<>();
		for (ClassIcons entry : file.getIcons()) {
			String name = entry.getName();
			holders.add(new IconHolder(name + "'s icon", name, entry, Literals.CLASS_ICONS__IMAGE,
					Literals.CLASS_ICONS__ICON));
			for (DecoratorSettings decorator : entry.getDecorators()) {
				holders.add(new IconHolder(name + "'s decorator when " + decorator.getCondition(), name + "-decorator",
						decorator, Literals.DECORATOR_SETTINGS__IMAGE, Literals.DECORATOR_SETTINGS__ICON));
			}
			for (FeatureIcons feature : entry.getFeatures()) {
				holders.add(group(name, feature));
				holders.add(partition(name, feature));
				for (DecoratorSettings decorator : feature.getDecorators()) {
					holders.add(new IconHolder(
							name + "." + feature.getName() + "'s group decorator when " + decorator.getCondition(),
							name + "-" + feature.getName() + "-decorator", decorator, Literals.DECORATOR_SETTINGS__IMAGE,
							Literals.DECORATOR_SETTINGS__ICON));
				}
			}
		}
		for (ClassActions entry : file.getActions()) {
			for (ActionSettings action : entry.getActions()) {
				String id = action.getId() == null || action.getId().isBlank() ? action.getLabel() : action.getId();
				holders.add(new IconHolder(entry.getName() + "'s action \"" + action.getLabel() + "\"'s icon",
						fileName(entry.getName(), id), action, Literals.ACTION_SETTINGS__IMAGE,
						Literals.ACTION_SETTINGS__ICON));
			}
		}
		for (ClassDiagrams entry : file.getDiagrams()) {
			for (DiagramSettings diagram : entry.getDiagrams()) {
				nodes(holders, entry.getName(), diagram.getNodes());
				for (EdgeSettings edge : diagram.getEdges()) {
					holders.add(new IconHolder("The icon of the tool for " + edge.getSource() + "." + edge.getReference(),
							fileName(edge.getSource(), edge.getReference() + " tool"), edge,
							Literals.EDGE_SETTINGS__TOOL_IMAGE, Literals.EDGE_SETTINGS__TOOL_ICON));
				}
			}
		}
		return holders;
	}

	private static void nodes(List<IconHolder> holders, String owner, List<NodeSettings> nodes) {
		for (NodeSettings node : nodes) {
			String made = node.getType() == null || node.getType().isBlank() ? node.getPath() : node.getType();
			holders.add(new IconHolder("The icon of the tool for " + owner + "'s " + made, fileName(owner, made + " tool"),
					node, Literals.NODE_SETTINGS__TOOL_IMAGE, Literals.NODE_SETTINGS__TOOL_ICON));
			nodes(holders, made, node.getNodes());
		}
	}

	/** A file name with only letters, digits and hyphens after the class's name. */
	private static String fileName(String className, String text) {
		String rest = text == null ? "" : text.strip().replaceAll("[^A-Za-z0-9]+", "-").replaceAll("^-|-$", "");
		return (className == null ? "" : className.replaceAll("[^A-Za-z0-9_]+", "-")) + "-"
				+ (rest.isEmpty() ? "icon" : rest.toLowerCase(Locale.ROOT));
	}
}
