/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.label;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.provider.IItemFontProvider;
import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.edit.provider.StyledString.Style;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.ContainerStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.FeatureStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.IncomingStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.Step;

/**
 * A label made of text and model values, such as
 * {@code "{title}[ ({pages} pages)]"}.
 * <ul>
 * <li>{@code {feature}} is the value of a feature of the object.</li>
 * <li>{@code {author.name}} follows single-valued references, and
 * {@code {^.name}} the object's container, as {@link ModelPath} describes:
 * {@code {^(Library).name}} where the containers differ.</li>
 * <li>{@code {books#}} is the number of values of a many-valued feature.</li>
 * <li>{@code [ ... ]} is shown only if every value inside it is present: not
 * null, not blank, and not an empty list.</li>
 * <li>{@code <bold>...</bold>} styles the text inside it, in views that show
 * styled labels. The styles are {@code bold}, {@code italic},
 * {@code qualifier}, {@code counter} and {@code decorations}; the last three
 * are the platform's colors for qualifiers, counts and decorations. Bold and
 * italic can be nested; a color cannot be combined with another style. Views
 * that show plain text show the text without the tags. A {@code <} that is not
 * followed by a letter or {@code /} is an ordinary character.</li>
 * <li><code>\&#123;</code>, <code>\[</code>, <code>\]</code>, <code>\&lt;</code> and <code>\\</code> stand
 * for the characters themselves.</li>
 * </ul>
 * Templates are checked against a class when they are compiled, so a typo
 * fails early with a message naming the feature.
 */
public final class LabelTemplate implements ComputedText {

	private final String source;
	private final List<Part> parts;
	private final List<ModelPath> paths;

	private LabelTemplate(String source, List<Part> parts) {
		this.source = source;
		this.parts = parts;
		List<ModelPath> found = new ArrayList<>();
		collectPaths(parts, found);
		this.paths = Collections.unmodifiableList(found);
	}

	/**
	 * Compiles a template for objects of a class.
	 *
	 * @throws IllegalArgumentException if the template is malformed or names a
	 *                                  feature the class does not have
	 */
	public static LabelTemplate compile(String template, EClass eClass) {
		return new LabelTemplate(template, new Parser(template, eClass).parse());
	}

	public String getSource() {
		return source;
	}

	/**
	 * The paths the label depends on, each starting at the labelled object's
	 * class. A change to any feature on a path, or to which container a
	 * {@code ^} step reaches, can change the label.
	 */
	@Override
	public List<ModelPath> getPaths() {
		return paths;
	}

	/**
	 * Renders the label.
	 *
	 * @param valueText turns a non-null value into text; called for EObjects
	 *                  (use their own labels), enum literals, numbers and so on
	 */
	@Override
	public String render(EObject object, Function<Object, String> valueText) {
		return renderStyled(object, valueText).getString();
	}

	/**
	 * Renders the label with its styles, for views that show styled labels.
	 *
	 * @param valueText as for {@link #render(EObject, Function)}
	 */
	@Override
	public StyledString renderStyled(EObject object, Function<Object, String> valueText) {
		StyledString text = new StyledString();
		render(parts, object, valueText, text, Font.NONE, null);
		return text;
	}

	/** Whether the template has any style tags. */
	public boolean isStyled() {
		return isStyled(parts);
	}

	private static boolean isStyled(List<Part> parts) {
		for (Part part : parts) {
			if (part instanceof Styled
					|| part instanceof Optional optional && isStyled(optional.parts())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public String toString() {
		return source;
	}

	private static boolean render(List<Part> parts, EObject object, Function<Object, String> valueText,
			StyledString text, Font font, Style color) {
		boolean complete = true;
		for (Part part : parts) {
			if (part instanceof Literal literal) {
				append(text, literal.text(), font, color);
			} else if (part instanceof Value value) {
				Object resolved = value.resolve(object);
				String rendered = resolved == null ? "" : value.text(resolved, valueText);
				if (rendered == null || rendered.isBlank()) {
					complete = false;
				} else {
					append(text, rendered, font, color);
				}
			} else if (part instanceof PreferenceValue preference) {
				String rendered = Preferences.getDefault().getString(preference.name());
				if (rendered == null || rendered.isBlank()) {
					complete = false;
				} else {
					append(text, rendered, font, color);
				}
			} else if (part instanceof Optional optional) {
				StyledString inner = new StyledString();
				if (render(optional.parts(), object, valueText, inner, font, color)) {
					text.append(inner);
				}
			} else if (part instanceof Styled styled) {
				StyleName name = styled.style();
				Font innerFont = name.font == null ? font : font.with(name.font);
				Style innerColor = name.color == null ? color : name.color;
				complete &= render(styled.parts(), object, valueText, text, innerFont, innerColor);
			}
		}
		return complete;
	}

	private static void append(StyledString text, String string, Font font, Style color) {
		if (color != null) {
			text.append(string, color);
		} else if (font != Font.NONE) {
			text.append(string, font.style);
		} else {
			text.append(string);
		}
	}

	/** The fonts a label can use, as EMF's font URIs. */
	private enum Font {
		NONE(null), BOLD(IItemFontProvider.BOLD_FONT), ITALIC(IItemFontProvider.ITALIC_FONT),
		BOLD_ITALIC(IItemFontProvider.BOLD_ITALIC_FONT);

		final Style style;

		Font(URI uri) {
			this.style = uri == null ? null : Style.newBuilder().setFont(uri).toStyle();
		}

		Font with(Font other) {
			if (this == NONE || this == other) {
				return other;
			}
			return BOLD_ITALIC;
		}
	}

	/** The style tags a template can use. */
	private enum StyleName {
		BOLD(Font.BOLD, null), ITALIC(Font.ITALIC, null), QUALIFIER(null, Style.QUALIFIER_STYLER),
		COUNTER(null, Style.COUNTER_STYLER), DECORATIONS(null, Style.DECORATIONS_STYLER);

		final Font font;
		final Style color;

		StyleName(Font font, Style color) {
			this.font = font;
			this.color = color;
		}

		String tag() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		static StyleName of(String tag) {
			for (StyleName name : values()) {
				if (name.tag().equals(tag)) {
					return name;
				}
			}
			return null;
		}
	}

	/** The styles whose tags can stand inside those of the given ones, such as {@code bold}. */
	public static List<String> stylesInside(List<String> open) {
		List<StyleName> outer = open.stream().map(StyleName::of).filter(java.util.Objects::nonNull).toList();
		return java.util.Arrays.stream(StyleName.values())
				.filter(style -> outer.stream().allMatch(
						each -> each != style && each.color == null && style.color == null))
				.map(StyleName::tag).toList();
	}

	/** The names of the preferences the template shows, as {@code {$name}}. */
	public Set<String> getPreferences() {
		Set<String> found = new java.util.LinkedHashSet<>();
		collectPreferences(parts, found);
		return found;
	}

	private static void collectPreferences(List<Part> parts, Set<String> found) {
		for (Part part : parts) {
			if (part instanceof PreferenceValue preference) {
				found.add(preference.name());
			} else if (part instanceof Optional optional) {
				collectPreferences(optional.parts(), found);
			} else if (part instanceof Styled styled) {
				collectPreferences(styled.parts(), found);
			}
		}
	}

	private static void collectPaths(List<Part> parts, List<ModelPath> found) {
		for (Part part : parts) {
			if (part instanceof Value value) {
				found.add(value.path());
			} else if (part instanceof Optional optional) {
				collectPaths(optional.parts(), found);
			} else if (part instanceof Styled styled) {
				collectPaths(styled.parts(), found);
			}
		}
	}

	private sealed interface Part permits Literal, Value, PreferenceValue, Optional, Styled {
	}

	private record Styled(StyleName style, List<Part> parts) implements Part {
	}

	private record Literal(String text) implements Part {
	}

	private record Optional(List<Part> parts) implements Part {
	}

	/** {@code {$name}}: a preference's value. */
	private record PreferenceValue(String name) implements Part {
	}

	private record Value(ModelPath path, boolean count) implements Part {

		/**
		 * A password is shown as dots; an enumeration value by its display name;
		 * anything else by valueText.
		 */
		String text(Object resolved, Function<Object, String> valueText) {
			if (!count && path.last() instanceof FeatureStep step
					&& com.humanfactor.emf.vernacular.edit.value.ValueEditors.isPassword(step.feature())) {
				return com.humanfactor.emf.vernacular.edit.value.ValueEditors.hidden(resolved);
			}
			if (!count && path.last() instanceof FeatureStep step
					&& step.feature().getEType() instanceof org.eclipse.emf.ecore.EEnum eEnum
					&& !(resolved instanceof Collection<?>)) {
				return com.humanfactor.emf.vernacular.edit.DisplayNames.enumerator(eEnum, resolved);
			}
			return valueText.apply(resolved);
		}

		Object resolve(EObject object) {
			Object current = object;
			for (Step step : path.steps()) {
				if (!(current instanceof EObject eObject)) {
					return null;
				}
				if (step instanceof ContainerStep container) {
					current = container.accepts(eObject.eContainer()) ? eObject.eContainer() : null;
				} else if (step instanceof IncomingStep) {
					List<Object> sources = new ArrayList<>();
					ModelPath.follow(step, eObject, sources, Collections.newSetFromMap(new IdentityHashMap<>()));
					current = sources;
				} else {
					current = KnownValues.get(eObject, ((FeatureStep) step).feature());
				}
			}
			if (count) {
				return current instanceof Collection<?> values ? Integer.valueOf(values.size()) : null;
			}
			if (current instanceof Collection<?> values) {
				return values.isEmpty() ? null : current;
			}
			return current;
		}
	}

	private static final class Parser {
		private final String text;
		private final EClass eClass;
		private int position;

		Parser(String text, EClass eClass) {
			this.text = text;
			this.eClass = eClass;
		}

		List<Part> parse() {
			List<Part> parts = parts(false, null);
			if (position < text.length()) {
				throw error("unexpected ']'");
			}
			return parts;
		}

		/**
		 * Parses until the end, a {@code ]} closing an optional part, or the
		 * closing tag of {@code open}, leaving the position at the closer.
		 */
		private List<Part> parts(boolean inOptional, List<StyleName> open) {
			List<Part> parts = new ArrayList<>();
			StringBuilder literal = new StringBuilder();
			while (position < text.length()) {
				char c = text.charAt(position);
				if (c == '\\') {
					if (position + 1 >= text.length()) {
						throw error("'\\' at the end");
					}
					literal.append(text.charAt(position + 1));
					position += 2;
				} else if (c == '{') {
					flush(literal, parts);
					parts.add(value());
				} else if (c == '<' && isTag(position)) {
					if (text.charAt(position + 1) == '/') {
						if (open == null || open.isEmpty()) {
							throw error("'" + closingTag() + "' at " + position + " closes nothing");
						}
						break;
					}
					flush(literal, parts);
					parts.add(styled(open));
				} else if (c == '[') {
					flush(literal, parts);
					position++;
					int start = position - 1;
					List<Part> inner = parts(true, open);
					if (position >= text.length() || text.charAt(position) != ']') {
						throw error("'[' at " + start + " is not closed");
					}
					position++;
					parts.add(new Optional(List.copyOf(inner)));
				} else if (c == ']') {
					if (!inOptional) {
						throw error("unexpected ']'");
					}
					break;
				} else if (c == '}') {
					throw error("unexpected '}'");
				} else {
					literal.append(c);
					position++;
				}
			}
			flush(literal, parts);
			return parts;
		}

		private boolean isTag(int at) {
			int next = at + 1;
			if (next < text.length() && text.charAt(next) == '/') {
				next++;
			}
			return next < text.length() && Character.isLetter(text.charAt(next));
		}

		private String closingTag() {
			int end = text.indexOf('>', position);
			return end < 0 ? text.substring(position) : text.substring(position, end + 1);
		}

		private Part styled(List<StyleName> open) {
			int start = position;
			int end = text.indexOf('>', position);
			if (end < 0) {
				throw error("'<' at " + start + " is not closed");
			}
			String tag = text.substring(position + 1, end);
			StyleName style = StyleName.of(tag);
			if (style == null) {
				throw error("there is no style '" + tag + "'; the styles are bold, italic, qualifier, counter and decorations");
			}
			List<StyleName> outer = open == null ? List.of() : open;
			for (StyleName enclosing : outer) {
				if (enclosing == style) {
					throw error("<" + tag + "> at " + start + " is inside another <" + tag + ">");
				}
				if (enclosing.color != null || style.color != null) {
					throw error("<" + tag + "> at " + start + " cannot be combined with <" + enclosing.tag() + ">");
				}
			}
			position = end + 1;
			List<StyleName> inside = new ArrayList<>(outer);
			inside.add(style);
			List<Part> inner = parts(false, inside);
			String expected = "</" + tag + ">";
			if (!text.startsWith(expected, position)) {
				if (position >= text.length()) {
					throw error("<" + tag + "> at " + start + " is not closed");
				}
				throw error("expected '" + expected + "' at " + position + " but found '" + closingTag() + "'");
			}
			position += expected.length();
			return new Styled(style, List.copyOf(inner));
		}

		private Part value() {
			int start = position;
			int end = text.indexOf('}', position);
			if (end < 0) {
				throw error("'{' at " + start + " is not closed");
			}
			String expression = text.substring(position + 1, end).trim();
			position = end + 1;
			boolean count = expression.endsWith("#");
			if (count) {
				expression = expression.substring(0, expression.length() - 1).trim();
			}
			if (expression.isEmpty()) {
				throw error("empty '{}' at " + start);
			}
			if (expression.startsWith("$")) {
				String name = expression.substring(1).strip();
				if (count || !Preference.isName(name)) {
					throw error("'{" + expression + (count ? "#" : "") + "}' is not a preference");
				}
				return new PreferenceValue(name);
			}
			ModelPath path;
			try {
				path = ModelPath.parse(eClass, expression);
			} catch (IllegalArgumentException e) {
				throw error(e.getMessage());
			}
			List<Step> steps = path.steps();
			for (int i = 0; i < steps.size(); i++) {
				Step step = steps.get(i);
				if (step.repeated()) {
					throw error("'" + step + "' is followed any number of times, which a label cannot show");
				}
				if (i < steps.size() - 1 && step.isMany()) {
					throw error("'" + step + "' has many values, so '." + steps.get(i + 1) + "' cannot follow it");
				}
			}
			if (count && !path.last().isMany()) {
				throw error("'#' counts values, but '" + expression + "' has only one");
			}
			return new Value(path, count);
		}

		private void flush(StringBuilder literal, List<Part> parts) {
			if (literal.length() > 0) {
				parts.add(new Literal(literal.toString()));
				literal.setLength(0);
			}
		}

		private IllegalArgumentException error(String problem) {
			return new IllegalArgumentException("Label template \"" + text + "\" for " + eClass.getName() + ": "
					+ problem);
		}
	}

	/** Returns the distinct features any path passes through. */
	public Set<EStructuralFeature> getFeatures() {
		Set<EStructuralFeature> features = new LinkedHashSet<>();
		for (ModelPath path : paths) {
			for (Step step : path.steps()) {
				if (step instanceof FeatureStep featureStep) {
					features.add(featureStep.feature());
				}
			}
		}
		return features;
	}
}
