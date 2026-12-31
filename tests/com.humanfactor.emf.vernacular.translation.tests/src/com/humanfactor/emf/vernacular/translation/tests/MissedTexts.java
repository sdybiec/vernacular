/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.translation.tests;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.draw2d.FigureCanvas;
import org.eclipse.draw2d.IFigure;
import org.eclipse.draw2d.text.TextFlow;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Decorations;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;

/** Looks through what is on the screen for words that aren't in {@link MadeUpLanguage} and aren't the model's. */
final class MissedTexts {

	private static final Pattern WORD = Pattern.compile("[A-Za-z]+(?:'[A-Za-z]+)*");

	/** Of the buttons in every dialog, which JFace has a properties file of its own for. */
	private final Set<String> jfaces = new HashSet<>();
	/** What Eclipse's plugin.xml files, SWT, EMF and GEF say, each in files of their own. */
	private static final Set<String> ECLIPSES = Set.of("Open File...", "Convert Line Delimiters To", "Restart", "Properties",
			"Show Active Keybindings...", "Show List", "View Menu", "Minimize", "Maximize", "Cut", "Copy", "Paste", "Undo",
			"Redo", "Open From...", "Save On...", "Restore Hidden Toolbar Entries", "Lock the Toolbars", "Pin Open");
	private static final Pattern ECLIPSES_PATTERNS = Pattern.compile("(Windows|Unix) \\(.*|(Next|Previous) (Annotation|Edit Location)"
			+ " \\(.*|Access commands and other items \\(.*");
	private final Set<String> models = new HashSet<>();
	private final Set<String> missed = new LinkedHashSet<>();
	private int seen;

	MissedTexts() {
		ResourceBundle bundle = JFaceResources.getBundle();
		for (String key : bundle.keySet()) {
			jfaces.add(bundle.getString(key).replace("&", ""));
		}
	}

	/** Words that are the model's or the application's own, which has files of its own for them. */
	MissedTexts allow(Collection<String> texts) {
		for (String text : texts) {
			Matcher words = WORD.matcher(text);
			while (words.find()) {
				models.add(words.group());
			}
		}
		return this;
	}

	/** The texts found with other words, each with where it is. */
	Set<String> getMissed() {
		return missed;
	}

	/** How many texts were in the made-up language, to know that something was looked at. */
	int getSeen() {
		return seen;
	}

	void check(Object where, String text) {
		if (text == null || text.isBlank()) {
			return;
		}
		String shown = text.replace("&", "").replaceAll("\t.*", "");
		if (shown.chars().anyMatch(c -> c > 127 && Character.isLetter(c))) {
			seen++;
		}
		shown = shown.strip();
		if (jfaces.contains(shown) || ECLIPSES.contains(shown) || ECLIPSES_PATTERNS.matcher(shown).matches()) {
			return;
		}
		// Before the name of what is undone.
		shown = shown.replaceFirst("^(Undo|Redo) ", "");
		// A problem report's reference.
		Matcher words = WORD.matcher(shown.replaceAll("P-\\d{6}-[2-9A-Z]+", ""));
		while (words.find()) {
			if (words.group().length() > 1 && !models.contains(words.group())) {
				missed.add(where + ": " + shown);
				return;
			}
		}
	}

	/** A control, all in it, and its menus. */
	void look(Control control) {
		String where = where(control);
		check(where + " tooltip", control.getToolTipText());
		switch (control) {
		case Decorations window -> {
			check(where, window.getText());
			look(where + " menu bar", window.getMenuBar());
		}
		case Group group -> check(where, group.getText());
		case Button button -> check(where, button.getText());
		case CLabel label -> check(where, label.getText());
		case Label label -> check(where, label.getText());
		case Link link -> check(where, link.getText().replaceAll("</?a>", ""));
		case Text text when isReport(text) -> {
			// A report's parts are in English, for those who look after the application.
		}
		case Text text -> {
			check(where, text.getText());
			check(where + " hint", text.getMessage());
		}
		case StyledText text -> check(where, text.getText());
		case CCombo combo -> Arrays.stream(combo.getItems()).forEach(item -> check(where, item));
		case Combo combo -> Arrays.stream(combo.getItems()).forEach(item -> check(where, item));
		case List list -> Arrays.stream(list.getItems()).forEach(item -> check(where, item));
		case CTabFolder folder -> {
			for (CTabItem item : folder.getItems()) {
				check(where, item.getText());
				check(where + " tooltip", item.getToolTipText());
			}
		}
		case ToolBar bar -> {
			for (ToolItem item : bar.getItems()) {
				check(where, item.getText());
				check(where + " tooltip", item.getToolTipText());
			}
		}
		case Table table -> {
			for (TableColumn column : table.getColumns()) {
				check(where + " column", column.getText());
				check(where + " column tooltip", column.getToolTipText());
			}
			for (TableItem item : table.getItems()) {
				for (int i = 0; i < Math.max(1, table.getColumnCount()); i++) {
					check(where, item.getText(i));
				}
			}
		}
		case Tree tree -> {
			for (TreeColumn column : tree.getColumns()) {
				check(where + " column", column.getText());
				check(where + " column tooltip", column.getToolTipText());
			}
			look(where, tree.getItems(), tree.getColumnCount());
		}
		case FigureCanvas canvas -> look(where, canvas.getContents());
		default -> {
			// Only holds others.
		}
		}
		if (control.getMenu() != null && control.getParent() != null && control.getMenu() != control.getParent().getMenu()) {
			look(where + " context menu", control.getMenu());
		}
		if (control instanceof Composite composite && !(control instanceof CCombo)) {
			for (Control child : composite.getChildren()) {
				look(child);
			}
		}
	}

	private static boolean isReport(Text text) {
		return (text.getStyle() & (SWT.MULTI | SWT.H_SCROLL)) == (SWT.MULTI | SWT.H_SCROLL);
	}

	private void look(String where, TreeItem[] items, int columns) {
		for (TreeItem item : items) {
			for (int i = 0; i < Math.max(1, columns); i++) {
				check(where, item.getText(i));
			}
			look(where, item.getItems(), columns);
		}
	}

	private void look(String where, IFigure figure) {
		if (figure == null) {
			return;
		}
		if (figure instanceof org.eclipse.draw2d.Label label) {
			check(where, label.getText());
		} else if (figure instanceof TextFlow flow) {
			check(where, flow.getText());
		}
		if (figure.getToolTip() instanceof org.eclipse.draw2d.Label label) {
			check(where + " tooltip", label.getText());
		}
		for (Object child : figure.getChildren()) {
			look(where, (IFigure) child);
		}
	}

	private void look(String where, Menu menu) {
		if (menu == null || menu.isDisposed()) {
			return;
		}
		// Menus are filled as they open.
		menu.notifyListeners(SWT.Show, new Event());
		for (MenuItem item : menu.getItems()) {
			if (item.isDisposed()) {
				continue;
			}
			check(where, item.getText());
			look(where + " > " + item.getText(), item.getMenu());
		}
		if (!menu.isDisposed()) {
			menu.notifyListeners(SWT.Hide, new Event());
		}
	}

	private static String where(Control control) {
		StringBuilder where = new StringBuilder(control.getClass().getSimpleName());
		for (Composite parent = control.getParent(); parent != null; parent = parent.getParent()) {
			if (parent instanceof Decorations window) {
				where.append(" in \"").append(window.getText()).append('"');
				break;
			}
		}
		return where.toString();
	}
}
