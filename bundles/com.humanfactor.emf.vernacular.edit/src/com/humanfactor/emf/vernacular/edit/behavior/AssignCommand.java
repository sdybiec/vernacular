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

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.ChangeCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;

import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * Sets a derived value with the function a {@link Behavior} has for it,
 * recording what the function changes, so that undo reverts exactly that. A
 * {@code SetCommand} would instead put back the value it computed before, and
 * lose what was stored if that computed nothing, such as a misspelled name.
 */
public final class AssignCommand extends ChangeCommand {

	private final EObject target;
	private final EStructuralFeature feature;
	private final Object value;

	/** @param value the new value; {@code null} for none, and a list for a many-valued feature */
	public AssignCommand(EObject target, EStructuralFeature feature, Object value) {
		super(OperationCommand.scope(Objects.requireNonNull(target, "target")));
		this.target = target;
		this.feature = Objects.requireNonNull(feature, "feature");
		this.value = value;
		setLabel(Messages.AssignCommand_label);
	}

	/**
	 * The command that sets any feature of an object, as {@code SetCommand.create}
	 * makes it, except that a list a behavior can set is set as a whole: EMF would
	 * make separate commands to add, remove and move its values, which a computed
	 * list doesn't take.
	 *
	 * @param value the new value, a list for a many-valued feature, or
	 *              {@link SetCommand#UNSET_VALUE}
	 */
	public static Command create(EditingDomain domain, EObject owner, EStructuralFeature feature, Object value) {
		Behavior behavior = feature.isMany() && feature.isDerived() ? Behavior.of(owner) : null;
		return behavior != null && behavior.isAssignable(feature)
				? domain.createCommand(SetCommand.class,
						new CommandParameter(owner, feature, value, CommandParameter.NO_INDEX))
				: SetCommand.create(domain, owner, feature, value);
	}

	@Override
	protected void doExecute() {
		Behavior.of(target).assign(target, feature, value);
	}

	public EObject getTarget() {
		return target;
	}

	public EStructuralFeature getFeature() {
		return feature;
	}

	public Object getValue() {
		return value;
	}

	@Override
	public Collection<?> getAffectedObjects() {
		return List.of(target);
	}
}
