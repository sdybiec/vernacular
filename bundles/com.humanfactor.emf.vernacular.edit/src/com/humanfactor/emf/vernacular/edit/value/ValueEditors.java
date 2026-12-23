/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.value;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;

/**
 * Chooses how each value is edited, in the property sheet, tables, wizards
 * and dialogs alike. For a feature it takes, in order: an editor set for the
 * feature in code; the editor named in a Vernacular model file or by the
 * feature's {@code editor} presentation annotation; an editor for the
 * feature's data type, then for its Java class; and otherwise the default
 * for its kind: a check box for booleans, a drop-down for enumerations and
 * single references, a color dialog for SWT colors, a dialog for other many-valued features, and text.
 *
 * <p>
 * Text is shown and typed in a {@link DisplayFormat}: one set for the data
 * type or its Java class, else a built-in one in the registry's locale for
 * whole numbers, decimals and {@code java.time} values, else the stored text.
 * Typed values are checked against the data type's facets.
 *
 * <p>
 * Named editors: {@code color}, {@code suggest} (values other objects have),
 * {@code values} and {@code multiLine}; code can add more.
 */
public final class ValueEditors {

	/** The presentation key naming a feature's editor. */
	public static final String EDITOR = "editor";

	private final boolean annotations;
	private final Map<EStructuralFeature, ValueEditor> byFeature = new HashMap<>();
	private final Map<String, ValueEditor> byName = new HashMap<>();
	private final Map<EDataType, ValueEditor> byDataType = new HashMap<>();
	private final Map<Class<?>, ValueEditor> byClass = new LinkedHashMap<>();
	private final Map<EDataType, DisplayFormat> formatByDataType = new HashMap<>();
	private final Map<Class<?>, DisplayFormat> formatByClass = new LinkedHashMap<>();
	private Locale locale = Locale.getDefault(Locale.Category.FORMAT);

	private ValueEditors(boolean annotations) {
		this.annotations = annotations;
		byName.put("color", ValueEditor.color());
		byName.put("suggest", ValueEditor.usedValues());
		byName.put("values", ValueEditor.values());
		byName.put("multiLine", ValueEditor.multiLine());
		byName.put("date", ValueEditor.date());
		byName.put("spinner", ValueEditor.spinner());
		byName.put("slider", ValueEditor.slider());
		byName.put("file", ValueEditor.file());
		byName.put("folder", ValueEditor.folder());
		byName.put("checklist", ValueEditor.checklist());
		byName.put("password", ValueEditor.password());
	}

	/** Editors that also read names from Vernacular model files and presentation annotations. */
	public static ValueEditors fromAnnotations() {
		return new ValueEditors(true);
	}

	/** Editors set in code only. */
	public static ValueEditors empty() {
		return new ValueEditors(false);
	}

	/**
	 * The editors of a domain's document, which every view, table, wizard and
	 * dialog of the domain uses unless it is given others: those set with
	 * {@link VernacularCommands#setValueEditors}, or new ones
	 * {@linkplain #fromAnnotations() from annotations} for a domain that isn't
	 * Vernacular's.
	 */
	public static ValueEditors of(EditingDomain domain) {
		VernacularCommands commands = VernacularCommands.of(domain);
		return commands == null ? fromAnnotations() : commands.getValueEditors();
	}

	/** Edits one feature with the given editor. */
	public ValueEditors feature(EStructuralFeature feature, ValueEditor editor) {
		byFeature.put(Objects.requireNonNull(feature), Objects.requireNonNull(editor));
		return this;
	}

	/** Names an editor, so that a model file or annotation can choose it. */
	public ValueEditors named(String name, ValueEditor editor) {
		byName.put(Objects.requireNonNull(name), Objects.requireNonNull(editor));
		return this;
	}

	/** Edits single values of a data type with the given editor. */
	public ValueEditors type(EDataType type, ValueEditor editor) {
		byDataType.put(Objects.requireNonNull(type), Objects.requireNonNull(editor));
		return this;
	}

	/** Edits single values of a Java class, or of its subclasses, with the given editor. */
	public ValueEditors type(Class<?> type, ValueEditor editor) {
		byClass.put(Objects.requireNonNull(type), Objects.requireNonNull(editor));
		return this;
	}

	/** Shows and reads values of a data type as text in the given format. */
	public ValueEditors format(EDataType type, DisplayFormat format) {
		formatByDataType.put(Objects.requireNonNull(type), Objects.requireNonNull(format));
		return this;
	}

	/** Shows and reads values of a Java class as text in the given format. */
	public ValueEditors format(Class<?> type, DisplayFormat format) {
		formatByClass.put(Objects.requireNonNull(type), Objects.requireNonNull(format));
		return this;
	}

	/** The locale of the built-in formats; the default is the user's format locale. */
	public ValueEditors locale(Locale locale) {
		this.locale = Objects.requireNonNull(locale);
		return this;
	}

	public Locale getLocale() {
		return locale;
	}

	/**
	 * The editor for a feature, never {@code null}.
	 *
	 * @throws IllegalArgumentException if a model file or annotation names an
	 *                                  editor nobody registered
	 */
	public ValueEditor find(EStructuralFeature feature) {
		ValueEditor editor = byFeature.get(feature);
		if (editor != null) {
			return editor;
		}
		String name = annotations ? name(feature) : null;
		if (name != null) {
			editor = lookUp(name);
			if (editor == null) {
				throw new IllegalArgumentException("No value editor '" + name + "' for " + feature.getName()
						+ "; known editors are " + new TreeSet<>(byName.keySet()));
			}
			return editor;
		}
		if (!feature.isMany()) {
			editor = forType(feature.getEType());
			if (editor != null) {
				return editor;
			}
		}
		return byKind(feature.isMany(), feature instanceof EReference reference && reference.isContainment(),
				feature.getEType());
	}

	/** The editor for a value of a type, such as an operation's parameter. */
	public ValueEditor find(EClassifier type) {
		ValueEditor editor = forType(type);
		return editor != null ? editor : byKind(false, false, type);
	}

	private ValueEditor forType(EClassifier type) {
		if (type instanceof EDataType dataType && byDataType.containsKey(dataType)) {
			return byDataType.get(dataType);
		}
		Class<?> instance = type.getInstanceClass();
		if (instance != null) {
			for (Map.Entry<Class<?>, ValueEditor> entry : byClass.entrySet()) {
				if (entry.getKey().isAssignableFrom(instance)) {
					return entry.getValue();
				}
			}
		}
		return null;
	}

	private static ValueEditor byKind(boolean many, boolean containment, EClassifier type) {
		if (many) {
			return containment ? ValueEditor.text() : ValueEditor.values();
		}
		if (type instanceof EEnum || type instanceof EClass) {
			return ValueEditor.dropDown();
		}
		Class<?> instance = type.getInstanceClass();
		if (instance == boolean.class || instance == Boolean.class) {
			return ValueEditor.checkBox();
		}
		if (instance != null && "org.eclipse.swt.graphics.RGB".equals(instance.getName())) {
			return ValueEditor.color();
		}
		if (EditedValue.isDate(instance)) {
			return ValueEditor.date();
		}
		return ValueEditor.text();
	}

	/** The format text values of a data type are shown and typed in. */
	public DisplayFormat formatFor(EDataType type) {
		DisplayFormat format = formatByDataType.get(type);
		if (format != null) {
			return format;
		}
		Class<?> instance = type.getInstanceClass();
		if (instance != null) {
			for (Map.Entry<Class<?>, DisplayFormat> entry : formatByClass.entrySet()) {
				if (entry.getKey().isAssignableFrom(instance) || boxed(instance) == entry.getKey()) {
					return entry.getValue();
				}
			}
		}
		return DisplayFormats.forType(type, locale);
	}

	/**
	 * The editor a name stands for: a registered name, or {@code file:} and file
	 * name patterns separated by semicolons, such as {@code file:*.csv;*.txt},
	 * which is {@link ValueEditor#file(String...)} with those patterns.
	 *
	 * @return the editor, or {@code null} if no editor has that name
	 * @throws IllegalArgumentException if a {@code file:} name has no patterns
	 */
	public ValueEditor lookUp(String name) {
		List<String> patterns = filePatterns(name);
		return patterns != null ? ValueEditor.file(patterns.toArray(String[]::new)) : byName.get(name.strip());
	}

	/**
	 * The file name patterns a {@code file:} editor name lists, such as
	 * {@code *.csv} and {@code *.txt} for {@code file:*.csv;*.txt}.
	 *
	 * @return the patterns, or {@code null} if the name doesn't start with
	 *         {@code file:}
	 * @throws IllegalArgumentException if it lists no patterns
	 */
	public static List<String> filePatterns(String name) {
		String stripped = name.strip();
		if (!stripped.startsWith(FILE_PREFIX)) {
			return null;
		}
		List<String> patterns = new ArrayList<>();
		for (String pattern : stripped.substring(FILE_PREFIX.length()).split(";")) {
			if (!pattern.isBlank()) {
				patterns.add(pattern.strip());
			}
		}
		if (patterns.isEmpty()) {
			throw new IllegalArgumentException("'" + stripped + "' lists no file name patterns, as in file:*.csv;*.txt");
		}
		return List.copyOf(patterns);
	}

	private static final String FILE_PREFIX = "file:";

	/** How one feature of one object is edited. */
	public EditedValue edit(EObject object, EStructuralFeature feature) {
		return new EditedValue(object, feature, feature.getEType(), find(feature), this);
	}

	/**
	 * How one feature of one object is edited with a named editor, such as a
	 * layout's widget hint.
	 *
	 * @throws IllegalArgumentException if nobody registered an editor of that
	 *                                  name
	 */
	public EditedValue edit(EObject object, EStructuralFeature feature, String editorName) {
		ValueEditor editor = lookUp(editorName);
		if (editor == null) {
			throw new IllegalArgumentException("No value editor '" + editorName + "' for " + feature.getName()
					+ "; known editors are " + new TreeSet<>(byName.keySet()));
		}
		return new EditedValue(object, feature, feature.getEType(), editor, this);
	}

	/** How a value of a type, such as an operation's parameter, is edited. */
	public EditedValue edit(EClassifier type) {
		return new EditedValue(null, null, type, find(type), this);
	}

	/** The name a model file or annotation gives a feature's editor, or {@code null}. */
	/**
	 * Whether a feature's value is a password: its editor, named in the
	 * Vernacular model file or a presentation annotation, is {@code password}.
	 * Label templates, tooltips and Find then show or match it as hidden. A
	 * password editor registered in code only hides the value where that
	 * registry edits it; name it in the file to hide it everywhere.
	 */
	public static boolean isPassword(EStructuralFeature feature) {
		return feature != null && "password".equals(name(feature));
	}

	/** What a label, tooltip or Find shows for a password: dots, or nothing if it is empty. */
	public static String hidden(Object value) {
		return value == null || value.toString().isEmpty() ? "" : MASK;
	}

	/** The dots that stand for a password's value. */
	public static final String MASK = "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022";

	private static String name(EStructuralFeature feature) {
		FileSettings settings = FileSettings.of(feature);
		if (settings != null && settings.getEditor(feature) != null) {
			return settings.getEditor(feature);
		}
		EAnnotation annotation = feature.getEAnnotation(Presentation.SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(EDITOR);
		return value == null || value.isBlank() ? null : value.trim();
	}

	/**
	 * The values other objects of the model have for the same single-valued
	 * text feature, sorted without case: what {@link ValueEditor#usedValues()}
	 * offers.
	 */
	public static java.util.Collection<String> usedValues(EObject object, EStructuralFeature feature) {
		TreeSet<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		Iterator<? extends EObject> contents = object.eResource() != null ? object.eResource().getAllContents()
				: EcoreUtil.getAllContents(List.of(EcoreUtil.getRootContainer(object)));
		while (contents.hasNext()) {
			EObject each = contents.next();
			if (each != object && !feature.isMany() && feature.getEContainingClass().isSuperTypeOf(each.eClass())
					&& each.eGet(feature) instanceof String value && !value.isBlank()) {
				values.add(value);
			}
		}
		return values;
	}

	private static Class<?> boxed(Class<?> type) {
		if (!type.isPrimitive()) {
			return type;
		}
		return switch (type.getName()) {
		case "int" -> Integer.class;
		case "long" -> Long.class;
		case "short" -> Short.class;
		case "byte" -> Byte.class;
		case "double" -> Double.class;
		case "float" -> Float.class;
		case "boolean" -> Boolean.class;
		case "char" -> Character.class;
		default -> type;
		};
	}
}
