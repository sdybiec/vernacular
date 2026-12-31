/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.delete;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan.Usage;
import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * Deletes objects safely, as one undoable command: it clears references to
 * them from objects that stay, deletes objects that cascade, and cannot be
 * executed while a reference forbids the deletion. The plan is made when the
 * command is first asked whether it can execute; {@link #getPlan()} then
 * tells the user what it will do, or why it cannot.
 * <p>
 * The changes are made with the editing domain's commands, so item providers
 * can still refuse them.
 */
public class SafeDeleteCommand extends CommandWrapper {

	private final EditingDomain domain;
	private final Collection<?> selection;
	private final DeletionRules rules;
	private DeletionPlan plan;
	private List<Object> parents = List.of();
	private boolean done;

	public SafeDeleteCommand(EditingDomain domain, Collection<?> selection, DeletionRules rules) {
		super(Messages.SafeDeleteCommand_label, Messages.SafeDeleteCommand_description);
		this.domain = domain;
		this.selection = List.copyOf(selection);
		this.rules = rules;
	}

	/** The plan for this deletion, made on first use. */
	public DeletionPlan getPlan() {
		if (plan == null) {
			VernacularCommands commands = VernacularCommands.of(domain);
			plan = commands == null ? DeletionPlan.create(selection, rules, domain.getResourceSet())
					: DeletionPlan.create(selection, rules, domain.getResourceSet(), commands::refusal);
		}
		return plan;
	}

	@Override
	protected Command createCommand() {
		DeletionPlan plan = getPlan();
		if (!plan.isAllowed()) {
			return UnexecutableCommand.INSTANCE;
		}
		CompoundCommand command = new CompoundCommand(getLabel(), getDescription());
		clearReferences(plan, command);
		removeRoots(plan, command);
		parents = parentsOf(plan.getRoots());
		return command.unwrap();
	}

	private void clearReferences(DeletionPlan plan, CompoundCommand command) {
		Map<EObject, Map<EReference, List<EObject>>> byOwner = new LinkedHashMap<>();
		for (Usage usage : plan.getClearedReferences()) {
			byOwner.computeIfAbsent(usage.object(), o -> new LinkedHashMap<>())
					.computeIfAbsent(usage.reference(), r -> new ArrayList<>()).add(usage.target());
		}
		byOwner.forEach((owner, references) -> references.forEach((reference, targets) -> {
			if (reference.isMany()) {
				command.append(RemoveCommand.create(domain, owner, reference, targets));
			} else {
				command.append(SetCommand.create(domain, owner, reference,
						reference.isUnsettable() ? SetCommand.UNSET_VALUE : null));
			}
		}));
	}

	private void removeRoots(DeletionPlan plan, CompoundCommand command) {
		// One command per list the roots are in, not one per root.
		Map<Object, Map<EStructuralFeature, List<EObject>>> byOwner = new LinkedHashMap<>();
		List<EObject> resourceRoots = new ArrayList<>();
		for (EObject root : plan.getRoots()) {
			if (root.eContainer() != null) {
				byOwner.computeIfAbsent(root.eContainer(), o -> new LinkedHashMap<>())
						.computeIfAbsent(root.eContainingFeature(), f -> new ArrayList<>()).add(root);
			} else if (root.eResource() != null) {
				resourceRoots.add(root);
			}
		}
		byOwner.forEach((owner, features) -> features.forEach((feature, roots) -> {
			if (feature.isMany()) {
				command.append(RemoveCommand.create(domain, owner, feature, roots));
			} else {
				command.append(SetCommand.create(domain, owner, feature,
						feature.isUnsettable() ? SetCommand.UNSET_VALUE : null));
			}
		}));
		Map<Resource, List<EObject>> byResource = new LinkedHashMap<>();
		for (EObject root : resourceRoots) {
			byResource.computeIfAbsent(root.eResource(), r -> new ArrayList<>()).add(root);
		}
		byResource.forEach((resource, roots) -> command
				.append(new RemoveCommand(domain, resource.getContents(), roots)));
	}

	private List<Object> parentsOf(List<EObject> roots) {
		if (roots.isEmpty()) {
			return List.of();
		}
		Object parent = domain.getParent(roots.get(0));
		if (parent instanceof Partition partition) {
			parent = partition.getParent(partition);
		}
		return parent == null ? List.of() : List.of(parent);
	}

	@Override
	public void execute() {
		super.execute();
		done = true;
	}

	@Override
	public void undo() {
		super.undo();
		done = false;
	}

	@Override
	public void redo() {
		super.redo();
		done = true;
	}

	/** After deleting, the deleted objects' tree parent; after undoing, the restored objects. */
	@Override
	public Collection<?> getAffectedObjects() {
		return done ? parents : plan == null ? List.of() : plan.getRoots();
	}

	@Override
	public Collection<?> getResult() {
		return getAffectedObjects();
	}
}
