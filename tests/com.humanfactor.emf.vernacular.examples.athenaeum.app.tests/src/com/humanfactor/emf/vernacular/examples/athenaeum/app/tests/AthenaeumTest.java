/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.eclipse.core.runtime.ILog;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.report.ProblemReports;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.Library;
import com.humanfactor.emf.vernacular.examples.athenaeum.app.Athenaeum;
import com.humanfactor.emf.vernacular.examples.athenaeum.app.AthenaeumApplication;
import com.humanfactor.emf.vernacular.examples.athenaeum.app.AthenaeumNavigator;
import com.humanfactor.emf.vernacular.examples.athenaeum.app.AthenaeumPerspective;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationFactory;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.edit.FixCommands;
import com.humanfactor.emf.vernacular.validation.fix.Fix;

/** Athenaeum, the application, with the small library that is kept with its model. */
class AthenaeumTest {

	private static final Path SMALL = Path.of(System.getProperty("vernacular.root"),
			"examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/data/small.athenaeum");

	private final ModelDocument document = Athenaeum.getDocument();
	private EditingDomain domain;
	private Library library;

	@TempDir
	Path folder;

	@BeforeEach
	void open() throws Exception {
		Path file = Files.copy(SMALL, folder.resolve("small.athenaeum"));
		assertEquals(Diagnostic.OK, document.open(URI.createFileURI(file.toString())).getSeverity());
		domain = document.getEditingDomain();
		library = (Library) document.getRoot();
	}

	@AfterEach
	void close() {
		page().closeAllEditors(false);
		document.close(); // leaving nothing unsaved, so exiting asks nothing
	}

	private static IWorkbenchPage page() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	private static void settle() {
		while (Display.getCurrent().readAndDispatch()) {
			// Keep going.
		}
	}

	private static AthenaeumNavigator navigator() {
		return (AthenaeumNavigator) page().findView(AthenaeumNavigator.ID);
	}

	private void run(Command command) {
		assertTrue(command.canExecute());
		domain.getCommandStack().execute(command);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		run(SetCommand.create(domain, object, feature, value));
	}

	private List<String> actions(EObject object) {
		return document.getInteraction().getActions(List.of(object)).stream()
				.filter(each -> each.whyDisabled(List.of(object)) == null).map(ObjectAction::getLabel).toList();
	}

	private void act(String label, EObject object) {
		ObjectAction action = document.getInteraction().getActions(List.of(object)).stream()
				.filter(each -> each.getLabel().equals(label)).findFirst().orElseThrow();
		run(action.createCommand(domain, List.of(object)));
	}

	private <T extends EObject> T created(EClass eClass, EObject owner, Class<T> type) {
		T created = type.cast(eClass.getEPackage().getEFactoryInstance().create(eClass));
		Behavior.of(owner).initialize(created, owner);
		return created;
	}

	private List<?> children(Object object) {
		return List.copyOf(((org.eclipse.emf.edit.provider.ITreeItemContentProvider) ((org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain) domain).getAdapterFactory().adapt(object,
				org.eclipse.emf.edit.provider.ITreeItemContentProvider.class)).getChildren(object));
	}

	private Loan openLoan() {
		return library.getBranches().stream().flatMap(each -> each.getLoans().stream()).filter(each -> each.getReturned() == null)
				.findFirst().orElseThrow();
	}

	@Test
	void hasATabForEachContext() {
		assertEquals("small.athenaeum - " + AthenaeumApplication.NAME, page().getWorkbenchWindow().getShell().getText());
		assertEquals(AthenaeumPerspective.ID, page().getPerspective().getId());
		AthenaeumNavigator navigator = navigator();
		assertEquals(List.of("Catalog", "People", "Circulation"), navigator.getTabs().stream().map(Tab::title).toList());
		List<String> groups = new ArrayList<>();
		for (Tab tab : navigator.getTabs()) {
			navigator.showTab(tab);
			settle();
			Arrays.stream(navigator.getViewer().getTree().getItems()).map(TreeItem::getText).forEach(groups::add);
		}
		assertEquals(List.of("Books", "Recordings", "Writers", "Reading lists", "Borrowers", "Employees", "Central",
				"Harborside", "Northgate"), groups, "in the order of the tabs' lists; the only list of a tab needs no group");
		assertEquals(List.of("Hide Returned Loans"),
				navigator.getFilterActions().stream().map(org.eclipse.jface.action.IAction::getText).toList());
	}

	@Test
	void itsModelFilesHaveNothingWrong() {
		for (EPackage each : List.of(AthenaeumPackage.eINSTANCE, CatalogPackage.eINSTANCE, PeoplePackage.eINSTANCE,
				CirculationPackage.eINSTANCE)) {
			assertEquals(List.of(), FileSettings.of(each).getWarnings(), each.getName());
		}
	}

	@Test
	void aReadingListHasNoChildren() {
		ReadingList list = library.getReadingLists().get(0);
		assertFalse(list.getBooks().isEmpty());
		assertEquals(List.of(), children(list), "it only refers to its works");
		assertTrue(domain.getNewChildDescriptors(list, null).stream().noneMatch(CommandParameter.class::isInstance),
				() -> domain.getNewChildDescriptors(list, null).toString());
		Book added = library.getBooks().stream().filter(each -> !list.getBooks().contains(each)).findFirst().orElseThrow();
		int before = list.getItems().size();
		run(DragAndDropCommand.create(domain, list, 0.5f, DragAndDropFeedback.DROP_LINK | DragAndDropFeedback.DROP_MOVE,
				DragAndDropFeedback.DROP_MOVE, List.of(added)));
		assertEquals(before + 1, list.getItems().size());
		assertEquals(library, added.eContainer(), "still the library's");
	}

	@Test
	void lendsRenewsAndReturns() {
		Branch branch = library.getBranches().get(0);
		Loan loan = created(CirculationPackage.Literals.LOAN, branch, Loan.class);
		assertEquals(LocalDate.now(), loan.getBorrowed());
		assertEquals(LocalDate.now().plusDays(Athenaeum.LOAN_DAYS), loan.getDue());
		List<Copy> copies = library.getBranches().stream().flatMap(each -> each.getCopies().stream()).toList();
		List<?> inWizard = List.copyOf(Behavior.of(loan).getChoices(loan, CirculationPackage.Literals.LOAN__COPY, copies));
		run(AddCommand.create(domain, branch, CirculationPackage.Literals.BRANCH__LOANS, loan));
		List<?> offered = List.copyOf(Behavior.of(loan).getChoices(loan, CirculationPackage.Literals.LOAN__COPY, copies));
		assertFalse(offered.isEmpty());
		assertTrue(branch.getCopies().containsAll(offered), "only the branch's own copies");
		assertEquals(offered, inWizard, "before the loan is in the branch too");
		Copy copy = (Copy) offered.get(0);
		assertFalse(copy.isOnLoan());
		assertFalse(copy.getWork().isReferenceOnly());
		set(loan, CirculationPackage.Literals.LOAN__COPY, copy);
		assertTrue(copy.isOnLoan());

		set(loan, CirculationPackage.Literals.LOAN__DUE, LocalDate.now().minusDays(1));
		assertTrue(loan.isOverdue());
		assertEquals(List.of("Renew", "Return"), actions(loan));
		act("Renew", loan);
		assertFalse(loan.isOverdue());
		act("Return", loan);
		assertEquals(LocalDate.now(), loan.getReturned());
		assertFalse(copy.isOnLoan());
		assertEquals(List.of(), actions(loan));
	}

	@Test
	void somebodyBlockedCannotBorrow() {
		Borrower borrower = openLoan().getBorrower();
		Loan loan = created(CirculationPackage.Literals.LOAN, library.getBranches().get(0), Loan.class);
		EStructuralFeature feature = CirculationPackage.Literals.LOAN__BORROWER;
		assertTrue(Athenaeum.createBehavior().getChoices(loan, feature, List.of(borrower)).contains(borrower));
		assertEquals(List.of("Block"), actions(borrower));
		act("Block", borrower);
		assertTrue(borrower.isBlocked());
		assertFalse(Athenaeum.createBehavior().getChoices(loan, feature, List.of(borrower)).contains(borrower));
		assertEquals(List.of("Unblock"), actions(borrower));
	}

	private ObjectForm form(EObject object) {
		return ObjectForm.of(object, domain, Initialization.fromAnnotations(),
				((AdapterFactoryEditingDomain) domain).getAdapterFactory());
	}

	/** Their texts are beside the model files, by the keys the packages name. */
	@Test
	void theRulesOfThePackagesSayWhatIsWrong() {
		Loan loan = openLoan();
		set(loan.getCopy().getWork(), CatalogPackage.Literals.WORK__REFERENCE_ONLY, true);
		set(loan.getBorrower(), PeoplePackage.Literals.BORROWER__BLOCKED, true);
		String label = ((IItemLabelProvider) document.getLabelAdapterFactory().adapt(loan, IItemLabelProvider.class)).getText(loan);
		assertEquals(List.of("This work stays in the library, so " + label + " can't be a loan.",
				"The borrower of " + label + " may not borrow for now."),
				RuleDiagnostic.collect(document.getValidation().getValidator().validate(loan)).stream()
						.map(RuleDiagnostic::getMessage).toList());
	}

	@Test
	void aLoanDueBeforeItWasBorrowedHasAFix() {
		Loan loan = openLoan();
		LocalDate borrowed = loan.getBorrowed();
		assertEquals(List.of(), problems(loan));
		set(loan, CirculationPackage.Literals.LOAN__DUE, borrowed.minusDays(1));
		RuleDiagnostic problem = problems(loan).get(0);
		assertEquals("The loan is due before it was borrowed.", problem.getMessage());
		assertEquals(List.of("Make It Due 21 Days After"), problem.getFixes().stream().map(Fix::getLabel).toList());
		assertTrue(FixCommands.execute(domain, problem.getFixes().get(0)));
		assertEquals(borrowed.plusDays(Athenaeum.LOAN_DAYS), loan.getDue());
		assertEquals(List.of(), problems(loan));
		domain.getCommandStack().undo();
		assertEquals(borrowed.minusDays(1), loan.getDue(), "one step");
	}

	private static List<RuleDiagnostic> problems(Loan loan) {
		return List.copyOf(RuleDiagnostic.collect(new VernacularValidator(Athenaeum.createRules()).validate(loan)));
	}

	@Test
	void aYearNobodyKnowsIsEmpty() {
		Writer various = library.getWriters().get(0);
		assertFalse(various.isSetBorn());
		Field born = form(various).getField(CatalogPackage.Literals.WRITER__BORN);
		assertEquals("", born.getText());
		assertNull(born.setText("1812"));
		assertEquals(1812, various.getBorn());
		assertNull(born.setText(""));
		assertFalse(various.isSetBorn(), "cleared, it is unknown again, not 0");
		Book book = library.getBooks().stream().filter(each -> !each.isSetYear()).findFirst().orElseThrow();
		assertEquals("", form(book).getField(CatalogPackage.Literals.WORK__YEAR).getText());
	}

	@Test
	void aReadingListShowsItsOneOrder() {
		ReadingList list = library.getReadingLists().get(0);
		Field items = form(list).getField(CatalogPackage.Literals.READING_LIST__ITEMS);
		assertTrue(items.isMixed());
		assertNull(form(list).getField(CatalogPackage.Literals.READING_LIST__BOOKS), "not once more by kind");
		List<Object> turned = new ArrayList<>(items.getValues());
		Collections.reverse(turned);
		EObject last = list.getItems().getValue(list.getItems().size() - 1) instanceof EObject each ? each : null;
		items.setValues(turned);
		assertSame(last, list.getItems().getValue(0));
		domain.getCommandStack().undo();
		assertSame(last, list.getItems().getValue(list.getItems().size() - 1));
	}

	@Test
	void showsAFormAndATableForEachClass() throws Exception {
		AthenaeumNavigator navigator = navigator();
		FormView form = (FormView) page().showView(FormView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
		page().activate(navigator);
		Branch branch = library.getBranches().get(0);
		for (EObject each : List.of(library.getBooks().get(0), library.getRecordings().get(0), library.getWriters().get(0),
				library.getReadingLists().get(0), library.getEmployees().get(0), library.getBorrowers().get(0), branch,
				branch.getCopies().get(0), branch.getLoans().get(0))) {
			navigator.selectReveal(new StructuredSelection(each));
			settle();
			assertEquals(each, ((org.eclipse.jface.viewers.IStructuredSelection) navigator.getViewer().getSelection()).getFirstElement(),
					() -> each.eClass().getName());
			assertNotNull(form.getForm(), () -> each.eClass().getName());
		}
	}

	/** What the window's status line shows, among its labels. */
	private static boolean says(Composite parent, String text) {
		return Arrays.stream(parent.getChildren())
				.anyMatch(child -> child instanceof CLabel label && text.equals(label.getText())
						|| child instanceof Composite composite && says(composite, text));
	}

	@Test
	void reportsAProblemWithoutAnybodysName() {
		Borrower borrower = library.getBorrowers().get(0);
		set(borrower, PeoplePackage.Literals.PERSON__LAST_NAME, "Zebediah");
		Shell window = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
		assertFalse(says(window, ProblemReports.NOTICE));
		ILog.of(getClass()).error("An error the test makes for Zebediah", new IllegalStateException("Expected by the test"));
		settle();
		assertTrue(says(window, ProblemReports.NOTICE), "the status line says so");

		ProblemReports reports = ModelWorkbenchAdvisor.getRunning().getProblemReports();
		String text = reports.createReport().toText();
		assertTrue(text.contains("An error the test makes for [Person.lastName]"), text);
		assertTrue(text.contains("Set Borrower.lastName"), text);
		assertFalse(text.contains("Zebediah"), text);

		Menu help = Arrays.stream(window.getMenuBar().getItems()).filter(item -> item.getText().equals("&Help"))
				.findFirst().orElseThrow().getMenu();
		help.notifyListeners(SWT.Show, new Event());
		Arrays.stream(help.getItems()).filter(item -> item.getText().startsWith("&Report a Problem")).findFirst()
				.orElseThrow().notifyListeners(SWT.Selection, new Event());
		settle();
		assertFalse(says(window, ProblemReports.NOTICE), "it has been looked at");
		Arrays.stream(Display.getCurrent().getShells()).filter(shell -> shell.getText().equals("Report a Problem"))
				.findFirst().orElseThrow().close();
	}
}
