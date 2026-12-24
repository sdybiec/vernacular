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
import java.util.Collections;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.Commit;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.ValueField;

/**
 * An {@link ObjectForm} laid out in SWT: one tab per page whose condition
 * holds, each scrolling, laid out as a wizard page is. Text is handed to the
 * model when the user presses Enter or leaves a field, so each edit is one
 * command; check boxes and drop-downs change it at once.
 * <p>
 * After each change to the object or on the domain's stack, the control shows
 * values as they stand, shows and hides pages, sections and fields as their
 * conditions say, enables fields that can be changed, and shows each field's
 * problem beside it. It does this on the display's thread, once per burst of
 * changes. Disposing the control stops that; the form itself is the caller's
 * to dispose.
 */
public final class ObjectFormControl {

	private final ObjectForm form;
	private final Composite composite;
	private final Runnable changed = this::scheduleUpdate;
	private TabFolder folder;
	private final List<FormPageControl> pages = new ArrayList<>();
	private List<FormPage> shown = List.of();
	private boolean updatePending;
	private final boolean arranging;

	public ObjectFormControl(Composite parent, ObjectForm form) {
		this(parent, form, false);
	}

	/**
	 * @param arranging whether the form is shown to be arranged rather than filled
	 *                  in: every page, section and field is there, marked with the
	 *                  condition under which it would be, and nothing takes input;
	 *                  see {@link FormPageControl}
	 */
	public ObjectFormControl(Composite parent, ObjectForm form, boolean arranging) {
		this.form = form;
		this.arranging = arranging;
		composite = new Composite(parent, SWT.NONE);
		composite.setLayout(new FillLayout());
		build();
		form.addChangeListener(changed);
		composite.addDisposeListener(e -> form.removeChangeListener(changed));
	}

	public ObjectForm getForm() {
		return form;
	}

	public Control getControl() {
		return composite;
	}

	/** The tabs, one per page shown. */
	public TabFolder getTabFolder() {
		return folder;
	}

	/** The pages shown, in tab order. */
	public List<FormPageControl> getPageControls() {
		return Collections.unmodifiableList(pages);
	}

	/** The value field for a field, or {@code null} if its page isn't shown. */
	public ValueField getValueField(Field field) {
		for (FormPageControl page : pages) {
			ValueField valueField = page.getValueField(field);
			if (valueField != null) {
				return valueField;
			}
		}
		return null;
	}

	/** Shows the object as it stands now; changes do this on their own, a moment later. */
	public void update() {
		if (composite.isDisposed()) {
			return;
		}
		if (!pagesNow().equals(shown)) {
			build();
			return;
		}
		for (FormPageControl page : pages) {
			page.getValueFields().forEach((field, valueField) -> {
				if (field.getFeature() != null && field.getError() == null) {
					valueField.refresh();
				}
				valueField.showProblem(form.getProblem(field));
			});
			if (!arranging && page.arrange(form::isShown)) {
				fit(page);
			}
		}
	}

	private List<FormPage> pagesNow() {
		return arranging ? form.getPages() : form.getShownPages();
	}

	private void scheduleUpdate() {
		if (updatePending || composite.isDisposed()) {
			return;
		}
		updatePending = true;
		composite.getDisplay().asyncExec(() -> {
			updatePending = false;
			update();
		});
	}

	/** Makes the tabs afresh, for the pages shown now, keeping the selected one where it is still shown. */
	private void build() {
		String selected = folder == null || folder.getSelectionIndex() < 0 ? null
				: folder.getItem(folder.getSelectionIndex()).getText();
		if (folder != null) {
			folder.dispose();
		}
		pages.clear();
		shown = pagesNow();
		folder = new TabFolder(composite, SWT.TOP);
		for (FormPage page : shown) {
			TabItem item = new TabItem(folder, SWT.NONE);
			item.setText((page.title() == null ? "" : page.title())
					+ (arranging ? FormPageControl.mark(page.condition(), 25) : ""));
			ScrolledComposite scrolled = new ScrolledComposite(folder, SWT.V_SCROLL | SWT.H_SCROLL);
			scrolled.setExpandHorizontal(true);
			scrolled.setExpandVertical(true);
			FormPageControl control = new FormPageControl(scrolled, page,
					(body, field) -> ValueFields.create(body, InitializationWizard.binding(field), form::getText,
							this::scheduleUpdate, Commit.ON_LEAVE),
					arranging);
			scrolled.setContent(control.getControl());
			item.setControl(scrolled);
			pages.add(control);
			control.getValueFields().forEach((field, valueField) -> valueField.showProblem(form.getProblem(field)));
			if (!arranging) {
				control.arrange(form::isShown);
			}
			fit(control);
			if (item.getText().equals(selected)) {
				folder.setSelection(item);
			}
		}
		composite.layout(true, true);
	}

	private static void fit(FormPageControl page) {
		if (page.getControl().getParent() instanceof ScrolledComposite scrolled) {
			scrolled.setMinSize(page.getControl().computeSize(SWT.DEFAULT, SWT.DEFAULT));
		}
	}
}
