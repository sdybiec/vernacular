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

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;

import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.policy.DropChoices;
import com.humanfactor.emf.vernacular.edit.policy.DropChoices.Choice;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

/**
 * Move To…: does what dragging the selected objects in a tree does, without
 * dragging. It then waits: Enter on a row, or a click on it, offers what can be
 * done with the objects there, which is moving, copying or linking them on,
 * before or after it. Until then the arrow keys and the tree's other tabs work
 * as always. Escape cancels.
 */
public class MoveToAction extends Action {

	/** The action's id, for an Edit menu to offer it and a part to handle it. */
	public static final String ID = "com.humanfactor.emf.vernacular.edit.ui.moveTo";
	/** Its text, in context menus and the Edit menu. */
	public static final String TEXT = Messages.MoveToAction_moveTo;

	private final Supplier<EditingDomain> domain;
	private final Consumer<String> status;
	private final Consumer<List<?>> reveal;
	private List<?> selected = List.of();
	/** What is being moved, while it waits for the row where it goes; else {@code null}. */
	private List<?> moving;
	private EditingDomain movingIn;
	private Menu menu;

	/**
	 * @param domain the domain of the model the trees show now, or {@code null}
	 *               for none
	 * @param status shows what to do next, or nothing for {@code null}
	 * @param reveal selects elements and shows them, with the focus on their tree
	 */
	public MoveToAction(Supplier<EditingDomain> domain, Consumer<String> status, Consumer<List<?>> reveal) {
		super(TEXT);
		this.domain = Objects.requireNonNull(domain);
		this.status = Objects.requireNonNull(status);
		this.reveal = Objects.requireNonNull(reveal);
		setId(ID);
		setToolTipText(Messages.MoveToAction_moveCopyOrLinkTheSelected);
		setEnabled(false);
	}

	/** Lets rows of a tree be chosen as the place where the objects go. */
	public void addTo(TreeViewer viewer) {
		Tree tree = viewer.getTree();
		tree.addListener(SWT.KeyDown, event -> keyPressed(viewer, event));
		tree.addListener(SWT.MouseUp, event -> clicked(viewer, event));
	}

	/** Follows the selection. */
	public void selectionChanged(IStructuredSelection selection) {
		selected = selection.toList();
		EditingDomain now = domain.get();
		setEnabled(now != null && !selected.isEmpty() && selected.stream().allMatch(each -> each instanceof EObject object
				&& object.eResource() != null && !now.isReadOnly(object.eResource())));
	}

	/** Starts waiting for the row where the selected objects go. */
	@Override
	public void run() {
		if (!isEnabled()) {
			return;
		}
		moving = List.copyOf(selected);
		movingIn = domain.get();
		status.accept(NLS.bind(Messages.MoveToAction_choose, choices().getName(moving)));
	}

	/** Whether it is waiting for the row where the objects go. */
	public boolean isWaiting() {
		if (moving != null && (movingIn != domain.get()
				|| moving.stream().anyMatch(each -> ((EObject) each).eResource() == null))) {
			cancel(); // deleted, or another model is shown
		}
		return moving != null;
	}

	/** Forgets the objects it was given. */
	public void cancel() {
		if (moving != null) {
			moving = null;
			movingIn = null;
			status.accept(null);
		}
	}

	private DropChoices choices() {
		return new DropChoices(movingIn, ((AdapterFactoryEditingDomain) movingIn).getAdapterFactory());
	}

	private void keyPressed(TreeViewer viewer, Event event) {
		if (!isWaiting()) {
			return;
		}
		if (event.keyCode == SWT.ESC) {
			event.doit = false;
			List<?> objects = moving;
			cancel();
			reveal.accept(objects);
		} else if (event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR) {
			event.doit = false;
			TreeItem[] items = viewer.getTree().getSelection();
			if (items.length > 0) {
				Rectangle bounds = items[0].getBounds();
				choose(viewer, items[0].getData(), new Point(bounds.x, bounds.y + bounds.height));
			}
		}
	}

	private void clicked(TreeViewer viewer, Event event) {
		if (event.button != 1 || !isWaiting()) {
			return;
		}
		Point at = new Point(event.x, event.y);
		TreeItem item = viewer.getTree().getItem(at);
		// A click beside the item, such as on what expands it, doesn't choose it.
		if (item != null && item.getBounds().contains(at)) {
			choose(viewer, item.getData(), at);
		}
	}

	/** Offers what can be done at a row, or says why nothing can. */
	private void choose(TreeViewer viewer, Object target, Point at) {
		List<Choice> offered = choices().of(target, moving);
		if (offered.isEmpty()) {
			status.accept(NLS.bind(Messages.MoveToAction_refused, choices().getRefusal(target, moving)));
			return;
		}
		Tree tree = viewer.getTree();
		if (menu != null && !menu.isDisposed()) {
			menu.dispose();
		}
		Menu shown = new Menu(tree);
		menu = shown;
		for (Choice choice : offered) {
			item(shown, choice.label(), () -> perform(choice));
		}
		new MenuItem(shown, SWT.SEPARATOR);
		item(shown, Messages.MoveToAction_cancel, this::cancel);
		// The item chosen is told after the menu hides.
		shown.addListener(SWT.Hide, event -> event.display.asyncExec(shown::dispose));
		shown.setLocation(tree.toDisplay(at));
		shown.setVisible(true);
	}

	private static void item(Menu menu, String text, Runnable run) {
		MenuItem item = new MenuItem(menu, SWT.PUSH);
		item.setText(text.replace("&", "&&"));
		item.addListener(SWT.Selection, event -> run.run());
	}

	/** The menu with what can be done at the row chosen last, or {@code null} once it is gone. */
	public Menu getChoicesMenu() {
		return menu == null || menu.isDisposed() ? null : menu;
	}

	private void perform(Choice choice) {
		if (!isWaiting()) {
			return;
		}
		EditingDomain in = movingIn;
		cancel();
		Command command = choice.createCommand(in);
		if (!command.canExecute()) {
			command.dispose();
			return;
		}
		if (!ModelAccess.of(in).execute(command)) {
			return;
		}
		Collection<?> affected = choice.operation() == DragAndDropFeedback.DROP_COPY ? command.getAffectedObjects()
				: choice.objects();
		List<?> done = affected.stream().filter(EObject.class::isInstance).toList();
		if (!done.isEmpty()) {
			reveal.accept(done);
		}
	}
}
