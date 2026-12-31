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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.StyledString;

import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.assist.ExpressionAssist;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.FeatureStep;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

/**
 * A label template or condition of a model file, or a validation rule's, as it is being written, with
 * what it comes to for some made-up objects of the class it is about. One of
 * them has no values, since that is what a label is easily wrong for. Nothing in
 * the file changes. Dispose of it when done.
 */
public final class ExpressionComposer {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private static final int MOST_SAMPLES = 5;

	/** What surrounds text that shows only if the values in it are there. */
	public static final String IF_PRESENT = "[]";

	/**
	 * An object to try the text on.
	 *
	 * @param name what to call it, whatever its own label is
	 */
	public record Sample(EObject object, String name) {
	}

	/**
	 * Something that can be inserted.
	 *
	 * @param path        the path to it from the object, or a preference's name after {@code $}
	 * @param label       its name, and for a feature its type
	 * @param description more about it, or {@code null}
	 * @param hasParts    whether there is more to choose from below it
	 */
	public record Part(String path, String label, String description, boolean hasParts) {
	}

	private final EStructuralFeature setting;
	private final EClass eClass;
	private final EReference group;
	private final List<Preference> preferences;
	private final ApplicationPreview preview;
	private final List<Sample> samples = new ArrayList<>();
	/** For a decorator: copies of the files, with the condition in one of them. */
	private Map<EPackage, VernacularModel> files;
	private EObject edited;

	/** Whether a setting is a text that this composes. */
	public static boolean isComposed(EStructuralFeature setting) {
		return getComposed().contains(setting);
	}

	/** The settings that are texts to compose: label templates and conditions. */
	public static List<EStructuralFeature> getComposed() {
		List<EStructuralFeature> all = new ArrayList<>(ModelFileValueEditors.TEMPLATES);
		all.addAll(ModelFileValueEditors.CONDITIONS);
		return all;
	}

	/**
	 * Composes a setting of a model file.
	 *
	 * @param object  what has the setting
	 * @param setting one that {@linkplain #isComposed is composed}
	 * @return {@code null} while it isn't clear what class the setting is about
	 */
	public static ExpressionComposer of(EObject object, EStructuralFeature setting) {
		Application application = ApplicationDesign.shownWith(object);
		EClass eClass = ModelFileValueEditors.TEMPLATES.contains(setting) ? ModelFileValueEditors.classOf(object)
				: ModelFileValueEditors.objectsOf(object);
		if (application == null || eClass == null) {
			return null;
		}
		EReference group = null;
		if (setting == P.getGrouping_Label() || setting == P.getDecoratorSettings_Condition()) {
			for (EObject at = object; at != null && !(at instanceof ClassEntry); at = Behavior.parentOf(at)) {
				if (at instanceof FeatureEntry entry && entry.getName() != null
						&& eClass.getEStructuralFeature(entry.getName()) instanceof EReference reference) {
					group = reference;
				}
			}
		}
		return new ExpressionComposer(application, eClass, group, setting, object);
	}

	/** Composes the label of a list's group, which need not have settings yet. */
	public static ExpressionComposer ofGroupLabel(Application application, EReference list) {
		return new ExpressionComposer(application, list.getEContainingClass(), list, P.getGrouping_Label(), null);
	}

	/** Composes the condition of a diagram's style that isn't there yet, on the objects of a class. */
	public static ExpressionComposer ofStyle(Application application, EClass eClass) {
		return new ExpressionComposer(application, eClass, null, P.getStyleSettings_Condition(), null);
	}

	/**
	 * Composes the condition of a validation rule, which can't read preferences.
	 *
	 * @return {@code null} while the rule isn't on a class
	 */
	public static ExpressionComposer ofRule(EObject rule) {
		EClass eClass = RulesDesign.classOf(rule);
		return eClass == null ? null : new ExpressionComposer(eClass);
	}

	private ExpressionComposer(EClass described) {
		setting = RulesPackage.eINSTANCE.getConditionRule_Condition();
		preferences = List.of();
		EPackage top = described.getEPackage();
		while (top.getESuperPackage() != null) {
			top = top.getESuperPackage();
		}
		preview = new ApplicationPreview(top);
		eClass = preview.getCopy(described);
		group = null;
		preview.apply(Map.of());
		findSamples();
	}

	private boolean isRule() {
		return setting == RulesPackage.eINSTANCE.getConditionRule_Condition();
	}

	private Condition condition(String text) {
		return isRule() ? Condition.parse(eClass, text) : Preferences.condition(eClass, text);
	}

	private ExpressionComposer(Application application, EClass described, EReference list, EStructuralFeature setting,
			EObject object) {
		this.setting = setting;
		preferences = ModelFileValueEditors.preferences(application.getFile());
		preview = new ApplicationPreview(application.getDescribed());
		eClass = preview.getCopy(described);
		group = list == null ? null : preview.getCopy(list);
		if (setting == P.getDecoratorSettings_Condition()) {
			copyFiles(application, object);
			preview.apply(files);
		} else {
			preview.apply(application);
		}
		findSamples();
	}

	private void copyFiles(Application application, EObject object) {
		files = new HashMap<>();
		for (DomainPackage each : ApplicationDesign.packagesOf(application)) {
			VernacularModel file = each.getFile();
			if (file != null && file.eResource() != null) {
				EcoreUtil.Copier copier = new EcoreUtil.Copier();
				VernacularModel copy = (VernacularModel) copier.copy(file);
				copier.copyReferences();
				new ResourceImpl(file.eResource().getURI()).getContents().add(copy);
				files.put(each.getDescribed(), copy);
				if (copier.get(object) != null) {
					edited = copier.get(object);
				}
			}
		}
	}

	private void findSamples() {
		List<EObject> found = new ArrayList<>();
		for (EClass root : preview.getRootClasses()) {
			preview.showSample(root);
			List<EObject> all = new ArrayList<>(List.of(preview.getRoot()));
			preview.getRoot().eAllContents().forEachRemaining(all::add);
			found = all.stream().filter(eClass::isInstance).toList();
			if (!found.isEmpty()) {
				break;
			}
		}
		if (found.isEmpty()) {
			return;
		}
		Map<EClass, Integer> numbers = new HashMap<>();
		for (EObject object : varied(found)) {
			int number = numbers.merge(object.eClass(), 1, Integer::sum);
			samples.add(new Sample(object, DisplayNames.name(object.eClass()) + " " + number));
		}
		EObject like = samples.get(0).object();
		EObject empty = EcoreUtil.create(like.eClass());
		if (like.eContainer() != null && like.eContainmentFeature().isMany()) {
			// Beside the others, so that what it says about its container is there.
			@SuppressWarnings("unchecked")
			List<EObject> beside = (List<EObject>) like.eContainer().eGet(like.eContainmentFeature());
			beside.add(empty);
		}
		samples.add(new Sample(empty, "Empty " + DisplayNames.name(empty.eClass())));
	}

	/** Some objects of each class in turn. */
	private static List<EObject> varied(List<EObject> objects) {
		Map<EClass, List<EObject>> byClass = new LinkedHashMap<>();
		objects.forEach(each -> byClass.computeIfAbsent(each.eClass(), c -> new ArrayList<>()).add(each));
		List<EObject> varied = new ArrayList<>();
		for (int i = 0; varied.size() < Math.min(MOST_SAMPLES, objects.size()); i++) {
			for (List<EObject> same : byClass.values()) {
				if (i < same.size() && varied.size() < MOST_SAMPLES) {
					varied.add(same.get(i));
				}
			}
		}
		return varied;
	}

	// --- what it is

	/** Whether it is a label template, rather than a condition. */
	public boolean isTemplate() {
		return ModelFileValueEditors.TEMPLATES.contains(setting);
	}

	/** Whether the text can have styles: a tooltip shows plain text. */
	public boolean isStyled() {
		return isTemplate() && setting != P.getClassLanguage_Tooltip();
	}

	/** The name of the class whose objects it is about. */
	public String getClassName() {
		return DisplayNames.name(eClass);
	}

	/** The objects to try it on, the last without values; none if the model can't have any. */
	public List<Sample> getSamples() {
		return List.copyOf(samples);
	}

	/** What to show for a sample: the object, or its group if the setting is about that. */
	public Object getShown(Sample sample) {
		return group == null ? sample.object() : getAdapterFactory().getGroup(sample.object(), group);
	}

	/** Gives the samples' icons, with the decorators as {@linkplain #apply applied}. */
	public PresentationAdapterFactory getAdapterFactory() {
		return preview.getAdapterFactory();
	}

	// --- what the text comes to

	/** What is wrong with a text, or {@code null}. No text is right, except for a rule, and leaves the setting out. */
	public String check(String text) {
		if (text.isBlank()) {
			return isRule() ? "The rule needs a condition." : null;
		}
		try {
			pathsOf(text);
			return null;
		} catch (IllegalArgumentException e) {
			return e.getMessage();
		}
	}

	private List<ModelPath> pathsOf(String text) {
		if (!isTemplate()) {
			return condition(text).getPaths();
		}
		LabelTemplate template = template(text);
		return template == null ? List.of() : template.getPaths();
	}

	/** The template, or {@code null} for a group's label that is just a name. */
	private LabelTemplate template(String text) {
		String shown = textOf(text);
		return setting == P.getGrouping_Label() ? Presentation.groupTemplate(shown, eClass)
				: LabelTemplate.compile(shown, eClass);
	}

	/** The text of a key, from the properties files beside the model file; any other text as it is, as is a key without one. */
	private String textOf(String text) {
		String found = ModelTexts.isKey(text) ? ModelTexts.get(eClass.getEPackage(), text) : null;
		return found == null ? text : found;
	}

	/** The label that a text without mistakes gives an object, with its styles if it {@linkplain #isStyled has any}. */
	public StyledString render(String text, Sample sample) {
		LabelTemplate template = template(text);
		if (template == null) {
			return new StyledString(textOf(text));
		}
		return isStyled() ? template.renderStyled(sample.object(), getAdapterFactory()::valueText)
				: new StyledString(template.render(sample.object(), getAdapterFactory()::valueText));
	}

	/** Whether an object meets the condition that a text without mistakes is. */
	public boolean isMet(String text, Sample sample) {
		return condition(text).test(sample.object());
	}

	/** Shows a decorator on the samples' icons where a text without mistakes says; does nothing for other settings. */
	public void apply(String text) {
		if (edited != null) {
			edited.eSet(setting, text.isBlank() ? null : text);
			preview.apply(files);
		}
	}

	/** The values in a text without mistakes that the application's code computes, which are made up here. */
	public List<String> getPlaceholders(String text) {
		TreeSet<String> names = new TreeSet<>();
		if (!text.isBlank()) {
			pathsOf(text).stream().flatMap(path -> path.steps().stream()).filter(FeatureStep.class::isInstance)
					.map(step -> ((FeatureStep) step).feature()).filter(preview::isPlaceholder)
					.forEach(feature -> names.add(feature.getName()));
		}
		return List.copyOf(names);
	}

	// --- writing it

	/** What can be typed at the caret. */
	public List<Proposal> propose(String text, int caret) {
		return isTemplate() ? ExpressionAssist.template(eClass, preferences, text, caret)
				: ExpressionAssist.condition(eClass, preferences, text, caret);
	}

	/**
	 * What can be inserted.
	 *
	 * @param below what to go on from, or {@code null} to start at the object
	 */
	public List<Part> getParts(Part below) {
		String before = below == null ? "" : below.path() + ".";
		List<Part> parts = new ArrayList<>();
		for (Proposal each : ExpressionAssist.path(List.of(eClass), feature -> true, before, before.length())) {
			String path = each.text();
			if (!path.endsWith("*")) {
				parts.add(new Part(path, each.label(), each.description(), hasParts(path)));
			}
		}
		if (below == null) {
			preferences.forEach(each -> parts.add(new Part("$" + each.name(), "$" + each.name(),
					each.label() == null ? "A preference" : "A preference: " + each.label(), false)));
		}
		return parts;
	}

	private boolean hasParts(String path) {
		// A condition on some of many objects is about those, so it starts again there.
		return !isMany(path)
				&& !ExpressionAssist.path(List.of(eClass), feature -> true, path + ".", path.length() + 1).isEmpty();
	}

	private boolean isMany(String path) {
		return !path.startsWith("$") && ModelPath.parse(eClass, path).last().isMany();
	}

	/** The feature a path ends with, or {@code null} for a container or preference. */
	private EStructuralFeature lastOf(String path) {
		return !path.startsWith("$") && ModelPath.parse(eClass, path).last() instanceof FeatureStep step ? step.feature()
				: null;
	}

	/**
	 * Inserts something in place of what is selected: its value in a template, or
	 * a condition on it that is joined to one before it.
	 *
	 * @return the text, and where the caret goes
	 */
	public Proposal insert(Part part, String text, int start, int end) {
		String before = text.substring(0, start);
		String after = text.substring(end);
		String inserted;
		EStructuralFeature feature = lastOf(part.path());
		if (isTemplate()) {
			inserted = "{" + part.path() + (isMany(part.path()) ? "#" : "") + "}";
		} else {
			inserted = part.path();
			if (feature != null && feature.getEType() instanceof EEnum type && !feature.isMany()
					&& !type.getELiterals().isEmpty()) {
				inserted += " = " + type.getELiterals().get(0).getName();
			}
			if (!before.isBlank() && check(before) == null) {
				inserted = "and " + inserted;
			}
			if (!before.isEmpty() && !Character.isWhitespace(before.charAt(before.length() - 1))) {
				inserted = " " + inserted;
			}
			if (before.isBlank() && !after.isBlank() && check(after) == null) {
				after = " and " + after.stripLeading();
			}
		}
		int caret = start + inserted.length();
		return new Proposal(before + inserted + after, caret, part.label(), null);
	}

	/**
	 * Surrounds what is selected in a template.
	 *
	 * @param with a style, such as {@code bold}, or {@link #IF_PRESENT}
	 * @return the text, and where the caret goes: after what was selected, or
	 *         inside if nothing was
	 */
	public Proposal surround(String with, String text, int start, int end) {
		String open = with.equals(IF_PRESENT) ? "[" : "<" + with + ">";
		String close = with.equals(IF_PRESENT) ? "]" : "</" + with + ">";
		String made = text.substring(0, start) + open + text.substring(start, end) + close + text.substring(end);
		int caret = end + open.length() + (start == end ? 0 : close.length());
		return new Proposal(made, caret, with, null);
	}

	public void dispose() {
		preview.dispose();
	}
}
