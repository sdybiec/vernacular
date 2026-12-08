/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit;

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.vernacular.edit.delete.DeletionPlan;
import org.vernacular.edit.delete.DeletionRules;
import org.vernacular.edit.delete.SafeDeleteCommand;

/**
 * An editing domain for models shown with a {@link PresentationAdapterFactory}.
 * <ul>
 * <li>Delete makes a {@link SafeDeleteCommand} with the domain's
 * {@link DeletionRules}, so EMF's Delete action follows them.</li>
 * <li>Commands on a selection, such as cut, copy and remove, take group and
 * partition nodes in it to mean their values.</li>
 * </ul>
 */
public class VernacularEditingDomain extends AdapterFactoryEditingDomain {

	private final DeletionRules deletionRules;

	public VernacularEditingDomain(AdapterFactory adapterFactory, CommandStack commandStack,
			DeletionRules deletionRules) {
		super(adapterFactory, commandStack);
		this.deletionRules = deletionRules;
	}

	public VernacularEditingDomain(AdapterFactory adapterFactory, CommandStack commandStack,
			ResourceSet resourceSet, DeletionRules deletionRules) {
		super(adapterFactory, commandStack, resourceSet);
		this.deletionRules = deletionRules;
	}

	public DeletionRules getDeletionRules() {
		return deletionRules;
	}

	@Override
	public Command createCommand(Class<? extends Command> commandClass, CommandParameter commandParameter) {
		if (commandClass == DeleteCommand.class) {
			return new SafeDeleteCommand(this, commandParameter.getCollection(), deletionRules);
		}
		Collection<?> collection = commandParameter.getCollection();
		if (commandParameter.getOwner() == null && collection != null && hasNodes(collection)) {
			List<?> values = DeletionPlan.expand(collection);
			commandParameter = new CommandParameter(null, commandParameter.getFeature(), commandParameter.getValue(),
					values, commandParameter.getIndex());
		}
		return super.createCommand(commandClass, commandParameter);
	}

	private static boolean hasNodes(Collection<?> collection) {
		for (Object item : collection) {
			if (item instanceof FeatureGroup || item instanceof Partition) {
				return true;
			}
		}
		return false;
	}
}
