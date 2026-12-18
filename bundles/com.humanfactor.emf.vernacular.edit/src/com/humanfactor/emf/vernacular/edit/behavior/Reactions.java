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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * Runs a {@link Behavior}'s reactions for the models of an editing domain.
 * <p>
 * Its command stack tells it when it starts and ends executing, undoing and
 * redoing a command: a {@link ReactiveCommandStack} does, and a model
 * document does for Bindery's command stack. Then:
 * <ul>
 * <li>While a command executes, the changes it makes are recorded. When it
 * ends, each change's reactions are asked for a command, which is executed
 * at once, as a command of its own. The changes those make are reacted to in
 * turn, for at most {@value #MAX_ROUNDS} rounds, and each reaction runs at
 * most once per object in one cascade, so a cycle stops.</li>
 * <li>Undoing the command first undoes its reactions, last first; redoing it
 * then redoes them in order. The command stack holds the command alone, so
 * one Undo reverts both.</li>
 * <li>Undo and redo themselves cause no reactions.</li>
 * <li>A change made outside any command is reacted to at once, each
 * reaction executed on the domain's command stack as its own undo
 * entry.</li>
 * <li>While {@linkplain #setPaused(boolean) paused}, changes cause no
 * reactions: a shared model's document pauses them while another user's
 * commit arrives, whose reactions that user's application already ran.</li>
 * </ul>
 * Objects already in the models when it is attached, such as a loaded model,
 * cause no reactions until they change.
 */
public final class Reactions {

	/** How many rounds of reactions to reactions one change can cause. */
	public static final int MAX_ROUNDS = 16;

	/** What a command stack is doing. */
	public enum Kind {
		EXECUTE, UNDO, REDO
	}

	private final EditingDomain domain;
	private final Behavior behavior;
	private final Recorder recorder = new Recorder();
	private final Map<Command, List<Command>> reactionsOf = new WeakHashMap<>();
	private final List<Notification> pending = new ArrayList<>();
	private int depth;
	private boolean replaying;
	private boolean reacting;
	private volatile boolean paused;

	private Reactions(EditingDomain domain, Behavior behavior) {
		this.domain = domain;
		this.behavior = behavior;
	}

	/** Starts running a behavior's reactions for the models in a domain's resource set. */
	public static Reactions attach(EditingDomain domain, Behavior behavior) {
		Reactions reactions = new Reactions(Objects.requireNonNull(domain, "domain"),
				Objects.requireNonNull(behavior, "behavior"));
		domain.getResourceSet().eAdapters().add(reactions.recorder);
		return reactions;
	}

	/** Stops running reactions. */
	public void detach() {
		domain.getResourceSet().eAdapters().remove(recorder);
		pending.clear();
		reactionsOf.clear();
	}

	/**
	 * Pauses or resumes reactions: while paused, changes are neither reacted to
	 * nor recorded for the command that makes them.
	 */
	public void setPaused(boolean paused) {
		this.paused = paused;
	}

	/** Whether reactions are paused. */
	public boolean isPaused() {
		return paused;
	}

	/** The reactions executed after a command, in the order they ran; empty if none. */
	public List<Command> getReactions(Command command) {
		List<Command> ran = reactionsOf.get(command);
		return ran == null ? List.of() : List.copyOf(ran);
	}

	/** The command stack is starting to execute, undo or redo a command. */
	public void started(Kind kind, Command command) {
		if (depth++ > 0) {
			return;
		}
		if (kind == Kind.EXECUTE) {
			pending.clear();
		} else {
			replaying = true;
			if (kind == Kind.UNDO) {
				List<Command> ran = reactionsOf.get(command);
				if (ran != null) {
					for (int i = ran.size() - 1; i >= 0; i--) {
						if (ran.get(i).canUndo()) {
							ran.get(i).undo();
						}
					}
				}
			}
		}
	}

	/**
	 * The command stack has ended executing, undoing or redoing a command;
	 * {@code done} says whether it did so.
	 */
	public void ended(Kind kind, Command command, boolean done) {
		if (depth == 0 || --depth > 0) {
			return;
		}
		if (kind == Kind.EXECUTE) {
			List<Notification> changes = new ArrayList<>(pending);
			pending.clear();
			if (done && command != null) {
				List<Command> ran = cascade(changes, false);
				if (!ran.isEmpty()) {
					reactionsOf.put(command, ran);
				}
			}
			return;
		}
		try {
			if (kind == Kind.REDO && done) {
				List<Command> ran = reactionsOf.get(command);
				if (ran != null) {
					ran.forEach(Command::redo);
				}
			}
		} finally {
			replaying = false;
		}
	}

	/**
	 * Runs the reactions to some changes, and to the changes those make, and
	 * returns the commands that ran. Outside a command, each is executed on
	 * the domain's command stack.
	 */
	private List<Command> cascade(List<Notification> changes, boolean onStack) {
		List<Command> ran = new ArrayList<>();
		Set<List<Object>> seen = new HashSet<>();
		List<Notification> round = changes;
		boolean wasReacting = reacting;
		reacting = true;
		try {
			for (int rounds = 0; !round.isEmpty(); rounds++) {
				if (rounds == MAX_ROUNDS) {
					EcorePlugin.INSTANCE.log("Reactions stopped after " + MAX_ROUNDS + " rounds: "
							+ describe(round.get(0)));
					break;
				}
				pending.clear();
				for (Notification change : round) {
					EObject object = (EObject) change.getNotifier();
					EStructuralFeature feature = (EStructuralFeature) change.getFeature();
					for (Behavior.Reaction reaction : behavior.getReactions(feature)) {
						if (!seen.add(List.of(object, reaction))) {
							continue; // a reaction runs once per object in a cascade, so a cycle stops
						}
						Command command = reaction.react(domain, object, change);
						if (command == null) {
							continue;
						}
						if (onStack) {
							domain.getCommandStack().execute(command);
							ran.add(command);
						} else if (command.canExecute()) {
							command.execute();
							ran.add(command);
						} else {
							command.dispose();
						}
					}
				}
				round = new ArrayList<>(pending);
			}
		} finally {
			pending.clear();
			reacting = wasReacting;
		}
		return ran;
	}

	private static String describe(Notification change) {
		EStructuralFeature feature = (EStructuralFeature) change.getFeature();
		return feature.getEContainingClass().getName() + "." + feature.getName() + " keeps changing";
	}

	/** Records the changes that have reactions. */
	private final class Recorder extends EContentAdapter {

		@Override
		public void notifyChanged(Notification notification) {
			super.notifyChanged(notification);
			if (notification.isTouch() || replaying || paused || !(notification.getNotifier() instanceof EObject)
					|| !(notification.getFeature() instanceof EStructuralFeature feature)
					|| behavior.getReactions(feature).isEmpty()) {
				return;
			}
			if (depth > 0 || reacting) {
				pending.add(notification);
			} else {
				cascade(List.of(notification), true);
			}
		}

		@Override
		protected boolean resolve() {
			return false;
		}
	}
}
