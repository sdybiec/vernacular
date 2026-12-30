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

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.Accessible;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.accessibility.AccessibleListener;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Slider;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;

/**
 * Finds controls that a screen reader has no name for, for an application's
 * tests. A name is what {@link ControlNames} or another accessible listener
 * gives, or the control's own text if it has words in it. The label before a
 * control counts too, as SWT makes that its name.
 *
 * <pre>
 * assertEquals(List.of(), NameCheck.unnamed(shell));
 * </pre>
 *
 * {@link #watch(Display)} checks everything that is shown from then on, but
 * not what was open before, such as Eclipse's own views:
 *
 * <pre>
 * NameCheck names = NameCheck.watch(display);
 * // open and close views and dialogs
 * assertEquals(List.of(), names.finish());
 * </pre>
 */
public final class NameCheck {

	/** What Eclipse makes and names, or not, by itself: its windows' tool bars and status line, and two lists. */
	private static final Set<String> ECLIPSES_OWN = Set.of("ImageBasedFrame", "ContentProposalPopup", "FilteredList");

	private final Display display;
	private final Set<String> unnamed = new LinkedHashSet<>();
	private final Set<Control> checked = Collections.newSetFromMap(new IdentityHashMap<>());
	/** A closed window's or view's controls are looked at while they are all still there. */
	private final Listener closing = event -> {
		if (event.widget instanceof Control control) {
			check(control);
		}
	};

	private NameCheck(Display display) {
		this.display = display;
	}

	/** The controls without a name among a control and all in it, each with where it is. */
	public static List<String> unnamed(Control control) {
		NameCheck check = new NameCheck(control.getDisplay());
		check.check(control);
		return List.copyOf(check.unnamed);
	}

	/** Checks what is disposed of from now on, until {@link #finish()}. */
	public static NameCheck watch(Display display) {
		NameCheck check = new NameCheck(display);
		for (Shell shell : display.getShells()) {
			check.leaveOut(shell);
		}
		display.addFilter(SWT.Dispose, check.closing);
		return check;
	}

	/** Stops watching and checks what is still open. Returns the controls without a name, each with where it is or was. */
	public List<String> finish() {
		display.removeFilter(SWT.Dispose, closing);
		for (Shell shell : display.getShells()) {
			check(shell);
		}
		return List.copyOf(unnamed);
	}

	private void leaveOut(Control control) {
		checked.add(control);
		if (control instanceof Composite composite) {
			for (Control child : composite.getChildren()) {
				leaveOut(child);
			}
		}
	}

	private static boolean isEclipsesOwn(Control control) {
		for (Control at = control; at != null; at = at.getParent()) {
			// A drop-down's text and list are named with it.
			if (ECLIPSES_OWN.contains(at.getClass().getSimpleName()) || at != control && at instanceof CCombo
					|| at.getData() != null && ECLIPSES_OWN.contains(at.getData().getClass().getSimpleName())) {
				return true;
			}
		}
		return isMessage(control) || control.getParent() instanceof Shell parent
				// The list of a drop-down, which has a window of its own.
				&& (control instanceof org.eclipse.swt.widgets.List && (parent.getStyle() & SWT.ON_TOP) != 0
						// Eclipse measures how high a tool bar is in a window that it never shows.
						|| control instanceof ToolBar && parent.getChildren().length == 1 && !parent.isVisible());
	}

	/** Whether a control is the text below a dialog's title, which is read out as it is. */
	private static boolean isMessage(Control control) {
		return control instanceof Text && (control.getStyle() & SWT.READ_ONLY) != 0 && control.getParent() != null
				&& control.getParent().getParent() instanceof Shell shell && shell.getData() instanceof TitleAreaDialog;
	}

	private void check(Control control) {
		if (control.isDisposed() || isEclipsesOwn(control)) {
			return;
		}
		// What was looked at, or left out, can hold something new, such as a view in a window.
		boolean first = checked.add(control);
		if (first && needsName(control) && !isName(name(control))) {
			unnamed.add(where(control));
		}
		if (first && control instanceof ToolBar bar) {
			for (ToolItem item : bar.getItems()) {
				if ((item.getStyle() & SWT.SEPARATOR) == 0 && !isName(item.getText()) && !isName(item.getToolTipText())) {
					unnamed.add("ToolItem in " + where(bar));
				}
			}
		}
		if (control instanceof Composite composite && !(control instanceof CCombo)) {
			for (Control child : composite.getChildren()) {
				check(child);
			}
		}
	}

	/** Whether users find a control by its name: what takes input, lists things, or is only a picture. */
	static boolean needsName(Control control) {
		return control instanceof Text || control instanceof StyledText || control instanceof Combo
				|| control instanceof CCombo || control instanceof Spinner || control instanceof DateTime
				|| control instanceof org.eclipse.swt.widgets.List || control instanceof Table || control instanceof Tree
				|| control instanceof Scale || control instanceof Slider || control instanceof Button
				|| control instanceof Link || control instanceof Canvas canvas && isPicture(canvas);
	}

	private static boolean isPicture(Canvas canvas) {
		return !(canvas instanceof CLabel) && canvas.getChildren().length == 0
				&& (canvas.getClass() == Canvas.class || !isLayoutOnly(canvas));
	}

	/** SWT's own canvases, such as a tab folder or sash form, that only hold other controls. */
	private static boolean isLayoutOnly(Canvas canvas) {
		return canvas.getClass().getName().startsWith("org.eclipse.swt.");
	}

	private static String name(Control control) {
		AccessibleEvent event = new AccessibleEvent(control.getAccessible());
		event.childID = ACC.CHILDID_SELF;
		for (AccessibleListener listener : listeners(control)) {
			listener.getName(event);
		}
		if (isName(event.result)) {
			return event.result;
		}
		return switch (control) {
		case Button button -> ControlNames.of(button.getText());
		case Link link -> link.getText();
		default -> labelBefore(control);
		};
	}

	/** SWT has no way to ask a control for its name, so this reads what it would ask itself. */
	static Collection<AccessibleListener> listeners(Control control) {
		try {
			Field field = Accessible.class.getDeclaredField("accessibleListeners");
			field.setAccessible(true);
			@SuppressWarnings("unchecked")
			Collection<AccessibleListener> listeners = (Collection<AccessibleListener>) field.get(control.getAccessible());
			return listeners == null ? List.of() : new ArrayList<>(listeners);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("This version of SWT keeps accessible listeners in another way", e);
		}
	}

	private static String labelBefore(Control control) {
		Control[] children = control.getParent() == null ? new Control[0] : control.getParent().getChildren();
		for (int i = 1; i < children.length; i++) {
			if (children[i] == control) {
				return children[i - 1] instanceof Label label ? ControlNames.of(label.getText())
						: children[i - 1] instanceof CLabel label && label.getText() != null
								? ControlNames.of(label.getText())
								: null;
			}
		}
		return null;
	}

	/** Whether text says anything: "..." and an arrow don't. */
	static boolean isName(String text) {
		return text != null && text.codePoints().anyMatch(Character::isLetterOrDigit);
	}

	private static String where(Control control) {
		StringBuilder where = new StringBuilder(kind(control));
		for (Composite parent = control.getParent(); parent != null; parent = parent.getParent()) {
			String title = parent instanceof Group group ? group.getText() : parent instanceof Shell shell ? shell.getText() : null;
			if (parent.getClass() != Composite.class) {
				where.append(" in ").append(kind(parent)).append(isName(title) ? " \"" + title + "\"" : "");
			}
		}
		return where.toString();
	}

	private static String kind(Control control) {
		String kind = control.getClass().getSimpleName();
		Object owner = control instanceof Shell ? control.getData() : null;
		return kind + (owner == null ? "" : " of " + owner.getClass().getSimpleName());
	}
}
