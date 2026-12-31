/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.ui;

import org.eclipse.ui.IWorkbenchPartConstants;
import org.eclipse.ui.IPropertyListener;
import java.net.URL;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.part.ISetSelectionTarget;
import org.eclipse.ui.part.ViewPart;
import com.humanfactor.emf.vernacular.validation.edit.FixCommands;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList.Problem;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsTable.Grouping;
import com.humanfactor.emf.vernacular.validation.ui.messages.Messages;

/**
 * The Model Problems view: lists the problems of the model in the active part.
 * <p>
 * A part, an editor or a view such as a navigator, takes part by adapting to
 * {@link ValidationTracker}; while another kind of part is active, the view
 * keeps showing the last model. Opening a problem selects its element in the
 * part, if the part is an {@link ISetSelectionTarget} or an
 * {@link IViewerProvider}. Element names and icons come from the part's
 * adapter factory when its editing domain is an
 * {@link AdapterFactoryEditingDomain}. Quick fixes from the context menu run on
 * the part's command stack, so they can be undone, when the part is an
 * {@link IEditingDomainProvider}.
 * <p>
 * The view menu's Group By lists problems as they are, or groups them by rule
 * or by element. The view remembers the choice, the severities shown and
 * whether it shows only the selected element.
 */
public class ProblemsView extends ViewPart {

	/** The view's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.validation.ui.problems";

	private final Map<IWorkbenchPart, ProblemList> lists = new IdentityHashMap<>();
	private static final String SEVERITY_KEY = "severity.";
	private static final String SCOPE_KEY = "selectionOnly";
	private static final String GROUPING_KEY = "grouping";

	private ProblemsTable table;
	private IWorkbenchPart followed;
	private IMemento memento;
	private Action selectionOnly;
	private final Map<Grouping, Action> groupingActions = new EnumMap<>(Grouping.class);

	private final ISelectionListener selectionListener = (part, selection) -> {
		if (part == followed && selectionOnly != null && selectionOnly.isChecked()) {
			scopeTo(selection);
		}
	};

	/** The part followed shows another model now, as a navigator over several open ones does. */
	private final IPropertyListener inputListener = (source, property) -> {
		if (property == IWorkbenchPartConstants.PROP_INPUT && source == followed) {
			show(followed.getAdapter(ValidationTracker.class) == null ? null : followed);
		}
	};

	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partActivated(IWorkbenchPartReference reference) {
			IWorkbenchPart part = reference.getPart(false);
			if (part != null && part != ProblemsView.this) {
				show(part);
			}
		}

		/** Until a model is shown, follows a part with one as soon as it opens, such as at startup. */
		@Override
		public void partOpened(IWorkbenchPartReference reference) {
			IWorkbenchPart part = reference.getPart(false);
			if (followed == null && part != null && part != ProblemsView.this
					&& part.getAdapter(ValidationTracker.class) != null) {
				show(part);
			}
		}

		@Override
		public void partClosed(IWorkbenchPartReference reference) {
			IWorkbenchPart part = reference.getPart(false);
			if (part != null) {
				ProblemList list = lists.remove(part);
				if (part == followed) {
					show(null);
				}
				if (list != null) {
					list.dispose();
				}
			}
		}
	};

	@Override
	public void init(IViewSite site, IMemento memento) throws PartInitException {
		super.init(site, memento);
		this.memento = memento;
	}

	@Override
	public void createPartControl(Composite parent) {
		table = new ProblemsTable(parent);
		table.addOpenListener(this::open);
		getSite().setSelectionProvider(table.getViewer());
		createActions();
		getSite().getPage().addPartListener(partListener);
		getSite().getPage().addPostSelectionListener(selectionListener);
		showActivePart();
		// At startup the active part may not exist yet: look again once it does.
		getSite().getShell().getDisplay().asyncExec(() -> {
			if (table != null && !table.getControl().isDisposed() && followed == null) {
				showActivePart();
			}
		});
	}

	@Override
	public void saveState(IMemento state) {
		super.saveState(state);
		for (int severity : SEVERITIES) {
			state.putBoolean(SEVERITY_KEY + severity, table.isSeverityShown(severity));
		}
		state.putBoolean(SCOPE_KEY, selectionOnly.isChecked());
		state.putString(GROUPING_KEY, table.getGrouping().name());
	}

	private static final int[] SEVERITIES = { Diagnostic.ERROR, Diagnostic.WARNING, Diagnostic.INFO };

	private void createActions() {
		IToolBarManager toolBar = getViewSite().getActionBars().getToolBarManager();
		String[] names = { Messages.ProblemsView_showErrors, Messages.ProblemsView_showWarnings,
				Messages.ProblemsView_showInfos };
		String[] icons = { "error", "warning", "info" };
		for (int i = 0; i < SEVERITIES.length; i++) {
			int severity = SEVERITIES[i];
			Action action = new Action(names[i], IAction.AS_CHECK_BOX) {
				@Override
				public void run() {
					table.setSeverityShown(severity, isChecked());
				}
			};
			action.setImageDescriptor(icon(icons[i]));
			boolean shown = restore(SEVERITY_KEY + severity, true);
			action.setChecked(shown);
			table.setSeverityShown(severity, shown);
			toolBar.add(action);
		}
		selectionOnly = new Action(Messages.ProblemsView_showOnlyTheSelectedElement, IAction.AS_CHECK_BOX) {
			@Override
			public void run() {
				if (isChecked() && followed != null) {
					scopeTo(followed.getSite().getSelectionProvider() == null ? null
							: followed.getSite().getSelectionProvider().getSelection());
				} else {
					table.setScope(null);
				}
			}
		};
		selectionOnly.setChecked(restore(SCOPE_KEY, false));
		IMenuManager viewMenu = getViewSite().getActionBars().getMenuManager();
		viewMenu.add(groupByMenu());
		viewMenu.add(new Separator());
		viewMenu.add(selectionOnly);
	}

	private MenuManager groupByMenu() {
		Grouping restored = Grouping.NONE;
		String saved = memento == null ? null : memento.getString(GROUPING_KEY);
		for (Grouping grouping : Grouping.values()) {
			if (grouping.name().equals(saved)) {
				restored = grouping;
			}
		}
		table.setGrouping(restored);
		MenuManager menu = new MenuManager(Messages.ProblemsView_groupBy);
		String[] names = { Messages.ProblemsView_none, Messages.ProblemsView_rule, Messages.ProblemsView_element };
		for (Grouping grouping : Grouping.values()) {
			Action action = new Action(names[grouping.ordinal()], IAction.AS_RADIO_BUTTON) {
				@Override
				public void run() {
					if (isChecked()) {
						table.setGrouping(grouping);
					}
				}
			};
			action.setChecked(grouping == restored);
			groupingActions.put(grouping, action);
			menu.add(action);
		}
		return menu;
	}

	/** Groups the problems, as the Group By menu does. */
	public void setGrouping(Grouping grouping) {
		table.setGrouping(grouping);
		groupingActions.forEach((each, action) -> action.setChecked(each == grouping));
	}

	private boolean restore(String key, boolean defaultValue) {
		Boolean value = memento == null ? null : memento.getBoolean(key);
		return value == null ? defaultValue : value;
	}

	private void scopeTo(ISelection selection) {
		if (selection instanceof IStructuredSelection structured
				&& structured.getFirstElement() instanceof EObject object) {
			table.setScope(object);
		} else if (selection == null || selection.isEmpty()) {
			table.setScope(null);
		}
		// Other elements, such as grouping nodes, keep the current scope.
	}

	private static ImageDescriptor icon(String name) {
		URL url = ProblemsView.class.getResource("/icons/obj16/" + name + ".png");
		return url == null ? ImageDescriptor.getMissingImageDescriptor() : ImageDescriptor.createFromURL(url);
	}

	@Override
	public void setFocus() {
		table.getViewer().getControl().setFocus();
	}

	@Override
	public void dispose() {
		getSite().getPage().removePartListener(partListener);
		getSite().getPage().removePostSelectionListener(selectionListener);
		follow(null);
		lists.values().forEach(ProblemList::dispose);
		lists.clear();
		super.dispose();
	}

	/** Returns the table, for tests and for subclasses. */
	public ProblemsTable getTable() {
		return table;
	}

	private void showActivePart() {
		IWorkbenchPart active = getSite().getPage().getActivePart();
		show(active != null && active != this && active.getAdapter(ValidationTracker.class) != null ? active
				: getSite().getPage().getActiveEditor());
	}

	private void show(IWorkbenchPart part) {
		ValidationTracker tracker = part == null ? null : part.getAdapter(ValidationTracker.class);
		if (tracker == null) {
			if (part == null) {
				follow(null);
				table.setScope(null);
				table.setInput(null);
			}
			// Keep showing the last model while a part without a model is active.
			return;
		}
		if (followed != part) {
			table.setScope(null);
		}
		follow(part);
		ProblemList list = lists.get(part);
		if (list == null || list.getTracker() != tracker) {
			if (list != null) {
				list.dispose();
			}
			list = new ProblemList(tracker);
			lists.put(part, list);
		}
		EditingDomain domain = part instanceof IEditingDomainProvider provider ? provider.getEditingDomain() : null;
		table.setAdapterFactory(
				domain instanceof AdapterFactoryEditingDomain factoryDomain ? factoryDomain.getAdapterFactory() : null);
		table.setFixHandler(domain == null ? null : (problem, fix) -> {
			if (!FixCommands.execute(domain, fix)) {
				MessageDialog.openInformation(getSite().getShell(), Messages.ProblemsView_quickFix,
						NLS.bind(Messages.ProblemsView_fixFailed, fix.getLabel()));
			}
		});
		table.setInput(list);
		setContentDescription(part.getTitle());
	}

	private void follow(IWorkbenchPart part) {
		if (followed != part) {
			if (followed != null) {
				followed.removePropertyListener(inputListener);
			}
			followed = part;
			if (followed != null) {
				followed.addPropertyListener(inputListener);
			}
		}
	}

	private void open(Problem problem) {
		if (followed == null) {
			return;
		}
		StructuredSelection selection = new StructuredSelection(List.of(problem.object()));
		getSite().getPage().activate(followed);
		ISetSelectionTarget target = followed.getAdapter(ISetSelectionTarget.class);
		if (target == null && followed instanceof ISetSelectionTarget direct) {
			target = direct;
		}
		if (target != null) {
			target.selectReveal(selection);
		} else if (followed instanceof IViewerProvider provider && provider.getViewer() != null) {
			provider.getViewer().setSelection(selection, true);
		}
	}
}
