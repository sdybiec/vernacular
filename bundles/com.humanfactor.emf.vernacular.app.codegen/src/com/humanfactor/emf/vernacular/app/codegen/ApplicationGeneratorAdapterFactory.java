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
 * Supplies the application generator adapter to EMF's {@code Generator}.
 * Registered through the {@code org.eclipse.emf.codegen.ecore.generatorAdapters}
 * extension point.
 */
public class ApplicationGeneratorAdapterFactory extends GenModelGeneratorAdapterFactory {

	/**
	 * Creates this factory, for a generator set up outside Eclipse's extension registry: in code, or by ModelForge,
	 * which uses a {@code DESCRIPTOR} the factory declares itself. The one inherited from
	 * {@link GenModelGeneratorAdapterFactory} would create EMF's factory instead.
	 */
	public static final GeneratorAdapterFactory.Descriptor DESCRIPTOR = ApplicationGeneratorAdapterFactory::new;

	@Override
	public Adapter createGenModelAdapter() {
		if (genModelGeneratorAdapter == null) {
			genModelGeneratorAdapter = new GenModelApplicationGeneratorAdapter(this);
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
