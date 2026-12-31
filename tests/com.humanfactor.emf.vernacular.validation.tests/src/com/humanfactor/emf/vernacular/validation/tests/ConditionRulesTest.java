/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.Rule;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

/** Rules that a class declares as conditions, and what a rule says of itself. */
class ConditionRulesTest {

	/** A copy of the shared model, for its annotations. */
	private final EPackage ePackage = EcoreUtil.copy(LibraryModel.INSTANCE.ePackage);
	private final EClass library = eClass("Library");
	private final EClass writer = eClass("Writer");
	private final EClass book = eClass("Book");
	private final EClass novel = eClass("Novel");
	private final List<EObject> validated = new ArrayList<>();

	private EClass eClass(String name) {
		return (EClass) ePackage.getEClassifier(name);
	}

	private static EStructuralFeature feature(EClass eClass, String name) {
		return eClass.getEStructuralFeature(name);
	}

	private static void annotate(EModelElement element, String... details) {
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(ModelRules.SOURCE);
		for (int i = 0; i < details.length; i += 2) {
			annotation.getDetails().put(details[i], details[i + 1]);
		}
		element.getEAnnotations().add(annotation);
	}

	private static EObject create(EClass eClass, Object... values) {
		EObject object = EcoreUtil.create(eClass);
		for (int i = 0; i < values.length; i += 2) {
			object.eSet(feature(eClass, (String) values[i]), values[i + 1]);
		}
		return object;
	}

	private ValidationTracker track(ValidatorRegistry registry, EObject root) {
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		ValidationTracker tracker = new ValidationTracker(object -> {
			validated.add(object);
			return validator.validate(object);
		});
		tracker.setPaths(registry::getPaths);
		tracker.track(root);
		validated.clear();
		return tracker;
	}

	@Test
	void aClassDeclaresConditions() {
		annotate(book, "authorKnown", "author or isbn", "authorKnown.message", "Choose who wrote {0}.",
				"authorKnown.severity", "warning", "authorKnown.feature", "author");
		VernacularValidator validator = new VernacularValidator(ModelRules.registry(ePackage));
		validator.setStructuralChecks(false);

		EObject emma = create(novel, "title", "Emma");
		RuleDiagnostic problem = RuleDiagnostic.collect(validator.validate(emma)).get(0);
		assertEquals("library.Book.authorKnown", problem.getRuleId(), "inherited");
		assertEquals(Diagnostic.WARNING, problem.getSeverity());
		assertEquals("Choose who wrote Novel.", problem.getMessage());
		assertEquals(feature(book, "author"), problem.getFeature());

		emma.eSet(feature(book, "isbn"), "9780141439587");
		assertEquals(Diagnostic.OK, validator.validate(emma).getSeverity());
	}

	@Test
	void aMessageCanBeAKey() {
		annotate(book, "authorKnown", "author", "authorKnown.message", "%author.known");
		annotate(feature(book, "isbn"), "pattern", "\\d+", "message", "%isbn.digits");
		VernacularValidator validator = new VernacularValidator(ModelRules.registry(ePackage));
		validator.setStructuralChecks(false);
		EObject emma = create(book, "title", "Emma", "isbn", "x");
		assertEquals(List.of("%author.known", "Isbn 'x' is not in the expected format."), messages(validator, emma),
				"without texts, the default, or the key where there is none");
		Map<String, String> texts = new HashMap<>(Map.of("author.known", "Wer schrieb {0}?", "isbn.digits", "Nur Ziffern: ''{1}''."));
		ModelTexts.register(ePackage, texts::get);
		assertEquals(List.of("Nur Ziffern: 'x'.", "Wer schrieb Book?"), messages(validator, emma), "read when the rule runs");
		texts.put("isbn.digits", "Only {digits}.");
		assertEquals(List.of("Isbn 'x' is not in the expected format.", "Wer schrieb Book?"), messages(validator, emma),
				"a text that is no message");
		ModelTexts.register(ePackage, null);
		assertEquals("%author.known", messages(validator, emma).get(0));
	}

	private static List<String> messages(VernacularValidator validator, EObject object) {
		return RuleDiagnostic.collect(validator.validate(object)).stream().map(RuleDiagnostic::getMessage).sorted().toList();
	}

	@Test
	void eachRuleOnAFeatureCanSpeakForItself() {
		annotate(feature(book, "isbn"), "notBlank", "true", "pattern", "\\d+", "severity", "info", "message", "Shared.",
				"pattern.message", "Digits.", "pattern.severity", "error");
		annotate(feature(book, "pages"), "min", "1", "max", "9", "max.message", "Out of range.", "min.severity", "warning");
		ModelRules.Result result = ModelRules.read(book);
		assertEquals(List.of(), result.problems());
		assertEquals(
				List.of("NOT_BLANK " + Diagnostic.INFO + " Shared.", "PATTERN " + Diagnostic.ERROR + " Digits.",
						"RANGE " + Diagnostic.WARNING + " Out of range."),
				result.rules().stream().map(rule -> rule.kind() + " " + rule.severity() + " " + rule.message()).toList());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			known | not $loud  | m   | Condition 'not $loud' for Book: preferences can't be read here.
			known | writer     | m   | Condition 'writer' for Book: Book has no feature 'writer'.
			known | author     | ''  | needs known.message, to say what to do about it.
			known | author     | {x} | has a '{' that no number follows
			known | author     | {0  | has a '{' that no number follows
			""")
	void aMistakeLeavesOutOnlyItsRule(String name, String condition, String message, String expected) {
		annotate(book, name, condition, name + ".message", message, "titled", "title", "titled.message", "Name it.");
		List<String> mistakes = new ArrayList<>();
		ValidatorRegistry registry = ModelRules.registry(List.of(book), rule -> true, mistakes::add);
		assertEquals(1, mistakes.size(), mistakes::toString);
		assertEquals(true, mistakes.get(0).contains(expected), mistakes.get(0));
		assertEquals(List.of("library.Book.titled"),
				registry.getValidators(book).get(0).getRules().stream().map(Rule::getId).toList());
		assertEquals(mistakes.get(0),
				assertThrows(IllegalArgumentException.class, () -> ModelRules.registry(ePackage)).getMessage(),
				"an application refuses any");
	}

	@Test
	void aRuleTellsWhichFeaturesItReads() {
		annotate(book, "named", "author.name and ^(Library).name", "named.message", "m", "named.feature", "title");
		assertEquals(List.of(feature(book, "title"), feature(book, "author"), feature(writer, "name"), feature(library, "name")),
				List.copyOf(ModelRules.read(book).rules().get(0).features()));
	}

	@Test
	void anObjectIsCheckedAgainWhenWhatItsRulesReadChanges() {
		annotate(book, "named", "no author or author.name", "named.message", "Name the author.");
		EObject city = create(library);
		EObject jane = create(writer);
		EObject emma = create(book, "title", "Emma", "author", jane);
		EObject persuasion = create(book, "title", "Persuasion", "author", jane);
		EObject dune = create(book, "title", "Dune");
		add(city, "writers", jane);
		add(city, "books", emma, persuasion, dune);
		ValidatorRegistry registry = ModelRules.registry(ePackage);
		assertEquals(List.of("author.name"), registry.getPaths(novel).stream().map(Object::toString).toList(),
				"not the object's own features, which are always followed");
		ValidationTracker tracker = track(registry, city);
		assertEquals(Set.of(emma, persuasion), Set.copyOf(tracker.getObjectsWithProblems()));

		jane.eSet(feature(writer, "name"), "Jane Austen");
		assertEquals(List.of(), tracker.getObjectsWithProblems());
		assertEquals(false, validated.contains(dune), "reads nothing that changed");

		tracker.runDeferred(() -> {
			jane.eSet(feature(writer, "name"), "J");
			validated.clear();
			jane.eSet(feature(writer, "name"), null);
			assertEquals(List.of(), validated, "deferred");
		});
		assertEquals(1, validated.stream().filter(emma::equals).count());
		assertEquals(Set.of(emma, persuasion), Set.copyOf(tracker.getObjectsWithProblems()));

		EcoreUtil.remove(emma);
		validated.clear();
		jane.eSet(feature(writer, "name"), "Jane");
		assertEquals(false, validated.contains(emma), "no longer tracked");
		assertEquals(List.of(), tracker.getObjectsWithProblems());
	}

	@Test
	void aRuleInCodeCanNameWhatItReads() {
		Rule<EObject> rule = Rule.<EObject>of("named", (object, problems) -> {
			EObject author = (EObject) object.eGet(feature(book, "author"));
			if (author != null && author.eGet(feature(writer, "name")) == null) {
				problems.error("Name the author.", null);
			}
		}).reading(book, "author.name");
		assertEquals("named", rule.getId());
		assertThrows(IllegalArgumentException.class, () -> rule.reading(book, "author.nickname"));

		EObject city = create(library);
		EObject jane = create(writer, "name", "Jane");
		EObject emma = create(book, "author", jane);
		add(city, "writers", jane);
		add(city, "books", emma);
		ValidationTracker tracker = track(new ValidatorRegistry().register(ClassValidator.of(book, rule)), city);
		jane.eSet(feature(writer, "name"), null);
		assertEquals(List.of(emma), tracker.getObjectsWithProblems());
	}

	@Test
	void aBatchOfChangesChecksOnce() {
		annotate(book, "named", "author.name", "named.message", "Name the author.");
		EObject city = create(library);
		EObject jane = create(writer);
		EObject emma = create(book, "author", jane);
		add(city, "writers", jane);
		add(city, "books", emma);
		ResourceSetImpl resourceSet = new ResourceSetImpl();
		ChangeBatches batches = ChangeBatches.install(resourceSet);
		Resource resource = new XMIResourceImpl(URI.createURI("city.library"));
		resourceSet.getResources().add(resource);
		resource.getContents().add(city);
		ValidationTracker tracker = track(ModelRules.registry(ePackage), city);
		batches.begin();
		for (int i = 0; i < 5; i++) {
			jane.eSet(feature(writer, "name"), "Jane " + i);
		}
		assertEquals(0, validated.stream().filter(emma::equals).count());
		batches.end();
		assertEquals(1, validated.stream().filter(emma::equals).count());
		assertEquals(List.of(), tracker.getObjectsWithProblems());
	}

	@SuppressWarnings("unchecked")
	private static void add(EObject owner, String name, EObject... objects) {
		((List<EObject>) owner.eGet(feature(owner.eClass(), name))).addAll(List.of(objects));
	}
}
