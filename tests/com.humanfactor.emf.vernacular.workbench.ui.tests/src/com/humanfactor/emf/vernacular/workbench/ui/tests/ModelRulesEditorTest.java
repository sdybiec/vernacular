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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.ISources;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.ide.FileStoreEditorInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ui.DocumentHost;
import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledClass;
import com.humanfactor.emf.vernacular.workbench.rules.RulesFactory;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.ModelRulesEditor;

/** Edits the validation rules of an {@code .ecore} in the IDE. */
class ModelRulesEditorTest extends EditorTestCase {

	private static final RulesPackage R = RulesPackage.eINSTANCE;
	private static final String COMMAND = "com.humanfactor.emf.vernacular.workbench.ui.editRules";
	private static final String RULES = """
			<eAnnotations source="http://www.humanfactor.com/vernacular/validation">
			  <details key="named" value="name"/>
			  <details key="named.message" value="Name {0}."/>
			</eAnnotations>
			""";

	private IFile file;
	private ModelRulesEditor editor;

	@BeforeEach
	void setUp() throws Exception {
		// As EMF writes it: white space between tags isn't kept.
		String shop = ecore("shop", "Shop", "").replace("    \n", "").replace("    <eStructuralFeatures",
				RULES.indent(4) + "    <eStructuralFeatures");
		file = file("model/shop.ecore", shop);
		show(ModelRulesEditor.open(page(), file, "//Shop"));
	}

	private void show(ModelRulesEditor opened) {
		editor = opened;
		DocumentHost.setInteraction(editor.getDocument(), interaction);
		settle();
	}

	private RuledClass shop() {
		return editor.getRules().getTypes().get(0);
	}

	private ConditionRule named() {
		return (ConditionRule) shop().getRules().get(0);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		domain().getCommandStack().execute(SetCommand.create(domain(), object, feature, value));
		settle();
	}

	private EditingDomain domain() {
		return editor.getDocument().getEditingDomain();
	}

	private void save() {
		assertTrue(page().saveEditor(editor, false));
		settle();
	}

	@Test
	void showsAndEditsRulesBelowWhatTheyAreAbout() throws Exception {
		TreeViewer viewer = editor.getViewer();
		assertEquals(List.of(shop()), viewer.getStructuredSelection().toList());
		TreeItem item = viewer.getTree().getItem(0);
		assertEquals("Shop  1 rule", item.getText());
		assertEquals(List.of("named: name", "name"), Arrays.stream(item.getItems()).map(TreeItem::getText).toList());
		assertNull(editor.getNotice());

		String before = text(file);
		editor.selectReveal(new StructuredSelection(named()));
		settle();
		assertEquals("name", editor.getForm().getForm().getField(R.getConditionRule_Condition()).getText());
		set(named(), R.getConditionRule_Condition(), "not name");
		assertTrue(editor.isDirty());
		assertEquals("named: not name", item.getItem(0).getText());
		save();
		assertFalse(editor.isDirty());
		assertEquals(before.replace("value=\"name\"", "value=\"not name\""), text(file));
		domain().getCommandStack().undo();
		save();
		assertEquals(before, text(file));
		assertEquals(List.of(), interaction.savesAsked);
	}

	@Test
	void addsAndDeletesOnlyRules() throws Exception {
		EObject name = shop().getFeatures().get(0);
		assertEquals(List.of("NotBlankRule", "PatternRule"), domain().getNewChildDescriptors(name, null).stream()
				.map(each -> ((CommandParameter) each).getEValue().eClass().getName()).toList());
		assertFalse(DeleteCommand.create(domain(), List.of(name)).canExecute(), "a feature stays");
		assertFalse(DeleteCommand.create(domain(), List.of(shop())).canExecute(), "and so does a class");

		domain().getCommandStack().execute(AddCommand.create(domain(), name, R.getRuledElement_Rules(),
				RulesFactory.eINSTANCE.createPatternRule()));
		domain().getCommandStack().execute(DeleteCommand.create(domain(), List.of(named())));
		settle();
		String before = text(file);
		Diagnostic refused = editor.getDocument().save();
		assertTrue(refused.getSeverity() >= Diagnostic.ERROR);
		assertTrue(refused.toString().contains("Shop.name: the pattern rule needs a regular expression."), refused.toString());
		assertEquals(before, text(file));
		assertEquals("name  matches ...", editor.getViewer().getTree().getItem(0).getItem(0).getText());
		set(shop().getFeatures().get(0).getRules().get(0), R.getPatternRule_Pattern(), "[A-Z].*");
		assertEquals("name  matches [A-Z].*", editor.getViewer().getTree().getItem(0).getItem(0).getText());
		save();
		String after = text(file);
		assertTrue(after.contains("<details key=\"pattern\" value=\"[A-Z].*\"/>"), after);
		assertFalse(after.contains("named"), after);
	}

	@Test
	void showsMistakesOnTheirRule() {
		set(named(), R.getConditionRule_Condition(), "nam");
		assertEquals(List.of(named()), editor.getDocument().getValidation().getTracker().getObjectsWithProblems());
	}

	@Test
	void composesACondition() {
		editor.selectReveal(new StructuredSelection(named()));
		settle();
		compose((Composite) editor.getForm().getControl(), dialog -> {
			assertEquals("Compose Condition", dialog.getText());
			assertEquals("No", results(dialog).getLast(), "the empty one");
			Text text = all(dialog, Text.class).get(0);
			text.setText("$showAll");
			assertFalse(isEnabled(dialog, "OK"), "preferences are an application's");
			text.setText("");
			assertFalse(isEnabled(dialog, "OK"), "a rule needs a condition");
			text.setText("not name");
			assertEquals("Yes", results(dialog).getLast());
			pressIn(dialog, "OK");
		});
		settle();
		assertEquals("not name", named().getCondition());
	}

	private static boolean isEnabled(Shell dialog, String name) {
		return all(dialog, org.eclipse.swt.widgets.Button.class).stream().filter(each -> each.getText().equals(name))
				.findFirst().orElseThrow().isEnabled();
	}

	@Test
	void followsTheFile() throws Exception {
		file("model/shop.ecore", text(file).replace("value=\"name\"", "value=\"not name\""));
		settle();
		assertEquals("not name", named().getCondition());
		assertEquals(List.of(), interaction.reloadsAsked);

		// Unsaved changes are asked about, and saved into what the other editor made of the file.
		set(named(), R.getRule_Message(), "Say who {0} is.");
		file("model/shop.ecore", text(file).replace("</eClassifiers>", "  <eStructuralFeatures xsi:type=\"ecore:EAttribute\" name=\"open\"/>\n  </eClassifiers>"));
		settle();
		assertEquals(List.of("shop.ecore"), interaction.reloadsAsked);
		assertEquals(1, shop().getFeatures().size());
		save();
		assertTrue(text(file).contains("name=\"open\"") && text(file).contains("Say who {0} is."), text(file));
		assertEquals(List.of("name", "open"), shop().getFeatures().stream().map(each -> each.getElement().getName()).toList());
		assertFalse(editor.isDirty());
	}

	@Test
	void warnsBeforeCommentsGo() throws Exception {
		file("model/shop.ecore", text(file).replace("<eClassifiers", "<!-- Shops --><eClassifiers"));
		settle();
		set(named(), R.getConditionRule_Condition(), "not name");
		interaction.confirm = false;
		editor.getDocument().save();
		assertEquals(List.of("Saving removes the XML comments in shop.ecore"), interaction.savesAsked);
		assertTrue(text(file).contains("Shops"));
	}

	@Test
	void saysWhenCodeIsGeneratedFromTheModel() throws Exception {
		file("model/other.genmodel", "<genmodel:GenModel><foreignModel>others.ecore</foreignModel></genmodel:GenModel>");
		file("model/shop.genmodel", "<genmodel:GenModel><foreignModel>shop.ecore</foreignModel></genmodel:GenModel>");
		page().closeEditor(editor, false);
		show(ModelRulesEditor.open(page(), file, null));
		assertEquals("Code is generated from this model with shop.genmodel. Generate the model code again for applications"
				+ " to have changed rules.", editor.getNotice());
	}

	@Test
	void showsRulesOutsideTheWorkspaceReadOnly(@TempDir Path folder) throws Exception {
		Path outside = folder.resolve("out.ecore");
		Files.writeString(outside, text(file));
		show((ModelRulesEditor) page().openEditor(new FileStoreEditorInput(EFS.getLocalFileSystem().getStore(outside.toUri())),
				ModelRulesEditor.ID));
		assertEquals("out.ecore isn't in the workspace, so its rules can't be changed here.", editor.getNotice());
		assertEquals("name", named().getCondition());
		assertFalse(SetCommand.create(domain(), named(), R.getConditionRule_Condition(), "not name").canExecute());
		editor.selectReveal(new StructuredSelection(named()));
		settle();
		editor.getForm().getForm().getFields().forEach(field -> assertFalse(field.isEditable(), field.getLabel()));
		page().closeEditor(editor, false);
	}

	@Test
	void saysWhyAFileCantBeRead() throws Exception {
		IFile broken = file("model/broken.ecore", "<ecore:EPackage");
		show(ModelRulesEditor.open(page(), broken, "//Any"));
		assertNotNull(editor.getFailure());
		file("model/broken.ecore", text(file));
		settle();
		assertNull(editor.getFailure());
		assertEquals("Shop", shop().getElement().getName());
	}

	/** From a class or feature in the model file's editor, which then follows the rules' file. */
	@Test
	void opensFromTheModelFileEditorAndTheFile() throws Exception {
		IFile settings = file("model/shop.vernacular", settings("shop", "<language name=\"Shop\" label=\"{name}\"/>"));
		ModelFileEditor design = open(settings);
		var type = (com.humanfactor.emf.vernacular.workbench.design.DomainClass) design.getApplication().getTypes().get(0);
		run(type.getFeatures().get(0));
		assertSame(editor, page().getActiveEditor(), "the one already open");
		assertEquals(List.of(shop().getFeatures().get(0)), editor.getViewer().getStructuredSelection().toList());
		run(design.getApplication());
		assertSame(editor, page().getActiveEditor());
		page().closeEditor(editor, false);
		run(file);
		assertNotSame(editor, page().getActiveEditor());
		show((ModelRulesEditor) page().getActiveEditor());

		set(named(), R.getConditionRule_Condition(), "not name");
		save();
		assertEquals("not name", design.getApplication().getDescribed().getEClassifier("Shop").getEAnnotations().get(0)
				.getDetails().get("named"));
	}

	private void run(Object selected) throws Exception {
		IHandlerService handlers = PlatformUI.getWorkbench().getService(IHandlerService.class);
		var command = PlatformUI.getWorkbench().getService(ICommandService.class).getCommand(COMMAND);
		var context = handlers.createContextSnapshot(false);
		context.addVariable(ISources.ACTIVE_CURRENT_SELECTION_NAME, new StructuredSelection(selected));
		context.addVariable(ISources.ACTIVE_WORKBENCH_WINDOW_NAME, PlatformUI.getWorkbench().getActiveWorkbenchWindow());
		handlers.executeCommandInContext(new org.eclipse.core.commands.ParameterizedCommand(command, null), new Event(), context);
		settle();
	}

	@Test
	void theCommandIsInTheTreesMenu() throws Exception {
		ModelFileEditor design = open(file("model/shop.vernacular", settings("shop", "<language name=\"Shop\"/>")));
		design.selectReveal(new StructuredSelection(design.getApplication().getTypes().get(0)));
		settle();
		var menu = design.getViewer().getTree().getMenu();
		menu.notifyListeners(SWT.Show, new Event());
		assertTrue(Arrays.stream(menu.getItems()).anyMatch(item -> item.getText().replace("&", "").equals("Edit Validation Rules")),
				Arrays.stream(menu.getItems()).map(item -> item.getText()).toList().toString());
		menu.notifyListeners(SWT.Hide, new Event());
	}
}
