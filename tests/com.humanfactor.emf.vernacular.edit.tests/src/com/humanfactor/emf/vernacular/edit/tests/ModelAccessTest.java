/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.AbstractCommand;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.access.CommandStackAccess;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.edit.FixCommands;
import com.humanfactor.emf.vernacular.validation.fix.Fix;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

/** Vernacular's own code changes the model through one access. */
class ModelAccessTest {

	private final TeamModel m = TeamModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private AdapterFactoryEditingDomain domain;
	private EObject team;
	private EObject ann;
	private EObject bob;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
		Resource resource = new ResourceImpl(URI.createURI("test:team"));
		domain.getResourceSet().getResources().add(resource);
		team = m.newTeam("Crew");
		ann = m.newPerson("Ann", "Lee", 30);
		bob = m.newPerson("Bob", "Kay", 40);
		m.members(team).addAll(List.of(ann, bob));
		resource.getContents().add(team);
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	@Test
	void withNothingInstalledCommandsRunOnTheCommandStack() {
		ModelAccess access = ModelAccess.of(domain);
		assertInstanceOf(CommandStackAccess.class, access);
		assertTrue(access.execute(SetCommand.create(domain, ann, m.personFirst, "Amy")));
		assertEquals("Amy", ann.eGet(m.personFirst));
		assertTrue(domain.getCommandStack().canUndo());
		domain.getCommandStack().undo();
		assertEquals("Ann", ann.eGet(m.personFirst));
	}

	@Test
	void aCommandThatCannotExecuteChangesNothing() {
		boolean[] disposed = new boolean[1];
		Command refused = new AbstractCommand("Refused") {
			@Override
			protected boolean prepare() {
				return false;
			}

			@Override
			public void execute() {
				throw new AssertionError("not executed");
			}

			@Override
			public void redo() {
			}

			@Override
			public void dispose() {
				disposed[0] = true;
			}
		};
		assertFalse(ModelAccess.of(domain).execute(refused));
		assertTrue(disposed[0], "it is disposed of");
		assertFalse(domain.getCommandStack().canUndo());
	}

	@Test
	void aChangeIsOneBatchAndIsNotUndone() {
		ChangeBatches batches = ChangeBatches.install(domain.getResourceSet());
		Dependencies dependencies = new Dependencies();
		List<String> log = new ArrayList<>();
		try {
			dependencies.watch(team, List.of(ModelPath.parse(m.team, "members.age")), () -> log.add("changed"));
			ModelAccess.of(domain).change(() -> {
				ann.eSet(m.personAge, 31);
				bob.eSet(m.personAge, 41);
			});
			assertEquals(List.of("changed"), log, "updated once, when it is over");
			assertFalse(domain.getCommandStack().canUndo());
		} finally {
			dependencies.dispose();
			domain.getResourceSet().eAdapters().remove(batches);
		}
	}

	@Test
	void readingGivesWhatTheReaderReturns() {
		assertEquals("Ann", ModelAccess.of(domain).read(() -> ann.eGet(m.personFirst)));
	}

	@Test
	void anInstalledAccessIsUsedInstead() {
		RecordingAccess recording = new RecordingAccess();
		assertSame(recording, ModelAccess.install(domain, recording));
		assertSame(recording, ModelAccess.of(domain));
		assertTrue(FixCommands.execute(domain, Fix.set("Rename", ann, m.personFirst, "Amy")),
				"validation fixes go through it");
		assertEquals(List.of("Rename"), recording.executed);

		RecordingAccess other = new RecordingAccess();
		ModelAccess.install(domain, other);
		assertSame(other, ModelAccess.of(domain), "installing again replaces it");
		assertEquals(1, domain.getResourceSet().eAdapters().stream()
				.filter(adapter -> adapter.isAdapterForType(ModelAccess.class)).count());
	}

	/** Executes on the command stack, and records each command's label. */
	private final class RecordingAccess implements ModelAccess {
		final List<String> executed = new ArrayList<>();
		final ModelAccess delegate = new CommandStackAccess(domain);

		@Override
		public boolean execute(Command command) {
			executed.add(command.getLabel());
			return delegate.execute(command);
		}

		@Override
		public void change(Runnable change) {
			delegate.change(change);
		}

		@Override
		public <T> T read(Supplier<T> reader) {
			return delegate.read(reader);
		}
	}
}
