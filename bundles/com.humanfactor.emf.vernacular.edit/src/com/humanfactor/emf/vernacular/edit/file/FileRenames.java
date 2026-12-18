/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.file;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.model.ActionSettings;
import com.humanfactor.emf.vernacular.model.ClassSettings;
import com.humanfactor.emf.vernacular.model.ClassifiedPartitions;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.FeatureSettings;
import com.humanfactor.emf.vernacular.model.Field;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.Section;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.WizardPage;

/**
 * Renames the classes and features a Vernacular model file names, from one
 * version of its package to another, as a {@link Mapping} says each maps: the
 * mapping of a model's migrators, so the file follows what happens to the data
 * ({@code ModelEvolution.updateFile} in {@code com.humanfactor.emf.vernacular.app}).
 * <p>
 * Where a name stands alone, as a class's or a feature's settings name it, it
 * is mapped exactly. Inside label templates, conditions, action values and
 * paths, a feature name is mapped when every feature of that name in the
 * package maps to the same new name; if they map to different names, or to
 * none, it is left as it is and listed, for you to fix. Names that aren't a
 * class or feature of the package, such as enumeration values, preferences
 * and keywords, are left as they are.
 */
public final class FileRenames {

	/** How the source version's classes and features map to the target version's. */
	public interface Mapping {

		/** @return the class's name in the target version, or {@code null} if it maps to none */
		String className(EClass sourceClass);

		/** @return the feature's name in the target version, or {@code null} if it maps to none */
		String featureName(EStructuralFeature sourceFeature);
	}

	/**
	 * @param renamed  each change made, such as {@code Volume.label: {caption} -> {title}}
	 * @param unmapped each name left as it was because it can't be mapped, with where it stands
	 */
	public record Result(List<String> renamed, List<String> unmapped) {

		public boolean isEmpty() {
			return renamed.isEmpty() && unmapped.isEmpty();
		}
	}

	/** What a text holds, so only names are renamed. */
	private enum Kind {
		/** {@code {feature}} inside text. */
		TEMPLATE,
		/** Conditions and action values: names, with values after {@code =}. */
		CONDITION,
		/** A path such as {@code author.name} or {@code ^(Library).name}. */
		PATH
	}

	private static final Set<String> CONDITION_WORDS = Set.of("not", "no", "and", "or", "any", "true", "false", "null");
	private static final String NONE = "\0";

	private final Map<String, String> classes = new HashMap<>();
	private final Map<String, Set<String>> features = new HashMap<>();
	private final EPackage source;
	private final Mapping mapping;
	private final List<String> renamed = new ArrayList<>();
	private final Set<String> unmapped = new LinkedHashSet<>();

	private FileRenames(EPackage source, Mapping mapping) {
		this.source = source;
		this.mapping = mapping;
		for (EClassifier classifier : source.getEClassifiers()) {
			if (classifier instanceof EClass eClass) {
				String name = mapping.className(eClass);
				classes.put(eClass.getName(), name);
				for (EStructuralFeature feature : eClass.getEStructuralFeatures()) {
					String target = mapping.featureName(feature);
					features.computeIfAbsent(feature.getName(), k -> new TreeSet<>())
							.add(target == null ? NONE : target);
				}
			}
		}
	}

	/**
	 * Renames, in {@code file}, the names of {@code source}'s classes and
	 * features as {@code mapping} maps them. It changes nothing else, not even
	 * the file's model version.
	 */
	public static Result apply(VernacularModel file, EPackage source, Mapping mapping) {
		FileRenames renames = new FileRenames(source, mapping);
		for (ClassSettings entry : file.getClasses()) {
			renames.classSettings(entry);
		}
		return new Result(List.copyOf(renames.renamed), List.copyOf(renames.unmapped));
	}

	private void classSettings(ClassSettings entry) {
		String where = entry.getName();
		EClass eClass = source.getEClassifier(entry.getName()) instanceof EClass found ? found : null;
		text(where + ".label", entry::getLabel, entry::setLabel, Kind.TEMPLATE);
		text(where + ".tooltip", entry::getTooltip, entry::setTooltip, Kind.TEMPLATE);
		for (DecoratorSettings decorator : entry.getDecorators()) {
			text(where + ".decorators", decorator::getCondition, decorator::setCondition, Kind.CONDITION);
		}
		for (FilterSettings filter : entry.getFilters()) {
			text(where + ".filters", filter::getCondition, filter::setCondition, Kind.CONDITION);
		}
		for (ActionSettings action : entry.getActions()) {
			text(where + ".actions", action::getValues, action::setValues, Kind.CONDITION);
			text(where + ".actions", action::getCondition, action::setCondition, Kind.CONDITION);
		}
		for (NavigatorTab tab : entry.getNavigator()) {
			texts(where + ".navigator", tab.getReferences());
		}
		columns(where + ".columns", entry.getColumns());
		columns(where + ".treeColumns", entry.getTreeColumns());
		pages(where + ".wizard", entry.getWizard());
		pages(where + ".form", entry.getForm());
		for (DiagramSettings diagram : entry.getDiagrams()) {
			String inDiagram = where + ".diagrams." + diagram.getName();
			for (NodeSettings node : diagram.getNodes()) {
				node(inDiagram, node);
			}
			for (EdgeSettings edge : diagram.getEdges()) {
				className(inDiagram, edge::getSource, edge::setSource);
				text(inDiagram, edge::getReference, edge::setReference, Kind.PATH);
				styles(inDiagram, edge.getStyles());
			}
		}
		for (FeatureSettings feature : entry.getFeatures()) {
			featureSettings(where, eClass, feature);
		}
		className(where, entry::getName, entry::setName);
	}

	private void featureSettings(String className, EClass eClass, FeatureSettings entry) {
		String where = className + "." + entry.getName();
		text(where + ".readOnlyWhen", entry::getReadOnlyWhen, entry::setReadOnlyWhen, Kind.CONDITION);
		String order = entry.getOrder();
		if (order != null && !order.isBlank()) {
			String[] words = order.strip().split("\\s+", 2);
			if (!"label".equals(words[0])) {
				String path = rewrite(where + ".order", words[0], Kind.PATH);
				String changed = words.length > 1 ? path + " " + words[1] : path;
				if (!changed.equals(order.strip())) {
					renamed.add(where + ".order: " + order + " -> " + changed);
					entry.setOrder(changed);
				}
			}
		}
		if (entry.getPartitioning() instanceof ClassifiedPartitions classified) {
			text(where + ".partitioning", classified::getClassifier, classified::setClassifier, Kind.PATH);
		}
		EStructuralFeature feature = eClass == null ? null : eClass.getEStructuralFeature(entry.getName());
		if (feature == null) {
			return; // not a feature of this version: checking the file reports it
		}
		String target = mapping.featureName(feature);
		if (target == null) {
			unmapped.add(where + ": " + entry.getName() + " maps to no feature");
		} else if (!target.equals(entry.getName())) {
			renamed.add(where + ": " + entry.getName() + " -> " + target);
			entry.setName(target);
		}
	}

	private void columns(String where, List<Column> columns) {
		for (Column column : columns) {
			if (column instanceof FeatureColumn featureColumn) {
				text(where, featureColumn::getFeature, featureColumn::setFeature, Kind.PATH);
			}
		}
	}

	private void pages(String where, List<WizardPage> pages) {
		for (WizardPage page : pages) {
			String onPage = where + "." + page.getTitle();
			texts(onPage, page.getFeatures());
			text(onPage, page::getCondition, page::setCondition, Kind.CONDITION);
			for (Section section : page.getSections()) {
				text(onPage, section::getCondition, section::setCondition, Kind.CONDITION);
				for (Field field : section.getFields()) {
					text(onPage, field::getFeature, field::setFeature, Kind.PATH);
					text(onPage, field::getCondition, field::setCondition, Kind.CONDITION);
					text(onPage, field::getEnabledWhen, field::setEnabledWhen, Kind.CONDITION);
				}
			}
		}
	}

	private void node(String where, NodeSettings node) {
		text(where, node::getPath, node::setPath, Kind.PATH);
		className(where, node::getType, node::setType);
		styles(where, node.getStyles());
		for (NodeSettings nested : node.getNodes()) {
			node(where, nested);
		}
	}

	private void styles(String where, List<StyleSettings> styles) {
		for (StyleSettings style : styles) {
			text(where, style::getCondition, style::setCondition, Kind.CONDITION);
		}
	}

	private void texts(String where, EList<String> values) {
		for (int i = 0; i < values.size(); i++) {
			int index = i;
			text(where, () -> values.get(index), value -> values.set(index, value), Kind.PATH);
		}
	}

	private void text(String where, Supplier<String> get, Consumer<String> set, Kind kind) {
		String value = get.get();
		if (value == null || value.isBlank()) {
			return;
		}
		String changed = rewrite(where, value, kind);
		if (!changed.equals(value)) {
			renamed.add(where + ": " + value + " -> " + changed);
			set.accept(changed);
		}
	}

	private void className(String where, Supplier<String> get, Consumer<String> set) {
		String value = get.get();
		if (value == null || value.isBlank()) {
			return;
		}
		String changed = mapClass(where, value.strip());
		if (!changed.equals(value.strip())) {
			renamed.add(where + ": " + value + " -> " + changed);
			set.accept(changed);
		}
	}

	/** Renames the names in {@code text}, leaving everything else, spacing included, as it was. */
	private String rewrite(String where, String text, Kind kind) {
		StringBuilder out = new StringBuilder(text.length());
		boolean inBraces = kind != Kind.TEMPLATE;
		boolean afterEquals = false;
		int i = 0;
		while (i < text.length()) {
			char ch = text.charAt(i);
			if (ch == '\\' && kind == Kind.TEMPLATE && i + 1 < text.length()) {
				out.append(ch).append(text.charAt(i + 1));
				i += 2;
				continue;
			}
			if (kind == Kind.TEMPLATE && (ch == '{' || ch == '}')) {
				inBraces = ch == '{';
				out.append(ch);
				i++;
				continue;
			}
			if (inBraces && Character.isJavaIdentifierStart(ch) && ch != '$') {
				int end = i + 1;
				while (end < text.length() && Character.isJavaIdentifierPart(text.charAt(end))
						&& text.charAt(end) != '$') {
					end++;
				}
				String name = text.substring(i, end);
				char before = lastNonBlank(out);
				if (before == '$' || (afterEquals && kind == Kind.CONDITION)) {
					out.append(name); // a preference, or a value
				} else if (before == '(' && endsWithCaretParen(out)) {
					out.append(mapClass(where, name));
				} else if (kind == Kind.CONDITION && CONDITION_WORDS.contains(name)) {
					out.append(name);
				} else {
					out.append(mapFeature(where, name));
				}
				afterEquals = false;
				i = end;
				continue;
			}
			if (kind == Kind.CONDITION && ch == '=') {
				afterEquals = true;
			} else if (ch == ',' || ch == ':') {
				afterEquals = false;
			}
			out.append(ch);
			i++;
		}
		return out.toString();
	}

	private String mapClass(String where, String name) {
		if (!classes.containsKey(name)) {
			return name; // not a class of this version: checking the file reports it
		}
		String target = classes.get(name);
		if (target == null) {
			unmapped.add(where + ": " + name + " maps to no class");
			return name;
		}
		return target;
	}

	private String mapFeature(String where, String name) {
		Set<String> targets = features.get(name);
		if (targets == null) {
			return name; // not a feature name: an enumeration value, a keyword, or a mistake
		}
		if (targets.size() == 1 && !targets.contains(NONE)) {
			return targets.iterator().next();
		}
		if (targets.contains(NONE) && targets.size() == 1) {
			unmapped.add(where + ": " + name + " maps to no feature");
		} else {
			List<String> names = targets.stream().map(t -> NONE.equals(t) ? "(none)" : t).toList();
			unmapped.add(where + ": features named " + name + " map to different names " + names
					+ "; rename it here by hand");
		}
		return name;
	}

	private static char lastNonBlank(StringBuilder out) {
		for (int i = out.length() - 1; i >= 0; i--) {
			if (!Character.isWhitespace(out.charAt(i))) {
				return out.charAt(i);
			}
		}
		return ' ';
	}

	/** Whether {@code out} ends with {@code ^(}, spaces allowed, so the next name is a class. */
	private static boolean endsWithCaretParen(StringBuilder out) {
		int i = out.length() - 1;
		while (i >= 0 && Character.isWhitespace(out.charAt(i))) {
			i--;
		}
		if (i < 0 || out.charAt(i) != '(') {
			return false;
		}
		i--;
		while (i >= 0 && Character.isWhitespace(out.charAt(i))) {
			i--;
		}
		return i >= 0 && out.charAt(i) == '^';
	}
}
