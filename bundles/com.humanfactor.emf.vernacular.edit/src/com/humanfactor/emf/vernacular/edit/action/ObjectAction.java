/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.action;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandWrapper;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.behavior.OperationArguments;
import com.humanfactor.emf.vernacular.edit.behavior.OperationCommand;
import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * Something a user can do with selected model objects, declared once and
 * shown wherever they are selected: in context menus, and as an Eclipse
 * command with a key binding.
 *
 * <p>
 * An action applies to objects of a class and its subclasses, or to objects a
 * predicate accepts, which can share no class. It runs on one object, several,
 * or either; it can be hidden or disabled for a selection, with a reason; and
 * its effect is an EMF command, run as one undoable change:
 *
 * <pre>
 * ObjectAction.on(BOOK, "check-out", "Check Out")
 *         .enabledWhen(books -&gt; books.stream().allMatch(Library::onShelf) ? null : "A book is out")
 *         .command((domain, book) -&gt; checkOut(domain, book));
 * </pre>
 *
 * Instances are immutable: each {@code with} method returns a new action.
 */
public final class ObjectAction {

	/** How many objects an action runs on. */
	public enum Selection {
		/** Exactly one. */
		ONE,
		/** Two or more. */
		SEVERAL,
		/** One or more. */
		ANY;

		/** Whether a selection of this many objects fits. */
		public boolean accepts(int count) {
			return switch (this) {
			case ONE -> count == 1;
			case SEVERAL -> count > 1;
			case ANY -> count > 0;
			};
		}
	}

	private final String id;
	private final String label;
	private final EClass eClass;
	private final Predicate<? super EObject> matches;
	private final Selection selection;
	private final Predicate<? super List<EObject>> visible;
	private final Function<? super List<EObject>, String> disabledReason;
	private final BiFunction<? super EditingDomain, ? super EObject, ? extends Command> forOne;
	private final BiFunction<? super EditingDomain, ? super List<EObject>, ? extends Command> forSeveral;
	private final String group;
	private final String submenu;
	private final int order;
	private String undoLabel;
	private boolean selectsAffected;
	private Object image;
	private EOperation operation;
	/** What the action does without a command, if it doesn't change the model. */
	private BiConsumer<? super EditingDomain, ? super List<EObject>> perform;

	private ObjectAction(String id, String label, EClass eClass, Predicate<? super EObject> matches,
			Selection selection, Predicate<? super List<EObject>> visible,
			Function<? super List<EObject>, String> disabledReason,
			BiFunction<? super EditingDomain, ? super EObject, ? extends Command> forOne,
			BiFunction<? super EditingDomain, ? super List<EObject>, ? extends Command> forSeveral, String group,
			String submenu, int order) {
		this.id = Objects.requireNonNull(id, "id");
		this.label = Objects.requireNonNull(label, "label");
		if (id.isBlank()) {
			throw new IllegalArgumentException("An action needs an id");
		}
		this.eClass = eClass;
		this.matches = matches;
		this.selection = Objects.requireNonNull(selection, "selection");
		this.visible = visible;
		this.disabledReason = disabledReason;
		this.forOne = forOne;
		this.forSeveral = forSeveral;
		this.group = group;
		this.submenu = submenu;
		this.order = order;
	}

	/** An action on objects of a class and its subclasses. */
	public static ObjectAction on(EClass eClass, String id, String label) {
		return new ObjectAction(id, label, Objects.requireNonNull(eClass, "eClass"), null, Selection.ANY, null, null,
				null, null, null, null, 0);
	}

	/**
	 * An action that runs an operation on objects of its class, named after
	 * it, as an {@link OperationCommand} that undo reverts. An operation
	 * without parameters runs on any number of objects, one call each; one
	 * with parameters runs on one object, with the arguments
	 * {@link #createCommand(EditingDomain, List, List)} is given, which a user
	 * interface asks for with {@link OperationArguments}.
	 */
	public static ObjectAction forOperation(EOperation operation) {
		EClass owner = Objects.requireNonNull(operation.getEContainingClass(), "the operation's class");
		String label = DisplayNames.name(operation);
		ObjectAction action = on(owner, "operation:" + owner.getName() + "." + operation.getName(), label)
				.withSelection(operation.getEParameters().isEmpty() ? Selection.ANY : Selection.ONE)
				.command((domain, object) -> new OperationCommand(object, operation, List.of(), label));
		action.operation = operation;
		return action;
	}

	/** An action on objects a predicate accepts, whatever their class. */
	public static ObjectAction matching(Predicate<? super EObject> matches, String id, String label) {
		return new ObjectAction(id, label, null, Objects.requireNonNull(matches, "matches"), Selection.ANY, null,
				null, null, null, null, null, 0);
	}

	private ObjectAction copy(Selection selection, Predicate<? super List<EObject>> visible,
			Function<? super List<EObject>, String> disabledReason,
			BiFunction<? super EditingDomain, ? super EObject, ? extends Command> forOne,
			BiFunction<? super EditingDomain, ? super List<EObject>, ? extends Command> forSeveral, String group,
			String submenu, int order) {
		ObjectAction copy = new ObjectAction(id, label, eClass, matches, selection, visible, disabledReason, forOne,
				forSeveral, group, submenu, order);
		copy.undoLabel = undoLabel;
		copy.operation = operation;
		copy.perform = perform;
		copy.selectsAffected = selectsAffected;
		copy.image = image;
		return copy;
	}

	/**
	 * This action, naming its command for Undo with a label template on one
	 * object, such as {@code "Check Out {title}"}; on several objects the name
	 * is the action's label and how many, such as "Check Out 3 Books". Without
	 * one, the command is named with the action's label.
	 */
	public ObjectAction withUndoLabel(String template) {
		if (eClass != null) {
			// Reports a wrong template now rather than when the action runs.
			com.humanfactor.emf.vernacular.edit.label.LabelTemplate.compile(template, eClass);
		}
		ObjectAction copy = copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
		copy.undoLabel = template;
		return copy;
	}

	/**
	 * This action, after which the view it was chosen in selects what its
	 * command affected, such as an object it created, as New Child does.
	 */
	public ObjectAction selectingAffected() {
		ObjectAction copy = copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
		copy.selectsAffected = true;
		return copy;
	}

	/**
	 * This action, with an icon beside it in menus.
	 *
	 * @param image anything EMF's image registry accepts, such as a URL or an
	 *              EMF URI, or {@code null} for none
	 */
	public ObjectAction withImage(Object image) {
		ObjectAction copy = copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
		copy.image = image;
		return copy;
	}

	/** The action's icon, or {@code null} if it has none. */
	public Object getImage() {
		return image;
	}

	/** Whether what the action's command affected is selected afterwards. */
	public boolean selectsAffected() {
		return selectsAffected;
	}

	public String getUndoLabel() {
		return undoLabel;
	}

	/**
	 * The name of the action's command on a selection, for Undo.
	 *
	 * @throws IllegalArgumentException if the undo label template is wrong for
	 *                                  the object's class
	 */
	public String undoLabel(EditingDomain domain, List<EObject> objects) {
		if (undoLabel == null || objects.isEmpty()) {
			return label;
		}
		com.humanfactor.emf.vernacular.edit.CommandLabels labels = new com.humanfactor.emf.vernacular.edit.CommandLabels(
				domain instanceof org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain afed
						? afed.getAdapterFactory()
						: new org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory());
		if (objects.size() > 1) {
			return label + " " + labels.some(objects);
		}
		EObject object = objects.get(0);
		return com.humanfactor.emf.vernacular.edit.label.LabelTemplate.compile(undoLabel, object.eClass()).render(object,
				labels::valueText);
	}

	/** This action, run on one object only, several only, or either. */
	public ObjectAction withSelection(Selection selection) {
		return copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
	}

	/** This action, shown only for selections the predicate accepts. */
	public ObjectAction visibleWhen(Predicate<? super List<EObject>> visible) {
		return copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
	}

	/**
	 * This action, enabled only for selections for which the function returns
	 * {@code null}; anything else is the reason it is disabled, shown to the
	 * user.
	 */
	public ObjectAction enabledWhen(Function<? super List<EObject>, String> disabledReason) {
		return copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
	}

	/**
	 * This action, with the command for one object. Several objects get one
	 * such command each, run together, unless {@link #commandForSeveral} is
	 * given too.
	 */
	public ObjectAction command(BiFunction<? super EditingDomain, ? super EObject, ? extends Command> forOne) {
		return copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
	}

	/**
	 * This action, doing something that doesn't change the model instead of
	 * running a command: nothing is added to Undo, and it runs whatever
	 * {@link com.humanfactor.emf.vernacular.edit.policy.EditGuard}s say of the objects, such as
	 * taking or releasing locks.
	 */
	public ObjectAction performing(BiConsumer<? super EditingDomain, ? super List<EObject>> perform) {
		ObjectAction copy = copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
		copy.perform = Objects.requireNonNull(perform, "perform");
		return copy;
	}

	/** Whether the action changes the model, through a command; false if it is {@linkplain #performing performing}. */
	public boolean changesModel() {
		return perform == null;
	}

	/**
	 * Runs an action that doesn't change the model on a selection.
	 *
	 * @throws IllegalStateException if it {@linkplain #changesModel changes the model}: run its command instead
	 */
	public void perform(EditingDomain domain, List<EObject> objects) {
		if (perform == null) {
			throw new IllegalStateException(id + " changes the model: run its command");
		}
		perform.accept(domain, List.copyOf(objects));
	}

	/** This action, with the command for two or more objects. */
	public ObjectAction commandForSeveral(
			BiFunction<? super EditingDomain, ? super List<EObject>, ? extends Command> forSeveral) {
		return copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
	}

	/**
	 * This action, placed in a menu group, in a submenu of that group if
	 * {@code submenu} isn't {@code null}, and in order among the group's
	 * actions (then by label).
	 */
	public ObjectAction placed(String group, String submenu, int order) {
		return copy(selection, visible, disabledReason, forOne, forSeveral, group, submenu, order);
	}

	public String getId() {
		return id;
	}

	public String getLabel() {
		return label;
	}

	/** The class it applies to, or {@code null} if a predicate decides. */
	public EClass getEClass() {
		return eClass;
	}

	public Selection getSelection() {
		return selection;
	}

	/** The menu group, or {@code null} for the menu's default. */
	public String getGroup() {
		return group;
	}

	/** The submenu's text, or {@code null} for none. */
	public String getSubmenu() {
		return submenu;
	}

	public int getOrder() {
		return order;
	}

	/**
	 * Whether the action is offered for a selection: it fits the selection's
	 * size, every object is of its class or accepted by its predicate, and it
	 * is visible.
	 */
	public boolean appliesTo(List<EObject> objects) {
		if (!selection.accepts(objects.size())) {
			return false;
		}
		for (EObject object : objects) {
			if (eClass != null ? !eClass.isInstance(object) : !matches.test(object)) {
				return false;
			}
		}
		return visible == null || visible.test(objects);
	}

	/**
	 * Why the action can't run on a selection it applies to, or {@code null}
	 * if it can.
	 */
	public String whyDisabled(List<EObject> objects) {
		if (perform == null && forOne == null && (forSeveral == null || objects.size() == 1)) {
			return Messages.ObjectAction_nothingToDo;
		}
		return disabledReason == null ? null : disabledReason.apply(objects);
	}

	/** The operation the action runs, or {@code null} if it is not an operation's action. */
	public EOperation getOperation() {
		return operation;
	}

	/** Whether running the action needs arguments: it runs an operation with parameters. */
	public boolean needsArguments() {
		return operation != null && !operation.getEParameters().isEmpty();
	}

	/**
	 * The command that runs an operation's action on one object with
	 * arguments, in the order of the operation's parameters; for any other
	 * action, the command {@link #createCommand(EditingDomain, List)} gives.
	 */
	public Command createCommand(EditingDomain domain, List<EObject> objects, List<?> arguments) {
		if (!needsArguments()) {
			return createCommand(domain, objects);
		}
		if (objects.size() != 1) {
			return UnexecutableCommand.INSTANCE;
		}
		Command command = new OperationCommand(objects.get(0), operation, arguments, label);
		String name = undoLabel(domain, objects);
		return name.equals(command.getLabel()) ? command : new CommandWrapper(name, null, command);
	}

	/**
	 * The command that runs the action on a selection, labeled with the
	 * action's label: the command for one object, the command for several, or
	 * one per object run together.
	 *
	 * @throws IllegalStateException if the action {@linkplain #needsArguments needs arguments}
	 */
	public Command createCommand(EditingDomain domain, List<EObject> objects) {
		if (needsArguments()) {
			throw new IllegalStateException(id + " needs arguments");
		}
		Command command;
		if (objects.size() > 1 && forSeveral != null) {
			command = forSeveral.apply(domain, List.copyOf(objects));
		} else if (objects.size() == 1 && forOne != null) {
			command = forOne.apply(domain, objects.get(0));
		} else {
			List<Command> commands = new ArrayList<>();
			for (EObject object : objects) {
				commands.add(forOne.apply(domain, object));
			}
			CompoundCommand compound = new CompoundCommand(CompoundCommand.MERGE_COMMAND_ALL, label);
			commands.forEach(compound::append);
			command = compound;
		}
		if (command == null) {
			return UnexecutableCommand.INSTANCE;
		}
		String name = undoLabel(domain, objects);
		return name.equals(command.getLabel()) ? command : new CommandWrapper(name, null, command);
	}

	@Override
	public String toString() {
		return "ObjectAction[" + id + "]";
	}
}
