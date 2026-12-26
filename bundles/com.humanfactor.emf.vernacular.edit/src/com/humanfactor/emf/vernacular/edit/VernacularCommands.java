/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.AbstractCommand;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.CopyCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.InitializeCopyCommand;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.PasteFromClipboardCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.ReplaceCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.vernacular.edit.behavior.AssignCommand;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.delete.SafeDeleteCommand;
import com.humanfactor.emf.vernacular.edit.policy.CopyPolicy;
import com.humanfactor.emf.vernacular.edit.policy.DropPolicy;
import com.humanfactor.emf.vernacular.edit.policy.EditGuard;
import com.humanfactor.emf.vernacular.edit.policy.PastePolicy;
import com.humanfactor.emf.vernacular.edit.policy.PolicyDropCommand;
import com.humanfactor.emf.vernacular.edit.policy.PolicyPasteCommand;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * The commands Vernacular makes for an editing domain, whatever its kind:
 * {@link VernacularEditingDomain}, or a transactional domain.
 * <ul>
 * <li>Delete makes a {@link SafeDeleteCommand} with the
 * {@link DeletionRules}, so EMF's Delete action follows them.</li>
 * <li>Commands on a selection, such as cut, copy and remove, take group and
 * partition nodes in it to mean their values.</li>
 * <li>Drops, copies and pastes follow the {@link Interaction}'s policies
 * ({@link #setInteraction}) before the item providers'.</li>
 * <li>EMF's Set, Add, Remove, Move and Delete commands are named for Undo and
 * Redo from display names and labels.</li>
 * <li>Setting a derived value that a {@link Behavior} can set makes an
 * {@link AssignCommand}.</li>
 * <li>Commands that would change an object an {@link EditGuard} refuses,
 * such as one another user has locked, can't be executed.</li>
 * <li>Nor can those that would change a containment reference the model says is
 * not changeable: its objects can't be deleted, cut or moved.</li>
 * </ul>
 * A domain overrides {@code createCommand} to call
 * {@link #createCommand(AdapterFactoryEditingDomain, Class, CommandParameter, Standard)}
 * with its superclass's.
 */
public final class VernacularCommands {

	/** A domain's own {@code createCommand}, for the commands Vernacular leaves to it. */
	@FunctionalInterface
	public interface Standard {
		Command createCommand(Class<? extends Command> commandClass, CommandParameter commandParameter);
	}

	private final DeletionRules deletionRules;
	private Interaction interaction = Interaction.fromAnnotations();
	private ValueEditors valueEditors = ValueEditors.fromAnnotations();
	private final List<EditGuard> guards = new CopyOnWriteArrayList<>();
	private EDocumentKeyPolicies keyPolicies = new EDocumentKeyPolicies();
	private Supplier<? extends Notifier> document;

	public VernacularCommands(DeletionRules deletionRules) {
		this.deletionRules = Objects.requireNonNull(deletionRules, "deletionRules");
	}

	/** The commands of a domain that makes Vernacular's, or {@code null}. */
	public static VernacularCommands of(EditingDomain domain) {
		return domain instanceof VernacularDomain vernacular ? vernacular.getCommands() : null;
	}

	public DeletionRules getDeletionRules() {
		return deletionRules;
	}

	/** Sets the drop, copy and paste policies; by default {@link Interaction#fromAnnotations()}. */
	public void setInteraction(Interaction interaction) {
		this.interaction = Objects.requireNonNull(interaction);
	}

	public Interaction getInteraction() {
		return interaction;
	}

	/**
	 * Sets how values are edited and shown as text in the domain's forms,
	 * tables, property sheet, wizards and dialogs; by default
	 * {@link ValueEditors#fromAnnotations()}. {@link ValueEditors#of} finds them.
	 */
	public void setValueEditors(ValueEditors valueEditors) {
		this.valueEditors = Objects.requireNonNull(valueEditors);
	}

	public ValueEditors getValueEditors() {
		return valueEditors;
	}

	/**
	 * Sets which references have keys, for the domain's forms and new-object
	 * wizards to check; by default what the metamodel's {@code eKeys} and
	 * annotations say.
	 *
	 * @param document gives what holds the domain's document, to compare keys
	 *                 that are unique in all of it; {@code null} for the domain's
	 *                 resource set
	 */
	public void setKeyPolicies(EDocumentKeyPolicies policies, Supplier<? extends Notifier> document) {
		this.keyPolicies = Objects.requireNonNull(policies);
		this.document = document;
	}

	public EDocumentKeyPolicies getKeyPolicies() {
		return keyPolicies;
	}

	/** The key policies of a domain, or the metamodel's own for one that isn't Vernacular's. */
	public static EDocumentKeyPolicies keyPoliciesOf(EditingDomain domain) {
		VernacularCommands commands = of(domain);
		return commands == null ? new EDocumentKeyPolicies() : commands.getKeyPolicies();
	}

	/** What holds a domain's document: its resource set, unless {@link #setKeyPolicies} says otherwise. */
	public static Notifier documentOf(EditingDomain domain) {
		VernacularCommands commands = of(domain);
		Notifier document = commands == null || commands.document == null ? null : commands.document.get();
		return document != null ? document : domain.getResourceSet();
	}

	/** Adds a guard: objects it refuses can't be changed through this domain's commands. */
	public void addGuard(EditGuard guard) {
		guards.add(Objects.requireNonNull(guard, "guard"));
	}

	public void removeGuard(EditGuard guard) {
		guards.remove(guard);
	}

	/** Why an object can't be changed, from the first guard that refuses it, or {@code null}. */
	public String refusal(EObject object) {
		if (object == null) {
			return null;
		}
		for (EditGuard guard : guards) {
			String reason = guard.refusal(object);
			if (reason != null) {
				return reason;
			}
		}
		return null;
	}

	/**
	 * Why an object can't be changed, by the guards of the domain that edits
	 * it, or {@code null} if it can or no such domain has guards.
	 */
	public static String refusalFor(Object object) {
		if (!(object instanceof EObject eObject)) {
			return null;
		}
		VernacularCommands commands = of(AdapterFactoryEditingDomain.getEditingDomainFor(eObject));
		return commands == null ? null : commands.refusal(eObject);
	}

	/**
	 * Whether a command would add to, take from or reorder a containment
	 * reference that the model says can't change.
	 */
	private static boolean changesFixed(Class<? extends Command> commandClass, CommandParameter parameter) {
		boolean owned = commandClass == SetCommand.class || commandClass == AddCommand.class
				|| commandClass == RemoveCommand.class || commandClass == MoveCommand.class
				|| commandClass == ReplaceCommand.class;
		if (owned && ownerOf(parameter.getOwner()) != null) {
			Object feature = referenceOf(parameter.getOwner()) != null ? referenceOf(parameter.getOwner())
					: parameter.getFeature();
			return feature instanceof EReference reference && reference.isContainment() && !reference.isChangeable();
		}
		boolean takesOut = commandClass == RemoveCommand.class;
		if (commandClass == DragAndDropCommand.class && parameter.getFeature() instanceof DragAndDropCommand.Detail detail) {
			takesOut = detail.operation == org.eclipse.emf.edit.command.DragAndDropFeedback.DROP_MOVE;
		}
		return takesOut && parameter.getCollection() != null && DeletionPlan.expand(parameter.getCollection()).stream()
				.anyMatch(DeletionPlan::isFixed);
	}

	/** Whether a command would change an object a guard refuses, or what the model fixes. */
	private boolean refused(Class<? extends Command> commandClass, CommandParameter parameter) {
		if (changesFixed(commandClass, parameter)) {
			return true;
		}
		if (guards.isEmpty()) {
			return false;
		}
		boolean changesOwner = commandClass == SetCommand.class || commandClass == AddCommand.class
				|| commandClass == RemoveCommand.class || commandClass == MoveCommand.class
				|| commandClass == ReplaceCommand.class || commandClass == DragAndDropCommand.class
				|| commandClass == PasteFromClipboardCommand.class
				|| commandClass == org.eclipse.emf.edit.command.CreateChildCommand.class;
		if (changesOwner && refusal(ownerOf(parameter.getOwner())) != null) {
			return true;
		}
		// Taking objects out of their containers changes them and their containers.
		boolean takesOut = commandClass == RemoveCommand.class && parameter.getOwner() == null
				|| commandClass == DragAndDropCommand.class;
		if (takesOut && parameter.getCollection() != null) {
			for (Object value : DeletionPlan.expand(parameter.getCollection())) {
				if (value instanceof EObject object && (refusal(object) != null || refusal(object.eContainer()) != null)) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Creates a command for a domain: Vernacular's where it has one, else
	 * {@code standard}'s, the domain's own {@code createCommand}.
	 *
	 * @param domain   the domain the command is for
	 * @param standard the domain's superclass's {@code createCommand}
	 */
	public Command createCommand(AdapterFactoryEditingDomain domain, Class<? extends Command> commandClass,
			CommandParameter commandParameter, Standard standard) {
		Command command = doCreateCommand(domain, commandClass, commandParameter, standard);
		label(domain, command, commandClass, commandParameter);
		return command;
	}

	/**
	 * Names EMF's own Set, Add, Remove, Move and Delete commands from display
	 * names and labels, for Undo and Redo. Shared commands, such as
	 * {@link UnexecutableCommand#INSTANCE}, keep theirs.
	 */
	private static void label(AdapterFactoryEditingDomain domain, Command command, Class<? extends Command> commandClass,
			CommandParameter parameter) {
		// UnexecutableCommand and IdentityCommand are shared, so never renamed.
		if (!(command instanceof AbstractCommand labeled) || command instanceof UnexecutableCommand
				|| command instanceof org.eclipse.emf.common.command.IdentityCommand) {
			return;
		}
		CommandLabels labels = new CommandLabels(domain.getAdapterFactory());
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

	private Command doCreateCommand(AdapterFactoryEditingDomain domain, Class<? extends Command> commandClass,
			CommandParameter commandParameter, Standard standard) {
		if (refused(commandClass, commandParameter)) {
			return commandClass == DragAndDropCommand.class ? refusedDrop(domain, commandParameter)
					: UnexecutableCommand.INSTANCE;
		}
		if (commandClass == DeleteCommand.class) {
			return new SafeDeleteCommand(domain, commandParameter.getCollection(), deletionRules);
		}
		if (commandClass == SetCommand.class && commandParameter.getOwner() instanceof EObject owner
				&& commandParameter.getFeature() instanceof EStructuralFeature feature && feature.isDerived()
				&& Behavior.of(owner) != null && Behavior.of(owner).isAssignable(feature)) {
			return assign(domain, owner, feature, commandParameter);
		}
		if (commandClass == DragAndDropCommand.class) {
			Command drop = policyDrop(domain, commandParameter);
			if (drop != null) {
				return drop;
			}
		} else if (commandClass == InitializeCopyCommand.class) {
			return policyCopy(standard.createCommand(commandClass, commandParameter), commandParameter);
		} else if (commandClass == PasteFromClipboardCommand.class) {
			return policyPaste(domain, standard.createCommand(commandClass, commandParameter), commandParameter);
		}
		Collection<?> collection = commandParameter.getCollection();
		if (commandParameter.getOwner() == null && collection != null && hasNodes(collection)) {
			List<?> values = DeletionPlan.expand(collection);
			commandParameter = new CommandParameter(null, commandParameter.getFeature(), commandParameter.getValue(),
					values, commandParameter.getIndex());
		}
		return standard.createCommand(commandClass, commandParameter);
	}

	/** Sets a derived value that has a function to set it. */
	private static Command assign(AdapterFactoryEditingDomain domain, EObject owner, EStructuralFeature feature,
			CommandParameter parameter) {
		Object value = parameter.getValue() == SetCommand.UNSET_VALUE ? null : parameter.getValue();
		boolean fits = feature.isMany()
				? value == null || value instanceof Collection<?> values && values.stream().allMatch(feature.getEType()::isInstance)
				: value == null || feature.getEType().isInstance(value);
		if (!fits || parameter.getIndex() != CommandParameter.NO_INDEX
				|| owner.eResource() != null && domain.isReadOnly(owner.eResource())) {
			return UnexecutableCommand.INSTANCE;
		}
		return new AssignCommand(owner, feature, feature.isMany() && value == null ? List.of() : value);
	}

	/**
	 * A drop that is refused wherever the pointer is over its target, as drag
	 * and drop feedback, so a viewer shows it can't be dropped there.
	 */
	private static Command refusedDrop(AdapterFactoryEditingDomain domain, CommandParameter parameter) {
		EObject target = ownerOf(parameter.getOwner());
		if (target == null || !(parameter.getFeature() instanceof DragAndDropCommand.Detail detail)) {
			return UnexecutableCommand.INSTANCE;
		}
		List<EObject> objects = new ArrayList<>();
		for (Object object : parameter.getCollection() == null ? List.of()
				: DeletionPlan.expand(parameter.getCollection())) {
			if (object instanceof EObject eObject) {
				objects.add(eObject);
			}
		}
		DropPolicy.Request request = new DropPolicy.Request(domain, target, referenceOf(parameter.getOwner()),
				objects, detail.location, detail.operations, detail.operation);
		return new PolicyDropCommand(r -> DropPolicy.Drop.refuse(), request);
	}

	/** The policy's drop, or {@code null} for the item providers'. */
	private Command policyDrop(AdapterFactoryEditingDomain domain, CommandParameter parameter) {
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
		DropPolicy.Request request = new DropPolicy.Request(domain, target, reference, objects, detail.location,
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
	private Command policyPaste(AdapterFactoryEditingDomain domain, Command paste, CommandParameter parameter) {
		EObject owner = ownerOf(parameter.getOwner());
		PastePolicy policy = owner == null ? null : interaction.getPastePolicy(owner.eClass());
		if (policy == null) {
			return paste;
		}
		EReference reference = referenceOf(parameter.getOwner());
		EStructuralFeature feature = reference != null ? reference
				: parameter.getFeature() instanceof EStructuralFeature f ? f : null;
		Collection<?> clipboard = domain.getClipboard();
		PastePolicy.Request request = new PastePolicy.Request(owner, feature,
				clipboard == null ? List.of() : new ArrayList<>(clipboard));
		return new PolicyPasteCommand(domain, policy, request, paste);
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
