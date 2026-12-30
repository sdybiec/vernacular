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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.behavior.OperationArguments;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/** Asking for an operation's arguments before its action runs. */
@ExtendWith(NamedControls.class)
class OperationArgumentsUiTest {

	private EClass person;
	private EAttribute name;
	private EAttribute age;
	private EOperation rename;
	private AdapterFactoryEditingDomain domain;
	private EObject ann;
	private ObjectAction renaming;
	private Shell shell;

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		EPackage ePackage = f.createEPackage();
		ePackage.setName("crew");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/arguments/" + System.nanoTime());
		person = f.createEClass();
		person.setName("Person");
		ePackage.getEClassifiers().add(person);
		name = f.createEAttribute();
		name.setName("name");
		name.setEType(EcorePackage.Literals.ESTRING);
		age = f.createEAttribute();
		age.setName("age");
		age.setEType(EcorePackage.Literals.EINT);
		person.getEStructuralFeatures().addAll(List.of(name, age));
		rename = f.createEOperation();
		rename.setName("rename");
		EParameter newName = f.createEParameter();
		newName.setName("newName");
		newName.setEType(EcorePackage.Literals.ESTRING);
		newName.setLowerBound(1);
		EParameter years = f.createEParameter();
		years.setName("years");
		years.setEType(EcorePackage.Literals.EINT);
		rename.getEParameters().addAll(List.of(newName, years));
		person.getEOperations().add(rename);
		Behavior behavior = Behavior.create().operation(rename, (p, args) -> {
			p.eSet(name, args.get(0));
			p.eSet(age, args.get(1));
			return null;
		});
		behavior.install(ePackage);
		renaming = behavior.getActions().get(0);

		domain = new AdapterFactoryEditingDomain(new ReflectiveItemProviderAdapterFactory(), new BasicCommandStack());
		Resource resource = new ResourceImpl(URI.createURI("test:crew"));
		domain.getResourceSet().getResources().add(resource);
		ann = EcoreUtil.create(person);
		ann.eSet(name, "Ann");
		resource.getContents().add(ann);
		shell = new Shell(Display.getDefault());
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
	}

	@Test
	void theDialogEnablesOkOnceEveryArgumentIsValid() {
		OperationArguments arguments = new OperationArguments(ann, rename, null);
		OperationArgumentsDialog dialog = new OperationArgumentsDialog(shell, arguments, renaming.getLabel());
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			assertEquals("Rename", dialog.getShell().getText());
			Button ok = button(dialog.getShell(), "OK");
			assertFalse(ok.isEnabled(), "the new name is required");
			Text newName = (Text) dialog.getControl(arguments.getArguments().get(0));
			Text years = (Text) dialog.getControl(arguments.getArguments().get(1));
			assertEquals("0", years.getText(), "a primitive starts at its default");
			newName.setText("Anne");
			assertTrue(ok.isEnabled());
			years.setText("old");
			assertFalse(ok.isEnabled(), "text that isn't a whole number");
			assertEquals("Years must be a whole number.", dialog.getErrorMessage());
			years.setText("31");
			ok.notifyListeners(SWT.Selection, null);
			assertEquals(Window.OK, dialog.getReturnCode());
			assertEquals(List.of("Anne", 31), arguments.getValues());
		} finally {
			dialog.close();
		}
	}

	@Test
	void aMenuItemAsksForArgumentsAndRunsTheOperationAsOneUndoableCommand() {
		List<List<Object>> answers = new ArrayList<>(List.of(List.of("Anne", 31)));
		ObjectActionItem item = new ObjectActionItem(renaming, List.of(ann), domain) {
			@Override
			protected List<Object> askForArguments(EObject target) {
				assertEquals(ann, target);
				return answers.isEmpty() ? null : answers.remove(0);
			}
		};
		assertTrue(item.isEnabled());
		item.run();
		assertEquals("Anne", ann.eGet(name));
		assertEquals(31, ann.eGet(age));
		assertEquals("Rename", domain.getCommandStack().getUndoCommand().getLabel());
		domain.getCommandStack().undo();
		assertEquals("Ann", ann.eGet(name));

		item.run();
		assertEquals("Ann", ann.eGet(name), "cancelled: nothing runs");
		assertNull(domain.getCommandStack().getUndoCommand());
	}

	private static Button button(Composite parent, String text) {
		for (Control child : parent.getChildren()) {
			if (child instanceof Button button && text.equals(button.getText())) {
				return button;
			}
			if (child instanceof Composite composite) {
				Button found = button(composite, text);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}
}
