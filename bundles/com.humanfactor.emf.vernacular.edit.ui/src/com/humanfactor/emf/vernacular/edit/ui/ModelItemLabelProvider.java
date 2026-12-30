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

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.swt.graphics.Image;

/** EMF's plain labels with {@link ModelImages}, which are sharp on every display. */
public class ModelItemLabelProvider extends AdapterFactoryLabelProvider {

	public ModelItemLabelProvider(AdapterFactory adapterFactory) {
		super(adapterFactory);
	}

	@Override
	protected Image getImageFromObject(Object object) {
		return ModelImages.image(object);
	}
}
