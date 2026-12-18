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

import java.util.List;
import java.util.Map;

import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.CommandManager;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.expressions.EvaluationContext;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.ui.ISources;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class ObjectActionHandlerTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ComposedAdapterFactory itemProviders;
	private VernacularEditingDomain domain;
	private Resource resource;
	private EObject herbert;
	private EObject dune;
	private EObject emma;
	private Part part;
	private final Command command = new CommandManager().getCommand("test.checkOut");

	/** A part with an editing domain and object actions, as the navigator and editors are. */
	private final class Part implements IEditingDomainProvider, IAdaptable {

		Interaction interaction = Interaction.empty()
				.action(ObjectAction.on(m.book, "check-out", "Check Out")
						.enabledWhen(books -> books.stream().allMatch(b -> b.eGet(m.bookIsbn) == null) ? null
								: "Already out")
						.command((d, book) -> SetCommand.create(d, book, m.bookIsbn, "out")));

		@Override
		public EditingDomain getEditingDomain() {
			return domain;
		}

		@Override
		public <T> T getAdapter(Class<T> type) {
			return type == Interaction.class ? type.cast(interaction) : null;
		}
	}

	@BeforeEach
	void setUp() {
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		domain = new VernacularEditingDomain(itemProviders, new BasicCommandStack(), DeletionRules.clearAll());
		resource = domain.getResourceSet().createResource(URI.createURI("memory:/city.xmi"));
		EObject library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		emma = m.newBook("Emma");
		m.writers(library).add(herbert);
		m.books(library).add(dune);
		m.books(library).add(emma);
		resource.getContents().add(library);
		part = new Part();
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	private EvaluationContext context(Object... selection) {
		EvaluationContext context = new EvaluationContext(null, new Object());
		context.addVariable(ISources.ACTIVE_PART_NAME, part);
		context.addVariable(ISources.ACTIVE_CURRENT_SELECTION_NAME, new StructuredSelection(selection));
		return context;
	}

	private ExecutionEvent event(Map<String, String> parameters, Object... selection) {
		return new ExecutionEvent(command, parameters, null, context(selection));
	}

	@Test
	void aHandlerForOneActionFollowsItsEnablementAndRunsItAsOneUndo() {
		ObjectActionHandler handler = new ObjectActionHandler();
		handler.setInitializationData(null, "class", "check-out");
		assertEquals("check-out", handler.getActionId());

		handler.setEnabled(context(dune, emma));
		assertTrue(handler.isEnabled());
		handler.execute(event(Map.of(), dune, emma));
		assertEquals("out", dune.eGet(m.bookIsbn));
		assertEquals("out", emma.eGet(m.bookIsbn));
		assertEquals("Check Out", domain.getCommandStack().getUndoCommand().getLabel());
		domain.getCommandStack().undo();
		assertNull(dune.eGet(m.bookIsbn), "both books in one undo");
		assertNull(emma.eGet(m.bookIsbn));

		dune.eSet(m.bookIsbn, "123");
		handler.setEnabled(context(dune));
		assertFalse(handler.isEnabled(), "disabled as the action is");
		assertEquals("Already out", ObjectActionHandler.whyNot("check-out", part, new StructuredSelection(dune)));
		handler.setEnabled(context(herbert));
		assertFalse(handler.isEnabled(), "not offered for writers");
		handler.setEnabled(context(dune, "not a model object"));
		assertFalse(handler.isEnabled());
		handler.setEnabled(context());
		assertFalse(handler.isEnabled(), "nothing selected");
	}

	@Test
	void theCommandsParameterCanNameTheActionAndIsCheckedWhenItRuns() {
		ObjectActionHandler handler = new ObjectActionHandler();
		handler.setEnabled(context(dune));
		assertTrue(handler.isEnabled());
		handler.execute(event(Map.of(ObjectActionHandler.ACTION_ID, "check-out"), dune));
		assertEquals("out", dune.eGet(m.bookIsbn));

		handler.execute(event(Map.of(ObjectActionHandler.ACTION_ID, "check-out"), dune));
		domain.getCommandStack().undo();
		assertNull(dune.eGet(m.bookIsbn), "the disabled second run added nothing to undo");
		handler.execute(event(Map.of(ObjectActionHandler.ACTION_ID, "no-such-action"), dune));
		assertNull(dune.eGet(m.bookIsbn));
		assertFalse(domain.getCommandStack().canUndo());
	}

	@Test
	void readOnlyModelsAndPartsWithoutActionsAreHandled() {
		ObjectActionHandler handler = new ObjectActionHandler("check-out");
		domain.setResourceToReadOnlyMap(new java.util.HashMap<>(Map.of(resource, true)));
		handler.setEnabled(context(dune));
		assertFalse(handler.isEnabled());
		assertEquals("Read-only", ObjectActionHandler.whyNot("check-out", part, new StructuredSelection(dune)));
		handler.execute(event(Map.of(), dune));
		assertNull(dune.eGet(m.bookIsbn));

		domain.getResourceToReadOnlyMap().put(resource, false);
		part.interaction = null;
		handler.setEnabled(context(dune));
		assertFalse(handler.isEnabled(), "without its own actions a part offers the declared ones, here none");
		assertEquals("Not offered for this selection",
				ObjectActionHandler.whyNot("check-out", part, new StructuredSelection(dune)));
		assertEquals("Nothing to run it on",
				ObjectActionHandler.whyNot("check-out", new Object(), new StructuredSelection(dune)));
	}
}
