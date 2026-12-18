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

import org.eclipse.emf.codegen.ecore.genmodel.GenAnnotation;
import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;

/**
 * Names and locations of generated validation code.
 * <p>
 * By default the code goes into its own plug-in next to the model plug-in:
 * {@code <model plug-in>.validation}, with packages {@code <model package>.validation}.
 * A GenModel annotation with source {@link ValidationAnnotations#SOURCE} can
 * change this, with the details {@code projectDirectory}, {@code pluginId} and
 * {@code packageSuffix}.
 */
public final class ValidationNames {

	/** Default suffix for the validation plug-in, project and packages. */
	public static final String DEFAULT_SUFFIX = "validation";

	private ValidationNames() {
	}

	/**
	 * Returns the workspace path of the validation project, such as
	 * {@code /org.example.library.validation}.
	 */
	public static String projectDirectory(GenModel genModel) {
		String configured = setting(genModel, "projectDirectory");
		if (configured != null) {
			return configured.startsWith("/") ? configured : "/" + configured;
		}
		return genModel.getModelProjectDirectory() + "." + DEFAULT_SUFFIX;
	}

	/**
	 * Returns the workspace path of the validation project's Java source folder.
	 */
	public static String sourceDirectory(GenModel genModel) {
		return projectDirectory(genModel) + "/src";
	}

	/**
	 * Returns the validation plug-in's symbolic name.
	 */
	public static String pluginId(GenModel genModel) {
		String configured = setting(genModel, "pluginId");
		return configured != null ? configured : genModel.getModelPluginID() + "." + DEFAULT_SUFFIX;
	}

	/**
	 * Returns the Java package for a package's validators.
	 */
	public static String packageName(GenPackage genPackage) {
		String suffix = setting(genPackage.getGenModel(), "packageSuffix");
		return genPackage.getInterfacePackageName() + "." + (suffix != null ? suffix : DEFAULT_SUFFIX);
	}

	/**
	 * Returns the simple name of a class's validator, such as
	 * {@code BookValidator}.
	 */
	public static String validatorClassName(GenClass genClass) {
		return genClass.getName() + "Validator";
	}

	/**
	 * Returns the simple name of a package's registration class, such as
	 * {@code LibraryValidators}.
	 */
	public static String validatorsClassName(GenPackage genPackage) {
		return genPackage.getPrefix() + "Validators";
	}

	/**
	 * Returns whether a class gets a validator: every modelled class except map
	 * entries, external interfaces and dynamic classes.
	 */
	public static boolean hasValidator(GenClass genClass) {
		return !genClass.isMapEntry() && !genClass.isExternalInterface() && !genClass.isDynamic();
	}

	private static String setting(GenModel genModel, String key) {
		GenAnnotation annotation = genModel.getGenAnnotation(ValidationAnnotations.SOURCE);
		if (annotation == null) {
			return null;
		}
		String value = annotation.getDetails().get(key);
		return value == null || value.isBlank() ? null : value.trim();
	}
}
