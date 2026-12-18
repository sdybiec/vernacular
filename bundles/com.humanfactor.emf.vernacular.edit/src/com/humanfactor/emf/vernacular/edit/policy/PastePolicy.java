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

import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * Decides pasting into an object of a class: where objects may go, and what
 * changes as they come in. A refused paste leaves Paste disabled. The changes
 * are one command, run after the pasted copies are added and undone with
 * them.
 */
public final class PastePolicy {

	/** What changes once pasted copies are in. */
	@FunctionalInterface
	public interface Afterwards {

		/** The command that changes the pasted copies, or {@code null}. */
		Command create(EditingDomain domain, EObject owner, List<EObject> pasted);
	}

	/**
	 * A paste being considered.
	 *
	 * @param owner   the object pasted into, or the owner of the group node
	 *                pasted into
	 * @param feature the feature pasted into, or {@code null} to let EMF choose
	 * @param objects what would be pasted: the clipboard's objects
	 */
	public record Request(EObject owner, EStructuralFeature feature, List<Object> objects) {

		public Request {
			objects = List.copyOf(objects);
		}
	}

	private final Function<Request, String> refusal;
	private final Afterwards afterwards;

	private PastePolicy(Function<Request, String> refusal, Afterwards afterwards) {
		this.refusal = refusal;
		this.afterwards = afterwards;
	}

	/**
	 * Allows a paste unless the function gives the reason it isn't.
	 *
	 * @param refusal the reason a paste isn't allowed, or {@code null}
	 */
	public static PastePolicy allowWhen(Function<Request, String> refusal) {
		return new PastePolicy(refusal, null);
	}

	/** Allows every paste, then changes what came in. */
	public static PastePolicy afterwards(Afterwards afterwards) {
		return new PastePolicy(null, afterwards);
	}

	/** This policy, then changing what came in. */
	public PastePolicy then(Afterwards more) {
		return new PastePolicy(refusal, more);
	}

	/** The reason a paste isn't allowed, or {@code null}. */
	public String whyNot(Request request) {
		return refusal == null ? null : refusal.apply(request);
	}

	/** The command that changes pasted copies, or {@code null}. */
	public Command afterwards(EditingDomain domain, EObject owner, List<EObject> pasted) {
		return afterwards == null ? null : afterwards.create(domain, owner, pasted);
	}
}
