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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.behavior.ReactiveCommandStack;
import com.humanfactor.emf.vernacular.edit.behavior.Reactions;

/** Reactions: changes that follow a change, undone and redone with it. */
class ReactionsTest {

	private EAttribute status;
	private EAttribute doneOn;
	private EAttribute stamp;
	private EAttribute title;
	private ReactiveCommandStack stack;
	private AdapterFactoryEditingDomain domain;
	private EObject task;
	private final List<String> reacted = new ArrayList<>();
	private Reactions reactions;

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		EPackage ePackage = f.createEPackage();
		ePackage.setName("tasks");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/reactions/" + System.nanoTime());
		EClass taskClass = f.createEClass();
		taskClass.setName("Task");
		ePackage.getEClassifiers().add(taskClass);
		status = attribute(taskClass, "status");
		doneOn = attribute(taskClass, "doneOn");
		stamp = attribute(taskClass, "stamp");
		title = attribute(taskClass, "title");
		stack = new ReactiveCommandStack();
		domain = new AdapterFactoryEditingDomain(new ReflectiveItemProviderAdapterFactory(), stack);
		Resource resource = new ResourceImpl(URI.createURI("test:tasks"));
		domain.getResourceSet().getResources().add(resource);
		task = EcoreUtil.create(taskClass);
		task.eSet(status, "open");
		task.eSet(title, "Plan");
		resource.getContents().add(task);
	}

	@AfterEach
	void tearDown() {
		if (reactions != null) {
			reactions.detach();
		}
	}

	private static EAttribute attribute(EClass owner, String name) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private void attach(Behavior behavior) {
		reactions = Reactions.attach(domain, behavior);
		stack.setReactions(reactions);
	}

	/** Sets doneOn when a task is done, and stamps doneOn's changes. */
	private Behavior tasks() {
		return Behavior.create()
				.react(status, (d, object, change) -> {
					reacted.add("status " + change.getNewValue());
					return "done".equals(change.getNewValue()) ? SetCommand.create(d, object, doneOn, "today") : null;
				})
				.react(doneOn, (d, object, change) -> {
					reacted.add("doneOn " + change.getNewValue());
					return SetCommand.create(d, object, stamp, "stamped " + change.getNewValue());
				});
	}

	@Test
	void reactionsRunAfterTheCommandAndUndoAndRedoWithIt() {
		attach(tasks());
		Command finish = SetCommand.create(domain, task, status, "done");
		stack.execute(finish);
		assertEquals("today", task.eGet(doneOn));
		assertEquals("stamped today", task.eGet(stamp), "a reaction to a reaction");
		assertEquals(List.of("status done", "doneOn today"), reacted);
		assertSame(finish, stack.getUndoCommand(), "the stack holds the command alone");
		assertEquals(2, reactions.getReactions(finish).size());

		stack.undo();
		assertEquals("open", task.eGet(status));
		assertNull(task.eGet(doneOn), "one Undo reverts the change and its reactions");
		assertNull(task.eGet(stamp));
		stack.redo();
		assertEquals(List.of("done", "today", "stamped today"),
				List.of(task.eGet(status), task.eGet(doneOn), task.eGet(stamp)));
		assertEquals(List.of("status done", "doneOn today"), reacted, "undo and redo cause no reactions");
	}

	@Test
	void aReactionRunsOncePerObjectInACascade() {
		attach(Behavior.create().react(title, (d, object, change) -> {
			reacted.add(String.valueOf(change.getNewValue()));
			return SetCommand.create(d, object, title, change.getNewValue() + "!");
		}));
		stack.execute(SetCommand.create(domain, task, title, "Ship"));
		assertEquals("Ship!", task.eGet(title), "a cycle stops");
		assertEquals(List.of("Ship"), reacted);
	}

	@Test
	void aCommandThatDidNotRunCausesNoReactions() {
		attach(tasks());
		stack.execute(UnexecutableCommand.INSTANCE);
		assertEquals(List.of(), reacted);
		attach(Behavior.create().react(status, (d, object, change) -> UnexecutableCommand.INSTANCE));
		Command reopen = SetCommand.create(domain, task, status, "waiting");
		stack.execute(reopen);
		assertEquals(List.of(), reactions.getReactions(reopen), "a reaction that can't run is left out");
	}

	@Test
	void aChangeOutsideACommandGetsItsReactionsAsTheirOwnUndoEntry() {
		attach(tasks());
		task.eSet(status, "done");
		assertEquals("today", task.eGet(doneOn));
		assertEquals("stamped today", task.eGet(stamp));
		assertEquals(1, reactions.getReactions(stack.getUndoCommand()).size(),
				"the reaction is the undo entry, and its own reaction goes with it");
		stack.undo();
		assertEquals("done", task.eGet(status), "the change itself wasn't a command");
		assertNull(task.eGet(doneOn), "undo reverts the reaction and its own reactions");
		assertNull(task.eGet(stamp));
	}

	@Test
	void detachedReactionsDoNothing() {
		attach(tasks());
		reactions.detach();
		stack.setReactions(null);
		reactions = null;
		stack.execute(SetCommand.create(domain, task, status, "done"));
		assertNull(task.eGet(doneOn));
	}
}
