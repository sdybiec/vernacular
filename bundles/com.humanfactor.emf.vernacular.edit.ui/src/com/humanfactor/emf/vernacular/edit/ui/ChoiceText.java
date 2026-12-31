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
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.jface.fieldassist.ContentProposalAdapter;
import org.eclipse.jface.fieldassist.IContentProposal;
import org.eclipse.jface.fieldassist.IContentProposalListener2;
import org.eclipse.jface.fieldassist.TextContentAdapter;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Text;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.ChoiceSearch;
import com.humanfactor.emf.vernacular.edit.value.ChoiceSearch.Choice;
import com.humanfactor.emf.vernacular.edit.value.ChoiceSearch.Found;

/**
 * Picks one of many choices in a text field: as the user types, the choices
 * {@linkplain ChoiceSearch found} show in a list below it. It is used in place
 * of a drop-down where that would be {@linkplain ChoiceSearch#isLong too long}.
 * <p>
 * Down or Ctrl+Space lists the choices without typing, Enter or a click picks
 * one, and Escape closes the list. Leaving the field with text that is exactly one choice's
 * label picks that, leaving it empty picks none where that is allowed, and any
 * other text goes back to the value it had.
 */
public final class ChoiceText {

	private static final int SHOWN = 100;
	private static final Point SIZE = new Point(360, 260);

	private final Text text;
	private final Supplier<? extends Collection<?>> choices;
	private final Function<Object, String> labels;
	private final Supplier<Object> value;
	private final Consumer<Object> pick;
	private final ContentProposalAdapter adapter;
	/** Made when the user starts to look for a choice, and again after the choices may have changed. */
	private ChoiceSearch search;
	private boolean optional;
	private boolean showing;
	private Runnable picked = () -> {
	};

	private ChoiceText(Text text, Supplier<? extends Collection<?>> choices, Function<Object, String> labels,
			Supplier<Object> value, Consumer<Object> pick, Runnable left) {
		this.text = text;
		this.choices = choices;
		this.labels = labels;
		this.value = value;
		this.pick = pick;
		show();
		text.setMessage(Messages.ChoiceText_typeToSearch);
		adapter = new ContentProposalAdapter(text, new TextContentAdapter(), (contents, position) -> proposals(contents), null,
				null);
		// Opened here instead, so that only what the user types opens the list.
		adapter.setAutoActivationCharacters(new char[0]);
		adapter.setProposalAcceptanceStyle(ContentProposalAdapter.PROPOSAL_IGNORE);
		adapter.setFilterStyle(ContentProposalAdapter.FILTER_NONE);
		adapter.setPropagateKeys(true);
		adapter.setPopupSize(SIZE);
		adapter.addContentProposalListener(proposal -> {
			if (proposal instanceof ChoiceProposal chosen) {
				choose(chosen.choice().value());
				picked.run();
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
						if (!text.isDisposed() && !text.isFocusControl() && !isOpen()) {
							settle();
							left.run();
						}
					});
				}
			}
		});
		text.addListener(SWT.Modify, e -> {
			if (!showing && text.isFocusControl() && !isOpen()) {
				text.getDisplay().asyncExec(this::openIfTyped); // once the key is handled
			}
		});
		text.addListener(SWT.KeyDown, e -> {
			boolean asked = e.keyCode == SWT.ARROW_DOWN && e.stateMask == 0 || e.character == ' ' && e.stateMask == SWT.CTRL;
			if (asked && !isOpen() && text.getEditable()) {
				e.doit = false;
				open();
			}
		});
	}

	/**
	 * Searches for a choice in a text field.
	 *
	 * @param choices the values to choose from, with {@code null} among them if
	 *                there may be none; asked for once the user looks for one
	 * @param labels  how a choice is shown
	 * @param value   the value now
	 * @param pick    takes the value picked, if it is another
	 * @param left    run when the user leaves the field by way of the list, during
	 *                which the field's own {@code FocusOut} should be ignored
	 */
	public static ChoiceText on(Text text, Supplier<? extends Collection<?>> choices, Function<Object, String> labels,
			Supplier<Object> value, Consumer<Object> pick, Runnable left) {
		return new ChoiceText(text, choices, labels, value, pick, left);
	}

	/** Has something run each time the user picks from the list, whether or not it is another value. */
	public ChoiceText onPicked(Runnable picked) {
		this.picked = picked;
		return this;
	}

	/** Shows the value as it stands, and looks the choices up afresh the next time; text being typed is kept. */
	public void refresh() {
		if (!isOpen()) {
			search = null;
		}
		if (!text.isFocusControl() || !isTyping()) {
			show();
		}
	}

	/** Whether the text isn't the value's. */
	private boolean isTyping() {
		return !text.getText().equals(shown);
	}

	private String shown = "";

	/** Shows the value, in place of any text. */
	public void show() {
		Object now = value.get();
		String label = now == null ? "" : labels.apply(now);
		shown = label == null ? "" : label;
		if (!text.getText().equals(shown)) {
			showing = true;
			try {
				text.setText(shown);
			} finally {
				showing = false;
			}
		}
	}

	/** Picks what the text says, or goes back to the value: call it on Enter and on leaving the field while the list is closed. */
	public void settle() {
		if (!isTyping()) {
			return;
		}
		if (text.getText().isBlank()) {
			search();
			if (optional) {
				choose(null);
				return;
			}
		} else {
			Choice exact = search().exactly(text.getText());
			if (exact != null) {
				choose(exact.value());
				return;
			}
		}
		show();
	}

	private void choose(Object chosen) {
		if (chosen != value.get()) {
			pick.accept(chosen);
		}
		if (!text.isDisposed()) {
			show();
			text.setSelection(text.getCharCount());
		}
	}

	private ChoiceSearch search() {
		if (search == null) {
			Collection<?> now = choices.get();
			optional = now.stream().anyMatch(java.util.Objects::isNull);
			search = new ChoiceSearch(now, labels);
		}
		return search;
	}

	private void openIfTyped() {
		if (!text.isDisposed() && text.isFocusControl() && !isOpen() && isTyping() && !text.getText().isBlank()
				&& proposals(text.getText()).length > 0) {
			open();
		}
	}

	/** Whether the list is showing, so that leaving the field, Enter and Escape may be about it. */
	public boolean isOpen() {
		return adapter.isProposalPopupOpen();
	}

	/** Lists the choices for the text; all of them if it is still the value's. */
	public void open() {
		text.setFocus();
		adapter.openProposalPopup();
	}

	/** What the list shows for a text. */
	public IContentProposal[] proposals(String contents) {
		Found found = search().find(contents.equals(shown) ? "" : contents, SHOWN);
		List<IContentProposal> listed = new ArrayList<>();
		for (Choice choice : found.first()) {
			listed.add(new ChoiceProposal(choice));
		}
		if (found.total() > listed.size()) {
			listed.add(new MoreProposal(contents, found.total() - listed.size()));
		}
		return listed.toArray(IContentProposal[]::new);
	}

	/** A choice in the list. */
	public record ChoiceProposal(Choice choice) implements IContentProposal {
		@Override
		public String getContent() {
			return choice.label();
		}

		@Override
		public int getCursorPosition() {
			return choice.label().length();
		}

		@Override
		public String getLabel() {
			return choice.label();
		}

		@Override
		public String getDescription() {
			return null;
		}
	}

	/** The list's last line, where it doesn't show every choice; picking it does nothing. */
	private record MoreProposal(String getContent, int more) implements IContentProposal {
		@Override
		public int getCursorPosition() {
			return getContent.length();
		}

		@Override
		public String getLabel() {
			return NLS.bind(Messages.ChoiceText_more, "%,d".formatted(more));
		}

		@Override
		public String getDescription() {
			return null;
		}
	}
}
