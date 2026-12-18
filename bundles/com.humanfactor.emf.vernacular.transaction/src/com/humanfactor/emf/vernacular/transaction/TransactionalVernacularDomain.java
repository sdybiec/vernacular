/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.transaction;

import java.util.function.Predicate;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.transaction.TransactionalCommandStack;
import org.eclipse.emf.transaction.impl.TransactionalEditingDomainImpl;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.VernacularDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;

/**
 * A transactional editing domain whose commands {@link VernacularCommands}
 * makes, as {@link com.humanfactor.emf.vernacular.edit.VernacularEditingDomain}'s are: safe
 * deletion, group and partition nodes taken as their values, the editing
 * policies and command names for Undo and Redo. It keeps Bindery's read-only
 * rule (SPI-06).
 */
public class TransactionalVernacularDomain extends TransactionalEditingDomainImpl implements VernacularDomain {

	private final VernacularCommands commands;
	private final Predicate<Resource> readOnly;

	/**
	 * @param resourceSet the resource set, or {@code null} for a new one
	 * @param readOnly    which resources Bindery keeps read-only
	 */
	public TransactionalVernacularDomain(AdapterFactory adapterFactory, TransactionalCommandStack stack,
			ResourceSet resourceSet, DeletionRules deletionRules, Predicate<Resource> readOnly) {
		super(adapterFactory, stack, resourceSet != null ? resourceSet : new ResourceSetImpl());
		this.commands = new VernacularCommands(deletionRules);
		this.readOnly = readOnly != null ? readOnly : resource -> false;
	}

	@Override
	public VernacularCommands getCommands() {
		return commands;
	}

	@Override
	public boolean isReadOnly(Resource resource) {
		return readOnly.test(resource) || super.isReadOnly(resource);
	}

	@Override
	public Command createCommand(Class<? extends Command> commandClass, CommandParameter commandParameter) {
		return commands.createCommand(this, commandClass, commandParameter, super::createCommand);
	}
}
