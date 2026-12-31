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

import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.layout.TreeColumnLayout;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.ITreeViewerListener;
import org.eclipse.jface.viewers.TreeExpansionEvent;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider;
import com.humanfactor.emf.vernacular.validation.Labels;
import com.humanfactor.emf.vernacular.validation.edit.ItemProviderLabels;
import com.humanfactor.emf.vernacular.validation.fix.Fix;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList.Problem;
import com.humanfactor.emf.vernacular.validation.ui.messages.Messages;

/**
 * A table of the problems in a {@link ProblemList}, with a one-line summary
 * above it. It does not need the workbench, so it can sit in any SWT
 * composite: a view, a dialog or a form.
 * <p>
 * Problems can be listed as they are, or grouped by rule or by element (see
 * {@link #setGrouping(Grouping)}); a group shows how many problems it holds,
 * and stays collapsed or expanded as the problems change.
 * <p>
 * Changes to the problem list are shown in one refresh, after the change that
 * caused them has finished.
 */
public class ProblemsTable {

	/** How the table groups its problems. */
	public enum Grouping {
		/** One row per problem. */
		NONE,
		/** A group per rule, in order of rule id; problems with no rule last. */
		RULE,
		/**
		 * A group per element, in the order the elements' problems are listed: an
		 * element with an error comes before one with only warnings.
		 */
		ELEMENT
	}

	/**
	 * A group row: the problems that share a rule or an element.
	 *
	 * @param grouping how the group was made
	 * @param key      the rule id or element; {@code null} for problems with no rule
	 * @param problems the problems shown in the group
	 */
	public record Group(Grouping grouping, Object key, List<Problem> problems) {

		/** Groups are the same when they group by the same key, whatever they hold. */
		@Override
		public boolean equals(Object other) {
			return other instanceof Group group && grouping == group.grouping && Objects.equals(key, group.key);
		}

		@Override
		public int hashCode() {
			return Objects.hash(grouping, key);
		}

		/** The most severe of the group's problems. */
		public int severity() {
			return problems.stream().mapToInt(Problem::severity).max().orElse(Diagnostic.OK);
		}
	}

	private final Composite control;
	private final Label summary;
	private final TreeViewer viewer;
	private final LocalResourceManager resources;
	private final List<Consumer<Problem>> openListeners = new CopyOnWriteArrayList<>();
	private BiConsumer<Problem, Fix> fixHandler;
	private final ProblemList.Listener listener = list -> scheduleRefresh();
	private AdapterFactoryLabelProvider itemLabels;
	private Labels labels = Labels.DEFAULT;
	private ProblemList input;
	private final Set<Integer> shownSeverities = new HashSet<>(
			Set.of(Diagnostic.ERROR, Diagnostic.WARNING, Diagnostic.INFO));
	private EObject scope;
	private Grouping grouping = Grouping.NONE;
	private List<Problem> shownProblems = List.of();
	private final Set<Group> collapsed = new HashSet<>();
	private boolean refreshPending;

	public ProblemsTable(Composite parent) {
		control = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().spacing(0, 4).applyTo(control);
		resources = new LocalResourceManager(JFaceResources.getResources(), control);

		summary = new Label(control, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, false).indent(4, 2).applyTo(summary);

		Composite treeHolder = new Composite(control, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(treeHolder);
		TreeColumnLayout layout = new TreeColumnLayout();
		treeHolder.setLayout(layout);
		viewer = new TreeViewer(treeHolder, SWT.MULTI | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
		viewer.getTree().getAccessible().addAccessibleListener(new AccessibleAdapter() {
			@Override
			public void getName(AccessibleEvent e) {
				if (e.childID == ACC.CHILDID_SELF) {
					e.result = Messages.ProblemsTable_problems;
				}
			}
		});
		viewer.getTree().setHeaderVisible(true);
		viewer.getTree().setLinesVisible(true);
		viewer.setContentProvider(new GroupContentProvider());

		column(layout, Messages.ProblemsTable_description, 50, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return element instanceof Group group ? groupText(group) : ((Problem) element).message();
			}

			@Override
			public Image getImage(Object element) {
				if (element instanceof Group group) {
					return group.grouping() == Grouping.ELEMENT && itemLabels != null
							? itemLabels.getImage(group.key())
							: severityImage(group.severity());
				}
				return severityImage(((Problem) element).severity());
			}
		});
		column(layout, Messages.ProblemsTable_element, 25, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return element instanceof Problem problem && grouping != Grouping.ELEMENT ? objectText(problem.object())
						: "";
			}

			@Override
			public Image getImage(Object element) {
				return element instanceof Problem problem && grouping != Grouping.ELEMENT && itemLabels != null
						? itemLabels.getImage(problem.object())
						: null;
			}
		});
		column(layout, Messages.ProblemsTable_field, 15, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return element instanceof Problem problem && problem.feature() != null
						? labels.featureLabel(problem.object(), problem.feature())
						: "";
			}
		});
		column(layout, Messages.ProblemsTable_rule, 10, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return element instanceof Problem problem ? Objects.requireNonNullElse(problem.ruleId(), "") : "";
			}
		});

		viewer.addOpenListener(event -> {
			if (event.getSelection() instanceof IStructuredSelection selection) {
				if (selection.getFirstElement() instanceof Problem problem) {
					for (Consumer<Problem> openListener : openListeners) {
						openListener.accept(problem);
					}
				} else if (selection.getFirstElement() instanceof Group group) {
					boolean expand = !viewer.getExpandedState(group);
					viewer.setExpandedState(group, expand);
					if (expand) {
						collapsed.remove(group);
					} else {
						collapsed.add(group);
					}
				}
			}
		});
		viewer.addTreeListener(new ITreeViewerListener() {
			@Override
			public void treeExpanded(TreeExpansionEvent event) {
				collapsed.remove(event.getElement());
			}

			@Override
			public void treeCollapsed(TreeExpansionEvent event) {
				if (event.getElement() instanceof Group group) {
					collapsed.add(group);
				}
			}
		});
		MenuManager menu = new MenuManager();
		menu.setRemoveAllWhenShown(true);
		menu.addMenuListener(this::fillContextMenu);
		viewer.getTree().setMenu(menu.createContextMenu(viewer.getTree()));
		control.addDisposeListener(event -> menu.dispose());

		control.addDisposeListener(event -> {
			setInput(null);
			if (itemLabels != null) {
				itemLabels.dispose();
			}
		});
		refresh();
	}

	/**
	 * Uses the item providers of an adapter factory for element names, icons
	 * and field names; {@code null} uses plain names from the model.
	 */
	public void setAdapterFactory(AdapterFactory adapterFactory) {
		if (itemLabels != null) {
			itemLabels.dispose();
		}
		itemLabels = adapterFactory == null ? null : new ModelItemLabelProvider(adapterFactory);
		labels = adapterFactory == null ? Labels.DEFAULT : new ItemProviderLabels(adapterFactory);
		refresh();
	}

	/** Shows a problem list, or nothing for {@code null}. */
	public void setInput(ProblemList problems) {
		if (input == problems) {
			return;
		}
		if (input != null) {
			input.removeListener(listener);
		}
		input = problems;
		if (input != null) {
			input.addListener(listener);
		}
		if (!control.isDisposed()) {
			refresh();
		}
	}

	public ProblemList getInput() {
		return input;
	}

	/** Called with the problem the user opens, by double-click or Enter. */
	public void addOpenListener(Consumer<Problem> openListener) {
		openListeners.add(openListener);
	}

	public void removeOpenListener(Consumer<Problem> openListener) {
		openListeners.remove(openListener);
	}

	/**
	 * Sets what to do when the user chooses a fix from the context menu, such
	 * as running it on the editor's command stack. With no handler, the menu
	 * offers no fixes.
	 */
	public void setFixHandler(BiConsumer<Problem, Fix> fixHandler) {
		this.fixHandler = fixHandler;
	}

	/** Returns the selected problems. */
	public List<Problem> getSelectedProblems() {
		return viewer.getStructuredSelection().stream().filter(Problem.class::isInstance).map(Problem.class::cast)
				.toList();
	}

	public Control getControl() {
		return control;
	}

	/**
	 * Returns the viewer. Its elements are {@link Problem}s, and {@link Group}s
	 * while the table groups them.
	 */
	public TreeViewer getViewer() {
		return viewer;
	}

	/** Returns the summary line, such as "2 errors, 1 warning". */
	public String getSummary() {
		return summary.getText();
	}

	/** Shows the current problems now. */
	public void refresh() {
		refreshPending = false;
		if (control.isDisposed()) {
			return;
		}
		List<Problem> all = input == null ? List.of() : input.getProblems();
		List<Problem> shown = all.stream().filter(this::isShown).toList();
		shownProblems = shown;
		viewer.getTree().setRedraw(false);
		try {
			List<Object> roots = roots(shown);
			viewer.setInput(roots);
			collapsed.retainAll(roots);
			viewer.setExpandedElements(roots.stream().filter(root -> root instanceof Group && !collapsed.contains(root))
					.toArray());
		} finally {
			viewer.getTree().setRedraw(true);
		}
		String text = summarize(input);
		if (shown.size() < all.size()) {
			text = NLS.bind(Messages.ProblemsTable_shown, new Object[] { text, shown.size(), all.size() });
		}
		summary.setText(text);
		control.layout(true);
	}

	/**
	 * Shows or hides problems of one severity: {@link Diagnostic#ERROR},
	 * {@link Diagnostic#WARNING} or {@link Diagnostic#INFO}.
	 */
	public void setSeverityShown(int severity, boolean shown) {
		if (shown ? shownSeverities.add(severity) : shownSeverities.remove(severity)) {
			refresh();
		}
	}

	public boolean isSeverityShown(int severity) {
		return shownSeverities.contains(severity);
	}

	/**
	 * Shows only problems of this object and the objects it contains, or all
	 * problems for {@code null}.
	 */
	public void setScope(EObject scope) {
		if (this.scope != scope) {
			this.scope = scope;
			refresh();
		}
	}

	public EObject getScope() {
		return scope;
	}

	/**
	 * Groups the problems by rule or by element, or lists them ungrouped for
	 * {@link Grouping#NONE}. Groups start expanded.
	 */
	public void setGrouping(Grouping grouping) {
		Objects.requireNonNull(grouping);
		if (this.grouping != grouping) {
			this.grouping = grouping;
			collapsed.clear();
			refresh();
		}
	}

	public Grouping getGrouping() {
		return grouping;
	}

	/** Returns the problems the table shows, after filtering, in the order they are listed. */
	public List<Problem> getShownProblems() {
		if (grouping == Grouping.NONE) {
			return shownProblems;
		}
		List<Problem> listed = new ArrayList<>();
		for (Object root : roots(shownProblems)) {
			listed.addAll(((Group) root).problems());
		}
		return listed;
	}

	/** Returns the groups the table shows, or none while it does not group. */
	@SuppressWarnings("unchecked")
	public List<Group> getGroups() {
		return grouping == Grouping.NONE ? List.of() : (List<Group>) (List<?>) viewer.getInput();
	}

	private List<Object> roots(List<Problem> shown) {
		if (grouping == Grouping.NONE) {
			return List.copyOf(shown);
		}
		Map<Object, List<Problem>> byKey = new LinkedHashMap<>();
		for (Problem problem : shown) {
			Object key = grouping == Grouping.RULE ? problem.ruleId() : problem.object();
			byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(problem);
		}
		List<Object> groups = new ArrayList<>();
		byKey.forEach((key, problems) -> groups.add(new Group(grouping, key, List.copyOf(problems))));
		if (grouping == Grouping.RULE) {
			groups.sort(Comparator.comparing(group -> (String) ((Group) group).key(),
					Comparator.nullsLast(Comparator.naturalOrder())));
		}
		return groups;
	}

	private String groupText(Group group) {
		String name = group.grouping() == Grouping.ELEMENT ? objectText((EObject) group.key())
				: group.key() == null ? Messages.ProblemsTable_noRule : (String) group.key();
		return name + " (" + group.problems().size() + ")";
	}

	private String objectText(EObject object) {
		return itemLabels != null ? itemLabels.getText(object) : labels.objectLabel(object);
	}

	/** Problems at the top level, or groups with their problems below. */
	private static final class GroupContentProvider implements ITreeContentProvider {
		private final Map<Problem, Group> parents = new IdentityHashMap<>();

		@Override
		public Object[] getElements(Object input) {
			parents.clear();
			if (!(input instanceof List<?> list)) {
				return new Object[0];
			}
			for (Object root : list) {
				if (root instanceof Group group) {
					group.problems().forEach(problem -> parents.put(problem, group));
				}
			}
			return list.toArray();
		}

		@Override
		public Object[] getChildren(Object parent) {
			return parent instanceof Group group ? group.problems().toArray() : new Object[0];
		}

		@Override
		public Object getParent(Object element) {
			return parents.get(element);
		}

		@Override
		public boolean hasChildren(Object element) {
			return element instanceof Group group && !group.problems().isEmpty();
		}
	}

	private boolean isShown(Problem problem) {
		return shownSeverities.contains(problem.severity())
				&& (scope == null || EcoreUtil.isAncestor(scope, problem.object()));
	}

	/** Builds the summary line for a problem list. */
	public static String summarize(ProblemList problems) {
		if (problems == null) {
			return Messages.ProblemsTable_noModelSelected;
		}
		if (problems.size() == 0) {
			return Messages.ProblemsTable_noProblems;
		}
		StringBuilder text = new StringBuilder();
		append(text, problems.count(Diagnostic.ERROR), Messages.ProblemsTable_oneError, Messages.ProblemsTable_errors);
		append(text, problems.count(Diagnostic.WARNING), Messages.ProblemsTable_oneWarning,
				Messages.ProblemsTable_warnings);
		append(text, problems.count(Diagnostic.INFO), Messages.ProblemsTable_oneInfo, Messages.ProblemsTable_infos);
		return text.toString();
	}

	/**
	 * Adds an entry for each fix of the selected problem. Subclasses may add
	 * more entries.
	 */
	protected void fillContextMenu(IMenuManager menu) {
		List<Problem> selected = getSelectedProblems();
		if (fixHandler == null || selected.size() != 1) {
			return;
		}
		Problem problem = selected.get(0);
		if (!problem.hasFixes()) {
			Action none = new Action(Messages.ProblemsTable_noQuickFixesAvailable) {
			};
			none.setEnabled(false);
			menu.add(none);
			return;
		}
		for (Fix fix : problem.fixes()) {
			menu.add(new Action(fix.getLabel()) {
				@Override
				public void run() {
					BiConsumer<Problem, Fix> handler = fixHandler;
					if (handler != null) {
						handler.accept(problem, fix);
					}
				}
			});
		}
	}

	private static void append(StringBuilder text, int count, String one, String many) {
		if (count > 0) {
			if (text.length() > 0) {
				text.append(", ");
			}
			text.append(count == 1 ? one : NLS.bind(many, count));
		}
	}

	private void scheduleRefresh() {
		if (refreshPending || control.isDisposed()) {
			return;
		}
		refreshPending = true;
		control.getDisplay().asyncExec(() -> {
			if (refreshPending) {
				refresh();
			}
		});
	}

	private void column(TreeColumnLayout layout, String title, int weight, ColumnLabelProvider labelProvider) {
		TreeViewerColumn column = new TreeViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.setLabelProvider(labelProvider);
		layout.setColumnData(column.getColumn(), new ColumnWeightData(weight, 60, true));
	}

	private Image severityImage(int severity) {
		String name = severity >= Diagnostic.ERROR ? "error" : severity >= Diagnostic.WARNING ? "warning" : "info";
		URL url = ProblemsTable.class.getResource("/icons/obj16/" + name + ".png");
		return url == null ? null : resources.create(ImageDescriptor.createFromURL(url));
	}
}
