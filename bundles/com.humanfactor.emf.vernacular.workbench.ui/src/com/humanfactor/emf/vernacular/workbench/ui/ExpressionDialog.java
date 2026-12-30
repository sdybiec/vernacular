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

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.ui.AssistedText;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.edit.ui.ModelStyledLabelProvider;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer.Part;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer.Sample;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

/**
 * Composes a label template or condition of a model file: the text, what can be
 * inserted in it, and what it comes to for some made-up objects as it is typed.
 */
final class ExpressionDialog extends Dialog {

	private final ExpressionComposer composer;
	private String composed;
	private Text text;
	private Label message;
	private TreeViewer parts;
	private TableViewer samples;
	/** The text as the samples show it, or {@code null} while it has a mistake or is empty. */
	private String shown;

	private ExpressionDialog(Shell shell, ExpressionComposer composer, String composed) {
		super(shell);
		this.composer = composer;
		this.composed = composed;
	}

	/** Composes a setting for a form's field. */
	static String compose(Shell shell, EditedValue edited, String text) {
		return compose(shell, ExpressionComposer.of(edited.getObject(), edited.getFeature()), text);
	}

	/**
	 * Opens the dialog.
	 *
	 * @param composer what to compose, which is disposed of; {@code null} if that isn't clear yet
	 * @return the text, or {@code null} if the user cancelled
	 */
	static String compose(Shell shell, ExpressionComposer composer, String text) {
		if (composer == null) {
			shell.getDisplay().beep();
			return null;
		}
		try {
			ExpressionDialog dialog = new ExpressionDialog(shell, composer, text);
			return dialog.open() == Window.OK ? dialog.composed : null;
		} finally {
			composer.dispose();
		}
	}

	/** The editors for a document of model files, with this dialog for the settings it composes. */
	static ValueEditors addTo(ValueEditors editors) {
		for (EStructuralFeature setting : ExpressionComposer.getComposed()) {
			com.humanfactor.emf.vernacular.edit.ui.TextComposer dialog = ExpressionDialog::compose;
			editors.feature(setting, ValueEditor.custom(dialog).withAssist(editors.find(setting).getAssist()));
		}
		return editors;
	}

	/** The editors for a document of validation rules, with this dialog for their conditions. */
	static ValueEditors addToRules(ValueEditors editors) {
		EStructuralFeature condition = RulesPackage.eINSTANCE.getConditionRule_Condition();
		com.humanfactor.emf.vernacular.edit.ui.TextComposer dialog = (shell, edited, text) -> compose(shell,
				ExpressionComposer.ofRule(edited.getObject()), text);
		return editors.feature(condition, ValueEditor.custom(dialog).withAssist(editors.find(condition).getAssist()));
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(composer.isTemplate() ? "Compose Label" : "Compose Condition");
	}

	@Override
	protected boolean isResizable() {
		return true;
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Label about = new Label(area, SWT.NONE);
		about.setText((composer.isTemplate() ? "Text for " : "A condition on ") + composer.getClassName() + ":");
		text = new Text(area, SWT.BORDER | SWT.SINGLE);
		GridDataFactory.fillDefaults().grab(true, false).indent(6, 0).applyTo(text);
		text.setText(composed);
		text.setSelection(composed.length());
		EObject any = composer.getSamples().isEmpty() ? null : composer.getSamples().get(0).object();
		if (any != null) {
			AssistedText.on(text, assisted(any, composer::propose), () -> {
			});
		}
		text.addListener(SWT.Modify, e -> update());
		if (composer.isTemplate()) {
			createButtons(area);
		}
		message = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).hint(400, 2 * text.getLineHeight()).applyTo(message);
		SashForm sides = new SashForm(area, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).hint(760, 300).applyTo(sides);
		createParts(group(sides, "Insert"));
		createSamples(group(sides, "Result"));
		sides.setWeights(2, 3);
		return area;
	}

	private interface Completion {
		List<Proposal> propose(String text, int caret);
	}

	private static EditedValue assisted(EObject any, Completion completion) {
		EStructuralFeature setting = ExpressionComposer.getComposed().get(0);
		return ValueEditors.empty().feature(setting,
				ValueEditor.text().withAssist((object, typed, caret) -> completion.propose(typed, caret))).edit(any, setting);
	}

	private static Group group(Composite parent, String name) {
		Group group = new Group(parent, SWT.NONE);
		group.setText(name);
		GridLayoutFactory.swtDefaults().applyTo(group);
		return group;
	}

	private void createButtons(Composite area) {
		Composite buttons = new Composite(area, SWT.NONE);
		button(buttons, "If Present", "Show the selected text only if every value in it is there",
				ExpressionComposer.IF_PRESENT);
		if (composer.isStyled()) {
			for (String style : List.of("Bold", "Italic", "Qualifier", "Counter")) {
				button(buttons, style, "Show the selected text " + switch (style) {
				case "Bold" -> "in bold";
				case "Italic" -> "in italics";
				case "Qualifier" -> "in the color of qualifiers";
				default -> "in the color of counts";
				}, style.toLowerCase(java.util.Locale.ROOT));
			}
		}
		GridLayoutFactory.fillDefaults().numColumns(buttons.getChildren().length).applyTo(buttons);
		GridDataFactory.fillDefaults().indent(6, 0).applyTo(buttons);
	}

	private void button(Composite parent, String name, String tooltip, String with) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(name);
		button.setToolTipText(tooltip);
		button.addListener(SWT.Selection, e -> {
			Point selected = text.getSelection();
			replace(composer.surround(with, text.getText(), selected.x, selected.y));
		});
	}

	private void createParts(Composite parent) {
		parts = new TreeViewer(parent, SWT.BORDER | SWT.SINGLE | SWT.V_SCROLL | SWT.H_SCROLL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(parts.getControl());
		ControlNames.set(parts.getControl(), "What Can Be Inserted");
		parts.setContentProvider(new ITreeContentProvider() {
			@Override
			public Object[] getElements(Object input) {
				return composer.getParts(null).toArray();
			}

			@Override
			public Object[] getChildren(Object part) {
				return composer.getParts((Part) part).toArray();
			}

			@Override
			public Object getParent(Object part) {
				return null;
			}

			@Override
			public boolean hasChildren(Object part) {
				return ((Part) part).hasParts();
			}
		});
		parts.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object part) {
				return ((Part) part).label();
			}

			@Override
			public String getToolTipText(Object part) {
				return ((Part) part).description();
			}
		});
		ColumnViewerToolTipSupport.enableFor(parts);
		parts.setInput(composer);
		parts.addDoubleClickListener(event -> insert());
		Button insert = new Button(parent, SWT.PUSH);
		insert.setText("Insert");
		insert.setToolTipText("Insert it at the caret, or in place of the selected text");
		insert.setEnabled(false);
		insert.addListener(SWT.Selection, e -> insert());
		parts.addSelectionChangedListener(event -> insert.setEnabled(!event.getSelection().isEmpty()));
	}

	private void insert() {
		if (parts.getStructuredSelection().getFirstElement() instanceof Part part) {
			Point selected = text.getSelection();
			replace(composer.insert(part, text.getText(), selected.x, selected.y));
		}
	}

	private void replace(Proposal made) {
		text.setText(made.text());
		text.setFocus();
		text.setSelection(made.caret());
	}

	private void createSamples(Composite parent) {
		samples = new TableViewer(parent, SWT.BORDER | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
		ControlNames.set(samples.getControl(), "Result");
		samples.getTable().setHeaderVisible(true);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(samples.getControl());
		samples.setContentProvider(ArrayContentProvider.getInstance());
		Results results = new Results();
		column("Object", 130, new ColumnLabelProvider() {
			@Override
			public String getText(Object sample) {
				return ((Sample) sample).name();
			}

			@Override
			public Image getImage(Object sample) {
				return results.getImage(composer.getShown((Sample) sample));
			}
		});
		column(composer.isTemplate() ? "Text" : "Meets It", 280, new DelegatingStyledCellLabelProvider(results));
	}

	private void column(String name, int width, org.eclipse.jface.viewers.CellLabelProvider labels) {
		TableViewerColumn column = new TableViewerColumn(samples, SWT.NONE);
		column.getColumn().setText(name);
		column.getColumn().setWidth(width);
		column.setLabelProvider(labels);
	}

	/** What the text comes to for each sample. */
	private final class Results extends ModelStyledLabelProvider {

		Results() {
			super(composer.getAdapterFactory(), samples);
		}

		@Override
		public org.eclipse.jface.viewers.StyledString getStyledText(Object element) {
			if (shown == null) {
				return new org.eclipse.jface.viewers.StyledString();
			}
			Sample sample = (Sample) element;
			if (!composer.isTemplate()) {
				return new org.eclipse.jface.viewers.StyledString(composer.isMet(shown, sample) ? "Yes" : "No");
			}
			var made = composer.render(shown, sample);
			return made.getString().isBlank()
					? new org.eclipse.jface.viewers.StyledString("(no text)",
							ModelColors.QUALIFIER_STYLER)
					: toJFaceStyledString(made);
		}

		@Override
		public Image getImage(Object element) {
			return element instanceof Sample ? null : super.getImage(element);
		}
	}

	@Override
	protected Control createContents(Composite parent) {
		Control contents = super.createContents(parent);
		samples.setInput(composer.getSamples());
		update();
		text.setFocus();
		return contents;
	}

	private void update() {
		composed = text.getText();
		String problem = composer.check(composed);
		shown = problem != null || composed.isBlank() ? null : composed;
		if (problem == null) {
			composer.apply(composed);
		}
		message.setText(problem != null ? problem : describe());
		message.setForeground(problem == null ? null : ModelColors.get(ModelColors.ERROR));
		samples.refresh();
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(problem == null);
		}
	}

	private String describe() {
		if (composer.getSamples().isEmpty()) {
			return "The model has no way to hold a " + composer.getClassName() + ", so there are none to try it on.";
		}
		if (shown == null) {
			return "Without text, the setting is left out of the file.";
		}
		List<String> made = composer.getPlaceholders(shown);
		return made.isEmpty() ? ""
				: "The application's code computes " + String.join(" and ", made) + ", so the values here are made up.";
	}
}
