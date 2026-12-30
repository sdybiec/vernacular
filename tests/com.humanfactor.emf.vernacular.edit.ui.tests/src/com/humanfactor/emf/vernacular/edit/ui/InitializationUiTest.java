/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.IEditingDomainItemProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.wizard.IWizard;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.init.Creation;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.FieldLayout;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Section;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.Initializer;
import com.humanfactor.emf.vernacular.edit.ui.InitializationWizard.FieldsPage;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class InitializationUiTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private VernacularEditingDomain domain;
	private Initialization initialization;
	private Shell shell;
	private EObject library;
	private EObject herbert;
	private FeatureGroup books;

	/** Fills in the form as told, instead of opening a wizard. */
	private final class FillingAction extends InitializingCreateChildAction {
		final List<InitializationForm> forms = new ArrayList<>();
		String title;

		FillingAction(Object descriptor) {
			super(domain, new StructuredSelection(books), descriptor, initialization);
		}

		@Override
		protected boolean initialize(InitializationForm form) {
			forms.add(form);
			if (title == null) {
				form.getPages().get(0).fields().get(0).setText("Draft");
				return false;
			}
			form.getPages().get(0).fields().get(0).setText(title);
			return form.isComplete();
		}
	}

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), DeletionRules.clearAll());
		initialization = Initialization.empty().wizard(m.book, "Book: title, pages | Author: author");
		shell = new Shell(Display.getCurrent());
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		m.writers(library).add(herbert);
		ITreeItemContentProvider tree = (ITreeItemContentProvider) factory.adapt(library,
				ITreeItemContentProvider.class);
		books = (FeatureGroup) List.copyOf(tree.getChildren(library)).get(1);
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	private CommandParameter descriptor(org.eclipse.emf.ecore.EClass eClass) {
		IEditingDomainItemProvider provider = (IEditingDomainItemProvider) factory.adapt(books,
				IEditingDomainItemProvider.class);
		return provider.getNewChildDescriptors(books, domain, null).stream().map(CommandParameter.class::cast)
				.filter(p -> ((EObject) p.getValue()).eClass() == eClass).findFirst().orElseThrow();
	}

	// --- the action

	@Test
	void cancelCreatesNothing() {
		FillingAction action = new FillingAction(descriptor(m.book));
		action.run();
		assertEquals(1, action.forms.size());
		assertTrue(m.books(library).isEmpty());
		assertNull(action.getChild().eGet(m.bookTitle), "the draft is put back");
	}

	@Test
	void finishCreatesTheFilledInObjectAsOneCommand() {
		FillingAction action = new FillingAction(descriptor(m.book));
		action.title = "Dune";
		action.run();
		assertEquals(1, m.books(library).size());
		EObject book = m.books(library).get(0);
		assertEquals("Dune", book.eGet(m.bookTitle));
		domain.getCommandStack().undo();
		assertTrue(m.books(library).isEmpty());
		domain.getCommandStack().redo();
		assertEquals("Dune", m.books(library).get(0).eGet(m.bookTitle));
		assertSame(library, ((org.eclipse.emf.ecore.EObject) book).eContainer());
	}

	@Test
	void anInitializerPreparesTheObjectAndCreatesRelatedOnes() {
		List<String> prepared = new ArrayList<>();
		initialization.initializer(m.book, new Initializer() {
			@Override
			public void prepare(Creation creation) {
				creation.object().eSet(m.bookIsbn, "000");
			}

			@Override
			public List<Problem> check(Creation creation) {
				prepared.add((String) creation.object().eGet(m.bookIsbn));
				return List.of();
			}

			@Override
			public Command relate(Creation creation) {
				EObject writer = m.newWriter("Anonymous");
				CompoundCommand related = new CompoundCommand();
				related.append(AddCommand.create(domain, library, m.libraryWriters, writer));
				related.append(SetCommand.create(domain, creation.object(), m.bookAuthor, writer));
				return related;
			}
		});
		FillingAction action = new FillingAction(descriptor(m.book));
		action.title = "Beowulf";
		action.run();
		assertEquals("000", prepared.get(0), "prepared before the user fills it in");
		EObject book = m.books(library).get(0);
		assertEquals("Anonymous", ((EObject) book.eGet(m.bookAuthor)).eGet(m.writerName));
		assertEquals(2, m.writers(library).size());
		domain.getCommandStack().undo();
		assertTrue(m.books(library).isEmpty());
		assertEquals(1, m.writers(library).size(), "one undo reverses the related changes too");
	}

	@Test
	void categoriesGivePagesToClassesWithoutTheirOwn() {
		initialization = Initialization.empty();
		EAnnotation category = EcoreFactory.eINSTANCE.createEAnnotation();
		category.setSource(ModelAnnotations.SOURCE);
		category.getDetails().put(ModelAnnotations.CATEGORY, "Print");
		m.bookPages.getEAnnotations().add(category);
		try {
			FillingAction action = new FillingAction(descriptor(m.book));
			action.title = "Dune";
			action.run();
			assertEquals(List.of("Book", "Print"),
					action.forms.get(0).getPages().stream().map(page -> page.title()).toList());
			assertEquals("Dune", m.books(library).get(0).eGet(m.bookTitle));
		} finally {
			m.bookPages.getEAnnotations().remove(category);
		}
	}

	@Test
	void classesWithoutPagesAreCreatedAsUsual() {
		initialization = Initialization.empty();
		FillingAction action = new FillingAction(descriptor(m.novel));
		action.run();
		assertTrue(action.forms.isEmpty());
		assertEquals(1, m.books(library).size());
	}

	@Test
	void subclassesUseInheritedPages() {
		FillingAction action = new FillingAction(descriptor(m.novel));
		action.title = "Emma";
		action.run();
		assertEquals(1, action.forms.size());
		assertEquals("Emma", m.books(library).get(0).eGet(m.bookTitle));
	}

	// --- the wizard

	@Test
	void wizardEnablesFinishOnceRequiredFieldsAreValid() {
		EObject book = (EObject) descriptor(m.book).getValue();
		InitializationForm form = new InitializationForm(book, books,
				initialization.getPages(m.book), factory);
		InitializationWizard wizard = new InitializationWizard(form, "New Book");
		WizardDialog dialog = new WizardDialog(shell, wizard);
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			FieldsPage first = (FieldsPage) wizard.getPages()[0];
			Field titleField = form.getPages().get(0).fields().get(0);
			Field pagesField = form.getPages().get(0).fields().get(1);
			assertFalse(wizard.canFinish(), "the title is required");
			assertNull(first.getErrorMessage(), "no error before the user types");

			assertNull(first.getValueField(titleField).getProblem(), "no marker before the user types");
			((Text) first.getControl(pagesField)).setText("many");
			assertEquals("Pages must be a whole number.", first.getErrorMessage());
			assertEquals("Pages must be a whole number.", first.getValueField(pagesField).getProblem(),
					"marked beside the field");
			assertEquals("Title is required.", first.getValueField(titleField).getProblem(),
					"a missing value is marked once the user has typed");
			((Text) first.getControl(pagesField)).setText("412");
			assertNull(first.getValueField(pagesField).getProblem());
			((Text) first.getControl(titleField)).setText("Dune");
			assertNull(first.getErrorMessage());
			assertNull(first.getValueField(titleField).getProblem());
			assertTrue(wizard.canFinish());
			assertEquals("Dune", book.eGet(m.bookTitle));

			FieldsPage second = (FieldsPage) wizard.getPages()[1];
			dialog.showPage(second);
			Field authorField = form.getPages().get(1).fields().get(0);
			Combo author = (Combo) second.getControl(authorField);
			assertNotNull(author);
			assertEquals(List.of("", "Frank Herbert"), List.of(author.getItems()));
			author.select(1);
			author.notifyListeners(org.eclipse.swt.SWT.Selection, new org.eclipse.swt.widgets.Event());
			assertSame(herbert, book.eGet(m.bookAuthor));
		} finally {
			assertTrue(wizard.performCancel());
			dialog.close();
		}
		assertNull(book.eGet(m.bookTitle), "cancel puts back the draft's values");
		assertNull(book.eGet(m.bookAuthor));
	}

	/** What the wizard of a new book shows once its title is one another book has, for a key setting. */
	private void withTakenTitle(String onDuplicate, boolean beside,
			java.util.function.BiConsumer<InitializationWizard, FieldsPage> check) {
		m.books(library).add(m.newBook("Dune"));
		EAnnotation keys = EcoreFactory.eINSTANCE.createEAnnotation();
		keys.setSource(com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies.ANNOTATION);
		keys.getDetails().put("key", "title");
		keys.getDetails().put("key.onDuplicate", onDuplicate);
		m.libraryBooks.getEAnnotations().add(keys);
		List<InitializationForm> opened = new ArrayList<>();
		java.util.function.Predicate<InitializationForm> fill = form -> {
			opened.add(form);
			InitializationWizard wizard = new InitializationWizard(form, "New Book");
			WizardDialog dialog = new WizardDialog(shell, wizard);
			dialog.setBlockOnOpen(false);
			dialog.open();
			try {
				FieldsPage page = (FieldsPage) wizard.getPages()[0];
				Field title = form.getPages().get(0).fields().get(0);
				((Text) page.getControl(title)).setText("Dune");
				assertEquals("Title 'Dune' is already used by another Book.", page.getValueField(title).getProblem());
				check.accept(wizard, page);
				((Text) page.getControl(title)).setText("Emma");
				assertNull(page.getValueField(title).getProblem());
				assertNull(page.getErrorMessage());
				assertNull(page.getMessage());
				assertTrue(wizard.canFinish());
			} finally {
				dialog.close();
			}
			return false;
		};
		try {
			if (beside) {
				new InitializingCreateSiblingAction(domain, new StructuredSelection(m.books(library).get(0)),
						new CommandParameter(null, m.libraryBooks, m.newBook(null)), initialization) {
					@Override
					protected boolean initialize(InitializationForm form) {
						return fill.test(form);
					}
				}.run();
			} else {
				new InitializingCreateChildAction(domain, new StructuredSelection(books), descriptor(m.book),
						initialization) {
					@Override
					protected boolean initialize(InitializationForm form) {
						return fill.test(form);
					}
				}.run();
			}
			assertEquals(1, opened.size());
		} finally {
			m.libraryBooks.getEAnnotations().remove(keys);
		}
	}

	@Test
	void aTakenKeyIsAWarningAndTheObjectCanBeCreated() {
		for (boolean beside : new boolean[] { false, true }) {
			withTakenTitle("conflict", beside, (wizard, page) -> {
				assertEquals("Title 'Dune' is already used by another Book.", page.getMessage());
				assertEquals(org.eclipse.jface.dialogs.IMessageProvider.WARNING, page.getMessageType());
				assertNull(page.getErrorMessage());
				assertTrue(wizard.canFinish());
			});
			m.books(library).clear();
		}
	}

	@Test
	void aRejectedKeyKeepsFinishDisabled() {
		withTakenTitle("reject", false, (wizard, page) -> {
			assertEquals("Title 'Dune' is already used by another Book.", page.getErrorMessage());
			assertFalse(wizard.canFinish());
		});
	}

	@Test
	void wizardLaysOutSectionsAndFollowsConditions() {
		Page details = new Page("Details", List.of(new Section("Author", 2,
				List.of(FieldLayout.of(m.bookAuthor),
						FieldLayout.of(ModelPath.parse(m.book, "author.name")).withLabel("Writes as")
								.shownWhen(Condition.parse(m.book, "author")),
						FieldLayout.of(m.bookIsbn).enabledWhen(Condition.parse(m.book, "author"))),
				null)), null);
		Page extras = new Page("Extras", List.of(m.bookPages));
		Page last = new Page("Last", List.of(Section.of(List.of(m.bookTitle))), Condition.parse(m.book, "isbn"));
		initialization = Initialization.empty().wizard(m.book, List.of(details, last, extras));
		EObject book = (EObject) descriptor(m.book).getValue();
		InitializationForm form = new InitializationForm(book, books, initialization.getPages(m.book), factory);
		InitializationWizard wizard = new InitializationWizard(form, "New Book");
		WizardDialog dialog = new WizardDialog(shell, wizard);
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			FieldsPage first = (FieldsPage) wizard.getPages()[0];
			Field authorField = form.getPages().get(0).fields().get(0);
			Field writesAs = form.getPages().get(0).fields().get(1);
			Field isbnField = form.getPages().get(0).fields().get(2);
			Combo author = (Combo) first.getControl(authorField);
			assertTrue(author.getParent() instanceof Group group && "Author".equals(group.getText()),
					"a titled section is a group");
			assertEquals(4, ((GridLayout) author.getParent().getLayout()).numColumns, "two columns of fields");
			Text name = (Text) first.getControl(writesAs);
			assertFalse(name.getVisible(), "shown once an author is chosen");
			assertFalse(first.getControl(isbnField).getEnabled(), "enabled once an author is chosen");
			assertSame(wizard.getPages()[2], wizard.getNextPage(first), "the last page is skipped without an ISBN");
			assertTrue(wizard.canFinish());

			author.select(1);
			author.notifyListeners(org.eclipse.swt.SWT.Selection, new org.eclipse.swt.widgets.Event());
			assertTrue(name.getVisible());
			assertEquals("Frank Herbert", name.getText());
			assertTrue(first.getControl(isbnField).getEnabled());

			((Text) first.getControl(isbnField)).setText("978-0441013593");
			assertSame(wizard.getPages()[1], wizard.getNextPage(first));
			assertFalse(wizard.canFinish(), "the page shown now needs a title");
		} finally {
			assertTrue(wizard.performCancel());
			dialog.close();
		}
	}

	/** A page the user must agree on, replacing a form's page. */
	private static final class AgreementPage extends WizardPage {

		AgreementPage() {
			super("Agreement");
			setPageComplete(false);
		}

		@Override
		public void createControl(Composite parent) {
			setControl(new Composite(parent, SWT.NONE));
		}
	}

	@Test
	void aReplacementPageTakesThePlaceOfOneByItsTitle() {
		initialization = Initialization.empty().wizard(m.book, "Book: title | Details: pages");
		List<FormPage> given = new ArrayList<>();
		WizardReplacements.of(initialization).page(m.book, "Details", (form, page) -> {
			given.add(page);
			return new AgreementPage();
		});
		EObject novel = (EObject) descriptor(m.novel).getValue();
		InitializationForm form = new InitializationForm(novel, books, initialization.getPages(m.novel), factory);
		IWizard wizard = WizardReplacements.of(initialization).createWizard(form, "New Novel");
		WizardDialog dialog = new WizardDialog(shell, wizard);
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			assertTrue(wizard.getPages()[0] instanceof FieldsPage);
			AgreementPage agreement = (AgreementPage) wizard.getPages()[1];
			assertEquals(List.of("Details"), given.stream().map(FormPage::title).toList(),
					"a novel uses the replacement its superclass registered");
			form.getPages().get(0).fields().get(0).setText("Dune");
			assertFalse(wizard.canFinish(), "the replacement page isn't complete yet");
			agreement.setPageComplete(true);
			assertTrue(wizard.canFinish());
		} finally {
			assertTrue(wizard.performCancel());
			dialog.close();
		}
		assertNull(novel.eGet(m.bookTitle));
	}

	@Test
	void aReplacementWizardOpensEvenForAClassWithoutPages() {
		initialization = Initialization.empty();
		List<IWizard> made = new ArrayList<>();
		WizardReplacements.of(initialization).wizard(m.book, (form, title) -> {
			Wizard wizard = new Wizard() {
				@Override
				public boolean performFinish() {
					form.getObject().eSet(m.bookTitle, "Dune");
					return true;
				}
			};
			wizard.setWindowTitle(title);
			made.add(wizard);
			return wizard;
		});
		InitializingCreateChildAction action = new InitializingCreateChildAction(domain,
				new StructuredSelection(books), descriptor(m.novel), initialization) {
			@Override
			protected boolean initialize(InitializationForm form) {
				assertTrue(form.getPages().isEmpty());
				return WizardReplacements.of(initialization).createWizard(form, "New Novel").performFinish();
			}
		};
		action.run();
		assertEquals(1, made.size());
		assertEquals("New Novel", made.get(0).getWindowTitle());
		assertEquals("Dune", m.books(library).get(0).eGet(m.bookTitle));
	}

	@Test
	void wizardsFormsTablesAndPropertiesUseTheDomainsEditors() {
		ValueEditors editors = ValueEditors.fromAnnotations();
		domain.getCommands().setValueEditors(editors);
		FillingAction action = new FillingAction(descriptor(m.book));
		action.run();
		assertSame(editors, action.forms.get(0).getValueEditors());

		var columns = com.humanfactor.emf.vernacular.edit.ui.table.TableColumns.empty().getColumns(m.book);
		assertSame(editors, new com.humanfactor.emf.vernacular.edit.ui.table.ModelTable(shell, domain, factory, columns)
				.getValueEditors());
		assertSame(editors, new com.humanfactor.emf.vernacular.edit.ui.table.ModelGrid(shell, domain, factory, columns)
				.getValueEditors());
		assertSame(editors, new com.humanfactor.emf.vernacular.edit.ui.table.ModelTreeTable(shell, domain, factory,
				columns).getValueEditors());
		assertSame(editors, new com.humanfactor.emf.vernacular.edit.ui.properties.ModelPropertySheetPage(domain)
				.getPropertySourceProvider().getEditors());
		var form = com.humanfactor.emf.vernacular.edit.init.ObjectForm.of(herbert, domain, initialization, factory);
		assertSame(editors, form.getValueEditors());
		form.dispose();
	}
}
