/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.vernacular.edit.action.ObjectAction;
import org.vernacular.edit.behavior.OperationArguments;
import org.vernacular.edit.behavior.OperationArguments.Argument;

/**
 * Asks for the arguments of an operation's action, with the initialization
 * wizard's kinds of field: text converted to the parameter's type, a check
 * box, or a drop-down of enumeration literals or objects. OK is enabled once
 * every required argument has a valid value.
 */
public class OperationArgumentsDialog extends TitleAreaDialog {

	private final OperationArguments arguments;
	private final String title;
	private final Map<Argument, Control> controls = new LinkedHashMap<>();

	public OperationArgumentsDialog(Shell parent, OperationArguments arguments, String title) {
		super(parent);
		this.arguments = arguments;
		this.title = title;
	}

	/**
	 * Asks for the arguments to run an action on an object, showing objects
	 * with the domain's labels: their values, or {@code null} if the user
	 * cancelled.
	 */
	public static List<Object> ask(Shell parent, ObjectAction action, EObject target, EditingDomain domain) {
		OperationArguments arguments = new OperationArguments(target, action.getOperation(), labels(domain));
		OperationArgumentsDialog dialog = new OperationArgumentsDialog(parent, arguments, action.getLabel());
		return dialog.open() == Window.OK ? arguments.getValues() : null;
	}

	static Function<Object, String> labels(EditingDomain domain) {
		if (domain instanceof AdapterFactoryEditingDomain factoryDomain) {
			AdapterFactoryLabelProvider provider = new AdapterFactoryLabelProvider(factoryDomain.getAdapterFactory());
			return provider::getText;
		}
		return String::valueOf;
	}

	public OperationArguments getArguments() {
		return arguments;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(title);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(title);
		Composite composite = new Composite(area, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(composite);
		GridLayoutFactory.swtDefaults().numColumns(2).applyTo(composite);
		for (Argument argument : arguments.getArguments()) {
			Label label = new Label(composite, SWT.NONE);
			label.setText(argument.getLabel() + (argument.isRequired() ? " *" : "") + ":");
			Control control = switch (argument.getKind()) {
			case TEXT -> text(composite, argument);
			case BOOLEAN -> checkBox(composite, argument);
			case CHOICE -> choice(composite, argument);
			};
			GridDataFactory.fillDefaults().grab(true, false).applyTo(control);
			String description = argument.getDescription();
			if (description != null) {
				label.setToolTipText(description);
				control.setToolTipText(description);
			}
			controls.put(argument, control);
		}
		return area;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		super.createButtonsForButtonBar(parent);
		update(false);
	}

	private Control text(Composite parent, Argument argument) {
		Text text = new Text(parent, SWT.BORDER);
		text.setText(argument.getText());
		text.addModifyListener(e -> {
			argument.setText(text.getText());
			update(true);
		});
		return text;
	}

	private Control checkBox(Composite parent, Argument argument) {
		Button button = new Button(parent, SWT.CHECK);
		button.setSelection(Boolean.TRUE.equals(argument.getValue()));
		button.addListener(SWT.Selection, e -> {
			argument.setValue(button.getSelection());
			update(true);
		});
		return button;
	}

	private Control choice(Composite parent, Argument argument) {
		Combo combo = new Combo(parent, SWT.READ_ONLY | SWT.DROP_DOWN);
		List<Object> choices = argument.getChoices();
		combo.setItems(choices.stream().map(arguments::getText).toArray(String[]::new));
		int current = choices.indexOf(argument.getValue());
		if (current >= 0) {
			combo.select(current);
		}
		combo.addListener(SWT.Selection, e -> {
			int index = combo.getSelectionIndex();
			argument.setValue(index < 0 ? null : choices.get(index));
			update(true);
		});
		return combo;
	}

	private void update(boolean edited) {
		String problem = arguments.getProblem();
		boolean conversion = arguments.getArguments().stream().anyMatch(a -> a.getError() != null);
		// A missing value is only a hint until the user has edited something.
		setErrorMessage(conversion ? problem : null);
		setMessage(!conversion && problem != null && edited ? problem : null);
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(problem == null);
		}
	}

	/** The control for an argument; for tests. */
	public Control getControl(Argument argument) {
		return controls.get(argument);
	}
}
