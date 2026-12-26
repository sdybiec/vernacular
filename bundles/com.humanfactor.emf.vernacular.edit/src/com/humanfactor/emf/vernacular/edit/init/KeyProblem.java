/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.init;

import java.util.Objects;

import org.eclipse.emf.ecore.EObject;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;

/**
 * A key that the object in a form shares with another object.
 *
 * @param policy  the key policy of the list that both are, or will be, in
 * @param other   the other object, or the first of them
 * @param message what to show beside the fields of the key
 */
public record KeyProblem(EDocumentKeyPolicy policy, EObject other, String message) {

	public KeyProblem {
		Objects.requireNonNull(policy, "policy");
		Objects.requireNonNull(message, "message");
	}

	/** Whether the policy rejects the duplicate, so a new object can't be created with it. */
	public boolean isRejected() {
		return policy.onDuplicate() == OnDuplicate.REJECT;
	}
}
