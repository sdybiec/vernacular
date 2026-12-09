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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.AbstractCommand;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.CopyCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.InitializeCopyCommand;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.PasteFromClipboardCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.vernacular.edit.delete.DeletionPlan;
import org.vernacular.edit.delete.DeletionRules;
import org.vernacular.edit.delete.SafeDeleteCommand;
import org.vernacular.edit.policy.CopyPolicy;
import org.vernacular.edit.policy.DropPolicy;
import org.vernacular.edit.policy.PastePolicy;
import org.vernacular.edit.policy.PolicyDropCommand;
import org.vernacular.edit.policy.PolicyPasteCommand;

/**
 * An editing domain for models shown with a {@link PresentationAdapterFactory}.
 * <ul>
 * <li>Delete makes a {@link SafeDeleteCommand} with the domain's
 * {@link DeletionRules}, so EMF's Delete action follows them.</li>
 * <li>Commands on a selection, such as cut, copy and remove, take group and
 * partition nodes in it to mean their values.</li>
 * <li>Drops, copies and pastes follow the {@link Interaction}'s policies
 * ({@link #setInteraction}) before the item providers'.</li>
 * </ul>
 */
public class VernacularEditingDomain extends AdapterFactoryEditingDomain {

	private final DeletionRules deletionRules;
	private Interaction interaction = Interaction.fromAnnotations();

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

	/** Sets the drop, copy and paste policies; by default {@link Interaction#fromAnnotations()}. */
	public void setInteraction(Interaction interaction) {
		this.interaction = java.util.Objects.requireNonNull(interaction);
	}

	public Interaction getInteraction() {
		return interaction;
	}

	@Override
	public Command createCommand(Class<? extends Command> commandClass, CommandParameter commandParameter) {
		Command command = doCreateCommand(commandClass, commandParameter);
		label(command, commandClass, commandParameter);
		return command;
	}

	/**
	 * Names EMF's own Set, Add, Remove, Move and Delete commands from display
	 * names and labels, for Undo and Redo. Shared commands, such as
	 * {@link UnexecutableCommand#INSTANCE}, keep theirs.
	 */
	private void label(Command command, Class<? extends Command> commandClass, CommandParameter parameter) {
		// UnexecutableCommand and IdentityCommand are shared, so never renamed.
		if (!(command instanceof AbstractCommand labeled) || command instanceof UnexecutableCommand
				|| command instanceof org.eclipse.emf.common.command.IdentityCommand) {
			return;
		}
		CommandLabels labels = new CommandLabels(getAdapterFactory());
		EObject owner = ownerOf(parameter.getOwner());
		Collection<?> collection = parameter.getCollection() == null ? List.of()
				: hasNodes(parameter.getCollection()) ? DeletionPlan.expand(parameter.getCollection())
						: parameter.getCollection();
		String text = null;
		if (commandClass == SetCommand.class && owner != null) {
			EStructuralFeature feature = referenceOf(parameter.getOwner()) != null
					? referenceOf(parameter.getOwner())
					: parameter.getFeature() instanceof EStructuralFeature f ? f : null;
			text = feature == null ? null : labels.set(owner, feature);
		} else if (commandClass == AddCommand.class && !collection.isEmpty()) {
			text = labels.add(owner, collection);
		} else if (commandClass == RemoveCommand.class && !collection.isEmpty()) {
			text = labels.remove(owner, collection);
		} else if (commandClass == MoveCommand.class && parameter.getValue() != null) {
			text = labels.move(parameter.getValue());
		} else if (commandClass == DeleteCommand.class && !collection.isEmpty()) {
			text = labels.delete(collection);
		}
		if (text != null) {
			labeled.setLabel(text);
		}
	}

	private Command doCreateCommand(Class<? extends Command> commandClass, CommandParameter commandParameter) {
		if (commandClass == DeleteCommand.class) {
			return new SafeDeleteCommand(this, commandParameter.getCollection(), deletionRules);
		}
		if (commandClass == DragAndDropCommand.class) {
			Command drop = policyDrop(commandParameter);
			if (drop != null) {
				return drop;
			}
		} else if (commandClass == InitializeCopyCommand.class) {
			return policyCopy(super.createCommand(commandClass, commandParameter), commandParameter);
		} else if (commandClass == PasteFromClipboardCommand.class) {
			return policyPaste(super.createCommand(commandClass, commandParameter), commandParameter);
		}
		Collection<?> collection = commandParameter.getCollection();
		if (commandParameter.getOwner() == null && collection != null && hasNodes(collection)) {
			List<?> values = DeletionPlan.expand(collection);
			commandParameter = new CommandParameter(null, commandParameter.getFeature(), commandParameter.getValue(),
					values, commandParameter.getIndex());
		}
		return super.createCommand(commandClass, commandParameter);
	}

	/** The policy's drop, or {@code null} for the item providers'. */
	private Command policyDrop(CommandParameter parameter) {
		EObject target = ownerOf(parameter.getOwner());
		DropPolicy policy = target == null ? null : interaction.getDropPolicy(target.eClass());
		if (policy == null || parameter.getCollection() == null
				|| !(parameter.getFeature() instanceof DragAndDropCommand.Detail detail)) {
			return null;
		}
		List<EObject> objects = new ArrayList<>();
		for (Object object : DeletionPlan.expand(parameter.getCollection())) {
			if (!(object instanceof EObject eObject)) {
				return null;
			}
			objects.add(eObject);
		}
		EReference reference = referenceOf(parameter.getOwner());
		DropPolicy.Request request = new DropPolicy.Request(this, target, reference, objects, detail.location,
				detail.operations, detail.operation);
		if (policy.drop(request) == null) {
			return null;
		}
		return new PolicyDropCommand(r -> {
			DropPolicy.Drop drop = policy.drop(r);
			return drop != null ? drop : DropPolicy.Drop.refuse();
		}, request);
	}

	/** The copy initialization, followed by the copy policy for the copied object's class. */
	private Command policyCopy(Command initialize, CommandParameter parameter) {
		if (!(parameter.getOwner() instanceof EObject original)
				|| !(parameter.getValue() instanceof CopyCommand.Helper helper)) {
			return initialize;
		}
		CopyPolicy policy = interaction.getCopyPolicy(original.eClass());
		if (policy == null) {
			return initialize;
		}
		return new CommandWrapper(initialize) {
			@Override
			public void execute() {
				super.execute();
				EObject copy = helper.getCopy(original);
				if (copy != null) {
					policy.apply(original, copy);
				}
			}
		};
	}

	/** The paste, kept by the paste policy for the class pasted into. */
	private Command policyPaste(Command paste, CommandParameter parameter) {
		EObject owner = ownerOf(parameter.getOwner());
		PastePolicy policy = owner == null ? null : interaction.getPastePolicy(owner.eClass());
		if (policy == null) {
			return paste;
		}
		EReference reference = referenceOf(parameter.getOwner());
		EStructuralFeature feature = reference != null ? reference
				: parameter.getFeature() instanceof EStructuralFeature f ? f : null;
		Collection<?> clipboard = getClipboard();
		PastePolicy.Request request = new PastePolicy.Request(owner, feature,
				clipboard == null ? List.of() : new ArrayList<>(clipboard));
		return new PolicyPasteCommand(this, policy, request, paste);
	}

	/** An object, or the owner of a group or partition node. */
	private static EObject ownerOf(Object owner) {
		if (owner instanceof EObject object) {
			return object;
		}
		if (owner instanceof FeatureGroup group) {
			return group.getOwner();
		}
		if (owner instanceof Partition partition) {
			return partition.getGroup().getOwner();
		}
		return null;
	}

	/** The reference of a group or partition node, or {@code null}. */
	private static EReference referenceOf(Object owner) {
		if (owner instanceof FeatureGroup group) {
			return group.getReference();
		}
		if (owner instanceof Partition partition) {
			return partition.getGroup().getReference();
		}
		return null;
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
