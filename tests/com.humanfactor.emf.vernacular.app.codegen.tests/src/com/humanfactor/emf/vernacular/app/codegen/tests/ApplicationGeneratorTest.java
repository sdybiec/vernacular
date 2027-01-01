/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.codegen.ecore.generator.Generator;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.codegen.ecore.genmodel.util.GenModelUtil;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationGenerator;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationNames;
import com.humanfactor.emf.vernacular.app.codegen.IconsGenerator;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.WizardPage;
import com.humanfactor.emf.vernacular.validation.codegen.ValidationGenerator;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Generates model, edit and application code into the test workspace, compiles
 * it and uses the generated application's document.
 */
class ApplicationGeneratorTest {

	private final IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();

	@TempDir
	Path folder;

	@AfterEach
	void deleteProjects() throws CoreException {
		for (IProject project : root.getProjects()) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	@Test
	void namesTheApplicationAfterTheModel() {
		LibraryGenModel model = new LibraryGenModel("lib.names");
		assertSame(model.library, ApplicationNames.rootClass(model.genModel).getEcoreClass(),
				"the class nothing contains");
		assertEquals("/lib.names.app", ApplicationNames.projectDirectory(model.genModel));
		assertEquals("lib.names.app", ApplicationNames.pluginId(model.genModel));
		assertEquals(model.basePackage() + ".app", ApplicationNames.packageName(model.genModel));
		assertEquals("Library", ApplicationNames.applicationName(model.genModel));
		assertEquals("library", ApplicationNames.extension(model.genModel));
		assertEquals("LibraryModel", ApplicationNames.modelClassName(model.genModel));
		assertEquals(ApplicationNames.ItemProviders.GENERATED, ApplicationNames.itemProviders(model.genModel));
		assertEquals(ApplicationNames.Validation.ANNOTATIONS, ApplicationNames.validation(model.genModel));
		assertTrue(ApplicationNames.problems(model.genModel).isEmpty());

		model.configure(Map.of("rootClass", "Writer", "name", "Librarian", "extension", ".lib", "pluginId",
				"org.example.librarian", "packageName", "org.example.librarian", "projectDirectory", "librarian"));
		assertSame(model.writer, ApplicationNames.rootClass(model.genModel).getEcoreClass());
		assertEquals("Librarian", ApplicationNames.applicationName(model.genModel));
		assertEquals("lib", ApplicationNames.extension(model.genModel));
		assertEquals("org.example.librarian.application", ApplicationNames.applicationId(model.genModel));
		assertEquals("org.example.librarian", ApplicationNames.packageName(model.genModel));
		assertEquals("/librarian", ApplicationNames.projectDirectory(model.genModel));
	}

	@Test
	void reportsMistakesInTheSettings() {
		LibraryGenModel model = new LibraryGenModel("lib.mistakes").configure(
				Map.of("validation", "rules", "rootclass", "Library"));
		Diagnostic diagnostic = ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.WARNING, diagnostic.getSeverity(), diagnostic::toString);
		String text = messages(diagnostic);
		assertTrue(text.contains("The application setting validation is 'rules'; it must be one of annotations, "
				+ "generated, none."), text);
		assertTrue(text.contains("Unknown application setting 'rootclass'."), text);
		assertTrue(root.getProject("lib.mistakes.app").exists(), "generated regardless");

		LibraryGenModel unknownRoot = new LibraryGenModel("lib.unknown").configure(Map.of("rootClass", "Shelf"));
		Diagnostic error = ApplicationGenerator.generate(unknownRoot.genModel, new BasicMonitor());
		assertEquals(Diagnostic.ERROR, error.getSeverity());
		assertTrue(messages(error).contains("The root class Shelf is not a class of this GenModel."));
		assertFalse(root.getProject("lib.unknown.app").exists(), "nothing generated");
	}

	@Test
	void generatesAnApplicationThatOpensItsModel() throws Exception {
		LibraryGenModel model = new LibraryGenModel("lib.run");
		generate(model, GenBaseGeneratorAdapter.MODEL_PROJECT_TYPE);
		generate(model, GenBaseGeneratorAdapter.EDIT_PROJECT_TYPE);
		Diagnostic diagnostic = ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, diagnostic.getSeverity(), diagnostic::toString);

		Path app = location("lib.run.app");
		String manifest = read(app.resolve("META-INF/MANIFEST.MF"));
		assertTrue(manifest.contains("Bundle-SymbolicName: lib.run.app;singleton:=true"), manifest);
		assertTrue(manifest.contains("Require-Bundle: lib.run,\n lib.run.edit,\n com.humanfactor.emf.vernacular.app.ui"), manifest);
		assertTrue(manifest.contains(" com.humanfactor.emf.vernacular.validation.ui;"), manifest);
		assertPluginXml(app.resolve("plugin.xml"), model.basePackage() + ".app");

		Path classes = folder.resolve("classes");
		ClassLoader loader = GeneratedCode.compile(classes, location("lib.run").resolve("src"),
				location("lib.run.edit").resolve("src"), app.resolve("src"));
		// The edit plug-in's strings and icons, where EMF looks for them outside OSGi.
		Path edit = location("lib.run.edit");
		Files.copy(edit.resolve("plugin.properties"), classes.resolve("plugin.properties"),
				StandardCopyOption.REPLACE_EXISTING);
		copyTree(edit.resolve("icons"), classes.resolve("icons"));

		String appPackage = model.basePackage() + ".app";
		Class<?> modelClass = loader.loadClass(appPackage + ".LibraryModel");
		assertEquals("library", modelClass.getField("EXTENSION").get(null));
		ModelDocument document = (ModelDocument) modelClass.getMethod("getDocument").invoke(null);
		assertSame(document, modelClass.getMethod("getDocument").invoke(null), "one document");
		try {
			Diagnostic created = document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
			assertTrue(created.getSeverity() < Diagnostic.ERROR, created::getMessage);
			EObject library = document.getRoot();
			assertEquals("Library", library.eClass().getName());
			assertEquals(model.ePackage.getNsURI(), library.eClass().getEPackage().getNsURI());

			EditingDomain domain = document.getEditingDomain();
			EObject book = EcoreUtil.create((org.eclipse.emf.ecore.EClass) library.eClass().getEPackage()
					.getEClassifier("Book"));
			EStructuralFeature books = library.eClass().getEStructuralFeature("books");
			domain.getCommandStack().execute(AddCommand.create(domain, library, books, book));
			IItemLabelProvider labels = (IItemLabelProvider) document.getLabelAdapterFactory().adapt(book,
					IItemLabelProvider.class);
			assertEquals("Book", labels.getText(book), "the edit plug-in's item provider");

			Diagnostic problems = document.getValidation().getValidator().validateTree(library);
			assertTrue(messages(problems).contains("Title must not be blank."), messages(problems));
		} finally {
			document.close();
		}

		for (String name : List.of("LibraryApplication", "LibraryPerspective", "LibraryNavigator")) {
			assertNotNull(loader.loadClass(appPackage + "." + name), name);
		}
		assertEquals("lib.run.app.application",
				loader.loadClass(appPackage + ".LibraryApplication").getField("ID").get(null));
	}

	/**
	 * Generates the model, edit and application plug-ins from Librarian's own
	 * current model, as a developer would, and compiles them; the application
	 * check then builds them against the release and starts the application.
	 */
	@Test
	void generatesAnApplicationFromLibrariansModel() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("librarian");
		generate(model.genModel, GenBaseGeneratorAdapter.MODEL_PROJECT_TYPE);
		generate(model.genModel, GenBaseGeneratorAdapter.EDIT_PROJECT_TYPE);
		Diagnostic diagnostic = ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, diagnostic.getSeverity(), diagnostic::toString);
		Diagnostic icons = IconsGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, icons.getSeverity(), icons::toString);
		// Also exported, so CI can compare ModelForge's output for each generator with Eclipse's.
		Diagnostic validation = ValidationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, validation.getSeverity(), validation::toString);

		Path app = location("librarian.app");
		// A second application on the same plug-ins, for models on a CDO server, online and offline.
		LibrarianGenModel shared = new LibrarianGenModel("librarian").configure(Map.of("cdo", "true", "offline", "true",
				"name", "Shared Library", "projectDirectory", "librarian.shared", "pluginId", "librarian.shared",
				"packageName", model.basePackage() + ".shared"));
		Diagnostic sharedDiagnostic = ApplicationGenerator.generate(shared.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, sharedDiagnostic.getSeverity(), sharedDiagnostic::toString);
		String presentation = read(app.resolve("model/library.vernacular"));
		assertTrue(presentation.contains("modelVersion=\"" + LibrarianGenModel.VERSION + "\""), presentation);
		ClassLoader loader = GeneratedCode.compile(folder.resolve("librarian-classes"),
				location("librarian").resolve("src"), location("librarian.edit").resolve("src"), app.resolve("src"),
				location("librarian.shared").resolve("src"));
		String appPackage = model.basePackage() + ".app";
		for (String name : List.of("LibraryApplication", "LibraryPerspective", "LibraryNavigator", "LibraryModel",
				"LibraryCustomization")) {
			assertNotNull(loader.loadClass(appPackage + "." + name), name);
			assertNotNull(loader.loadClass(model.basePackage() + ".shared." + name), name);
		}

		exportForApplicationCheck(model.ePackage, model.genModel, "librarian", "librarian.edit", "librarian.app",
				"librarian.validation", "librarian.shared");
	}

	/**
	 * Copies the generated model, edit, application and validation plug-ins to the directory
	 * that the system property {@code vernacular.generatedApplication} names, if
	 * any, for {@code releng/application-check} to build against a release.
	 */
	private void exportForApplicationCheck(EPackage ePackage, GenModel genModel, String modelProject,
			String... projects) throws IOException {
		String directory = System.getProperty("vernacular.generatedApplication", "");
		if (directory.isBlank()) {
			return;
		}
		List<String> all = new ArrayList<>(List.of(modelProject));
		all.addAll(List.of(projects));
		for (String project : all) {
			Path to = Path.of(directory, project);
			deleteTree(to);
			copyTree(location(project), to);
			deleteTree(to.resolve("bin"));
		}
		// The model plug-in ships its .ecore and .genmodel, which this test keeps in memory.
		Path models = Files.createDirectories(Path.of(directory, modelProject, "model"));
		for (Resource resource : List.of(ePackage.eResource(), genModel.eResource())) {
			try (OutputStream out = Files.newOutputStream(models.resolve(resource.getURI().lastSegment()))) {
				resource.save(out, null);
			}
		}
	}

	private static void deleteTree(Path path) throws IOException {
		if (!Files.exists(path)) {
			return;
		}
		try (Stream<Path> walk = Files.walk(path)) {
			for (Path each : (Iterable<Path>) walk.sorted(Comparator.reverseOrder())::iterator) {
				Files.delete(each);
			}
		}
	}

	@Test
	void opensModelsOnACdoServerWhenAsked() throws Exception {
		LibraryGenModel plain = new LibraryGenModel("lib.files");
		ApplicationGenerator.generate(plain.genModel, new BasicMonitor());
		Path files = location("lib.files.app");
		assertFalse(read(files.resolve("META-INF/MANIFEST.MF")).contains(".cdo."), "only when asked");
		assertFalse(Files.exists(files.resolve("Library CDO Server.launch")));

		LibraryGenModel online = new LibraryGenModel("lib.online").configure(Map.of("cdo", "true"));
		assertEquals(Diagnostic.OK, ApplicationGenerator.generate(online.genModel, new BasicMonitor()).getSeverity());
		Path app = location("lib.online.app");
		String application = read(app.resolve("src/" + online.basePackage().replace('.', '/')
				+ "/app/LibraryApplication.java"));
		assertTrue(application.contains("SharedModels.install(advisor);"), application);
		assertFalse(application.contains("OfflineActions"), application);
		assertTrue(read(app.resolve("META-INF/MANIFEST.MF")).contains(" com.humanfactor.emf.vernacular.cdo.ui;"));

		// The launch is the application's own once it's there.
		Path launch = app.resolve("Library CDO Server.launch");
		var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(launch.toFile());
		assertEquals("org.eclipse.pde.ui.RuntimeWorkbench", document.getDocumentElement().getAttribute("type"));
		String own = read(launch).replace("cdo-server&quot;", "cdo-server&quot; -port 2040");
		Files.writeString(launch, own, StandardCharsets.UTF_8);
		root.getProject("lib.online.app").refreshLocal(IProject.DEPTH_INFINITE, null);
		ApplicationGenerator.generate(online.genModel, new BasicMonitor());
		assertEquals(own, read(launch));
	}

	@Test
	void warnsAboutWhatACdoServerCantStore() {
		LibraryGenModel model = new LibraryGenModel("lib.maps");
		model.addFeatureMap();
		assertEquals(Diagnostic.OK, ApplicationGenerator.generate(model.genModel, new BasicMonitor()).getSeverity(),
				"fine in files");
		model.configure(Map.of("cdo", "true"));
		Diagnostic diagnostic = ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.WARNING, diagnostic.getSeverity(), diagnostic::toString);
		assertEquals(List.of("Library.items is a feature map, which CDO can't store, so models with it can't be saved "
				+ "on a CDO server. Use one list of a common supertype instead."),
				messages(diagnostic).lines().filter(line -> line.contains("feature map")).toList(),
				"the feature map, not the list drawn from it");

		LibraryGenModel offline = new LibraryGenModel("lib.offline").configure(Map.of("offline", "true"));
		Diagnostic alone = ApplicationGenerator.generate(offline.genModel, new BasicMonitor());
		assertEquals(Diagnostic.WARNING, alone.getSeverity());
		assertTrue(messages(alone).contains(
				"The application setting offline is for models on a CDO server; set cdo to 'true' too."), messages(alone));
	}

	@Test
	void usesGeneratedValidatorsOrReflectiveItemProvidersWhenAsked() throws Exception {
		LibraryGenModel model = new LibraryGenModel("lib.options")
				.configure(Map.of("validation", "generated", "itemProviders", "reflective"));
		generate(model, GenBaseGeneratorAdapter.MODEL_PROJECT_TYPE);
		ValidationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, ApplicationGenerator.generate(model.genModel, new BasicMonitor()).getSeverity());

		Path app = location("lib.options.app");
		String manifest = read(app.resolve("META-INF/MANIFEST.MF"));
		assertTrue(manifest.contains("Require-Bundle: lib.options,\n lib.options.validation,\n com.humanfactor.emf.vernacular.app.ui"),
				manifest);
		ClassLoader loader = GeneratedCode.compile(folder.resolve("classes"), location("lib.options").resolve("src"),
				location("lib.options.validation").resolve("src"), app.resolve("src"));
		Class<?> modelClass = loader.loadClass(model.basePackage() + ".app.LibraryModel");
		String source = read(app.resolve("src/" + model.basePackage().replace('.', '/') + "/app/LibraryModel.java"));
		assertTrue(source.contains("LibraryValidators.register(registry);"), source);
		assertFalse(source.contains("ItemProviderAdapterFactory()"
				.replace("Item", "LibraryItem")), "no edit plug-in");
		Object registry = modelClass.getMethod("createValidators").invoke(null);
		assertNotNull(registry);

		LibraryGenModel none = new LibraryGenModel("lib.none").configure(Map.of("validation", "none"));
		ApplicationGenerator.generate(none.genModel, new BasicMonitor());
		Path noneApp = location("lib.none.app");
		String perspective = read(noneApp.resolve("src/" + none.basePackage().replace('.', '/')
				+ "/app/LibraryPerspective.java"));
		assertFalse(perspective.contains("ProblemsView"), perspective);
		assertTrue(perspective.contains("IPageLayout.ID_PROP_SHEET, FormView.ID"), perspective);
		assertFalse(read(noneApp.resolve("META-INF/MANIFEST.MF")).contains("com.humanfactor.emf.vernacular.validation.ui"));
	}

	@Test
	void regenerationKeepsCustomCodeAndTheManifest() throws Exception {
		LibraryGenModel model = new LibraryGenModel("lib.merge");
		ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		Path app = location("lib.merge.app");
		Path navigator = app.resolve("src/" + model.basePackage().replace('.', '/') + "/app/LibraryNavigator.java");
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
		String source = read(navigator);
		Files.writeString(navigator, source.substring(0, source.lastIndexOf('}')) + custom, StandardCharsets.UTF_8);
		Path customization = app
				.resolve("src/" + model.basePackage().replace('.', '/') + "/app/LibraryCustomization.java");
		String ownBehavior = read(customization).replace(
				"\t * @generated\n\t */\n\tpublic static Behavior createBehavior() {\n\t\treturn Behavior.create();",
				"\t * @generated NOT\n\t */\n\tpublic static Behavior createBehavior() {\n"
						+ "\t\treturn Behavior.create(); // own behavior");
		assertTrue(ownBehavior.contains("own behavior"), ownBehavior);
		Files.writeString(customization, ownBehavior, StandardCharsets.UTF_8);
		Path manifest = app.resolve("META-INF/MANIFEST.MF");
		Files.writeString(manifest, read(manifest) + "Bundle-Localization: plugin\n", StandardCharsets.UTF_8);
		Path presentation = app.resolve("model/library.vernacular");
		String ownPresentation = read(presentation).replace("/>", ">\n  <language name=\"Book\" label=\"{title}\"/>\n"
				+ "</vernacular:VernacularModel>");
		Files.writeString(presentation, ownPresentation, StandardCharsets.UTF_8);
		root.getProject("lib.merge.app").refreshLocal(IProject.DEPTH_INFINITE, null);

		model.configure(Map.of("name", "Librarian"));
		ApplicationGenerator.generate(model.genModel, new BasicMonitor());

		assertTrue(read(navigator).contains("return \"custom\";"));
		assertTrue(read(customization).contains("Behavior.create(); // own behavior"),
				"code in the customization class marked @generated NOT is kept");
		String application = read(app.resolve("src/" + model.basePackage().replace('.', '/')
				+ "/app/LibraryApplication.java"));
		assertTrue(application.contains("NAME = \"Librarian\""), application);
		assertTrue(read(manifest).contains("Bundle-Localization: plugin"));
		assertEquals(ownPresentation, read(presentation), "the application's own presentation file is kept");
	}

	@Test
	void startsAPresentationFileForTheModelsCurrentVersion() throws Exception {
		LibraryGenModel model = new LibraryGenModel("lib.versioned");
		model.ePackage.setNsURI("http://test.humanfactor.com/vernacular/lib.versioned/2.10.0");
		ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		String presentation = read(location("lib.versioned.app").resolve("model/library.vernacular"));
		assertTrue(presentation.contains(
				"packageURI=\"http://test.humanfactor.com/vernacular/lib.versioned\" modelVersion=\"2.10.0\">"), presentation);

		// The starter file is written out from the GenModel, and fits the model it describes.
		FileSettings settings = VernacularFiles.load(model.ePackage,
				URI.createFileURI(location("lib.versioned.app").resolve("model/library.vernacular").toString()));
		try {
			assertEquals(List.of(), settings.getWarnings());
			assertEquals("{title}", settings.getLabel(model.book));
			assertEquals(List.of("Book", "Attribution"),
					settings.getWizard(model.book).stream().map(WizardPage::getTitle).toList(),
					"the uncategorized features, then a page per property category");
			assertEquals(3, settings.getColumns(model.book).size(), "the label, title and author");
			assertEquals(List.of("example"), settings.getPreferences().stream().map(p -> p.name()).toList(),
					"an example preference, to show the form");
		} finally {
			VernacularFiles.unregister(model.ePackage);
		}
	}

	private void generate(LibraryGenModel model, String projectType) {
		generate(model.genModel, projectType);
	}

	private void generate(GenModel genModel, String projectType) {
		genModel.setCanGenerate(true);
		Generator generator = GenModelUtil.createGenerator(genModel);
		try {
			Diagnostic diagnostic = generator.generate(genModel, projectType, new BasicMonitor());
			assertTrue(diagnostic.getSeverity() < Diagnostic.WARNING, diagnostic::toString);
		} finally {
			generator.dispose();
		}
	}

	private static void assertPluginXml(Path pluginXml, String appPackage) throws Exception {
		var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(pluginXml.toFile());
		NodeList extensions = document.getElementsByTagName("extension");
		List<String> points = new ArrayList<>();
		for (int i = 0; i < extensions.getLength(); i++) {
			points.add(((Element) extensions.item(i)).getAttribute("point"));
		}
		assertEquals(List.of("org.eclipse.core.runtime.applications", "org.eclipse.core.runtime.products",
				"org.eclipse.ui.perspectives", "org.eclipse.ui.views"), points);
		assertEquals(appPackage + ".LibraryApplication",
				((Element) document.getElementsByTagName("run").item(0)).getAttribute("class"));
		assertEquals(appPackage + ".LibraryNavigator",
				((Element) document.getElementsByTagName("view").item(0)).getAttribute("class"));
	}

	private Path location(String project) {
		IProject p = root.getProject(project);
		assertTrue(p.exists(), project + " was not created");
		return p.getLocation().toFile().toPath();
	}

	private static String read(Path path) throws IOException {
		return Files.readString(path, StandardCharsets.UTF_8).replace("\r\n", "\n");
	}

	private static void copyTree(Path from, Path to) throws IOException {
		if (!Files.isDirectory(from)) {
			return;
		}
		try (Stream<Path> walk = Files.walk(from)) {
			for (Path path : (Iterable<Path>) walk::iterator) {
				Path target = to.resolve(from.relativize(path).toString());
				if (Files.isDirectory(path)) {
					Files.createDirectories(target);
				} else {
					Files.copy(path, target, StandardCopyOption.REPLACE_EXISTING);
				}
			}
		}
	}

	private static String messages(Diagnostic diagnostic) {
		StringBuilder text = new StringBuilder(String.valueOf(diagnostic.getMessage())).append('\n');
		for (Diagnostic child : diagnostic.getChildren()) {
			text.append(messages(child));
		}
		return text.toString();
	}
}
