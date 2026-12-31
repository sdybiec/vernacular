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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator;
import org.eclipse.emf.edit.ui.action.CopyAction;
import org.eclipse.emf.edit.ui.action.CutAction;
import org.eclipse.emf.edit.ui.action.PasteAction;
import org.eclipse.emf.edit.ui.action.RedoAction;
import org.eclipse.emf.edit.ui.action.UndoAction;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

/**
 * The context menu of a model viewer, built when it opens:
 * <ul>
 * <li>New Child and New Sibling, which let the user fill in new objects
 * ({@link InitializingCreateChildAction});</li>
 * <li>Undo, Redo, Cut, Copy, Paste, and a {@link SafeDeleteAction};</li>
 * <li>the {@link ObjectAction}s offered for the selection by its
 * {@link Interaction}, then the items of {@link MenuContribution}s for the
 * selected objects' classes.</li>
 * </ul>
 * The edit actions follow the viewer's selection, and can also handle the
 * workbench's global Undo, Delete and so on:
 *
 * <pre>
 * EditorContextMenu menu = new EditorContextMenu(editingDomain, Initialization.fromAnnotations());
 * MenuManager manager = menu.hook(viewer);
 * getSite().registerContextMenu(manager, viewer);
 * menu.setGlobalActionHandlers(getEditorSite().getActionBars());
 * </pre>
 */
public class EditorContextMenu implements IMenuListener, ISelectionChangedListener {

	/** Menu group for New Child and New Sibling. */
	public static final String GROUP_NEW = "new";
	/** Menu group for Undo and Redo. */
	public static final String GROUP_UNDO = "undo";
	/** Menu group for Cut, Copy and Paste. */
	public static final String GROUP_CLIPBOARD = "clipboard";
	/** Menu group for Delete. */
	public static final String GROUP_DELETE = "delete";
	/** Menu group for contributions, where other plug-ins add items too. */
	public static final String GROUP_ADDITIONS = "additions";

	private EditingDomain domain;
	private final Initialization initialization;
	private Interaction interaction = Interaction.fromAnnotations();
	private final Map<EClass, List<MenuContribution>> contributions = new LinkedHashMap<>();
	private final UndoAction undoAction;
	private final RedoAction redoAction;
	private final CutAction cutAction;
	private final CopyAction copyAction;
	private final PasteAction pasteAction;
	private final SafeDeleteAction deleteAction;
	private final CommandStackListener commandStackListener = event -> update();
	private Predicate<? super CommandParameter> childFilter = descriptor -> true;
	private boolean siblingsShown = true;
	private MoveToAction moveTo;
	private java.util.function.Supplier<?> emptySelectionTarget = () -> null;
	private java.util.function.UnaryOperator<Object> newChildTarget = selected -> selected;
	private IStructuredSelection selection = StructuredSelection.EMPTY;
	private StructuredViewer viewer;

	public EditorContextMenu(EditingDomain domain, Initialization initialization) {
		this.domain = domain;
		this.initialization = initialization;
		undoAction = new UndoAction(domain);
		redoAction = new RedoAction(domain);
		cutAction = new CutAction(domain);
		copyAction = new CopyAction(domain);
		pasteAction = new PasteAction(domain);
		deleteAction = new SafeDeleteAction(domain);
		if (PlatformUI.isWorkbenchRunning()) {
			ISharedImages images = PlatformUI.getWorkbench().getSharedImages();
			undoAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_TOOL_UNDO));
			redoAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_TOOL_REDO));
			cutAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_TOOL_CUT));
			copyAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_TOOL_COPY));
			pasteAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_TOOL_PASTE));
			deleteAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_TOOL_DELETE));
		}
		domain.getCommandStack().addCommandStackListener(commandStackListener);
		update();
	}

	/**
	 * Sets the object actions offered for the selection; by default those of
	 * {@link Interaction#fromAnnotations()}.
	 */
	public EditorContextMenu setInteraction(Interaction interaction) {
		this.interaction = java.util.Objects.requireNonNull(interaction);
		return this;
	}

	public Interaction getInteraction() {
		return interaction;
	}

	/** Adds items for selections of a class's objects, after any added before. */
	public EditorContextMenu contribute(EClass eClass, MenuContribution contribution) {
		contributions.computeIfAbsent(eClass, c -> new ArrayList<>()).add(contribution);
		return this;
	}

	/** Shows only the New Child entries a filter accepts, such as one page's features in a navigator. */
	public EditorContextMenu setChildFilter(Predicate<? super CommandParameter> filter) {
		childFilter = filter;
		return this;
	}

	/**
	 * What New Child adds to when nothing is selected, such as the list a
	 * navigator tab shows; by default nothing.
	 */
	public EditorContextMenu setEmptySelectionTarget(java.util.function.Supplier<?> target) {
		emptySelectionTarget = target;
		return this;
	}

	/**
	 * What New Child adds to when an element is selected, given the element; by
	 * default the element itself. A tree that shows a group's objects without the
	 * group gives the group for the object above them, whose own New Child leaves
	 * grouped objects to their groups.
	 */
	public EditorContextMenu setNewChildTarget(java.util.function.UnaryOperator<Object> target) {
		newChildTarget = java.util.Objects.requireNonNull(target);
		return this;
	}

	/** Offers Move To… for a tree whose objects can be dragged; by default it isn't offered. */
	public EditorContextMenu setMoveToAction(MoveToAction action) {
		moveTo = action;
		update();
		return this;
	}

	/** The action set, or {@code null}. */
	public MoveToAction getMoveToAction() {
		return moveTo;
	}

	/** Whether to show New Sibling; by default it is shown. */
	public EditorContextMenu setSiblingsShown(boolean shown) {
		siblingsShown = shown;
		return this;
	}

	/**
	 * Gives a viewer this context menu: listens to its selection and sets its
	 * control's menu. Returns the menu manager, for the editor to register with
	 * its site. What New Child and New Sibling create is then selected in the
	 * viewer, if it shows there.
	 */
	public MenuManager hook(StructuredViewer viewer) {
		this.viewer = viewer;
		viewer.addSelectionChangedListener(this);
		MenuManager manager = new MenuManager("#PopUp");
		manager.setRemoveAllWhenShown(true);
		manager.addMenuListener(this);
		Control control = viewer.getControl();
		control.setMenu(manager.createContextMenu(control));
		control.addDisposeListener(e -> {
			viewer.removeSelectionChangedListener(this);
			dispose();
		});
		setSelection(viewer.getSelection());
		return manager;
	}

	/** Makes the edit actions handle the workbench's global Undo, Redo, Cut, Copy, Paste and Delete. */
	public void setGlobalActionHandlers(IActionBars actionBars) {
		actionBars.setGlobalActionHandler(ActionFactory.UNDO.getId(), undoAction);
		actionBars.setGlobalActionHandler(ActionFactory.REDO.getId(), redoAction);
		actionBars.setGlobalActionHandler(ActionFactory.CUT.getId(), cutAction);
		actionBars.setGlobalActionHandler(ActionFactory.COPY.getId(), copyAction);
		actionBars.setGlobalActionHandler(ActionFactory.PASTE.getId(), pasteAction);
		actionBars.setGlobalActionHandler(ActionFactory.DELETE.getId(), deleteAction);
		actionBars.setGlobalActionHandler(MoveToAction.ID, moveTo);
		actionBars.updateActionBars();
	}

	@Override
	public void selectionChanged(SelectionChangedEvent event) {
		setSelection(event.getSelection());
	}

	/** Sets the selection the menu and the edit actions act on. */
	public void setSelection(ISelection newSelection) {
		selection = newSelection instanceof IStructuredSelection structured ? structured : StructuredSelection.EMPTY;
		update();
	}

	private void update() {
		undoAction.update();
		redoAction.update();
		cutAction.selectionChanged(selection);
		copyAction.selectionChanged(selection);
		pasteAction.selectionChanged(selection);
		deleteAction.selectionChanged(selection);
		if (moveTo != null) {
			moveTo.selectionChanged(selection);
		}
	}

	@Override
	public void menuAboutToShow(IMenuManager menu) {
		update();
		menu.add(new Separator(GROUP_NEW));
		Object parent = selection.size() == 1 ? newChildTarget.apply(selection.getFirstElement())
				: selection.isEmpty() ? emptySelectionTarget.get() : null;
		if (parent != null) {
			IStructuredSelection parentSelection = new StructuredSelection(parent);
			List<IAction> children = new ArrayList<>();
			List<Object> childDescriptors = new ArrayList<>();
			for (Object descriptor : domain.getNewChildDescriptors(parent, null)) {
				if (!(descriptor instanceof CommandParameter parameter) || childFilter.test(parameter)) {
					children.add(withSelector(withImage(createChildAction(descriptor, parentSelection), descriptor)));
					childDescriptors.add(descriptor);
				}
			}
			renameNewObjects(children, childDescriptors, feature -> groupLabel(parent, feature));
			addSubmenu(menu, Messages.EditorContextMenu_newChild, children);
		}
		if (selection.size() == 1) {
			Object selected = selection.getFirstElement();
			if (siblingsShown) {
				List<IAction> siblings = new ArrayList<>();
				List<Object> siblingDescriptors = new ArrayList<>(domain.getNewChildDescriptors(null, selected));
				for (Object descriptor : siblingDescriptors) {
					siblings.add(withSelector(withImage(createSiblingAction(descriptor), descriptor)));
				}
				renameNewObjects(siblings, siblingDescriptors, feature -> null);
				addSubmenu(menu, Messages.EditorContextMenu_newSibling, siblings);
			}
		}
		menu.add(new Separator(GROUP_UNDO));
		menu.add(undoAction);
		menu.add(redoAction);
		menu.add(new Separator(GROUP_CLIPBOARD));
		menu.add(cutAction);
		menu.add(copyAction);
		menu.add(pasteAction);
		if (moveTo != null) {
			menu.add(moveTo);
		}
		menu.add(new Separator(GROUP_DELETE));
		menu.add(deleteAction);
		menu.add(new Separator(GROUP_ADDITIONS));
		addContributions(menu);
	}

	/** Makes a New Child action for a parent; override to make another kind. */
	protected IAction createChildAction(Object descriptor, IStructuredSelection parent) {
		return new InitializingCreateChildAction(domain, parent, descriptor, initialization);
	}

	/** Makes a New Sibling action; override to make another kind. */
	protected IAction createSiblingAction(Object descriptor) {
		return new InitializingCreateSiblingAction(domain, selection, descriptor, initialization);
	}

	/**
	 * Names New Child and New Sibling entries by the singular display name
	 * of the class they create, where code or a Vernacular model file names
	 * the class or the feature; an entry whose class appears more than once
	 * adds the name of the feature's group, or else the feature's. Other entries
	 * keep the item provider's text.
	 *
	 * @param groupLabel the label of a feature's group node, or {@code null} for one without
	 */
	static void renameNewObjects(List<IAction> actions, List<?> descriptors,
			Function<EStructuralFeature, String> groupLabel) {
		Map<EClass, Integer> counts = new HashMap<>();
		for (Object descriptor : descriptors) {
			if (descriptor instanceof CommandParameter parameter && parameter.getValue() instanceof EObject child) {
				counts.merge(child.eClass(), 1, Integer::sum);
			}
		}
		for (int i = 0; i < actions.size(); i++) {
			if (descriptors.get(i) instanceof CommandParameter parameter
					&& parameter.getValue() instanceof EObject child) {
				EStructuralFeature feature = parameter.getEStructuralFeature();
				boolean ambiguous = counts.get(child.eClass()) > 1 && feature != null;
				String group = ambiguous ? groupLabel.apply(feature) : null;
				if (DisplayNames.explicitName(child.eClass()) == null && group == null
						&& (!ambiguous || DisplayNames.explicitName(feature) == null)) {
					continue;
				}
				String text = DisplayNames.name(child.eClass());
				if (ambiguous) {
					text = text + " (" + (group != null ? group : DisplayNames.name(feature)) + ")";
				}
				actions.get(i).setText(text);
			}
		}
	}

	/** What the group node is called that shows a feature's values in an object, or {@code null} if none does. */
	private String groupLabel(Object parent, EStructuralFeature feature) {
		if (parent instanceof EObject owner && feature instanceof EReference reference
				&& domain instanceof AdapterFactoryEditingDomain adapterDomain
				&& adapterDomain.getAdapterFactory() instanceof PresentationAdapterFactory factory) {
			return factory.getPresentation().getGroupName(owner.eClass(), reference);
		}
		return null;
	}

	private IAction withImage(IAction action, Object descriptor) {
		if (action.getImageDescriptor() == null && descriptor instanceof CommandParameter parameter
				&& domain instanceof AdapterFactoryEditingDomain adapterDomain) {
			Object image = new AdapterFactoryItemDelegator(adapterDomain.getAdapterFactory())
					.getImage(parameter.getValue());
			MenuImages.set(action, image);
		}
		return action;
	}

	private IAction withSelector(IAction action) {
		if (action instanceof InitializingCreateChildAction child) {
			child.setSelector(this::selectInViewer);
		} else if (action instanceof InitializingCreateSiblingAction sibling) {
			sibling.setSelector(this::selectInViewer);
		} else if (action instanceof ObjectActionItem item) {
			item.setSelector(this::selectInViewer);
		}
		return action;
	}

	/** Selects objects once the viewer has caught up with the command that made them; keeps the selection if none shows. */
	private void selectInViewer(Collection<?> objects) {
		if (viewer == null || objects.isEmpty()) {
			return;
		}
		StructuredViewer shown = viewer;
		shown.getControl().getDisplay().asyncExec(() -> {
			if (shown.getControl().isDisposed()) {
				return;
			}
			ISelection before = shown.getSelection();
			shown.setSelection(new StructuredSelection(List.copyOf(objects)), true);
			if (shown.getSelection().isEmpty() && !before.isEmpty()) {
				shown.setSelection(before);
			}
		});
	}

	private static void addSubmenu(IMenuManager menu, String text, List<IAction> actions) {
		if (!actions.isEmpty()) {
			MenuManager submenu = new MenuManager(text);
			actions.forEach(submenu::add);
			menu.add(submenu);
		}
	}

	private void addContributions(IMenuManager menu) {
		List<EObject> objects = selectedObjects();
		if (objects.isEmpty()) {
			return;
		}
		addObjectActions(menu, objects);
		contributions.forEach((eClass, list) -> {
			if (objects.stream().allMatch(eClass::isInstance)) {
				for (MenuContribution contribution : list) {
					for (Object item : contribution.getItems(List.copyOf(objects), domain)) {
						add(menu, contribution.getGroup(), item);
					}
				}
			}
		});
	}

	/**
	 * Adds the object actions offered for the selection, each in its group and
	 * submenu.
	 */
	private void addObjectActions(IMenuManager menu, List<EObject> objects) {
		Map<String, MenuManager> submenus = new HashMap<>();
		for (ObjectAction action : interaction.getActions(objects)) {
			String group = action.getGroup() == null ? GROUP_ADDITIONS : action.getGroup();
			IAction item = withSelector(new ObjectActionItem(action, objects, domain));
			if (action.getSubmenu() == null) {
				add(menu, group, item);
			} else {
				submenus.computeIfAbsent(group + "/" + action.getSubmenu(), key -> {
					MenuManager submenu = new MenuManager(action.getSubmenu());
					add(menu, group, submenu);
					return submenu;
				}).add(item);
			}
		}
	}

	private static void add(IMenuManager menu, String group, Object item) {
		boolean hasGroup = menu.find(group) != null;
		if (item instanceof IAction action) {
			if (hasGroup) {
				menu.appendToGroup(group, action);
			} else {
				menu.add(action);
			}
		} else if (item instanceof IContributionItem contributionItem) {
			if (hasGroup) {
				menu.appendToGroup(group, contributionItem);
			} else {
				menu.add(contributionItem);
			}
		}
	}

	/** The selected model objects, or an empty list if anything else is selected too. */
	private List<EObject> selectedObjects() {
		List<EObject> objects = new ArrayList<>();
		for (Object item : (Collection<?>) selection.toList()) {
			if (!(AdapterFactoryEditingDomain.unwrap(item) instanceof EObject object)) {
				return List.of();
			}
			objects.add(object);
		}
		return objects;
	}

	public UndoAction getUndoAction() {
		return undoAction;
	}

	public RedoAction getRedoAction() {
		return redoAction;
	}

	public CutAction getCutAction() {
		return cutAction;
	}

	public CopyAction getCopyAction() {
		return copyAction;
	}

	public PasteAction getPasteAction() {
		return pasteAction;
	}

	public SafeDeleteAction getDeleteAction() {
		return deleteAction;
	}

	/** The domain the menu's commands run in. */
	public EditingDomain getEditingDomain() {
		return domain;
	}

	/**
	 * Runs the menu's commands in another domain from now on, such as when an
	 * application opens another model with a domain of its own.
	 */
	public void setEditingDomain(EditingDomain newDomain) {
		if (newDomain == domain) {
			return;
		}
		domain.getCommandStack().removeCommandStackListener(commandStackListener);
		domain = newDomain;
		undoAction.setEditingDomain(newDomain);
		redoAction.setEditingDomain(newDomain);
		cutAction.setEditingDomain(newDomain);
		copyAction.setEditingDomain(newDomain);
		pasteAction.setEditingDomain(newDomain);
		deleteAction.setEditingDomain(newDomain);
		newDomain.getCommandStack().addCommandStackListener(commandStackListener);
		update();
	}

	/** Stops following the command stack. */
	public void dispose() {
		domain.getCommandStack().removeCommandStackListener(commandStackListener);
	}
}
