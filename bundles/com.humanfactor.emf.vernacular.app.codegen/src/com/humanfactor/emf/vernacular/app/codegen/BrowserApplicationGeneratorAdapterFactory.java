/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen;

import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenModelGeneratorAdapterFactory;
import org.eclipse.emf.common.notify.Adapter;

/**
 * The generator adapter factory for {@link BrowserApplicationGenerator#PROJECT_TYPE}: it adapts the GenModel only,
 * since the browser application is generated from the model as a whole.
 */
public class BrowserApplicationGeneratorAdapterFactory extends GenModelGeneratorAdapterFactory {

	/** A descriptor, for registering the factory with a generator outside Eclipse. */
	public static final GeneratorAdapterFactory.Descriptor DESCRIPTOR = BrowserApplicationGeneratorAdapterFactory::new;

	@Override
	public Adapter createGenModelAdapter() {
		if (genModelGeneratorAdapter == null) {
			genModelGeneratorAdapter = new GenModelBrowserGeneratorAdapter(this);
		}
		return genModelGeneratorAdapter;
	}

	@Override
	public Adapter createGenPackageAdapter() {
		return null;
	}

	@Override
	public Adapter createGenClassAdapter() {
		return null;
	}

	@Override
	public Adapter createGenEnumAdapter() {
		return null;
	}
}
