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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * A paste kept by a {@link PastePolicy}: it can't execute when the policy
 * refuses it, and after the copies are added it runs the policy's changes,
 * undone and redone with the paste as one command.
 */
public final class PolicyPasteCommand extends CommandWrapper {

	private final EditingDomain domain;
	private final PastePolicy policy;
	private final PastePolicy.Request request;
	private Command afterwards;

	public PolicyPasteCommand(EditingDomain domain, PastePolicy policy, PastePolicy.Request request,
			Command paste) {
		super(paste);
		this.domain = domain;
		this.policy = policy;
		this.request = request;
	}

	/** The reason the policy refuses the paste, or {@code null}. */
	public String whyNot() {
		return policy.whyNot(request);
	}

	@Override
	public boolean canExecute() {
		return whyNot() == null && super.canExecute();
	}

	@Override
	public void execute() {
		super.execute();
		List<EObject> pasted = new ArrayList<>();
		for (Object result : super.getResult()) {
			if (result instanceof EObject object) {
				pasted.add(object);
			}
		}
		afterwards = pasted.isEmpty() ? null : policy.afterwards(domain, request.owner(), pasted);
		if (afterwards != null) {
			if (afterwards.canExecute()) {
				afterwards.execute();
			} else {
				afterwards.dispose();
				afterwards = null;
			}
		}
	}

	@Override
	public boolean canUndo() {
		return super.canUndo() && (afterwards == null || afterwards.canUndo());
	}

	@Override
	public void undo() {
		if (afterwards != null) {
			afterwards.undo();
		}
		super.undo();
	}

	@Override
	public void redo() {
		super.redo();
		if (afterwards != null) {
			afterwards.redo();
		}
	}

	@Override
	public void dispose() {
		if (afterwards != null) {
			afterwards.dispose();
		}
		super.dispose();
	}
}
