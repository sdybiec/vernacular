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
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.OperationArguments;
import com.humanfactor.emf.vernacular.edit.behavior.OperationArguments.Argument;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.ValueField;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;

/**
 * Asks for the arguments of an operation's action, with the initialization
 * wizard's kinds of field: text converted to the parameter's type, a check
 * box, or a drop-down of enumeration literals or objects. OK is enabled once
 * every required argument has a valid value.
 */
public class OperationArgumentsDialog extends TitleAreaDialog {

	private final OperationArguments arguments;
	private final String title;
	private final Map<Argument, ValueField> controls = new LinkedHashMap<>();
	private boolean edited;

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
		arguments.setValueEditors(ValueEditors.of(domain));
		OperationArgumentsDialog dialog = new OperationArgumentsDialog(parent, arguments, action.getLabel());
		return dialog.open() == Window.OK ? arguments.getValues() : null;
	}

	static Function<Object, String> labels(EditingDomain domain) {
		if (domain instanceof AdapterFactoryEditingDomain factoryDomain) {
			AdapterFactoryLabelProvider provider = new ModelItemLabelProvider(factoryDomain.getAdapterFactory());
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
			ValueField field = ValueFields.create(composite, binding(argument), arguments::getText, () -> {
				edited = true;
				update();
			});
			GridDataFactory.fillDefaults().grab(true, false).applyTo(field.getLayoutControl());
			String description = argument.getDescription();
			if (description != null) {
				label.setToolTipText(description);
				field.getControl().setToolTipText(description);
			}
			controls.put(argument, field);
		}
		return area;
	}

	private static ValueFields.Binding binding(Argument argument) {
		return new ValueFields.Binding() {
			@Override
			public EditedValue getEditing() {
				return argument.getEditing();
			}

			@Override
			public Object getValue() {
				return argument.getValue();
			}

			@Override
			public void setValue(Object value) {
				argument.setValue(value);
			}

			@Override
			public String getText() {
				return argument.getText();
			}

			@Override
			public String setText(String text) {
				return argument.setText(text);
			}

			@Override
			public List<Object> getChoices() {
				return argument.getChoices();
			}

			@Override
			public String getLabel() {
				return argument.getLabel();
			}
		};
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		super.createButtonsForButtonBar(parent);
		update();
	}

	private void update() {
		String problem = arguments.getProblem();
		boolean conversion = arguments.getArguments().stream().anyMatch(a -> a.getError() != null);
		// A missing value is only a hint until the user has edited something.
		setErrorMessage(conversion ? problem : null);
		setMessage(!conversion && problem != null && edited ? problem : null);
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(problem == null);
		}
		controls.forEach((argument, field) -> field.showProblem(argument.getError() != null ? argument.getError()
				: edited && argument.isMissing() ? NLS.bind(Messages.OperationArgumentsDialog_required,
						argument.getLabel()) : null));
	}

	/** The control that edits an argument; for tests. */
	public Control getControl(Argument argument) {
		ValueField field = controls.get(argument);
		return field == null ? null : field.getControl();
	}
}
