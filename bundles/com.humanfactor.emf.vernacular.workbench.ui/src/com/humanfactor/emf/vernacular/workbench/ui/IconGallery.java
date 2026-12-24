/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleControlAdapter;
import org.eclipse.swt.accessibility.AccessibleControlEvent;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.ScrollBar;

/**
 * A grid of icons with their names, one of which can be selected, with the
 * mouse or the arrow keys. It draws only what shows, so it can hold hundreds.
 */
final class IconGallery {

	/**
	 * One icon.
	 *
	 * @param key     what it stands for
	 * @param label   its name, below it
	 * @param tooltip more about it
	 * @param drawing its SVG, asked for when it shows; {@code null} for one that can't be drawn
	 */
	record Item(Object key, String label, String tooltip, Supplier<String> drawing) {
	}

	private static final int ICON = 32;
	private static final int WIDTH = 100;
	private static final int GAP = 6;

	private final Canvas canvas;
	private final SvgImages images;
	private final List<Runnable> selected = new ArrayList<>();
	private final List<Runnable> opened = new ArrayList<>();
	private List<Item> items = List.of();
	private int selection = -1;

	IconGallery(Composite parent, SvgImages images) {
		this.images = images;
		canvas = new Canvas(parent, SWT.V_SCROLL | SWT.BORDER | SWT.DOUBLE_BUFFERED | SWT.NO_BACKGROUND);
		canvas.addListener(SWT.Paint, this::paint);
		canvas.addListener(SWT.Resize, e -> updateScrollBar());
		canvas.getVerticalBar().addListener(SWT.Selection, e -> canvas.redraw());
		canvas.addListener(SWT.MouseDown, e -> {
			canvas.setFocus();
			int at = indexAt(e.x, e.y);
			if (at >= 0) {
				choose(at);
			}
		});
		canvas.addListener(SWT.MouseDoubleClick, e -> {
			if (indexAt(e.x, e.y) >= 0) {
				opened.forEach(Runnable::run);
			}
		});
		canvas.addListener(SWT.MouseMove, e -> {
			int at = indexAt(e.x, e.y);
			String tooltip = at < 0 ? null : items.get(at).tooltip();
			if (!Objects.equals(tooltip, canvas.getToolTipText())) {
				canvas.setToolTipText(tooltip);
			}
		});
		canvas.addListener(SWT.KeyDown, this::keyDown);
		canvas.addListener(SWT.Traverse, e -> e.doit = e.detail != SWT.TRAVERSE_ARROW_NEXT
				&& e.detail != SWT.TRAVERSE_ARROW_PREVIOUS && (e.detail != SWT.TRAVERSE_RETURN || opened.isEmpty()));
		canvas.addListener(SWT.FocusIn, e -> canvas.redraw());
		canvas.addListener(SWT.FocusOut, e -> canvas.redraw());
		canvas.getAccessible().addAccessibleListener(new AccessibleAdapter() {
			@Override
			public void getName(AccessibleEvent e) {
				e.result = getSelection() == null ? "Icons, none selected"
						: getSelection().tooltip() + ", " + (selection + 1) + " of " + items.size();
			}
		});
		canvas.getAccessible().addAccessibleControlListener(new AccessibleControlAdapter() {
			@Override
			public void getRole(AccessibleControlEvent e) {
				e.detail = ACC.ROLE_LIST;
			}
		});
	}

	Canvas getControl() {
		return canvas;
	}

	/** Runs something when the user selects an icon. */
	void onSelect(Runnable listener) {
		selected.add(listener);
	}

	/** Runs something when the user double-clicks the selected icon or presses Enter. */
	void onOpen(Runnable listener) {
		opened.add(listener);
	}

	List<Item> getItems() {
		return items;
	}

	Item getSelection() {
		return selection < 0 ? null : items.get(selection);
	}

	/** The icon at a place in the control, or {@code null}. */
	Item getItem(Point place) {
		int at = indexAt(place.x, place.y);
		return at < 0 ? null : items.get(at);
	}

	/** Shows icons, with none selected. */
	void setItems(List<Item> newItems) {
		items = List.copyOf(newItems);
		selection = -1;
		updateScrollBar();
		canvas.redraw();
	}

	/** Selects the icon of a key, or none for {@code null}, without telling anybody. */
	void select(Object key) {
		int found = -1;
		for (int i = 0; i < items.size() && key != null; i++) {
			if (key.equals(items.get(i).key())) {
				found = i;
				break;
			}
		}
		if (found != selection) {
			selection = found;
			reveal();
			canvas.redraw();
		}
	}

	private void choose(int index) {
		if (index != selection) {
			selection = index;
			reveal();
			canvas.redraw();
			canvas.getAccessible().setFocus(ACC.CHILDID_SELF);
			selected.forEach(Runnable::run);
		}
	}

	private void keyDown(Event e) {
		if (items.isEmpty()) {
			return;
		}
		int columns = columns();
		int page = Math.max(1, canvas.getClientArea().height / cellHeight()) * columns;
		int to = switch (e.keyCode) {
		case SWT.ARROW_LEFT -> selection - 1;
		case SWT.ARROW_RIGHT -> selection + 1;
		case SWT.ARROW_UP -> selection - columns < 0 ? selection : selection - columns;
		case SWT.ARROW_DOWN -> selection < 0 ? 0 : selection + columns >= items.size() ? selection : selection + columns;
		case SWT.PAGE_UP -> selection - page;
		case SWT.PAGE_DOWN -> selection + page;
		case SWT.HOME -> 0;
		case SWT.END -> items.size() - 1;
		case SWT.CR, SWT.KEYPAD_CR -> {
			if (selection >= 0) {
				opened.forEach(Runnable::run);
			}
			yield Integer.MIN_VALUE;
		}
		default -> Integer.MIN_VALUE;
		};
		if (to != Integer.MIN_VALUE) {
			choose(Math.max(0, Math.min(to, items.size() - 1)));
		}
	}

	private int cellHeight() {
		GC gc = new GC(canvas);
		try {
			return ICON + gc.getFontMetrics().getHeight() + 3 * GAP;
		} finally {
			gc.dispose();
		}
	}

	private int columns() {
		return Math.max(1, canvas.getClientArea().width / WIDTH);
	}

	private int indexAt(int x, int y) {
		int columns = columns();
		int column = x / WIDTH;
		int index = (y + canvas.getVerticalBar().getSelection()) / cellHeight() * columns + column;
		return column < columns && index < items.size() ? index : -1;
	}

	private void updateScrollBar() {
		Rectangle area = canvas.getClientArea();
		int height = (items.size() + columns() - 1) / columns() * cellHeight();
		ScrollBar bar = canvas.getVerticalBar();
		int thumb = Math.max(1, Math.min(area.height, Math.max(1, height)));
		bar.setValues(Math.max(0, Math.min(bar.getSelection(), height - area.height)), 0, Math.max(1, height), thumb,
				cellHeight(), Math.max(1, area.height));
		bar.setVisible(height > area.height);
	}

	private void reveal() {
		if (selection < 0) {
			return;
		}
		ScrollBar bar = canvas.getVerticalBar();
		int cell = cellHeight();
		int top = selection / columns() * cell;
		int height = canvas.getClientArea().height;
		if (top < bar.getSelection()) {
			bar.setSelection(top);
		} else if (top + cell > bar.getSelection() + height) {
			bar.setSelection(top + cell - height);
		}
	}

	private void paint(Event e) {
		GC gc = e.gc;
		Display display = canvas.getDisplay();
		Rectangle area = canvas.getClientArea();
		gc.setBackground(display.getSystemColor(SWT.COLOR_LIST_BACKGROUND));
		gc.fillRectangle(area);
		int cell = cellHeight();
		int columns = columns();
		int scrolled = canvas.getVerticalBar().getSelection();
		for (int i = Math.max(0, scrolled / cell * columns); i < items.size(); i++) {
			int x = i % columns * WIDTH;
			int y = i / columns * cell - scrolled;
			if (y >= area.height) {
				break;
			}
			Item item = items.get(i);
			boolean chosen = i == selection;
			if (chosen) {
				gc.setBackground(display.getSystemColor(SWT.COLOR_LIST_SELECTION));
				gc.fillRoundRectangle(x + 1, y + 1, WIDTH - 2, cell - 2, 6, 6);
				if (canvas.isFocusControl()) {
					gc.drawFocus(x + 2, y + 2, WIDTH - 4, cell - 4);
				}
			}
			gc.setForeground(display.getSystemColor(chosen ? SWT.COLOR_LIST_SELECTION_TEXT : SWT.COLOR_LIST_FOREGROUND));
			Image image = images.get(item.drawing().get(), ICON);
			int left = x + (WIDTH - ICON) / 2;
			if (image != null) {
				gc.drawImage(image, left, y + GAP);
			} else {
				Point size = gc.textExtent("?");
				gc.drawRectangle(left, y + GAP, ICON - 1, ICON - 1);
				gc.drawText("?", x + (WIDTH - size.x) / 2, y + GAP + (ICON - size.y) / 2, true);
			}
			String label = shortened(gc, item.label());
			gc.drawText(label, x + (WIDTH - gc.textExtent(label).x) / 2, y + ICON + 2 * GAP, true);
		}
	}

	/** Leaves out the middle of a name that is too long: groups differ at the end, and classes at the start. */
	private static String shortened(GC gc, String text) {
		String shown = text;
		for (int kept = text.length() - 1; kept > 2 && gc.textExtent(shown).x > WIDTH - GAP; kept--) {
			shown = text.substring(0, (kept + 1) / 2) + "\u2026" + text.substring(text.length() - kept / 2);
		}
		return shown;
	}
}
