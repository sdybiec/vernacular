/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.commands.ParameterizedCommand;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.ui.DocumentHost;
import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.ModelRulesEditor;
import com.humanfactor.emf.vernacular.workbench.ui.PreviewView;
import com.humanfactor.emf.vernacular.workbench.ui.RuleResultsView;

/** What the rules being edited find in the objects the preview shows. */
class RuleResultsViewTest extends EditorTestCase {

	private static final RulesPackage R = RulesPackage.eINSTANCE;
	private static final String ITEMS = """
			<eStructuralFeatures xsi:type="ecore:EReference" name="items" upperBound="-1" eType="#//Item" containment="true"/>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EClass" name="Item">
			    <eAnnotations source="http://www.humanfactor.com/vernacular/validation">
			      <details key="named" value="title"/>
			      <details key="named.message" value="Name {0}."/>
			    </eAnnotations>
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
			""";
	private static final String DOCUMENT = """
			<?xml version="1.0" encoding="UTF-8"?>
			<shop:Shop xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:shop="http://example.org/shop/1.0">
			  <items title="Pen"/>
			  <items/>
			  <items title="Cup"/>
			</shop:Shop>
			""";

	private IFile ecore;
	private ModelRulesEditor editor;
	private RuleResultsView view;
	private final List<IStatus> logged = new ArrayList<>();
	private final ILogListener log = (status, plugin) -> logged.add(status);

	@BeforeEach
	void setUp() throws Exception {
		Platform.addLogListener(log);
		ecore = file("model/shop.ecore", ecore("shop", "Shop", ITEMS));
		openRules(ecore);
	}

	private void openRules(IFile file) throws Exception {
		editor = ModelRulesEditor.open(page(), file, null);
		DocumentHost.setInteraction(editor.getDocument(), interaction);
		settle();
	}

	@AfterEach
	void hideViews() {
		page().hideView(view);
		page().hideView(preview());
		settle();
		Platform.removeLogListener(log);
		assertEquals(List.of(), logged.stream().filter(status -> status.getException() != null).toList());
	}

	private PreviewView preview() {
		return (PreviewView) page().findView(PreviewView.ID);
	}

	/** As the command on the tree's menu does. */
	private void run() throws Exception {
		page().activate(editor);
		editor.selectReveal(new StructuredSelection(editor.getRules().getTypes().get(0)));
		settle();
		var command = PlatformUI.getWorkbench().getService(ICommandService.class)
				.getCommand("com.humanfactor.emf.vernacular.workbench.ui.runRules");
		PlatformUI.getWorkbench().getService(IHandlerService.class)
				.executeCommand(new ParameterizedCommand(command, null), new Event());
		settle();
		view = (RuleResultsView) page().findView(RuleResultsView.ID);
		assertNotNull(view);
	}

	private void showDocument() throws Exception {
		preview().showDocument(URI.createPlatformResourceURI(file("my.shop", DOCUMENT).getFullPath().toString(), true));
		settle();
	}

	private List<String> texts() {
		return Arrays.stream(view.getViewer().getTree().getItems()).map(TreeItem::getText).toList();
	}

	private static List<String> texts(TreeItem item) {
		return Arrays.stream(item.getItems()).map(TreeItem::getText).toList();
	}

	private ConditionRule named() {
		return (ConditionRule) editor.getRules().getTypes().get(1).getRules().get(0);
	}

	private static void set(EditingDomain domain, EObject object, EStructuralFeature feature, Object value) {
		domain.getCommandStack().execute(SetCommand.create(domain, object, feature, value));
		settle();
	}

	private void setCondition(String condition) {
		set(editor.getDocument().getEditingDomain(), named(), R.getConditionRule_Condition(), condition);
	}

	@Test
	void runsRulesWithoutAModelFileAndShowsWhatTheyFind() throws Exception {
		run();
		assertEquals("The rules of shop.ecore on objects made up from the model. Rules in code don't run here.", view.getNote());
		assertTrue(preview().getNote().contains("Without settings: no model file of shop is being edited."), preview().getNote());
		showDocument();
		assertEquals("The rules of shop.ecore on my.shop. Rules in code don't run here.", view.getNote());
		assertEquals(List.of("Item.named: title  1 object"), texts());
		view.getViewer().expandAll();
		assertEquals(List.of("Item: Name Item."), texts(view.getViewer().getTree().getItem(0)));

		// A result shows its object in the preview, and a rule itself in the editor.
		open(view.getViewer().getTree().getItem(0).getItem(0));
		EObject unnamed = preview().getPreview().getRoot().eContents().get(1);
		assertSame(unnamed, preview().getViewer().getStructuredSelection().getFirstElement());
		assertSame(unnamed, preview().getForm().getForm().getObject());
		open(view.getViewer().getTree().getItem(0));
		assertSame(named(), editor.getViewer().getStructuredSelection().getFirstElement());
	}

	private void open(TreeItem item) {
		view.getViewer().getTree().setSelection(item);
		Event event = new Event();
		event.item = item;
		view.getViewer().getTree().notifyListeners(SWT.Selection, event);
		view.getViewer().getTree().notifyListeners(SWT.DefaultSelection, event);
		settle();
	}

	@Test
	void runsAgainAfterEachChange() throws Exception {
		run();
		showDocument();
		view.getViewer().expandAll();
		setCondition("not title");
		assertTrue(editor.isDirty(), "it needn't be saved");
		assertEquals(List.of("Item.named: not title  2 objects"), texts());
		assertTrue(view.getViewer().getTree().getItem(0).getExpanded(), "still open");
		setCondition("titel");
		assertTrue(texts().get(0).startsWith("Item.named: titel  Not run. "), texts().toString());
		editor.getDocument().getEditingDomain().getCommandStack().undo();
		editor.getDocument().getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals(List.of("Item.named: title  1 object"), texts());

		// Made-up objects can be changed until no rule finds anything.
		preview().showMadeUpObjects();
		settle();
		setCondition("not title");
		int before = view.getOutcomes().get(0).objects();
		EObject first = preview().getPreview().getRoot().eContents().get(0);
		set(preview().getPreview().getEditingDomain(), first, first.eClass().getEStructuralFeature("title"), null);
		assertEquals(before - 1, view.getOutcomes().get(0).objects());
	}

	@Test
	void usesTheModelFilesPreviewWhenItShowsTheModel() throws Exception {
		ModelFileEditor design = open(file("model/shop.vernacular", settings("shop", "<language name=\"Item\" label=\"Thing\"/>")));
		run();
		assertTrue(!preview().getNote().contains("Without settings"), preview().getNote());
		showDocument();
		view.getViewer().expandAll();
		assertEquals(List.of("Thing: Name Thing."), texts(view.getViewer().getTree().getItem(0)));

		// Saving makes the preview read the model again: the results are about what it shows then.
		setCondition("not title");
		assertTrue(page().saveEditor(editor, false));
		settle();
		assertEquals(2, view.getOutcomes().get(0).objects());
		assertSame(preview().getPreview().getRoot(), view.getOutcomes().get(0).problems().get(0).getObject().eContainer());
		page().closeEditor(design, false);
		settle();
		assertTrue(view.getNote().startsWith("The preview doesn't show the model of shop.ecore."), view.getNote());
		assertEquals(List.of(), texts());
		run();
		assertEquals(1, view.getOutcomes().size());
	}

	@Test
	void theModelAloneFollowsItsFile() throws Exception {
		run();
		showDocument();
		setCondition("not title");
		assertTrue(page().saveEditor(editor, false));
		settle();
		assertEquals("not title", preview().getPreview().getDescribed().getEClassifier("Item").getEAnnotations().get(0)
				.getDetails().get("named"));
		assertTrue(view.getNote().contains(" on my.shop."), view.getNote());
		assertEquals(2, view.getOutcomes().get(0).objects());
		file("model/shop.ecore", text(ecore).replace("\"not title\"", "\"title\""));
		settle();
		assertEquals(List.of("Item.named: title  1 object"), texts());
	}

	@Test
	void followsTheEditors() throws Exception {
		run();
		IFile other = file("model/other.ecore", ecore("other", "Other", ""));
		ModelRulesEditor shop = editor;
		openRules(other);
		assertEquals("The preview doesn't show the model of other.ecore. Choose Run Rules to show it there.", view.getNote());
		run();
		assertEquals("other.ecore has no rules.", view.getNote());
		page().closeEditor(editor, false);
		settle();
		assertTrue(view.getNote().startsWith("The preview doesn't show the model of shop.ecore."), view.getNote());
		page().closeEditor(shop, false);
		settle();
		assertEquals(RuleResultsView.NO_RULES, view.getNote());
		assertEquals(List.of(), view.getOutcomes());
		page().hideView(preview());
		settle();
		assertNull(preview());
	}

	@Test
	void theCommandIsInTheRulesTreesMenuOnly() throws Exception {
		run();
		editor.selectReveal(new StructuredSelection(named()));
		page().activate(editor);
		settle();
		assertTrue(menu(editor.getViewer().getTree().getMenu()).contains("Run Validation Rules"));
		ModelFileEditor design = open(file("model/shop.vernacular", settings("shop", "<language name=\"Shop\"/>")));
		design.selectReveal(new StructuredSelection(design.getApplication().getTypes().get(0)));
		settle();
		assertTrue(!menu(design.getViewer().getTree().getMenu()).contains("Run Validation Rules"));
	}

	private static List<String> menu(org.eclipse.swt.widgets.Menu menu) {
		menu.notifyListeners(SWT.Show, new Event());
		List<String> texts = Arrays.stream(menu.getItems()).map(item -> item.getText().replace("&", "")).toList();
		menu.notifyListeners(SWT.Hide, new Event());
		return texts;
	}
}
