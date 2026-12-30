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

import org.eclipse.emf.ecore.EObject;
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
	private final boolean arranging;

	/**
	 * @param fieldFactory makes the value field for a feature field in its section's body
	 */
	public FormPageControl(Composite parent, FormPage page, BiFunction<Composite, Field, ValueField> fieldFactory) {
		this(parent, page, fieldFactory, false);
	}

	/**
	 * @param arranging whether the page is shown to be arranged rather than filled
	 *                  in: each section has a frame, everything is shown, marked with
	 *                  the condition under which it would be, and nothing takes input,
	 *                  so a click goes to the control the page is in
	 */
	public FormPageControl(Composite parent, FormPage page, BiFunction<Composite, Field, ValueField> fieldFactory,
			boolean arranging) {
		this.page = page;
		this.arranging = arranging;
		composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.swtDefaults().spacing(12, 8).applyTo(composite);
		for (FormSection section : page.sections()) {
			Composite body;
			if (section.title() != null || arranging) {
				Group group = new Group(composite, SWT.NONE);
				group.setText((section.title() == null ? "" : section.title()) + mark(section.condition()));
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
				label.setText(field.getLabel() + (field.isRequired() ? " *" : "") + mark(field) + ":");
				GridDataFactory.swtDefaults().applyTo(label);
				ValueField valueField;
				if (field.getFeature() == null) {
					Text text = new Text(body, SWT.BORDER | SWT.READ_ONLY);
					text.setText(field.getText());
					valueField = ValueFields.ValueField.readOnly(text, field::getText);
					valueField.setName(field.getLabel());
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
		if (arranging) {
			composite.setEnabled(false);
		}
	}

	/** Names a field's own value editor, which may be drawn as another, and says when it is shown, while arranging. */
	private String mark(Field field) {
		String widget = field.getLayout().widget();
		return (arranging && widget != null ? " (" + widget + ")" : "") + mark(field.getLayout().condition());
	}

	/** Says when something is shown, while arranging, or nothing. */
	private String mark(Predicate<EObject> condition) {
		return arranging ? mark(condition, 40) : "";
	}

	/** Says when something with a condition is shown, such as {@code  [when author]}, or nothing without one. */
	public static String mark(Predicate<EObject> condition, int length) {
		if (condition == null) {
			return "";
		}
		String text = condition.toString();
		return " [when " + (text.length() > length ? text.substring(0, length - 3) + "..." : text) + "]";
	}

	/** The label of a field, or {@code null} if the page doesn't have it. */
	public Label getLabel(Field field) {
		return labels.get(field);
	}

	/** What a section's labels and fields are in, or {@code null} if the page doesn't have it. */
	public Composite getSectionControl(FormSection section) {
		return sections.get(section);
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
	 * @throws IllegalStateException if the page is shown to be arranged
	 */
	public boolean arrange(Predicate<FormSection> sectionShown) {
		if (arranging) {
			throw new IllegalStateException("The page shows everything");
		}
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
