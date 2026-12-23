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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormSection;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.ValueField;

/**
 * One page of a form laid out in SWT: its sections, titled as groups or not,
 * each with its fields in label and value pairs across its columns. Path
 * fields are read-only text. A wizard page and the Form view both lay out
 * their pages with it.
 */
public final class FormPageControl {

	private final FormPage page;
	private final Composite composite;
	private final Map<Field, ValueField> fields = new LinkedHashMap<>();
	private final Map<Field, Label> labels = new LinkedHashMap<>();
	private final Map<FormSection, Composite> sections = new LinkedHashMap<>();

	/**
	 * @param fieldFactory makes the value field for a feature field in its section's body
	 */
	public FormPageControl(Composite parent, FormPage page, BiFunction<Composite, Field, ValueField> fieldFactory) {
		this.page = page;
		composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.swtDefaults().spacing(12, 8).applyTo(composite);
		for (FormSection section : page.sections()) {
			Composite body;
			if (section.title() != null) {
				Group group = new Group(composite, SWT.NONE);
				group.setText(section.title());
				GridLayoutFactory.swtDefaults().numColumns(2 * section.columns()).spacing(12, 5).applyTo(group);
				body = group;
			} else {
				body = new Composite(composite, SWT.NONE);
				GridLayoutFactory.fillDefaults().numColumns(2 * section.columns()).spacing(12, 5).applyTo(body);
			}
			GridDataFactory.fillDefaults().grab(true, false).applyTo(body);
			sections.put(section, body);
			for (Field field : section.fields()) {
				Label label = new Label(body, SWT.NONE);
				label.setText(field.getLabel() + (field.isRequired() ? " *" : "") + ":");
				GridDataFactory.swtDefaults().applyTo(label);
				ValueField valueField;
				if (field.getFeature() == null) {
					Text text = new Text(body, SWT.BORDER | SWT.READ_ONLY);
					text.setText(field.getText());
					valueField = ValueFields.ValueField.readOnly(text, field::getText);
				} else {
					valueField = fieldFactory.apply(body, field);
				}
				Control laidOut = valueField.getLayoutControl();
				// A field may know its size, such as the lines a multi-line text shows.
				int height = laidOut.getLayoutData() instanceof GridData own ? own.heightHint : SWT.DEFAULT;
				GridDataFactory.fillDefaults().grab(true, false).hint(SWT.DEFAULT, height).applyTo(laidOut);
				String description = field.getDescription();
				if (description != null) {
					label.setToolTipText(description);
					valueField.getControl().setToolTipText(description);
				}
				fields.put(field, valueField);
				labels.put(field, label);
			}
		}
	}

	public FormPage getPage() {
		return page;
	}

	public Composite getControl() {
		return composite;
	}

	/** The value fields, by field, in layout order. */
	public Map<Field, ValueField> getValueFields() {
		return Collections.unmodifiableMap(fields);
	}

	/** The value field for a field, or {@code null}. */
	public ValueField getValueField(Field field) {
		return fields.get(field);
	}

	/**
	 * Shows the sections and fields whose conditions hold, enables those that
	 * can be changed, and shows path fields' values as they stand.
	 *
	 * @return whether anything was shown or hidden
	 */
	public boolean arrange(Predicate<FormSection> sectionShown) {
		boolean moved = false;
		for (Map.Entry<FormSection, Composite> section : sections.entrySet()) {
			moved |= show(section.getValue(), sectionShown.test(section.getKey()));
		}
		for (Map.Entry<Field, ValueField> entry : fields.entrySet()) {
			Field field = entry.getKey();
			ValueField valueField = entry.getValue();
			boolean shown = field.isShown();
			moved |= show(labels.get(field), shown);
			moved |= show(valueField.getLayoutControl(), shown);
			valueField.setEnabled(field.isEditable());
			if (field.getFeature() == null) {
				valueField.refresh();
			}
		}
		if (moved) {
			composite.layout(true, true);
		}
		return moved;
	}

	/** Shows or hides a control in its grid; returns whether that changed. */
	private static boolean show(Control control, boolean shown) {
		if (!(control.getLayoutData() instanceof GridData data) || data.exclude == !shown) {
			return false;
		}
		data.exclude = !shown;
		control.setVisible(shown);
		return true;
	}
}
