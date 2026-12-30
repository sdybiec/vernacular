/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.action.CoolBarManager;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveDescriptor;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.application.ActionBarAdvisor;
import org.eclipse.ui.application.IActionBarConfigurer;
import org.eclipse.ui.application.IWorkbenchWindowConfigurer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.ui.ContentsView;
import com.humanfactor.emf.vernacular.app.ui.FindView;
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.Interaction.Answer;
import com.humanfactor.emf.vernacular.app.ui.ModelActionBarAdvisor;
import com.humanfactor.emf.vernacular.app.ui.OtherWindowActionBarAdvisor;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.ReferencesView;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ApplicationTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;
	private ModelWorkbenchAdvisor advisor;
	private DocumentActionsTest.Script script;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		advisor = new ModelWorkbenchAdvisor(document, "Librarian", "com.humanfactor.emf.vernacular.app.ui.tests.perspective",
				List.of("library"));
		script = new DocumentActionsTest.Script();
		advisor.getDocumentActions().setInteraction(script);
	}

	@AfterEach
	void tearDown() {
		advisor.postShutdown();
		itemProviders.dispose();
		document.close();
	}

	private void edit() {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, document.getRoot(), m.libraryName, "Changed"));
	}

	@Test
	void titlesNameTheModel() {
		assertEquals("Librarian", ModelWorkbenchAdvisor.title("Librarian", document));
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		assertEquals("city.library - Librarian", ModelWorkbenchAdvisor.title("Librarian", document));
		edit();
		assertEquals("*city.library - Librarian", ModelWorkbenchAdvisor.title("Librarian", document));
		document.save();
		assertEquals("city.library - Librarian", ModelWorkbenchAdvisor.title("Librarian", document));
		assertEquals("com.humanfactor.emf.vernacular.app.ui.tests.perspective", advisor.getInitialWindowPerspectiveId());
	}

	@Test
	void exitingAsksAboutUnsavedChanges() {
		assertTrue(advisor.preShutdown(), "nothing open");
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		document.save();
		edit();
		script.answers.add(Answer.CANCEL);
		assertFalse(advisor.preShutdown());
		assertTrue(document.isOpen());
		script.answers.add(Answer.DISCARD);
		assertTrue(advisor.preShutdown());
		assertFalse(document.isOpen(), "closed, so no part asks again");
	}

	@Test
	void thePerspectivePlacesTheNavigatorAndViews() {
		TestNavigator.document = document;
		TestNavigator.tabs = NavigatorTabs.empty();
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		IPerspectiveDescriptor original = page.getPerspective();
		IPerspectiveDescriptor perspective = PlatformUI.getWorkbench().getPerspectiveRegistry()
				.findPerspectiveWithId("com.humanfactor.emf.vernacular.app.ui.tests.perspective");
		page.setPerspective(perspective);
		try {
			assertNotNull(page.findView("com.humanfactor.emf.vernacular.app.ui.tests.navigator"));
			assertNotNull(page.findView("com.humanfactor.emf.vernacular.app.ui.tests.other"));
			assertTrue(page.isEditorAreaVisible());
			assertEquals(List.of("com.humanfactor.emf.vernacular.app.ui.tests.other", ContentsView.ID, ReferencesView.ID,
					FormView.ID, FindView.ID, IPageLayout.ID_PROP_SHEET), List.of(page.getShowViewShortcuts()));
		} finally {
			page.closePerspective(perspective, false, false);
			page.setPerspective(original);
		}
	}

	@Test
	void fillsTheMenusAndToolBar() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		MenuManager menuBar = new MenuManager();
		CoolBarManager coolBar = new CoolBarManager();
		List<IAction> registered = new ArrayList<>();
		IWorkbenchWindowConfigurer windowConfigurer = (IWorkbenchWindowConfigurer) Proxy.newProxyInstance(
				getClass().getClassLoader(), new Class<?>[] { IWorkbenchWindowConfigurer.class },
				(proxy, method, args) -> method.getName().equals("getWindow") ? window : null);
		IActionBarConfigurer configurer = (IActionBarConfigurer) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { IActionBarConfigurer.class }, (proxy, method, args) -> switch (method.getName()) {
				case "getWindowConfigurer" -> windowConfigurer;
				case "getMenuManager" -> menuBar;
				case "getCoolBarManager" -> coolBar;
				case "registerGlobalAction" -> {
					registered.add((IAction) args[0]);
					yield null;
				}
				default -> null;
				});
		ModelActionBarAdvisor actionBars = new ModelActionBarAdvisor(configurer, advisor.getDocumentActions());
		actionBars.fillActionBars(ActionBarAdvisor.FILL_MENU_BAR | ActionBarAdvisor.FILL_COOL_BAR);
		try {
			List<String> menus = new ArrayList<>();
			for (IContributionItem item : menuBar.getItems()) {
				if (item instanceof MenuManager menu) {
					menus.add(menu.getMenuText());
				}
			}
			assertEquals(List.of("&File", "&Edit", "&Window", "&Help"), menus);
			MenuManager windowMenu = (MenuManager) menuBar.find(IWorkbenchActionConstants.M_WINDOW);
			assertEquals("Show &View", ((MenuManager) windowMenu.getItems()[0]).getMenuText());
			IContributionItem preferencesItem = windowMenu.getItems()[windowMenu.getItems().length - 1];
			assertFalse(preferencesItem.isVisible(), "Preferences shows only when some are declared");
			List<String> file = new ArrayList<>();
			for (IContributionItem item : ((MenuManager) menuBar.getItems()[0]).getItems()) {
				if (item instanceof ActionContributionItem action) {
					file.add(action.getAction().getText());
				}
			}
			assertEquals(List.of("&New...", "&Open...", "&Close", "&Save", "Save &As..."), file.subList(0, 5));
			assertTrue(registered.contains(advisor.getDocumentActions().getSaveAction()));
			assertEquals(1, coolBar.getItems().length);
		} finally {
			actionBars.dispose();
		}
	}

	@Test
	void windowsShowTheApplicationsDocumentUnlessOpenedOnAnother() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		assertNull(ModelWorkbenchAdvisor.getWindowDocument(window), "not opened on another document");
		assertNull(ModelWorkbenchAdvisor.getWindowDocument(null));
		assertEquals(ModelWorkbenchAdvisor.getRunning() == null ? null : ModelWorkbenchAdvisor.getRunning().getDocument(),
				ModelWorkbenchAdvisor.documentOf(window));
	}

	@Test
	void anotherDocumentsWindowHasOnlyCloseCopyAndViews() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		MenuManager menuBar = new MenuManager();
		CoolBarManager coolBar = new CoolBarManager();
		IWorkbenchWindowConfigurer windowConfigurer = (IWorkbenchWindowConfigurer) Proxy.newProxyInstance(
				getClass().getClassLoader(), new Class<?>[] { IWorkbenchWindowConfigurer.class },
				(proxy, method, args) -> method.getName().equals("getWindow") ? window : null);
		IActionBarConfigurer configurer = (IActionBarConfigurer) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { IActionBarConfigurer.class }, (proxy, method, args) -> switch (method.getName()) {
				case "getWindowConfigurer" -> windowConfigurer;
				case "getMenuManager" -> menuBar;
				case "getCoolBarManager" -> coolBar;
				default -> null;
				});
		OtherWindowActionBarAdvisor actionBars = new OtherWindowActionBarAdvisor(configurer);
		actionBars.fillActionBars(ActionBarAdvisor.FILL_MENU_BAR | ActionBarAdvisor.FILL_COOL_BAR);
		try {
			List<String> menus = new ArrayList<>();
			for (IContributionItem item : menuBar.getItems()) {
				if (item instanceof MenuManager menu) {
					menus.add(menu.getMenuText());
				}
			}
			assertEquals(List.of("&File", "&Edit", "&Window", "&Help"), menus);
			List<String> file = new ArrayList<>();
			for (IContributionItem item : ((MenuManager) menuBar.getItems()[0]).getItems()) {
				if (item instanceof ActionContributionItem action) {
					file.add(action.getAction().getText());
				}
			}
			assertEquals(List.of("&Close Window"), file);
			assertEquals(0, coolBar.getItems().length, "no New, Open or Save");
		} finally {
			actionBars.dispose();
		}
	}
}
