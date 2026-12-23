/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.assist;

import java.util.List;

import org.eclipse.emf.ecore.EObject;

/**
 * Completes text as it is typed, independent of any user interface: what can
 * stand where the caret is. {@link ExpressionAssist} has the completions of
 * paths, conditions, label templates and the other texts Vernacular reads.
 *
 * @see com.humanfactor.emf.vernacular.edit.value.ValueEditor#withAssist
 */
@FunctionalInterface
public interface TextAssist {

	/**
	 * One completion.
	 *
	 * @param text        the whole text once it is accepted
	 * @param caret       where the caret then is
	 * @param label       what the list of completions shows
	 * @param description more about it, or {@code null}
	 */
	record Proposal(String text, int caret, String label, String description) {
	}

	/**
	 * What can be typed at the caret, best first.
	 *
	 * @param object the object whose value is edited
	 * @param text   the text so far, which need not be valid
	 * @param caret  the caret's place in it
	 */
	List<Proposal> propose(EObject object, String text, int caret);
}
