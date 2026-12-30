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

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.part.ViewPart;

import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.RuleRun;
import com.humanfactor.emf.vernacular.workbench.RuleRun.Outcome;
import com.humanfactor.emf.vernacular.workbench.rules.RuledPackage;

/**
 * What the rules in the rules editor used last find in the objects that the
 * preview shows: each rule with how many objects it finds, and those with what
 * it says about them. It runs the rules again after each change to them or to
 * the objects. Double-clicking an object shows it in the preview, and
 * double-clicking a rule shows it in its editor.
 */
public class RuleResultsView extends ViewPart {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.ruleresults";

	/** Shown while no rules are open. */
	public static final String NO_RULES = "Open an .ecore with Edit Validation Rules to run its rules.";

	/** More than anyone reads; the count beside the rule is of all. */
	private static final int MOST_SHOWN = 500;

	private ModelRulesEditor editor;
	private ModelDocument document;
	private CommandStack stack;
	private PreviewView previewView;
	private List<Outcome> outcomes = List.of();
	private boolean updatePending;

	private Label note;
	private TreeViewer viewer;

	private final Runnable follower = this::scheduleUpdate;
	private final CommandStackListener stackListener = event -> scheduleUpdate();
	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			listenToRules();
			showAlone();
			scheduleUpdate();
		}

		@Override
		public void closed(ModelDocument closed) {
			listenToRules();
			scheduleUpdate();
		}

		@Override
		public void saved(ModelDocument saved) {
			showAlone();
		}
	};

	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partActivated(IWorkbenchPartReference reference) {
			if (reference.getPart(false) instanceof ModelRulesEditor active) {
				follow(active);
			}
		}

		@Override
		public void partOpened(IWorkbenchPartReference reference) {
			if (reference.getPart(false) instanceof PreviewView opened) {
				follow(opened);
			}
		}

		@Override
		public void partClosed(IWorkbenchPartReference reference) {
			if (reference.getPart(false) == editor) {
				follow(findEditor(editor));
			} else if (reference.getPart(false) == previewView) {
				follow((PreviewView) null);
			}
		}
	};

	@Override
	public void createPartControl(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		note = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).indent(4, 4).hint(200, SWT.DEFAULT).applyTo(note);
		viewer = new TreeViewer(area, SWT.H_SCROLL | SWT.V_SCROLL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(viewer.getControl());
		ControlNames.set(viewer.getControl(), "Rule Results");
		viewer.setContentProvider(new Results());
		viewer.setLabelProvider(new ResultLabels());
		viewer.addOpenListener(event -> open(((IStructuredSelection) event.getSelection()).getFirstElement()));
		addAction("Run Rules", "Run the rules on what the preview shows, and open it if it shows another model",
				() -> run(editor));
		addAction("Open Document...", "Run the rules on one of the application's documents", () -> {
			URI chosen = editor == null ? null : PreviewView.chooseDocument(getSite().getShell());
			if (chosen != null && run(editor)) {
				previewView.showDocument(chosen);
			}
		});
		addAction("Made-up Objects", "Run the rules on objects made up from the model, made afresh", () -> {
			if (run(editor)) {
				previewView.showMadeUpObjects();
			}
		});
		getSite().getPage().addPartListener(partListener);
		follow((PreviewView) getSite().getPage().findView(PreviewView.ID));
		follow(findEditor(null));
		update();
	}

	private void addAction(String text, String toolTip, Runnable run) {
		IAction action = new Action(text) {
			@Override
			public void run() {
				run.run();
			}
		};
		action.setToolTipText(toolTip);
		getViewSite().getActionBars().getToolBarManager().add(action);
		getViewSite().getActionBars().getMenuManager().add(action);
	}

	// --- what it follows

	private ModelRulesEditor findEditor(IWorkbenchPart closing) {
		IWorkbenchPage page = getSite().getPage();
		if (page.getActiveEditor() instanceof ModelRulesEditor active && active != closing) {
			return active;
		}
		return Arrays.stream(page.getEditorReferences()).map(reference -> reference.getPart(false))
				.filter(part -> part != closing).filter(ModelRulesEditor.class::isInstance)
				.map(ModelRulesEditor.class::cast).findFirst().orElse(null);
	}

	private void follow(ModelRulesEditor now) {
		if (now == editor) {
			return;
		}
		if (document != null) {
			document.removeListener(documentListener);
		}
		editor = now;
		document = now == null ? null : now.getDocument();
		if (document != null) {
			document.addListener(documentListener);
		}
		listenToRules();
		scheduleUpdate();
	}

	/** Reading the file again makes a new command stack. */
	private void listenToRules() {
		if (stack != null) {
			stack.removeCommandStackListener(stackListener);
		}
		stack = document == null || !document.isOpen() ? null : document.getEditingDomain().getCommandStack();
		if (stack != null) {
			stack.addCommandStackListener(stackListener);
		}
	}

	private void follow(PreviewView now) {
		if (previewView != null) {
			previewView.removeFollower(follower);
		}
		previewView = now;
		if (now != null) {
			now.addFollower(follower);
		}
		scheduleUpdate();
	}

	// --- running

	/**
	 * Runs an editor's rules on what the preview shows. If that is of another
	 * model, the preview shows objects made up from the rules' own.
	 *
	 * @return whether they could be run
	 */
	public boolean run(ModelRulesEditor rules) {
		if (rules == null || rules.getRules() == null) {
			return false;
		}
		follow(rules);
		try {
			PreviewView view = (PreviewView) getSite().getPage().showView(PreviewView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
			if (view != previewView) {
				follow(view);
			}
			if (!isShown()) {
				previewView.showModelAlone(readModel());
			}
		} catch (PartInitException | IOException e) {
			outcomes = List.of();
			viewer.setInput(outcomes);
			showNote("The rules can't be run: " + e.getMessage());
			return false;
		}
		update();
		return true;
	}

	/** The preview's own, which can't be changed by what is done here. */
	private EPackage readModel() throws IOException {
		return editor.getFile().getResource().readModel();
	}

	/** A model shown without a model file follows its {@code .ecore} only through here. */
	private void showAlone() {
		if (previewView != null && previewView.isModelAlone() && isShown()) {
			try {
				previewView.showModelAlone(readModel());
			} catch (IOException e) {
				// What was read before stays, as it does while a model file can't be read.
			}
		}
	}

	private boolean isShown() {
		return previewView != null && previewView.getPreview() != null && editor != null && editor.getRules() != null
				&& previewView.getPreview().shows(editor.getRules().getDescribed());
	}

	/** Runs the rules once for changes close together, after they are over. */
	private void scheduleUpdate() {
		if (updatePending || viewer == null || viewer.getControl().isDisposed()) {
			return;
		}
		updatePending = true;
		viewer.getControl().getDisplay().asyncExec(() -> {
			updatePending = false;
			if (!viewer.getControl().isDisposed()) {
				update();
			}
		});
	}

	private void update() {
		RuledPackage rules = editor == null ? null : editor.getRules();
		if (isShown()) {
			BusyIndicator.showWhile(viewer.getControl().getDisplay(),
					() -> outcomes = RuleRun.run(rules, previewView.getPreview()));
		} else {
			outcomes = List.of();
		}
		showOutcomes();
		showNote(describe(rules));
	}

	/** Shows the outcomes with the same rules expanded, and the same rule or object selected. */
	private void showOutcomes() {
		List<EObject> expanded = Arrays.stream(viewer.getExpandedElements()).filter(Outcome.class::isInstance)
				.map(each -> ((Outcome) each).rule()).toList();
		Object selected = viewer.getStructuredSelection().getFirstElement();
		viewer.getControl().setRedraw(false);
		try {
			viewer.setInput(outcomes);
			viewer.setExpandedElements(outcomes.stream().filter(each -> expanded.contains(each.rule())).toArray());
			if (selected instanceof Outcome before) {
				outcomes.stream().filter(each -> each.rule() == before.rule()).findFirst()
						.ifPresent(each -> viewer.setSelection(new StructuredSelection(each)));
			} else if (selected instanceof RuleDiagnostic before) {
				outcomes.stream().filter(each -> expanded.contains(each.rule())).flatMap(each -> each.problems().stream())
						.filter(each -> each.getRuleId().equals(before.getRuleId()) && each.getObject() == before.getObject())
						.findFirst().ifPresent(each -> viewer.setSelection(new StructuredSelection(each)));
			}
		} finally {
			viewer.getControl().setRedraw(true);
		}
	}

	private String describe(RuledPackage rules) {
		if (editor == null) {
			return NO_RULES;
		}
		String name = editor.getFile().getName();
		if (rules == null) {
			return name + " can't be read, so its rules can't be run.";
		}
		if (!isShown()) {
			return "The preview doesn't show the model of " + name + ". Choose Run Rules to show it there.";
		}
		ApplicationPreview preview = previewView.getPreview();
		if (outcomes.isEmpty()) {
			return name + " has no rules.";
		}
		String on = preview.getRoot() == null ? "The model has no class to make objects of."
				: "The rules of " + name + (preview.getDocument() == null ? " on objects made up from the model."
						: " on " + URI.decode(preview.getDocument().lastSegment()) + ".");
		return on + " Rules in code don't run here"
				+ (preview.getCodeRules().isEmpty() ? "." : ": " + String.join(", ", preview.getCodeRules()) + ".");
	}

	private void showNote(String text) {
		note.setText(text);
		note.getParent().layout(true, true);
	}

	// --- showing

	private void open(Object element) {
		if (element instanceof Outcome outcome) {
			getSite().getPage().activate(editor);
			editor.selectReveal(new StructuredSelection(outcome.rule()));
		} else if (element instanceof RuleDiagnostic problem) {
			getSite().getPage().bringToTop(previewView);
			previewView.reveal(problem.getObject());
		}
	}

	private String label(EObject object) {
		return previewView.getPreview().getValidation().getValidator().getLabels().objectLabel(object);
	}

	private static final class Results implements ITreeContentProvider {

		@Override
		public Object[] getElements(Object input) {
			return ((List<?>) input).toArray();
		}

		@Override
		public Object[] getChildren(Object element) {
			if (!(element instanceof Outcome outcome)) {
				return new Object[0];
			}
			int count = outcome.problems().size();
			Object[] shown = Arrays.copyOf(outcome.problems().toArray(), Math.min(count, MOST_SHOWN + 1), Object[].class);
			if (count > MOST_SHOWN) {
				shown[MOST_SHOWN] = "and " + (count - MOST_SHOWN) + " more";
			}
			return shown;
		}

		@Override
		public Object getParent(Object element) {
			return null;
		}

		@Override
		public boolean hasChildren(Object element) {
			return element instanceof Outcome outcome && !outcome.problems().isEmpty();
		}
	}

	private final class ResultLabels extends LabelProvider {

		@Override
		public String getText(Object element) {
			if (element instanceof Outcome outcome) {
				int objects = outcome.objects();
				return outcome.name() + "  " + (outcome.notRun() != null ? "Not run. " + outcome.notRun()
						: objects == 0 ? "no problems" : objects == 1 ? "1 object" : objects + " objects");
			}
			return element instanceof RuleDiagnostic problem ? label(problem.getObject()) + ": " + problem.getMessage()
					: element.toString();
		}

		@Override
		public Image getImage(Object element) {
			int severity = element instanceof RuleDiagnostic problem ? problem.getSeverity()
					: element instanceof Outcome outcome && !outcome.problems().isEmpty()
							? outcome.problems().get(0).getSeverity() : Diagnostic.OK;
			String image = severity == Diagnostic.ERROR ? ISharedImages.IMG_OBJS_ERROR_TSK
					: severity == Diagnostic.WARNING ? ISharedImages.IMG_OBJS_WARN_TSK
							: severity == Diagnostic.INFO ? ISharedImages.IMG_OBJS_INFO_TSK : null;
			return image == null ? null : getSite().getWorkbenchWindow().getWorkbench().getSharedImages().getImage(image);
		}
	}

	/** What the rules found last, one for each. */
	public List<Outcome> getOutcomes() {
		return outcomes;
	}

	/** What the view says about what it ran. */
	public String getNote() {
		return note.getText();
	}

	public TreeViewer getViewer() {
		return viewer;
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void dispose() {
		getSite().getPage().removePartListener(partListener);
		follow((ModelRulesEditor) null);
		if (previewView != null) {
			previewView.removeFollower(follower);
		}
		super.dispose();
	}
}
