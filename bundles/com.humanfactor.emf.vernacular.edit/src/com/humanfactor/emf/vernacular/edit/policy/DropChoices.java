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
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.domain.EditingDomain;

import com.humanfactor.emf.vernacular.edit.CommandLabels;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;

/**
 * What dragging objects to an element of a tree could do, for doing it without
 * dragging: moving, copying and linking them on the element, before it and
 * after it. The commands are the ones a drop there runs, so drop policies,
 * guards and what the model allows apply.
 */
public final class DropChoices {

	/** Where on an element's row a drop on it, before it and after it lands. */
	private static final float ON = 0.5f;
	private static final float BEFORE = 0;
	private static final float AFTER = 1;

	private final EditingDomain domain;
	private final CommandLabels labels;

	/** @param adapterFactory gives the elements' labels */
	public DropChoices(EditingDomain domain, AdapterFactory adapterFactory) {
		this.domain = domain;
		this.labels = new CommandLabels(adapterFactory);
	}

	/**
	 * One thing that can be done.
	 *
	 * @param label     what to call it, such as "Move Here" or "Copy After Emma"
	 * @param operation {@link DragAndDropFeedback#DROP_MOVE}, {@code DROP_COPY}
	 *                  or {@code DROP_LINK}
	 * @param target    the element
	 * @param location  where on the element's row, from 0 (top) to 1 (bottom)
	 * @param objects   what is moved, copied or linked
	 */
	public record Choice(String label, int operation, Object target, float location, Collection<?> objects) {

		public Choice {
			objects = List.copyOf(objects);
		}

		/** The command that does it, made for the model as it is now. */
		public Command createCommand(EditingDomain domain) {
			return DropChoices.command(domain, target, location, operation, objects);
		}
	}

	/**
	 * What can be done, those not refused. A drop policy that decides the same
	 * wherever on the element the drop lands gives one choice.
	 *
	 * @param target  an element of the tree: an object, or a group or partition
	 * @param objects what would be dragged: the tree's selection
	 */
	public List<Choice> of(Object target, Collection<?> objects) {
		List<Choice> choices = new ArrayList<>();
		if (objects.isEmpty()) {
			return choices;
		}
		boolean object = target instanceof EObject;
		for (int operation : new int[] { DragAndDropFeedback.DROP_MOVE, DragAndDropFeedback.DROP_COPY,
				DragAndDropFeedback.DROP_LINK }) {
			Set<String> decided = new HashSet<>();
			for (float location : object ? new float[] { ON, BEFORE, AFTER } : new float[] { ON }) {
				if (operation == DragAndDropFeedback.DROP_MOVE && location == ON && areAlreadyIn(target, objects)) {
					continue;
				}
				Command command = command(domain, target, location, operation, objects);
				try {
					if (!command.canExecute() || !(command instanceof DragAndDropFeedback feedback)
							|| feedback.getOperation() != operation) {
						continue;
					}
					if (command instanceof PolicyDropCommand ? !decided.add(command.getLabel())
							: feedback.getFeedback() != feedbackAt(location)) {
						continue;
					}
					choices.add(new Choice(verb(operation) + (location == ON ? " Here"
							: (location == BEFORE ? " Before " : " After ") + labels.some(List.of(target))),
							operation, target, location, objects));
				} finally {
					command.dispose();
				}
			}
		}
		return choices;
	}

	/** Why nothing can be done with objects at an element, to follow "Can't drop here:". */
	public String getRefusal(Object target, Collection<?> objects) {
		Object owner = target instanceof FeatureGroup group ? group.getOwner() : target;
		String refusal = VernacularCommands.refusalFor(owner);
		if (refusal != null) {
			return labels.some(List.of(owner)) + " is " + refusal;
		}
		for (Object object : objects) {
			if (VernacularCommands.refusalFor(object) != null) {
				return labels.some(List.of(object)) + " is " + VernacularCommands.refusalFor(object);
			}
		}
		for (Object at = owner; at instanceof EObject object; at = object.eContainer()) {
			if (objects.contains(at)) {
				return labels.some(List.of(at)) + " can't go inside itself";
			}
		}
		if (areAlreadyIn(target, objects)) {
			return "they are already there";
		}
		return (owner instanceof EObject ? labels.some(List.of(owner)) : "This") + " has no place for "
				+ labels.some(objects);
	}

	/** What the objects are called in a sentence: the label of one, or how many there are of which class. */
	public String getName(Collection<?> objects) {
		return labels.some(objects);
	}

	private static Command command(EditingDomain domain, Object target, float location, int operation,
			Collection<?> objects) {
		// Only the operation asked for is allowed, so a move that can't be done doesn't become a copy.
		return DragAndDropCommand.create(domain, target, location, operation, operation, objects);
	}

	/** Moving objects on what contains them already would only take them to the end of its list. */
	private static boolean areAlreadyIn(Object target, Collection<?> objects) {
		if (target instanceof EObject owner) {
			return objects.stream().allMatch(each -> each instanceof EObject object && object.eContainer() == owner);
		}
		return target instanceof FeatureGroup group && objects.stream().allMatch(each -> each instanceof EObject object
				&& object.eContainer() == group.getOwner() && object.eContainmentFeature() == group.getReference());
	}

	private static int feedbackAt(float location) {
		return location == ON ? DragAndDropFeedback.FEEDBACK_SELECT
				: location == BEFORE ? DragAndDropFeedback.FEEDBACK_INSERT_BEFORE
						: DragAndDropFeedback.FEEDBACK_INSERT_AFTER;
	}

	private static String verb(int operation) {
		return switch (operation) {
		case DragAndDropFeedback.DROP_MOVE -> "Move";
		case DragAndDropFeedback.DROP_COPY -> "Copy";
		default -> "Link";
		};
	}
}
