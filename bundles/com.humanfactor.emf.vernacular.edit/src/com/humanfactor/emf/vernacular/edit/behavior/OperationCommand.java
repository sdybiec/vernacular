/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.behavior;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.ChangeCommand;

/**
 * Runs an operation on an object with its arguments, recording what it
 * changes in the object's resource set, or its model if it has none, so that
 * undo reverts the changes and redo replays them.
 */
public final class OperationCommand extends ChangeCommand {

	private final EObject target;
	private final EOperation operation;
	private final List<Object> arguments;
	private Object result;

	public OperationCommand(EObject target, EOperation operation, List<?> arguments, String label) {
		super(scope(target));
		this.target = target;
		this.operation = operation;
		this.arguments = arguments == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(arguments));
		setLabel(label);
	}

	private static Notifier scope(EObject target) {
		if (target.eResource() != null && target.eResource().getResourceSet() != null) {
			return target.eResource().getResourceSet();
		}
		return target.eResource() != null ? target.eResource() : EcoreUtil.getRootContainer(target);
	}

	@Override
	protected void doExecute() {
		try {
			result = target.eInvoke(operation, ECollections.asEList(arguments.toArray()));
		} catch (InvocationTargetException e) {
			Throwable cause = e.getCause() != null ? e.getCause() : e;
			throw cause instanceof RuntimeException runtime ? runtime
					: new IllegalStateException(Behavior.name(operation) + " failed", cause);
		}
	}

	/** What the operation returned when it last ran, or {@code null}. */
	public Object getOperationResult() {
		return result;
	}

	public EObject getTarget() {
		return target;
	}

	public EOperation getOperation() {
		return operation;
	}

	public List<Object> getArguments() {
		return arguments;
	}
}
