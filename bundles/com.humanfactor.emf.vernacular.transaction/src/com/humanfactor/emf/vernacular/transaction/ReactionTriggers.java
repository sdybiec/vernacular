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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.eclipse.emf.transaction.NotificationFilter;
import org.eclipse.emf.transaction.ResourceSetChangeEvent;
import org.eclipse.emf.transaction.ResourceSetListenerImpl;
import org.eclipse.emf.transaction.Transaction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.behavior.Reactions;

/**
 * A {@link Behavior}'s reactions as EMF Transaction triggers: as a
 * transaction is about to commit, the reactions to its changes make their
 * commands, which join it. The stack keeps them with the command that caused
 * them, so one Undo takes back the change and its reactions, as without
 * transactions.
 * <p>
 * A reaction's own changes are offered to the reactions again, as their
 * triggers' transactions commit. In one cascade a reaction runs once per
 * object, so a cycle stops, and the cascade stops after
 * {@link Reactions#MAX_ROUNDS} rounds.
 */
final class ReactionTriggers extends ResourceSetListenerImpl {

	private final Behavior behavior;
	/** The reactions run and the rounds taken in each cascade, by the transaction it began in. */
	private final Map<Transaction, Cascade> cascades = new WeakHashMap<>();

	ReactionTriggers(Behavior behavior) {
		super(NotificationFilter.NOT_TOUCH);
		this.behavior = behavior;
	}

	@Override
	public boolean isPrecommitOnly() {
		return true;
	}

	@Override
	public Command transactionAboutToCommit(ResourceSetChangeEvent event) {
		List<Notification> changes = new ArrayList<>();
		for (Notification change : event.getNotifications()) {
			if (change.getNotifier() instanceof EObject && change.getFeature() instanceof EStructuralFeature feature
					&& !behavior.getReactions(feature).isEmpty()) {
				changes.add(change);
			}
		}
		if (changes.isEmpty()) {
			return null;
		}
		Cascade cascade;
		synchronized (cascades) {
			cascade = cascades.computeIfAbsent(root(event.getTransaction()), transaction -> new Cascade());
		}
		if (++cascade.rounds > Reactions.MAX_ROUNDS) {
			EStructuralFeature feature = (EStructuralFeature) changes.get(0).getFeature();
			EcorePlugin.INSTANCE.log("Reactions stopped after " + Reactions.MAX_ROUNDS + " rounds: "
					+ feature.getEContainingClass().getName() + "." + feature.getName() + " keeps changing");
			return null;
		}
		CompoundCommand reactions = new CompoundCommand();
		for (Notification change : changes) {
			EObject object = (EObject) change.getNotifier();
			for (Behavior.Reaction reaction : behavior.getReactions((EStructuralFeature) change.getFeature())) {
				if (!cascade.ran.add(List.of(object, reaction))) {
					continue; // a reaction runs once per object in a cascade, so a cycle stops
				}
				Command command = reaction.react(getTarget(), object, change);
				if (command != null) {
					reactions.append(command);
				}
			}
		}
		return reactions.isEmpty() ? null : reactions;
	}

	private static Transaction root(Transaction transaction) {
		Transaction root = transaction;
		while (root.getParent() != null) {
			root = root.getParent();
		}
		return root;
	}

	/** One cascade of reactions. */
	private static final class Cascade {
		final Set<List<Object>> ran = new HashSet<>();
		int rounds;
	}
}
