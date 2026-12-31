/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.bindings.keys.KeyStroke;
import org.eclipse.jface.fieldassist.ContentProposal;
import org.eclipse.jface.fieldassist.ContentProposalAdapter;
import org.eclipse.jface.fieldassist.ControlDecoration;
import org.eclipse.jface.fieldassist.FieldDecorationRegistry;
import org.eclipse.jface.fieldassist.IContentProposal;
import org.eclipse.jface.fieldassist.IContentProposalListener2;
import org.eclipse.jface.fieldassist.TextContentAdapter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;

/**
 * Shows a value editor's {@linkplain EditedValue#propose completions} below
 * the text field that edits it: on Ctrl+Space, and as the user types a
 * character that starts something new, such as a path's {@code .} or a
 * template's <code>{</code>.
 */
public final class AssistedText {

	private static final String STARTS = ".{$<^~=";
	private static final Point SIZE = new Point(320, 200);

	private final EditedValue edited;
	private final Text text;
	private final ContentProposalAdapter adapter;

	private AssistedText(Text text, EditedValue edited, Runnable left) {
		this.text = text;
		this.edited = edited;
		// Each proposal has the whole text, so accepting one replaces it all.
		adapter = new ContentProposalAdapter(text, new TextContentAdapter(), this::proposals,
				KeyStroke.getInstance(SWT.CTRL, SWT.SPACE), null);
		adapter.setProposalAcceptanceStyle(ContentProposalAdapter.PROPOSAL_REPLACE);
		adapter.setFilterStyle(ContentProposalAdapter.FILTER_NONE);
		adapter.setPropagateKeys(true);
		adapter.setPopupSize(SIZE);
		// Not the adapter's own activation characters: with those it closes a list
		// the user asked for as soon as the text has none of them.
		text.addListener(SWT.KeyDown, e -> {
			if (e.character != 0 && STARTS.indexOf(e.character) >= 0) {
				text.getDisplay().asyncExec(this::openIfAny); // once it is typed
			}
		});
		adapter.addContentProposalListener(new IContentProposalListener2() {
			@Override
			public void proposalPopupOpened(ContentProposalAdapter opened) {
				// Leaving the field for the list isn't leaving the field.
			}

			@Override
			public void proposalPopupClosed(ContentProposalAdapter closed) {
				if (!text.isDisposed()) {
					text.getDisplay().asyncExec(() -> {
						if (!text.isDisposed() && !text.isFocusControl() && !adapter.isProposalPopupOpen()) {
							left.run();
						}
					});
				}
			}
		});
	}

	/**
	 * Completes text as it is typed in a field.
	 *
	 * @param left run when the user leaves the field by way of the list, during
	 *             which the field's own {@code FocusOut} should be ignored
	 */
	public static AssistedText on(Text text, EditedValue edited, Runnable left) {
		return new AssistedText(text, edited, left);
	}

	/** Shows, while the field has the focus, that Ctrl+Space completes it. */
	AssistedText withHint() {
		ControlDecoration hint = new ControlDecoration(text, SWT.LEFT | SWT.BOTTOM);
		hint.setImage(FieldDecorationRegistry.getDefault()
				.getFieldDecoration(FieldDecorationRegistry.DEC_CONTENT_PROPOSAL).getImage());
		hint.setDescriptionText(Messages.AssistedText_ctrlSpaceShowsWhatCanGo);
		hint.setShowOnlyOnFocus(true);
		return this;
	}

	private void openIfAny() {
		if (!text.isDisposed() && text.isFocusControl() && !isOpen()
				&& proposals(text.getText(), text.getCaretPosition()).length > 0) {
			adapter.openProposalPopup();
		}
	}

	/** Whether the list is showing, so that leaving the field, Enter and Escape may be about it. */
	public boolean isOpen() {
		return adapter.isProposalPopupOpen();
	}

	/** Shows the list, as Ctrl+Space does. */
	public void open() {
		text.setFocus();
		adapter.openProposalPopup();
	}

	/** What the list shows for a text and a caret in it. */
	public IContentProposal[] proposals(String contents, int position) {
		List<IContentProposal> shown = new ArrayList<>();
		for (Proposal proposal : edited.propose(contents, position)) {
			shown.add(new ContentProposal(proposal.text(), proposal.label(), proposal.description(), proposal.caret()));
		}
		return shown.toArray(IContentProposal[]::new);
	}
}
