/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.translation.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.text.DateFormatSymbols;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.views.IViewDescriptor;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.bindery.core.EDocumentAdministration.Role;
import com.humanfactor.emf.bindery.core.EDocumentConflict;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.shared.AccessDialog;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictDialog;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictDialog;
import com.humanfactor.emf.vernacular.diagram.ui.OpenDiagramItems;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.ui.DeletionDialog;
import com.humanfactor.emf.vernacular.edit.ui.InitializationWizard;
import com.humanfactor.emf.vernacular.edit.ui.properties.FeatureValuesDialog;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import com.humanfactor.emf.vernacular.report.ProblemReports;
import com.humanfactor.emf.vernacular.report.ReportOutbox;

/**
 * Opens Librarian's views, menus and dialogs in {@link MadeUpLanguage} and
 * finds the texts that weren't taken from a properties file.
 */
class MadeUpLanguageTest {

	@TempDir
	Path folder;

	/** The report window's Reports Sent. */
	private static final int REPORTS_SENT = IDialogConstants.CLIENT_ID + 3;

	private final ModelDocument document = Library.getDocument();
	private final MissedTexts texts = new MissedTexts();
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject beowulf;

	@BeforeEach
	void setUp() throws IOException {
		texts.allow(names());
		texts.allow(List.of("Librarian", "city.library", folder.toString(), "sam", "Ctrl", "Shift", "Alt",
				// Librarian's rule, whose message is in its own library.properties.
				"library.Book.fictionHasAuthor", "Choose who wrote Beowulf, or file it under another category."));
		document.setSaveConfirmer(warnings -> true);
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		library = document.getRoot();
		herbert = make(Library.WRITER, "name", "Frank Herbert");
		dune = make(Library.BOOK, "title", "Dune");
		dune.eSet(feature("author"), herbert);
		beowulf = make(Library.BOOK, "title", "Beowulf");
		texts.allow(List.of("Frank Herbert", "Dune", "Beowulf"));
		execute(AddCommand.create(domain(), library, Library.LIBRARY_WRITERS, herbert));
		execute(AddCommand.create(domain(), library, Library.LIBRARY_BOOKS, List.of(dune, beowulf)));
		settle();
	}

	@AfterEach
	void tearDown() {
		page().closeAllEditors(false);
		document.close();
		assertEquals(Set.of(), texts.getMissed(), "texts not in a properties file");
	}

	/** What the model, Librarian's settings and its plugin.xml call things: an application translates those itself. */
	private static List<String> names() throws IOException {
		List<String> names = new ArrayList<>();
		for (EClassifier classifier : Library.PACKAGE.getEClassifiers()) {
			names.add(DisplayNames.name(classifier));

			if (classifier instanceof EClass type) {
				names.add(DisplayNames.plural(type));
				type.getEStructuralFeatures().forEach(feature -> names.add(DisplayNames.name(feature)));
				for (EOperation operation : type.getEOperations()) {
					names.add(DisplayNames.name(operation));
					operation.getEParameters().forEach(parameter -> names.add(DisplayNames.name(parameter)));
				}
			} else if (classifier instanceof EEnum literals) {
				literals.getELiterals().forEach(literal -> names.add(DisplayNames.name(literal)));
			}
		}
		Matcher settings = Pattern.compile("(?:title|label|name)=\"([^\"]*)\"")
				.matcher(read("model/library.vernacular") + read("plugin.xml"));
		while (settings.find()) {
			names.add(settings.group(1));
		}
		names.add(read("model/library.properties"));
		return names;
	}

	private static String read(String path) throws IOException {
		try (InputStream in = Platform.getBundle("com.humanfactor.emf.vernacular.examples.library").getEntry(path).openStream()) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static EObject make(EClass type, String feature, Object value) {
		EObject made = EcoreUtil.create(type);
		made.eSet(type.getEStructuralFeature(feature), value);
		return made;
	}

	private static EStructuralFeature feature(String name) {
		return Library.BOOK.getEStructuralFeature(name);
	}

	private EditingDomain domain() {
		return document.getEditingDomain();
	}

	private void execute(Command command) {
		assertTrue(command.canExecute());
		domain().getCommandStack().execute(command);
	}

	private static IWorkbenchWindow window() {
		return PlatformUI.getWorkbench().getWorkbenchWindows()[0];
	}

	private static IWorkbenchPage page() {
		return window().getActivePage();
	}

	private static Shell shell() {
		return window().getShell();
	}

	private static void settle() {
		while (Display.getCurrent().readAndDispatch()) {
			// Keep going.
		}
	}

	private String label(Object object) {
		return object == library ? "city" : object == herbert ? "Frank Herbert"
				: object == dune ? "Dune" : object instanceof EObject ? "Beowulf" : String.valueOf(object);
	}

	/** Looks at the windows that something opens and waits for, and closes them. */
	private void during(Runnable opens) {
		during(opens, opened -> {
			// Only looked at.
		});
	}

	private void during(Runnable opens, Consumer<Shell> then) {
		List<Shell> before = Arrays.asList(Display.getCurrent().getShells());
		int[] found = { 0 };
		Display.getCurrent().asyncExec(() -> {
			for (Shell opened : Display.getCurrent().getShells()) {
				if (!before.contains(opened) && opened.isVisible()) {
					texts.look(opened);
					then.accept(opened);
					found[0]++;
					opened.close();
				}
			}
		});
		opens.run();
		settle();
		assertTrue(found[0] > 0, "a window opened");
	}

	@Test
	void everyViewAndMenu() throws Exception {
		LibraryNavigator navigator = (LibraryNavigator) page().showView(LibraryNavigator.ID);
		List<String> opened = new ArrayList<>();
		for (IViewDescriptor view : PlatformUI.getWorkbench().getViewRegistry().getViews()) {
			if (view.getId().startsWith("com.humanfactor.emf.vernacular.")) {
				// In plugin.properties, which Eclipse reads for the language it was started in.
				texts.allow(List.of(view.getLabel()));
				opened.add(view.getId());
			}
		}
		for (Object selected : new Object[] { null, library, herbert, dune, beowulf }) {
			page().activate(navigator);
			navigator.showTab(navigator.getTabs().get(selected == herbert ? 0 : 1));
			navigator.getViewer().setSelection(selected == null ? StructuredSelection.EMPTY : new StructuredSelection(selected));
			settle();
			for (String view : opened) {
				IViewPart shown = page().showView(view, null, IWorkbenchPage.VIEW_VISIBLE);
				assertNotNull(shown, view);
				settle();
				texts.look(shell());
			}
		}
		assertTrue(opened.size() >= 7, opened.toString());
		assertTrue(texts.getSeen() > 100, "texts in the made-up language: " + texts.getSeen());
	}

	@Test
	void tablesAndDiagrams() {
		LibraryNavigator navigator = (LibraryNavigator) page().findView(LibraryNavigator.ID);
		texts.allow(Arrays.stream(PlatformUI.getWorkbench().getViewRegistry().getViews()).map(IViewDescriptor::getLabel).toList());
		page().activate(navigator);
		navigator.showTab(navigator.getTabs().get(1));
		navigator.getOpenInTableAction().run();
		settle();
		texts.look(shell());
		for (org.eclipse.jface.action.IContributionItem item : OpenDiagramItems.items(page(), document, library).getItems()) {
			((org.eclipse.jface.action.ActionContributionItem) item).getAction().run();
			settle();
			texts.look(shell());
		}
		assertEquals(2, page().getEditorReferences().length, "a table and a diagram");
		assertTrue(texts.getSeen() > 40, "texts in the made-up language: " + texts.getSeen());
	}

	@Test
	void withoutAModel() throws Exception {
		document.close();
		texts.allow(Arrays.stream(PlatformUI.getWorkbench().getViewRegistry().getViews()).map(IViewDescriptor::getLabel).toList());
		settle();
		texts.look(shell());
	}

	@Test
	void whatTheUserIsAsked() {
		Interaction interaction = Interaction.dialogs();
		String name = "city.library";
		during(() -> interaction.askToSave(shell(), name));
		during(() -> interaction.confirmSave(shell(), List.of("Dune")));
		during(() -> interaction.confirmReload(shell(), name));
		during(() -> interaction.askFind(shell(), null));
		during(() -> interaction.askFind(shell(), "Dune"));
		during(() -> interaction.askImport(shell(), List.of()));
		during(() -> interaction.askExport(shell(), List.of()));
		during(() -> interaction.confirmRollback(shell(), "Dune"));
		during(() -> interaction.askCommitComment(shell(), name));
		during(() -> interaction.askBranchName(shell(), "Dune"));
		// Tests usually do without this dialog.
		org.eclipse.jface.dialogs.ErrorDialog.AUTOMATED_MODE = false;
		during(() -> interaction.showError(shell(), "Dune", new BasicDiagnostic(Diagnostic.ERROR, "Dune", 0, "Dune", null)));
		during(() -> new AccessDialog(shell(), document, Map.of("sam", Role.ADMINISTRATOR)).open());
		during(() -> new DeletionDialog(shell(), DeletionPlan.create(List.of(herbert), DeletionRules.fromAnnotations(), domain().getResourceSet()), this::label).open());
		during(() -> new DeletionDialog(shell(), DeletionPlan.create(List.of(herbert, dune), DeletionRules.fromAnnotations(), domain().getResourceSet()), this::label).open());
		during(() -> new FeatureValuesDialog(shell(), new LabelProvider() {
			@Override
			public String getText(Object element) {
				return label(element);
			}
		}, library, Library.LIBRARY_BOOKS, "Books", List.of(dune), List.of(dune, beowulf)).open());
	}

	/** A dialog's button by its id. */
	private static Button button(Composite in, int id) {
		for (Control child : in.getChildren()) {
			Button found = child instanceof Button button && Integer.valueOf(id).equals(button.getData()) ? button
					: child instanceof Composite composite ? button(composite, id) : null;
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	@Test
	void aNewObjectsWizard() {
		AdapterFactory adapterFactory = ((AdapterFactoryEditingDomain) domain()).getAdapterFactory();
		for (EClass type : List.of(Library.BOOK, Library.WRITER)) {
			EObject child = EcoreUtil.create(type);
			InitializationForm form = new InitializationForm(child, library, Initialization.fromAnnotations().getPages(child, adapterFactory),
					adapterFactory);
			form.setValueEditors(ValueEditors.of(domain()));
			during(() -> new WizardDialog(shell(), new InitializationWizard(form, "Library")).open());
		}
	}

	@Test
	void reportsOfProblems() throws Exception {
		ProblemReports reports = new ProblemReports("Librarian");
		ReportOutbox outbox = new ReportOutbox(folder.resolve("outbox"), java.net.URI.create("http://127.0.0.1:9/"),
				Clock.systemUTC());
		outbox.setPaused(() -> true);
		during(() -> reports.open(shell()));
		reports.setOutbox(outbox);
		outbox.send(reports.createReport());
		// Java writes dates in the language it was started in.
		DateFormatSymbols dates = DateFormatSymbols.getInstance();
		texts.allow(List.of(dates.getShortMonths())).allow(List.of(dates.getAmPmStrings()));
		during(() -> reports.open(shell()),
				report -> during(() -> button(report, REPORTS_SENT).notifyListeners(SWT.Selection, new Event())));
	}

	@Test
	void conflicts() {
		Function<Object, String> labels = this::label;
		during(() -> new ConflictDialog(shell(), new ConflictChoices(
				List.of(new EDocumentConflict(dune, false,
						List.of(new EDocumentConflict.FeatureConflict(feature("title"), "Dune", "Beowulf"))),
						new EDocumentConflict(beowulf, true, List.of())),
				labels, ValueEditors.of(domain())).setRollBackOffered(true), "city.library").open());
		EAttribute title = (EAttribute) feature("title");
		for (List<EObject> theirs : List.of(List.<EObject>of(beowulf), List.<EObject>of())) {
			EDocumentKeyConflict conflict = new EDocumentKeyConflict(Library.LIBRARY_BOOKS, library, List.of(title),
					List.of("Dune"), theirs.isEmpty() ? List.of(dune, beowulf) : List.of(dune), theirs, theirs.isEmpty());
			KeyConflictChoices choices = new KeyConflictChoices(List.of(conflict), "city.library", labels,
					ValueEditors.of(domain()), one -> List.of(new EDocumentKeyConflict.Difference(feature("author"),
							null, List.of(dune, beowulf), false)));
			for (EDocumentKeyConflict.Resolution resolution : EDocumentKeyConflict.Resolution.values()) {
				if (choices.canChoose(choices.getRows().get(0), resolution)) {
					choices.choose(choices.getRows().get(0), resolution);
				}
				during(() -> new KeyConflictDialog(shell(), choices, "city.library").open());
			}
		}
	}
}
