/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.ChangeCommand;
import org.eclipse.emf.edit.command.CopyToClipboardCommand;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.command.PasteFromClipboardCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.bindery.keys.EDocumentDuplicateKey;
import com.humanfactor.emf.bindery.keys.EDocumentKeyCheck;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.IItemToolTipProvider;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.RefreshCheck;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Style;
import com.humanfactor.emf.vernacular.edit.find.FindMatch;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.FindResult;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.KeyProblem;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.ui.table.Column;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTreeTable;
import com.humanfactor.emf.vernacular.edit.ui.table.TableColumns;
import com.humanfactor.emf.vernacular.examples.library.BooksCsv;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.edit.FixCommands;
import com.humanfactor.emf.vernacular.validation.fix.Fix;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList.Problem;

/**
 * The Java core shows Librarian's agreement library as the snapshot says, which the TypeScript core
 * also checks ({@code web/test/agreement.test.ts}): one model file, the same labels, tooltips,
 * decorators, navigator, table, tree-table, derived values, initial values, choices, taken keys, problems, Find results,
 * deletion plans, drops and pastes, combined duplicates, the books CSV export and diagrams on the desktop and in the
 * browser. There is a snapshot in English and one in German, which the tests also run in. Run with {@code -Dvernacular.updateSnapshot=true} to rewrite the snapshot, for a change
 * both cores make.
 */
@ExtendWith(NamedControls.class)
class LibrarianAgreementTest {

	/** The agreement files, beside the TypeScript test in this repository's {@code web/}. */
	private static final Path AGREEMENT = Path.of("../../web/test/agreement").toAbsolutePath().normalize();

	/** The language the application runs in, as in {@code _de}; empty for English. */
	private static final String LANGUAGE = Locale.getDefault().getLanguage().equals("de") ? "_de" : "";

	private static final Map<Integer, String> SEVERITIES = Map.of(Diagnostic.ERROR, "Error", Diagnostic.WARNING,
			"Warning", Diagnostic.INFO, "Info");

	private final ModelDocument document = Library.getDocument();

	@TempDir
	Path folder;

	@AfterEach
	void tearDown() {
		document.close();
	}

	private static void settle() {
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// Keep going.
		}
	}

	@Test
	void agreesWithTheSnapshotTheTypeScriptCoreShares() throws IOException {
		Path file = folder.resolve("City.library");
		Files.copy(AGREEMENT.resolve("City.library"), file);
		Diagnostic opened = document.open(URI.createFileURI(file.toString()));
		assertEquals(Diagnostic.OK, opened.getSeverity(), opened.toString());
		settle();

		String report = report();
		Path snapshot = AGREEMENT.resolve("librarian" + LANGUAGE + ".txt");
		if (Boolean.getBoolean("vernacular.updateSnapshot")) {
			Files.writeString(snapshot, report, StandardCharsets.UTF_8);
		}
		Files.writeString(Path.of("target/librarian-agreement" + LANGUAGE + ".txt"), report, StandardCharsets.UTF_8);
		assertEquals(Files.readString(snapshot, StandardCharsets.UTF_8), report,
				"the desktop's report, in target/librarian-agreement" + LANGUAGE + ".txt, differs from " + snapshot);
	}

	@Test
	void everyLabelIconAndDecoratorRefreshesWhenWhatItReadsChanges() throws IOException {
		Path file = folder.resolve("City.library");
		Files.copy(AGREEMENT.resolve("City.library"), file);
		document.open(URI.createFileURI(file.toString()));
		assertEquals(List.of(), new RefreshCheck(document.getLabelAdapterFactory(),
				document.getEditingDomain()).checkEveryChange());
	}

	/** The searches both cores run: text in labels and values, and conditions, one of which applies to nothing. */
	private static final List<FindQuery> QUERIES = List.of(FindQuery.text("austen"), FindQuery.text("nature"),
			FindQuery.condition("no author"), FindQuery.condition("category = Fiction and no isbn"),
			FindQuery.condition("overdue"));

	/** What the rules in rules.txt find, and the mistakes in them; the model's own annotations are put back after. */
	private List<String> declaredRules(List<EObject> objects, AdapterFactory adapterFactory) throws IOException {
		Map<EModelElement, EAnnotation> annotations = new LinkedHashMap<>();
		Set<EClass> classes = new LinkedHashSet<>();
		for (String line : Files.readAllLines(AGREEMENT.resolve("rules.txt"), StandardCharsets.UTF_8)) {
			if (line.isEmpty() || line.startsWith("#")) {
				continue;
			}
			String[] parts = line.split(" ", 3);
			String[] on = parts[0].split("\\.");
			EClass eClass = (EClass) Library.LIBRARY.getEPackage().getEClassifier(on[0]);
			classes.add(eClass);
			annotations.computeIfAbsent(on.length == 1 ? eClass : eClass.getEStructuralFeature(on[1]), element -> {
				EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
				annotation.setSource(ModelRules.SOURCE);
				return annotation;
			}).getDetails().put(parts[1], parts[2]);
		}
		Map<EModelElement, EAnnotation> own = new HashMap<>();
		annotations.forEach((element, annotation) -> {
			EAnnotation before = element.getEAnnotation(ModelRules.SOURCE);
			if (before != null) {
				own.put(element, before);
				element.getEAnnotations().remove(before);
			}
			element.getEAnnotations().add(annotation);
		});
		try {
			List<String> lines = new ArrayList<>();
			for (EClass eClass : classes) {
				ModelRules.Result result = ModelRules.read(eClass);
				for (ModelRules.Declared rule : result.rules()) {
					lines.add(rule.ruleId());
					VernacularValidator validator = new VernacularValidator(
							new ValidatorRegistry().register(ClassValidator.of(eClass, rule.toRule())));
					validator.setStructuralChecks(false);
					validator.setLabels(document.getValidation().getValidator().getLabels());
					for (EObject object : objects) {
						for (RuleDiagnostic problem : RuleDiagnostic.collect(validator.validate(object))) {
							lines.add("- " + String.join(" | ", SEVERITIES.get(problem.getSeverity()),
									label(adapterFactory, object),
									problem.getFeature() == null ? "-" : problem.getFeature().getName(), problem.getMessage()));
						}
					}
				}
				result.problems().forEach(problem -> lines.add("! " + problem));
			}
			return lines;
		} finally {
			annotations.forEach((element, annotation) -> {
				element.getEAnnotations().remove(annotation);
				if (own.containsKey(element)) {
					element.getEAnnotations().add(own.get(element));
				}
			});
		}
	}

	private String report() throws IOException {
		AdapterFactory adapterFactory = document.getLabelAdapterFactory();
		Presentation presentation = Presentation.fromAnnotations();
		EObject root = document.getRoot();
		List<EObject> objects = new ArrayList<>();
		objects.add(root);
		root.eAllContents().forEachRemaining(objects::add);
		List<String> lines = new ArrayList<>();

		lines.add("# Labels");
		for (EObject object : objects) {
			IItemToolTipProvider tooltips = (IItemToolTipProvider) adapterFactory.adapt(object, IItemToolTipProvider.class);
			String tooltip = tooltips == null ? null : tooltips.getToolTipText(object);
			List<String> decorations = new ArrayList<>();
			for (Decorator decorator : presentation.getDecorators(object.eClass())) {
				Decoration decoration = decorator.apply(object);
				if (decoration != null) {
					decorations.add(decoration.corner().id() + " " + imageName(decoration.image()));
				}
			}
			decorations.sort(null);
			lines.add(String.join(" | ", object.eClass().getName(), label(adapterFactory, object),
					tooltip == null ? "-" : tooltip, decorations.isEmpty() ? "-" : String.join(", ", decorations)));
		}

		LibraryNavigator navigator = (LibraryNavigator) PlatformUI.getWorkbench().getActiveWorkbenchWindow()
				.getActivePage().findView(LibraryNavigator.ID);
		for (Tab tab : navigator.getTabs()) {
			navigator.showTab(tab);
			settle();
			navigator.getViewer().expandAll();
			lines.add("# Navigator: " + tab.title());
			tree(navigator.getViewer().getTree().getItems(), 0, lines);
		}

		// Librarian's tabs show each list without its group, so the groups' labels and decorators are made up here.
		lines.add("# Groups");
		Presentation grouped = Presentation.fromAnnotations()
				.group(Library.LIBRARY_WRITERS, "Writers of {name}[, with {books#} books]")
				.group(Library.LIBRARY_BOOKS, "Books[ <counter>({books#})</counter>]")
				.decorateGroup(Library.LIBRARY_WRITERS, "no writers", "none.svg", Corner.TOP_LEFT, 0)
				.decorateGroup(Library.LIBRARY_BOOKS, "any books: no author", "no-author.svg", Corner.BOTTOM_RIGHT, 0);
		ReflectiveItemProviderAdapterFactory reflective = new ReflectiveItemProviderAdapterFactory();
		PresentationAdapterFactory groups = new PresentationAdapterFactory(reflective, grouped);
		try {
			for (EReference reference : List.of(Library.LIBRARY_WRITERS, Library.LIBRARY_BOOKS)) {
				FeatureGroup group = groups.getGroup(root, reference);
				String decorations = group.getImage(group) instanceof DecoratedImage decorated
						? decorated.getDecorations().values().stream()
								.map(each -> each.corner().id() + " " + imageName(each.image())).sorted()
								.collect(Collectors.joining(", "))
						: "-";
				lines.add(String.join(" | ", reference.getName(), group.getText(group),
						grouped.getGroupName(root.eClass(), reference), decorations));
			}
		} finally {
			groups.dispose();
			reflective.dispose();
		}

		lines.add("# Table: " + DisplayNames.name(Library.BOOK));
		Shell shell = new Shell(Display.getCurrent());
		try {
			List<Column> columns = TableColumns.fromAnnotations().getColumns(Library.BOOK);
			ModelTable table = new ModelTable(shell, document.getEditingDomain(), adapterFactory, columns);
			table.setInput(root, Library.LIBRARY_BOOKS);
			lines.add(columns.stream().map(column -> table.getTableColumn(column).getText())
					.collect(Collectors.joining(" | ")));
			for (Object book : (List<?>) root.eGet(Library.LIBRARY_BOOKS)) {
				lines.add(columns.stream().map(column -> nonNull(table.getText(column, book)))
						.collect(Collectors.joining(" | ")));
			}

			// The rows as sorted by each column, as their places in the list; ties keep the order of the sort before.
			lines.add("# Table sorted: " + DisplayNames.name(Library.BOOK));
			for (Column column : columns) {
				for (int click = 0; click < 2; click++) {
					table.sortBy(column);
					lines.add(sorted(table.getTableColumn(column).getText(), click) + Stream
							.of(table.getViewer().getTable().getItems())
							.peek(TableItem::getText) // makes the row
							.map(item -> String.valueOf(((List<?>) root.eGet(Library.LIBRARY_BOOKS)).indexOf(item.getData())))
							.collect(Collectors.joining(" ")));
				}
			}

			// Each column shows a row's own feature of its name, whatever the row's class.
			lines.add("# Tree-table: " + DisplayNames.name(Library.LIBRARY));
			List<Column> treeColumns = TableColumns.fromAnnotations().getTreeColumns(root.eClass());
			ModelTreeTable tree = new ModelTreeTable(shell, document.getEditingDomain(), adapterFactory, treeColumns);
			tree.setInput(root);
			lines.add(treeColumns.stream().map(column -> tree.getTreeColumn(column).getText())
					.collect(Collectors.joining(" | ")));
			for (EObject object : objects) {
				lines.add(treeColumns.stream().map(column -> nonNull(tree.getText(column, object)))
						.collect(Collectors.joining(" | ")));
			}

			// The children of each node, from the top, as sorted by each column.
			lines.add("# Tree-table sorted: " + DisplayNames.name(Library.LIBRARY));
			ITreeContentProvider content = (ITreeContentProvider) tree.getViewer().getContentProvider();
			for (Column column : treeColumns) {
				for (int click = 0; click < 2; click++) {
					tree.sortBy(column);
					List<String> labels = new ArrayList<>();
					labels(tree, content, content.getElements(root), labels);
					lines.add(sorted(tree.getTreeColumn(column).getText(), click) + String.join("; ", labels));
				}
			}
		} finally {
			shell.dispose();
		}

		lines.add("# Derived values");
		for (EObject object : objects) {
			for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
				if (feature.isDerived()) {
					lines.add(String.join(" | ", object.eClass().getName(), label(adapterFactory, object),
							feature.getName(), String.valueOf(object.eGet(feature))));
				}
			}
		}

		lines.add("# Initial values");
		for (EReference reference : root.eClass().getEAllContainments()) {
			EObject made = EcoreUtil.create(reference.getEReferenceType());
			Behavior behavior = Behavior.of(made);
			List<EStructuralFeature> set = behavior == null ? List.of() : behavior.initialize(made, root);
			String values = set.stream().map(feature -> feature.getName() + " = " + made.eGet(feature))
					.collect(Collectors.joining(", "));
			lines.add(String.join(" | ", reference.getName() + " " + made.eClass().getName(),
					values.isEmpty() ? "-" : values));
		}

		lines.add("# Choices");
		Initialization initialization = Initialization.fromAnnotations();
		for (EObject object : objects) {
			ObjectForm form = ObjectForm.of(object, document.getEditingDomain(), initialization, adapterFactory);
			try {
				for (Field field : form.getFields()) {
					if (field.getFeature() instanceof EReference) {
						String choices = field.getChoices().stream()
								.map(choice -> choice instanceof EObject chosen ? label(adapterFactory, chosen) : "(none)")
								.collect(Collectors.joining(", "));
						lines.add(String.join(" | ", object.eClass().getName(), label(adapterFactory, object),
								field.getFeature().getName(), choices));
					}
				}
			} finally {
				form.dispose();
			}
		}

		// Each class's form, as both cores lay it out: its pages and the features or paths each shows.
		lines.add("# Forms");
		Set<String> shownClasses = new HashSet<>();
		for (EObject object : objects) {
			if (!shownClasses.add(object.eClass().getName())) {
				continue;
			}
			ObjectForm form = ObjectForm.of(object, document.getEditingDomain(), initialization, adapterFactory);
			try {
				List<String> row = new ArrayList<>(List.of(object.eClass().getName()));
				for (FormPage page : form.getPages()) {
					row.add(page.title() + ": " + page.fields().stream()
							.map(field -> field.getFeature() != null ? field.getFeature().getName()
									: field.getPath().toString())
							.collect(Collectors.joining(", ")));
				}
				lines.add(String.join(" | ", row));
			} finally {
				form.dispose();
			}
		}

		// The business keys that forms show as taken: of each book, and of a new one given each ISBN in turn.
		lines.add("# Keys");
		EStructuralFeature isbnFeature = Library.LIBRARY_BOOKS.getEReferenceType().getEStructuralFeature("isbn");
		Set<Object> isbns = new LinkedHashSet<>();
		for (EObject book : objects(root, Library.LIBRARY_BOOKS)) {
			isbns.add(book.eGet(isbnFeature));
			ObjectForm form = ObjectForm.of(book, document.getEditingDomain(), initialization, adapterFactory);
			try {
				for (Field field : form.getFields()) {
					String problem = form.getProblem(field); // without validation's, so only a key's
					if (problem != null) {
						lines.add(String.join(" | ", label(adapterFactory, book), field.getFeature().getName(), problem));
					}
				}
			} finally {
				form.dispose();
			}
		}
		for (Object isbn : isbns) {
			EObject made = EcoreUtil.create(Library.LIBRARY_BOOKS.getEReferenceType());
			Behavior.of(made).initialize(made, root);
			InitializationForm form = new InitializationForm(made, root, initialization.getPages(made, adapterFactory),
					adapterFactory);
			form.setKeyPolicies(VernacularCommands.keyPoliciesOf(document.getEditingDomain()), root, Library.LIBRARY_BOOKS,
					root);
			Field field = form.getPages().stream().flatMap(page -> page.fields().stream())
					.filter(each -> each.getFeature() == isbnFeature).findFirst().orElseThrow();
			field.setValue(isbn);
			KeyProblem key = form.getKeyProblem(field);
			lines.add(String.join(" | ", "new Book with ISBN '" + (isbn == null ? "" : isbn) + "'",
					key == null ? "-" : key.message(), form.isComplete() ? "can be added" : form.getProblem()));
		}

		lines.add("# Problems");
		ProblemList problems = new ProblemList(document.getValidation().getTracker());
		try {
			List<Problem> sorted = new ArrayList<>(problems.getProblems());
			sorted.sort(Comparator.<Problem>comparingInt(problem -> objects.indexOf(problem.object()))
					.thenComparing(problem -> problem.feature() == null ? "" : problem.feature().getName())
					.thenComparing(Problem::message));
			for (Problem problem : sorted) {
				lines.add(String.join(" | ", SEVERITIES.get(problem.severity()), label(adapterFactory, problem.object()),
						problem.feature() == null ? "-" : problem.feature().getName(), problem.message()));
				// Each fix it offers, and what the feature is after it: made, and undone.
				for (Fix fix : problem.fixes()) {
					Object before = problem.object().eGet(problem.feature());
					FixCommands.execute(document.getEditingDomain(), fix);
					lines.add("- " + fix.getLabel() + " | " + problem.feature().getName() + " = "
							+ problem.object().eGet(problem.feature()) + " | "
							+ (LANGUAGE.isEmpty() ? "Undo " : "R\u00fcckg\u00e4ngig: ") // the menu's word is Eclipse's, and its language pack's
									+ document.getEditingDomain().getCommandStack().getUndoCommand().getLabel());
					document.getEditingDomain().getCommandStack().undo();
					lines.add("- undone | " + problem.feature().getName() + " = "
							+ problem.object().eGet(problem.feature()));
					assertEquals(before, problem.object().eGet(problem.feature()), fix.getLabel());
				}
			}
		} finally {
			problems.dispose();
		}
		lines.add("# Declared rules");
		lines.addAll(declaredRules(objects, adapterFactory));

		lines.add("# Find");
		for (FindQuery query : QUERIES) {
			FindResult result = document.getFinder().find(root, query, adapterFactory);
			lines.add(result.describe());
			for (FindMatch match : result.matches()) {
				lines.add("- " + label(adapterFactory, match.object()) + " | " + match.where());
			}
			if (result.problem() != null) {
				lines.add("! " + result.problem());
			}
		}

		lines.add("# Deletion");
		DeletionRules rules = DeletionRules.fromAnnotations();
		List<List<EObject>> selections = new ArrayList<>();
		for (EReference reference : List.of(Library.LIBRARY_WRITERS, Library.LIBRARY_BOOKS)) {
			for (Object object : (List<?>) root.eGet(reference)) {
				selections.add(List.of((EObject) object));
			}
		}
		selections.add(((List<?>) root.eGet(Library.LIBRARY_WRITERS)).stream().map(EObject.class::cast).toList());
		for (List<EObject> selection : selections) {
			DeletionPlan plan = DeletionPlan.create(selection, rules, document.getEditingDomain().getResourceSet());
			lines.add("- " + (plan.isAllowed() ? "allowed" : "refused") + " | "
					+ String.join(" ", plan.describe(object -> label(adapterFactory, (EObject) object))));
		}

		// What a drop or a paste does, through each core's own commands: whether it is allowed, how, and the
		// objects it leaves changed or added, each done and undone in turn.
		lines.add("# Drops and pastes");
		EditingDomain domain = document.getEditingDomain();
		List<EObject> writerList = objects(root, Library.LIBRARY_WRITERS);
		List<EObject> bookList = objects(root, Library.LIBRARY_BOOKS);
		EObject austen = writerList.get(0);
		EObject darwin = writerList.get(1);
		EObject emma = bookList.get(0);
		EObject persuasion = bookList.get(1);
		record Drop(EObject dragged, EObject target, int operation) {
		}
		for (Drop drop : List.of(new Drop(emma, darwin, DragAndDropFeedback.DROP_MOVE),
				new Drop(emma, root, DragAndDropFeedback.DROP_MOVE), new Drop(emma, root, DragAndDropFeedback.DROP_COPY),
				new Drop(austen, darwin, DragAndDropFeedback.DROP_MOVE))) {
			Command command = DragAndDropCommand.create(domain, drop.target(), 0.5f,
					DragAndDropFeedback.DROP_MOVE | DragAndDropFeedback.DROP_COPY | DragAndDropFeedback.DROP_LINK,
					drop.operation(), List.of(drop.dragged()));
			String description = "- drop " + label(adapterFactory, drop.dragged()) + " on "
					+ label(adapterFactory, drop.target()) + ", " + operationName(drop.operation());
			int operation = command.canExecute() && command instanceof DragAndDropFeedback feedback
					? feedback.getOperation() : DragAndDropFeedback.DROP_NONE;
			if (operation == DragAndDropFeedback.DROP_NONE) {
				lines.add(description + " | refused");
				command.dispose();
				continue;
			}
			domain.getCommandStack().execute(command);
			lines.add(description + " | " + operationName(operation) + " | "
					+ changed(adapterFactory, command.getAffectedObjects()));
			domain.getCommandStack().undo();
		}
		Command copy = CopyToClipboardCommand.create(domain, List.of(persuasion));
		if (!copy.canExecute()) {
			throw new IllegalStateException("Copy can't copy " + label(adapterFactory, persuasion));
		}
		copy.execute();
		for (EObject target : List.of(root, emma)) {
			String description = "- paste " + label(adapterFactory, persuasion) + " into " + label(adapterFactory, target);
			Command paste = PasteFromClipboardCommand.create(domain, target, null);
			if (!paste.canExecute()) {
				lines.add(description + " | refused");
				paste.dispose();
				continue;
			}
			domain.getCommandStack().execute(paste);
			lines.add(description + " | pasted | " + changed(adapterFactory, paste.getResult()));
			domain.getCommandStack().undo();
		}
		domain.setClipboard(null);

		// What the dialog for a duplicate key shows, and what combining the books that share one gives: the last is
		// the one kept, as if it alone were committed, and takes what only the others have.
		lines.add("# Combining");
		EStructuralFeature pages = Library.LIBRARY_BOOKS.getEReferenceType().getEStructuralFeature("pages");
		for (EDocumentDuplicateKey duplicate : new EDocumentKeyCheck(VernacularCommands.keyPoliciesOf(domain))
				.check(List.of(root))) {
			int last = duplicate.elements().size() - 1;
			EObject kept = duplicate.elements().get(last);
			List<EObject> mine = List.copyOf(duplicate.elements().subList(0, last));
			EDocumentKeyConflict conflict = new EDocumentKeyConflict(duplicate.policy().reference(), duplicate.owner(),
					duplicate.policy().keys(), duplicate.values(), mine, List.of(kept),
					duplicate.policy().onDuplicate() == OnDuplicate.REJECT);
			KeyConflictChoices choices = new KeyConflictChoices(List.of(conflict), document.getDisplayName(),
					object -> label(adapterFactory, (EObject) object), document.getValueEditors(),
					asked -> duplicate.getDifferences(kept, mine).stream().map(each -> new EDocumentKeyConflict.Difference(
							each.feature(), each.key(), each.elements(), each.readOnly())).toList());
			KeyConflictChoices.Row row = choices.getRows().get(0);
			lines.add(String.join(" | ", row.key(), row.in(), row.mine(), row.theirs()));
			row.features().forEach(
					each -> lines.add(String.join(" | ", "- differs", each.name(), each.mine(), each.theirs())));
			choices.getValues(row).forEach(each -> lines.add(
					String.join(" | ", each.readOnly() ? "- lost" : "- choose", each.name(), each.mine(), each.theirs())));
			for (EObject source : choices.getSources(row)) {
				domain.getCommandStack().execute(new ChangeCommand(root) {
					@Override
					protected void doExecute() {
						duplicate.combine(kept, mine, difference -> source, List.of(root));
					}
				});
				lines.add("- take " + choices.getWhose(row, source) + " | " + changed(adapterFactory, List.of(kept)) + " | "
						+ kept.eGet(pages) + " pages | " + objects(root, Library.LIBRARY_BOOKS).size() + " books");
				domain.getCommandStack().undo();
			}
		}

		lines.add("# Export: Books as CSV");
		Path csv = folder.resolve("books.csv");
		BooksCsv.EXPORTER.write(document, URI.createFileURI(csv.toString()));
		lines.addAll(Files.readString(csv, StandardCharsets.UTF_8).lines().toList());

		for (DiagramDefinition diagram : document.getDiagrams().getDiagrams(root.eClass())) {
			lines.add("# Diagram: " + diagram.name() + " (" + lower(diagram.layout()) + ")");
			DiagramContent content = diagram.content(root);
			for (DiagramContent.Node node : content.nodes()) {
				String inside = node.parent() == null ? "" : " in " + label(adapterFactory, node.parent());
				lines.add("- " + label(adapterFactory, node.object()) + inside + " | " + styleText(node.style()));
			}
			for (DiagramContent.Edge edge : content.edges()) {
				lines.add("- " + label(adapterFactory, edge.source()) + " -" + edge.definition().reference().getName()
						+ "-> " + label(adapterFactory, edge.target()) + " | " + styleText(edge.style()));
			}
		}
		return String.join("\n", lines) + "\n";
	}

	private static void tree(TreeItem[] items, int depth, List<String> lines) {
		for (TreeItem item : items) {
			lines.add("  ".repeat(depth) + "- " + item.getText());
			tree(item.getItems(), depth + 1, lines);
		}
	}

	private static List<EObject> objects(EObject owner, EReference reference) {
		return ((List<?>) owner.eGet(reference)).stream().map(EObject.class::cast).toList();
	}

	private static String operationName(int operation) {
		return switch (operation) {
			case DragAndDropFeedback.DROP_MOVE -> "move";
			case DragAndDropFeedback.DROP_COPY -> "copy";
			case DragAndDropFeedback.DROP_LINK -> "link";
			default -> "none";
		};
	}

	/** The objects a command changed or added, with each book's ISBN. */
	private static String changed(AdapterFactory adapterFactory, java.util.Collection<?> objects) {
		return objects.stream().filter(EObject.class::isInstance).map(EObject.class::cast)
				.map(object -> object.eClass() == Library.BOOK
						? label(adapterFactory, object) + " (isbn " + isbn(object) + ")"
						: label(adapterFactory, object))
				.collect(Collectors.joining(", "));
	}

	private static String isbn(EObject book) {
		Object isbn = book.eGet(Library.BOOK.getEStructuralFeature("isbn"));
		return isbn == null || isbn.toString().isEmpty() ? "-" : isbn.toString();
	}

	private static String label(AdapterFactory adapterFactory, EObject object) {
		IItemLabelProvider labels = (IItemLabelProvider) adapterFactory.adapt(object, IItemLabelProvider.class);
		return nonNull(labels.getText(object));
	}

	/** The last segment of an image's address: the desktop's are bundle URIs, the browser's its own. */
	private static String imageName(Object image) {
		String text = String.valueOf(image);
		return text.substring(text.lastIndexOf('/') + 1);
	}

	private static String sorted(String header, int click) {
		return header + (click == 0 ? " up | " : " down | ");
	}

	/** The labels of nodes and of everything below them, top to bottom, sorted as the tree is. */
	private static void labels(ModelTreeTable tree, ITreeContentProvider content, Object[] nodes, List<String> labels) {
		tree.getViewer().getComparator().sort(tree.getViewer(), nodes);
		for (Object node : nodes) {
			labels.add(nonNull(tree.getText(tree.getColumns().get(0), node)));
			labels(tree, content, content.getChildren(node), labels);
		}
	}

	/** A style's values in a fixed order, with - for what is unset, as the TypeScript report writes them. */
	private static String styleText(Style style) {
		return Stream.of(lower(style.shape()), style.width(), style.height(), style.foreground(), style.background(),
				style.darkForeground(), style.darkBackground(), lower(style.lineStyle()), style.lineWidth(), lower(style.arrow()))
				.map(value -> value == null ? "-" : String.valueOf(value)).collect(Collectors.joining(" "));
	}

	private static String lower(Enum<?> value) {
		return value == null ? null : value.name().toLowerCase(Locale.ROOT);
	}

	private static String nonNull(String text) {
		return text == null ? "" : text;
	}
}
