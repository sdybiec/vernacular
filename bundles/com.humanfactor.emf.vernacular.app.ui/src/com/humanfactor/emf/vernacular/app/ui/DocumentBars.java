/**
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleControlAdapter;
import org.eclipse.swt.accessibility.AccessibleControlEvent;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.ui.IWorkbenchPage;

import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider;

/**
 * Bars above a view or editor of a shared model that say when something is
 * wrong with its server:
 * <ul>
 * <li>that the connection is lost, with a link to connect at once. It shows
 * once the connection has been lost for {@link #DELAY} milliseconds, so short
 * interruptions don't make it flash, and goes when the connection is back;</li>
 * <li>that the user lost locks meanwhile, naming the objects. It stays until
 * the user closes it, in any part, since they may be editing those
 * objects.</li>
 * </ul>
 * A bar never takes the focus. The navigator, table editors, the Form view and
 * diagrams have them. Another part creates its controls in {@link #getBody()}:
 *
 * <pre>
 * DocumentBars bars = new DocumentBars(parent, getSite().getPage());
 * bars.setDocument(document);
 * createViewer(bars.getBody());
 * </pre>
 *
 * It lives as long as its controls.
 */
public final class DocumentBars {

	/** How long a connection is lost before the bar says so, in milliseconds. */
	public static final int DELAY = 2000;

	/** How many objects the bar for lost locks names. */
	static final int NAMED = 3;

	/** Keeps what a display's screen readers were last told, and when. */
	private static final String TOLD = DocumentBars.class.getName() + ".told";
	private static final int TOLD_MILLIS = 5000;

	private record Told(String text, long time) {
	}

	private static final String CONNECT = "connect";
	private static final String SHOW = "show";
	private static final String CLOSE = "close";

	private final IWorkbenchPage page;
	private final Display display;
	private final Composite area;
	private final Composite bars;
	private final Composite body;
	private final Runnable showLost = this::showConnection;
	private final Bar connection = new Bar(this::connectionLink);
	private final Bar locks = new Bar(this::locksLink);
	private ModelDocument document;
	/** Whether the user asked to connect, which hasn't ended yet. */
	private boolean connecting;
	/** Why connecting failed when the user last asked during this interruption, or {@code null}. */
	private String failure;

	private final DocumentListener listener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			later(DocumentBars.this::show);
		}

		@Override
		public void closed(ModelDocument closed) {
			later(DocumentBars.this::show);
		}

		@Override
		public void connectionChanged(ModelDocument changed) {
			later(() -> {
				failure = null;
				if (changed.isConnected()) {
					showConnection();
				} else {
					display.timerExec(DELAY, showLost);
				}
			});
		}

		@Override
		public void locksLost(ModelDocument changed, Collection<EObject> objects) {
			later(DocumentBars.this::showLocks);
		}
	};

	/**
	 * @param parent the part's composite, with a {@link FillLayout}
	 * @param page   where to show an object whose lock was lost, or {@code null}
	 */
	public DocumentBars(Composite parent, IWorkbenchPage page) {
		this.page = page;
		display = parent.getDisplay();
		area = new Composite(parent, SWT.NONE);
		area.setLayout(column());
		bars = new Composite(area, SWT.NONE);
		bars.setLayout(column());
		GridData none = new GridData(SWT.FILL, SWT.TOP, true, false);
		none.exclude = true;
		bars.setLayoutData(none);
		bars.setVisible(false);
		body = new Composite(area, SWT.NONE);
		body.setLayout(new FillLayout());
		body.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		area.addDisposeListener(event -> {
			display.timerExec(-1, showLost);
			setDocument(null);
		});
	}

	private static GridLayout column() {
		GridLayout layout = new GridLayout();
		layout.marginWidth = layout.marginHeight = 0;
		layout.horizontalSpacing = layout.verticalSpacing = 0;
		return layout;
	}

	/** What the part creates its controls in; it has a {@link FillLayout}. */
	public Composite getBody() {
		return body;
	}

	/** Shows what there is to say about a document, or nothing for {@code null}. */
	public void setDocument(ModelDocument shown) {
		if (shown == document) {
			return;
		}
		if (document != null) {
			document.removeListener(listener);
		}
		document = shown;
		if (document != null) {
			document.addListener(listener);
		}
		show();
	}

	/** The text of the bar for the connection as the user reads it, without links, or {@code null} while there is none. */
	public String getConnectionText() {
		return connection.text;
	}

	/** The text of the bar for lost locks as the user reads it, without links, or {@code null} while there is none. */
	public String getLocksText() {
		return locks.text;
	}

	private void later(Runnable show) {
		if (!display.isDisposed()) {
			Runnable unlessGone = () -> {
				if (!area.isDisposed()) {
					show.run();
				}
			};
			if (Display.getCurrent() == display) {
				unlessGone.run();
			} else {
				display.asyncExec(unlessGone);
			}
		}
	}

	private void show() {
		if (area.isDisposed()) {
			return;
		}
		display.timerExec(-1, showLost);
		failure = null;
		showConnection();
		showLocks();
	}

	private void showConnection() {
		if (area.isDisposed()) {
			return;
		}
		if (document == null || document.isConnected()) {
			connection.hide();
		} else if (connecting) {
			connection.show(Messages.DocumentBars_connecting, "", null);
		} else {
			connection.show(document.isReadOnly() ? Messages.DocumentBars_lostReadOnly
					: failure != null ? Messages.DocumentBars_stillLost : Messages.DocumentBars_lost,
					link(CONNECT, Messages.DocumentBars_connectNow), failure);
		}
	}

	private void connectionLink(String link) {
		ModelDocument asked = document;
		if (connecting || asked == null) {
			return;
		}
		connecting = true;
		showConnection();
		// The server may take long to answer, and Bindery may ask for a password on the display thread.
		Thread thread = new Thread(() -> {
			Diagnostic result = asked.connect();
			later(() -> {
				connecting = false;
				failure = asked == document && result.getSeverity() >= Diagnostic.ERROR ? result.getMessage() : null;
				showConnection();
			});
		}, "Vernacular Connect Now");
		thread.setDaemon(true);
		thread.start();
	}

	private void showLocks() {
		List<EObject> lost = document == null ? List.of() : document.getLostLocks();
		if (lost.isEmpty()) {
			locks.hide();
			return;
		}
		boolean there = lost.stream().anyMatch(DocumentBars::exists);
		locks.show(locksText(lost), (there && page != null ? link(SHOW, Messages.DocumentBars_show) + "   " : "")
				+ link(CLOSE, Messages.DocumentBars_close), null);
	}

	private static boolean exists(EObject object) {
		return object.eResource() != null;
	}

	/** Names the first objects that weren't deleted, and counts the others. */
	private String locksText(List<EObject> lost) {
		List<String> names;
		ModelItemLabelProvider labels = new ModelItemLabelProvider(document.getLabelAdapterFactory());
		try {
			names = lost.stream().filter(DocumentBars::exists).limit(NAMED).map(labels::getText).toList();
		} finally {
			labels.dispose();
		}
		if (names.isEmpty()) {
			return Messages.DocumentBars_deletedLocksLost;
		}
		if (lost.size() == 1) {
			return NLS.bind(Messages.DocumentBars_lockLost, names.get(0));
		}
		int more = lost.size() - names.size();
		String objects = more > 0 ? NLS.bind(Messages.DocumentBars_andMore, String.join(", ", names), more)
				: NLS.bind(Messages.DocumentBars_and, String.join(", ", names.subList(0, names.size() - 1)),
						names.get(names.size() - 1));
		return NLS.bind(Messages.DocumentBars_locksLost, objects);
	}

	private void locksLink(String link) {
		if (document == null) {
			return;
		}
		if (link.equals(CLOSE)) {
			document.dismissLostLocks();
		} else {
			document.getLostLocks().stream().filter(DocumentBars::exists).findFirst()
					.ifPresent(object -> ShownDocument.reveal(page, document, object, null));
		}
	}

	private static String link(String id, String text) {
		return "<a href=\"" + id + "\">" + text + "</a>";
	}

	/** One message with its links, above the part's controls. */
	private final class Bar {
		private final Consumer<String> followed;
		private Composite control;
		private Link link;
		/** {@code null} while hidden. */
		private String text;

		Bar(Consumer<String> followed) {
			this.followed = followed;
		}

		void show(String message, String links, String tooltip) {
			if (Objects.equals(message, text)) {
				link.setToolTipText(tooltip);
				return;
			}
			text = message;
			if (control == null) {
				create();
			}
			// In a link's text, & marks the next letter.
			link.setText(message.replace("&", "&&") + (links.isEmpty() ? "" : "  " + links));
			link.setToolTipText(tooltip);
			layout();
		}

		private void create() {
			control = new Composite(bars, SWT.NONE);
			control.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
			GridLayout layout = new GridLayout(2, false);
			layout.marginHeight = 4;
			control.setLayout(layout);
			Label icon = new Label(control, SWT.NONE);
			Image warning = JFaceResources.getImage(Dialog.DLG_IMG_MESSAGE_WARNING);
			icon.setImage(warning);
			icon.setLayoutData(new GridData(SWT.LEFT, SWT.TOP, false, false));
			link = new Link(control, SWT.WRAP);
			link.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
			link.addListener(SWT.Selection, event -> followed.accept(event.text));
			Label line = new Label(control, SWT.SEPARATOR | SWT.HORIZONTAL);
			line.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false, 2, 1));
			tellScreenReaders();
		}

		/** As an alert, which they read when it appears; once, though several parts show the same. */
		private void tellScreenReaders() {
			long now = System.currentTimeMillis();
			Told last = (Told) display.getData(TOLD);
			boolean first = last == null || !last.text.equals(text) || now - last.time > TOLD_MILLIS;
			if (first) {
				display.setData(TOLD, new Told(text, now));
			}
			control.getAccessible().addAccessibleListener(new AccessibleAdapter() {
				@Override
				public void getName(AccessibleEvent event) {
					event.result = text;
				}
			});
			if (first) {
				control.getAccessible().addAccessibleControlListener(new AccessibleControlAdapter() {
					@Override
					public void getRole(AccessibleControlEvent event) {
						if (event.childID == ACC.CHILDID_SELF) {
							event.detail = ACC.ROLE_ALERT;
						}
					}
				});
			}
		}

		void hide() {
			if (control == null) {
				return;
			}
			boolean focus = contains(control, display.getFocusControl());
			text = null;
			control.dispose();
			control = null;
			link = null;
			layout();
			if (focus) {
				body.setFocus();
			}
		}

		private static boolean contains(Composite parent, Control control) {
			for (Control at = control; at != null; at = at.getParent()) {
				if (at == parent) {
					return true;
				}
			}
			return false;
		}

		private void layout() {
			boolean any = connection.control != null || locks.control != null;
			((GridData) bars.getLayoutData()).exclude = !any;
			bars.setVisible(any);
			bars.layout(true, true);
			area.layout(true, true);
			if (control != null) {
				control.getAccessible().sendEvent(ACC.EVENT_NAME_CHANGED, null);
			}
		}
	}
}
