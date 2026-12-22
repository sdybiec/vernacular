/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.modelfile;

import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/** The Form view with the model file's editors: a subclass, since editors registered in code reach a view no other way. */
public class ModelFileForm extends FormView {

	public static final String ID = "com.humanfactor.emf.vernacular.examples.modelfile.form";

	@Override
	protected ValueEditors getValueEditors() {
		return ModelFile.EDITORS;
	}
}
