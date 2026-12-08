/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.validation.ui;

import java.net.URL;
import java.util.HashSet;
import java.util.List;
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
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.vernacular.validation.Labels;
import org.vernacular.validation.edit.ItemProviderLabels;
import org.vernacular.validation.fix.Fix;
import org.vernacular.validation.tracking.ProblemList;
import org.vernacular.validation.tracking.ProblemList.Problem;

/**
 * A table of the problems in a {@link ProblemList}, with a one-line summary
 * above it. It does not need the workbench, so it can sit in any SWT
 * composite: a view, a dialog or a form.
 * <p>
 * Changes to the problem list are shown in one refresh, after the change that
 * caused them has finished.
 */
public class ProblemsTable {

	private final Composite control;
	private final Label summary;
	private final TableViewer viewer;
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
	private boolean refreshPending;

	public ProblemsTable(Composite parent) {
		control = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().spacing(0, 4).applyTo(control);
		resources = new LocalResourceManager(JFaceResources.getResources(), control);

		summary = new Label(control, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, false).indent(4, 2).applyTo(summary);

		Composite tableHolder = new Composite(control, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(tableHolder);
		TableColumnLayout layout = new TableColumnLayout();
		tableHolder.setLayout(layout);
		viewer = new TableViewer(tableHolder, SWT.MULTI | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());

		column(layout, "Description", 50, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return ((Problem) element).message();
			}

			@Override
			public Image getImage(Object element) {
				return severityImage(((Problem) element).severity());
			}
		});
		column(layout, "Element", 25, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				Problem problem = (Problem) element;
				return itemLabels != null ? itemLabels.getText(problem.object()) : labels.objectLabel(problem.object());
			}

			@Override
			public Image getImage(Object element) {
				return itemLabels != null ? itemLabels.getImage(((Problem) element).object()) : null;
			}
		});
		column(layout, "Field", 15, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				Problem problem = (Problem) element;
				return problem.feature() == null ? "" : labels.featureLabel(problem.object(), problem.feature());
			}
		});
		column(layout, "Rule", 10, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return Objects.requireNonNullElse(((Problem) element).ruleId(), "");
			}
		});

		viewer.addOpenListener(event -> {
			if (event.getSelection() instanceof IStructuredSelection selection
					&& selection.getFirstElement() instanceof Problem problem) {
				for (Consumer<Problem> openListener : openListeners) {
					openListener.accept(problem);
				}
			}
		});
		MenuManager menu = new MenuManager();
		menu.setRemoveAllWhenShown(true);
		menu.addMenuListener(this::fillContextMenu);
		viewer.getTable().setMenu(menu.createContextMenu(viewer.getTable()));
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
		itemLabels = adapterFactory == null ? null : new AdapterFactoryLabelProvider(adapterFactory);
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

	public TableViewer getViewer() {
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
		viewer.setInput(shown);
		String text = summarize(input);
		if (shown.size() < all.size()) {
			text += " (" + shown.size() + " of " + all.size() + " shown)";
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

	/** Returns the problems the table shows, after filtering. */
	@SuppressWarnings("unchecked")
	public List<Problem> getShownProblems() {
		return (List<Problem>) viewer.getInput();
	}

	private boolean isShown(Problem problem) {
		return shownSeverities.contains(problem.severity())
				&& (scope == null || EcoreUtil.isAncestor(scope, problem.object()));
	}

	/** Builds the summary line for a problem list. */
	public static String summarize(ProblemList problems) {
		if (problems == null) {
			return "No model selected";
		}
		if (problems.size() == 0) {
			return "No problems";
		}
		StringBuilder text = new StringBuilder();
		append(text, problems.count(Diagnostic.ERROR), "error", "errors");
		append(text, problems.count(Diagnostic.WARNING), "warning", "warnings");
		append(text, problems.count(Diagnostic.INFO), "info", "infos");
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
			Action none = new Action("No quick fixes available") {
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
			text.append(count).append(' ').append(count == 1 ? one : many);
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

	private void column(TableColumnLayout layout, String title, int weight, ColumnLabelProvider labelProvider) {
		TableViewerColumn column = new TableViewerColumn(viewer, SWT.LEFT);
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
