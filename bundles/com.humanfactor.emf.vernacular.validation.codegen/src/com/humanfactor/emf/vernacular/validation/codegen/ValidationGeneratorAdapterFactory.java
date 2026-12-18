/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen;

import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenModelGeneratorAdapterFactory;
import org.eclipse.emf.common.notify.Adapter;

/**
 * Supplies the validation generator adapters to EMF's {@code Generator}.
 * Registered through the {@code org.eclipse.emf.codegen.ecore.generatorAdapters}
 * extension point.
 */
public class ValidationGeneratorAdapterFactory extends GenModelGeneratorAdapterFactory {

	/**
	 * Creates this factory, for a generator set up outside Eclipse's extension registry: in code, or by ModelForge,
	 * which uses a {@code DESCRIPTOR} the factory declares itself. The one inherited from
	 * {@link GenModelGeneratorAdapterFactory} would create EMF's factory instead.
	 */
	public static final GeneratorAdapterFactory.Descriptor DESCRIPTOR = ValidationGeneratorAdapterFactory::new;

	@Override
	public Adapter createGenModelAdapter() {
		if (genModelGeneratorAdapter == null) {
			genModelGeneratorAdapter = new GenModelValidationGeneratorAdapter(this);
		}
		return genModelGeneratorAdapter;
	}

	@Override
	public Adapter createGenPackageAdapter() {
		if (genPackageGeneratorAdapter == null) {
			genPackageGeneratorAdapter = new GenPackageValidationGeneratorAdapter(this);
		}
		return genPackageGeneratorAdapter;
	}

	@Override
	public Adapter createGenClassAdapter() {
		if (genClassGeneratorAdapter == null) {
			genClassGeneratorAdapter = new GenClassValidationGeneratorAdapter(this);
		}
		return genClassGeneratorAdapter;
	}

	@Override
	public Adapter createGenEnumAdapter() {
		return null;
	}
}
