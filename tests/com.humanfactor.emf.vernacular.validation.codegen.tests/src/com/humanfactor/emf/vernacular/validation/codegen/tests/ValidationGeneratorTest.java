/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.codegen.ecore.generator.Generator;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.codegen.ecore.genmodel.util.GenModelUtil;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.codegen.ValidationGenerator;

/**
 * Generates model and validation code into the test workspace, compiles it
 * and runs the generated validators.
 */
class ValidationGeneratorTest {

	private final IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();

	@AfterEach
	void deleteProjects() throws CoreException {
		for (IProject project : root.getProjects()) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	@Test
	void createsTheValidationPlugin() throws Exception {
		ShelfModel model = ShelfModel.annotated("shelf.files");
		Diagnostic diagnostic = ValidationGenerator.generate(model.genModel, new BasicMonitor());
		assertTrue(diagnostic.getSeverity() < Diagnostic.WARNING, () -> diagnostic.toString());

		Path project = location("shelf.files.validation");
		String packagePath = "src/" + model.basePackage().replace('.', '/') + "/validation/";
		for (String file : List.of("META-INF/MANIFEST.MF", "build.properties", packagePath + "ShelfValidators.java",
				packagePath + "ShelfValidator.java", packagePath + "BookValidator.java",
				packagePath + "NovelValidator.java")) {
			assertTrue(Files.exists(project.resolve(file)), file);
		}
		String manifest = read(project.resolve("META-INF/MANIFEST.MF"));
		assertTrue(manifest.contains("Bundle-SymbolicName: shelf.files.validation;singleton:=true"), manifest);
		assertTrue(manifest.contains("shelf.files;visibility:=reexport"), manifest);
		assertTrue(manifest.contains("com.humanfactor.emf.vernacular.validation;bundle-version=\"[0.1.0,1.0.0)\";visibility:=reexport"),
				manifest);
		assertFalse(manifest.strip().contains("\n\n"), () -> "blank line in manifest:\n" + manifest);

		String book = read(project.resolve(packagePath + "BookValidator.java"));
		assertTrue(book.contains("public class BookValidator extends ClassValidator<Book>"), book);
		assertTrue(book.contains("createTitleNotBlankRule()"), book);
		assertTrue(book.contains("createIsbnPatternRule()"), book);
		assertTrue(book.contains("createPagesRangeRule()"), book);
		assertTrue(book.contains("Test model."), "copyright header");
	}

	@Test
	void generatedValidatorsReportProblems(@TempDir Path classes) throws Exception {
		ShelfModel model = ShelfModel.annotated("shelf.run");
		generateModel(model);
		assertTrue(ValidationGenerator.generate(model.genModel, new BasicMonitor()).getSeverity() < Diagnostic.WARNING);

		Generated generated = compile(model, classes);
		EPackage ePackage = generated.ePackage();
		VernacularValidator validator = new VernacularValidator(generated.registry());

		EObject shelf = create(ePackage, "Shelf", Map.of());
		EObject first = create(ePackage, "Novel", Map.of("title", "Dune", "isbn", "978-0441013593", "pages", 412));
		EObject second = create(ePackage, "Book", Map.of("title", "Dune", "isbn", "not an isbn", "pages", 0));
		EObject third = create(ePackage, "Book", Map.of("title", "  ", "pages", 10));
		List.of(first, second, third).forEach(book -> add(shelf, book));

		Map<String, Integer> found = new java.util.TreeMap<>();
		collect(validator.validateTree(shelf), found);
		String nsName = model.genPackage().getNSName();
		assertEquals(Map.of(nsName + ".Book.title.notBlank", Diagnostic.ERROR, //
				nsName + ".Book.isbn.pattern", Diagnostic.WARNING, //
				nsName + ".Book.pages.range", Diagnostic.ERROR, //
				nsName + ".Shelf.books.unique", Diagnostic.ERROR, //
				nsName + ".Book.identified", Diagnostic.ERROR, //
				nsName + ".Novel.placed", Diagnostic.WARNING, //
				nsName + ".Novel.genre.notBlank", Diagnostic.INFO), found);
	}

	@Test
	void generatedValidatorsReportWhatModelRulesDoes(@TempDir Path classes) throws Exception {
		ShelfModel model = ShelfModel.annotated("shelf.same");
		// text that would end the comment it is quoted in, or be read as something else there
		model.annotate(model.shelf, "label", Map.of("pattern", "[^\\u002a/]*|\\*/ @x <b>"));
		model.annotate(model.shelf, "stocked", "label or any books:\n  title and pages", "message",
				"Label the shelf \"A\\B\",\nor put a book on it.", "severity", "info", "feature", "books");
		model.annotate(model.shelf, "Stocked", "no label or books", "message", "It''s an empty shelf: {0}");
		model.genModel.reconcile();
		generateModel(model);
		Diagnostic diagnostic = ValidationGenerator.generate(model.genModel, new BasicMonitor());
		assertTrue(diagnostic.getSeverity() < Diagnostic.WARNING, () -> messages(diagnostic));
		Generated generated = compile(model, classes);
		EPackage ePackage = generated.ePackage();

		VernacularValidator generatedRules = new VernacularValidator(generated.registry());
		VernacularValidator modelRules = new VernacularValidator(ModelRules.registry(ePackage));
		EObject bare = create(ePackage, "Shelf", Map.of());
		EObject labeled = create(ePackage, "Shelf", Map.of("label", "*"));
		EObject novel = create(ePackage, "Novel", Map.of("pages", 9000));
		add(bare, novel);
		Set<String> ids = new TreeSet<>();
		for (EObject root : List.of(bare, labeled)) {
			List<String> expected = problems(modelRules.validateTree(root), ids);
			assertEquals(expected, problems(generatedRules.validateTree(root), ids));
		}
		add(labeled, novel); // moves it: its shelf now has a label
		assertEquals(problems(modelRules.validateTree(labeled), ids), problems(generatedRules.validateTree(labeled), ids));
		assertFalse(problems(generatedRules.validateTree(labeled), ids).toString().contains("placed"));
		assertEquals(Set.of("shelf.Book.title.notBlank", "shelf.Book.pages.range", "shelf.Book.identified",
				"shelf.Novel.genre.notBlank", "shelf.Novel.placed", "shelf.Shelf.label.pattern", "shelf.Shelf.stocked",
				"shelf.Shelf.Stocked"), ids);
	}

	@Test
	void regenerationKeepsCustomCodeAndManifest() throws Exception {
		ShelfModel model = ShelfModel.annotated("shelf.merge");
		ValidationGenerator.generate(model.genModel, new BasicMonitor());
		Path project = location("shelf.merge.validation");
		Path bookFile = project.resolve("src/" + model.basePackage().replace('.', '/') + "/validation/BookValidator.java");
		String custom = """
					/**
					 * @generated NOT
					 */
					public String describe()
					{
						return "custom";
					}

				}
				""";
		String book = read(bookFile);
		Files.writeString(bookFile, book.substring(0, book.lastIndexOf('}')) + custom, StandardCharsets.UTF_8);
		Path manifest = project.resolve("META-INF/MANIFEST.MF");
		Files.writeString(manifest, read(manifest) + "Bundle-Localization: plugin\n", StandardCharsets.UTF_8);
		root.getProject("shelf.merge.validation").refreshLocal(IProject.DEPTH_INFINITE, null);

		model.book.getEStructuralFeature("isbn").getEAnnotations().clear();
		ValidationGenerator.generate(model.genModel, new BasicMonitor());

		String regenerated = read(bookFile);
		assertTrue(regenerated.contains("return \"custom\";"), regenerated);
		assertFalse(regenerated.contains("createIsbnPatternRule"), regenerated);
		assertTrue(read(manifest).contains("Bundle-Localization: plugin"));
	}

	@Test
	void annotationMistakesAreWarnings() throws Exception {
		ShelfModel model = ShelfModel.plain("shelf.mistakes");
		model.annotate(model.book, "pages", Map.of("min", "ten"));
		model.annotate(model.book, "title", Map.of("notblank", "true"));
		model.genModel.reconcile();
		Diagnostic diagnostic = ValidationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.WARNING, diagnostic.getSeverity(), diagnostic::toString);
		String text = messages(diagnostic);
		assertTrue(text.contains("Book.pages: min and max must be numbers."), text);
		assertTrue(text.contains("Book.title: unknown validation key 'notblank'"), text);
		assertTrue(Files.exists(location("shelf.mistakes.validation").resolve(
				"src/" + model.basePackage().replace('.', '/') + "/validation/BookValidator.java")));
	}

	/** A generated model, compiled and loaded. */
	private record Generated(EPackage ePackage, ValidatorRegistry registry) {
	}

	private Generated compile(ShelfModel model, Path classes) throws Exception {
		String project = model.genModel.getModelPluginID();
		ClassLoader loader = GeneratedCode.compile(classes, location(project).resolve("src"),
				location(project + ".validation").resolve("src"));
		String base = model.basePackage();
		EPackage ePackage = (EPackage) loader.loadClass(base + ".ShelfPackage").getField("eINSTANCE").get(null);
		Method createRegistry = loader.loadClass(base + ".validation.ShelfValidators").getMethod("createRegistry");
		return new Generated(ePackage, (ValidatorRegistry) createRegistry.invoke(null));
	}

	@SuppressWarnings("unchecked")
	private static void add(EObject shelf, EObject book) {
		((List<EObject>) shelf.eGet(shelf.eClass().getEStructuralFeature("books"))).add(book);
	}

	/** Each problem's rule, severity, message and what it is about, in order; adds the rules to {@code ids}. */
	private static List<String> problems(Diagnostic diagnostic, Set<String> ids) {
		List<String> found = new ArrayList<>();
		if (diagnostic instanceof RuleDiagnostic rule) {
			ids.add(rule.getRuleId());
			found.add(rule.getRuleId() + " " + rule.getSeverity() + " " + rule.getMessage() + " "
					+ rule.getData().stream().skip(1).map(String::valueOf).toList());
		}
		for (Diagnostic child : diagnostic.getChildren()) {
			found.addAll(problems(child, ids));
		}
		return found;
	}

	private void generateModel(ShelfModel model) {
		model.genModel.setCanGenerate(true);
		Generator generator = GenModelUtil.createGenerator(model.genModel);
		Diagnostic diagnostic = generator.generate(model.genModel, GenBaseGeneratorAdapter.MODEL_PROJECT_TYPE,
				new BasicMonitor());
		assertTrue(diagnostic.getSeverity() < Diagnostic.WARNING, diagnostic::toString);
	}

	private Path location(String project) {
		IProject p = root.getProject(project);
		assertTrue(p.exists(), project + " was not created");
		assertNotNull(p.getLocation());
		return p.getLocation().toFile().toPath();
	}

	private static EObject create(EPackage ePackage, String className, Map<String, Object> values) {
		EObject object = EcoreUtil.create((org.eclipse.emf.ecore.EClass) ePackage.getEClassifier(className));
		values.forEach((name, value) -> {
			EStructuralFeature feature = object.eClass().getEStructuralFeature(name);
			object.eSet(feature, value);
		});
		return object;
	}

	private static void collect(Diagnostic diagnostic, Map<String, Integer> found) {
		if (diagnostic instanceof RuleDiagnostic rule) {
			found.put(rule.getRuleId(), rule.getSeverity());
		}
		for (Diagnostic child : diagnostic.getChildren()) {
			collect(child, found);
		}
	}

	private static String messages(Diagnostic diagnostic) {
		StringBuilder text = new StringBuilder(diagnostic.getMessage()).append('\n');
		for (Diagnostic child : diagnostic.getChildren()) {
			text.append(messages(child));
		}
		return text.toString();
	}

	private static String read(Path path) throws java.io.IOException {
		return Files.readString(path, StandardCharsets.UTF_8);
	}
}
