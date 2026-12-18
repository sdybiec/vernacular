/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.policy;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.edit.command.DragAndDropFeedback;

/**
 * A drop decided by a {@link DropPolicy}, giving the drop adapter its
 * operation while dragging and asking the policy again as the pointer moves
 * over the same target.
 */
public final class PolicyDropCommand extends CommandWrapper implements DragAndDropFeedback {

	private final Function<DropPolicy.Request, DropPolicy.Drop> decide;
	private DropPolicy.Request request;
	private int operation;

	/**
	 * @param decide  the policy's decision for a request, never {@code null}
	 * @param request the first request
	 */
	public PolicyDropCommand(Function<DropPolicy.Request, DropPolicy.Drop> decide, DropPolicy.Request request) {
		this(decide, request, decide.apply(request));
	}

	private PolicyDropCommand(Function<DropPolicy.Request, DropPolicy.Drop> decide, DropPolicy.Request request,
			DropPolicy.Drop drop) {
		super(drop.command());
		this.decide = decide;
		this.request = request;
		this.operation = drop.operation();
	}

	@Override
	public boolean validate(Object owner, float location, int operations, int anOperation, Collection<?> collection) {
		DropPolicy.Request next = new DropPolicy.Request(request.domain(), request.target(), request.reference(),
				request.objects(), location, operations, anOperation);
		DropPolicy.Drop drop = decide.apply(next);
		if (drop.command() != command) {
			command.dispose();
			command = drop.command();
			isPrepared = false;
		}
		request = next;
		operation = drop.operation();
		return canExecute();
	}

	@Override
	public boolean canExecute() {
		return operation != DROP_NONE && super.canExecute();
	}

	@Override
	public int getFeedback() {
		return FEEDBACK_SELECT;
	}

	@Override
	public int getOperation() {
		return canExecute() ? operation : DROP_NONE;
	}

	@Override
	public Collection<?> getAffectedObjects() {
		Collection<?> affected = super.getAffectedObjects();
		return affected.isEmpty() ? List.of(request.target()) : affected;
	}
}
