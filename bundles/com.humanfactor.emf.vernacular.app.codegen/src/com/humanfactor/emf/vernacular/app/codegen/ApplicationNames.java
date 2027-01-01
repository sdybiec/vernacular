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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.codegen.ecore.genmodel.GenAnnotation;
import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.FeatureMapUtil;
import com.humanfactor.emf.vernacular.validation.codegen.ValidationNames;

/**
 * The names, locations and settings of a generated application.
 * <p>
 * By default the application goes into its own plug-in next to the model
 * plug-in: {@code <model plug-in>.app}, with the package
 * {@code <root package>.app}. A GenModel annotation with source
 * {@link #SOURCE} changes this and more, with these details:
 * <dl>
 * <dt>{@code rootClass}</dt>
 * <dd>the class a document holds one of, such as {@code Library}. By default,
 * the first concrete class that no containment reference can hold, preferring
 * one with containment references of its own.</dd>
 * <dt>{@code name}</dt>
 * <dd>the application's name, shown in its window title. By default, the
 * GenModel's model name.</dd>
 * <dt>{@code extension}</dt>
 * <dd>the file extension of its models. By default, the root package's first
 * file extension.</dd>
 * <dt>{@code itemProviders}</dt>
 * <dd>{@code generated} (the default) to use the edit plug-in's item
 * providers, or {@code reflective} for an application without one.</dd>
 * <dt>{@code validation}</dt>
 * <dd>{@code annotations} (the default) to validate with the rules annotated
 * on the Ecore model, read as the application runs; {@code generated} to use
 * the validation plug-in's validators; or {@code none}.</dd>
 * <dt>{@code cdo}</dt>
 * <dd>{@code true} for an application that also opens models shared on a CDO
 * server, with a launch configuration for a server to develop with;
 * {@code false} (the default) for files only.</dd>
 * <dt>{@code offline}</dt>
 * <dd>{@code true}, with {@code cdo}, to work offline on local copies of those
 * models too; {@code false} by default.</dd>
 * <dt>{@code projectDirectory}, {@code pluginId}, {@code packageName}</dt>
 * <dd>where the application goes.</dd>
 * <dt>{@code webProjectDirectory}</dt>
 * <dd>where the browser application goes; by default {@code <model project>.web}.</dd>
 * <dt>{@code webVellum}</dt>
 * <dd>{@code true} to give the browser application working offline on a Vellum
 * server; {@code false} (the default) for files only.</dd>
 * <dt>{@code webCheckouts}</dt>
 * <dd>a folder holding checkouts of Vernacular and Bindery side by side, as
 * {@code vernacular/} and {@code bindery/}, for a browser application that
 * takes their browser packages from there rather than from npm.</dd>
 * </dl>
 * {@link BrowserNames} reads the browser application's settings.
 */
public final class ApplicationNames {

	/** The source of the GenModel annotation that configures the application. */
	public static final String SOURCE = "http://www.humanfactor.com/vernacular/application";

	/** Default suffix of the application's plug-in, project and package. */
	public static final String DEFAULT_SUFFIX = "app";

	/** How the application gets its item providers. */
	public enum ItemProviders {
		/** The edit plug-in's generated item providers. */
		GENERATED,
		/** EMF's reflective item providers, without an edit plug-in. */
		REFLECTIVE
	}

	/** How the application validates its model. */
	public enum Validation {
		/** Rules annotated on the Ecore model, read as the application runs. */
		ANNOTATIONS,
		/** The validators of the generated validation plug-in. */
		GENERATED,
		/** No validation, and no Problems view. */
		NONE
	}

	private static final Set<String> KEYS = Set.of("rootClass", "name", "extension", "itemProviders", "validation",
			"cdo", "offline", "projectDirectory", "pluginId", "packageName", "webProjectDirectory", "webVellum", "webCheckouts");

	private ApplicationNames() {
	}

	/** The workspace path of the application project, such as {@code /org.example.library.app}. */
	public static String projectDirectory(GenModel genModel) {
		String configured = setting(genModel, "projectDirectory");
		if (configured != null) {
			return configured.startsWith("/") ? configured : "/" + configured;
		}
		return genModel.getModelProjectDirectory() + "." + DEFAULT_SUFFIX;
	}

	/** The workspace path of the application project's Java source folder. */
	public static String sourceDirectory(GenModel genModel) {
		return projectDirectory(genModel) + "/src";
	}

	/** The application plug-in's symbolic name. */
	public static String pluginId(GenModel genModel) {
		String configured = setting(genModel, "pluginId");
		return configured != null ? configured : genModel.getModelPluginID() + "." + DEFAULT_SUFFIX;
	}

	/** The Java package of the application's classes. */
	public static String packageName(GenModel genModel) {
		String configured = setting(genModel, "packageName");
		if (configured != null) {
			return configured;
		}
		GenPackage root = rootPackage(genModel);
		return (root != null ? root.getInterfacePackageName() : genModel.getModelPluginID()) + "." + DEFAULT_SUFFIX;
	}

	/** The application's name, shown in its window title. */
	public static String applicationName(GenModel genModel) {
		String configured = setting(genModel, "name");
		return configured != null ? configured : genModel.getModelName();
	}

	/** The file extension of the application's models, without a dot. */
	public static String extension(GenModel genModel) {
		String configured = setting(genModel, "extension");
		if (configured != null) {
			return configured.startsWith(".") ? configured.substring(1) : configured;
		}
		GenPackage root = rootPackage(genModel);
		String extensions = root != null ? root.getFileExtension() : null;
		if (extensions == null || extensions.isBlank()) {
			return genModel.getModelName().toLowerCase();
		}
		return extensions.split(",")[0].trim();
	}

	/** Where the application's item providers come from. */
	public static ItemProviders itemProviders(GenModel genModel) {
		String configured = setting(genModel, "itemProviders");
		return "reflective".equals(configured) ? ItemProviders.REFLECTIVE : ItemProviders.GENERATED;
	}

	/** How the application validates its model. */
	public static Validation validation(GenModel genModel) {
		String configured = setting(genModel, "validation");
		if ("generated".equals(configured)) {
			return Validation.GENERATED;
		}
		return "none".equals(configured) ? Validation.NONE : Validation.ANNOTATIONS;
	}

	/** Whether the application opens models shared on a CDO server. */
	public static boolean cdo(GenModel genModel) {
		return "true".equals(setting(genModel, "cdo"));
	}

	/** Whether the application works offline on local copies of a CDO server's models; only with {@link #cdo}. */
	public static boolean offline(GenModel genModel) {
		return cdo(genModel) && "true".equals(setting(genModel, "offline"));
	}

	/** The name of the launch configuration for a CDO server to develop with, such as {@code Library CDO Server}. */
	public static String serverLaunchName(GenModel genModel) {
		return prefix(genModel) + " CDO Server";
	}

	/**
	 * The class a document holds one of: the {@code rootClass} setting, or else
	 * the first concrete class no containment reference can hold, preferring one
	 * with containment references of its own; {@code null} if there is none.
	 */
	public static GenClass rootClass(GenModel genModel) {
		String configured = setting(genModel, "rootClass");
		List<GenClass> classes = new ArrayList<>();
		for (GenPackage genPackage : genModel.getAllGenPackagesWithClassifiers()) {
			classes.addAll(genPackage.getGenClasses());
		}
		if (configured != null) {
			for (GenClass genClass : classes) {
				if (genClass.getName().equals(configured)) {
					return genClass;
				}
			}
			return null;
		}
		GenClass fallback = null;
		for (GenClass genClass : classes) {
			if (genClass.isAbstract() || genClass.isInterface() || genClass.isMapEntry()
					|| isContainable(genClass.getEcoreClass(), classes)) {
				continue;
			}
			if (!genClass.getEcoreClass().getEAllContainments().isEmpty()) {
				return genClass;
			}
			if (fallback == null) {
				fallback = genClass;
			}
		}
		return fallback;
	}

	/** The package of the root class, or else the GenModel's first package with classes. */
	public static GenPackage rootPackage(GenModel genModel) {
		GenClass root = rootClass(genModel);
		if (root != null) {
			return root.getGenPackage();
		}
		for (GenPackage genPackage : genModel.getAllGenPackagesWithClassifiers()) {
			if (!genPackage.getGenClasses().isEmpty()) {
				return genPackage;
			}
		}
		return null;
	}

	/** The packages whose classes the application shows: every package of the GenModel with classes. */
	public static List<GenPackage> packages(GenModel genModel) {
		List<GenPackage> packages = new ArrayList<>();
		for (GenPackage genPackage : genModel.getAllGenPackagesWithClassifiers()) {
			if (!genPackage.getGenClasses().isEmpty()) {
				packages.add(genPackage);
			}
		}
		return packages;
	}

	/**
	 * The name of the Vernacular model file that holds a package's presentation in the application's
	 * {@code model/} folder, such as {@code library.vernacular}.
	 */
	public static String presentationFile(GenPackage genPackage) {
		return genPackage.getEcorePackage().getName() + ".vernacular";
	}

	/** Text escaped for an XML attribute value. */
	public static String xml(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;");
	}

	/** The package URI a Vernacular model file names for a package: its nsURI without a model version. */
	public static String presentationPackageURI(GenPackage genPackage) {
		String nsURI = genPackage.getNSURI();
		return modelVersion(genPackage) == null ? nsURI : nsURI.substring(0, nsURI.lastIndexOf('/'));
	}

	/** A package's model version, the last segment of its nsURI, or {@code null} if it has none. */
	public static String modelVersion(GenPackage genPackage) {
		String nsURI = genPackage.getNSURI() == null ? "" : genPackage.getNSURI();
		int slash = nsURI.lastIndexOf('/');
		return slash > 0 && nsURI.substring(slash + 1).matches("\\d+(\\.\\d+)*") ? nsURI.substring(slash + 1) : null;
	}

	/** The prefix of the application's class names, such as {@code Library}. */
	public static String prefix(GenModel genModel) {
		GenPackage root = rootPackage(genModel);
		return root != null ? root.getPrefix() : genModel.getModelName().replaceAll("\\W", "");
	}

	/** The simple name of the class that holds the application's document, such as {@code LibraryModel}. */
	public static String modelClassName(GenModel genModel) {
		return prefix(genModel) + "Model";
	}

	/** The simple name of the application class, such as {@code LibraryApplication}. */
	public static String applicationClassName(GenModel genModel) {
		return prefix(genModel) + "Application";
	}

	/** The simple name of the perspective class, such as {@code LibraryPerspective}. */
	public static String perspectiveClassName(GenModel genModel) {
		return prefix(genModel) + "Perspective";
	}

	/** The simple name of the class of customizations in code, such as {@code LibraryCustomization}. */
	public static String customizationClassName(GenModel genModel) {
		return prefix(genModel) + "Customization";
	}

	/** The simple name of the navigator class, such as {@code LibraryNavigator}. */
	public static String navigatorClassName(GenModel genModel) {
		return prefix(genModel) + "Navigator";
	}

	/** The id of the application, as {@code -application} takes it. */
	public static String applicationId(GenModel genModel) {
		return pluginId(genModel) + ".application";
	}

	/** The id of the product, as {@code -product} takes it. */
	public static String productId(GenModel genModel) {
		return pluginId(genModel) + ".product";
	}

	/** The id of the perspective. */
	public static String perspectiveId(GenModel genModel) {
		return pluginId(genModel) + ".perspective";
	}

	/** The id of the navigator view. */
	public static String navigatorId(GenModel genModel) {
		return pluginId(genModel) + ".navigator";
	}

	/** The Java package of a package's generated validators. */
	public static String validatorsPackage(GenPackage genPackage) {
		return ValidationNames.packageName(genPackage);
	}

	/** The simple name of a package's generated validator registration class. */
	public static String validatorsClassName(GenPackage genPackage) {
		return ValidationNames.validatorsClassName(genPackage);
	}

	/** The symbolic name of the generated validation plug-in. */
	public static String validationPluginId(GenModel genModel) {
		return ValidationNames.pluginId(genModel);
	}

	/**
	 * The mistakes in the GenModel's application settings, in words; empty if
	 * there are none.
	 */
	public static List<String> problems(GenModel genModel) {
		List<String> problems = new ArrayList<>();
		GenAnnotation annotation = genModel.getGenAnnotation(SOURCE);
		if (annotation != null) {
			for (Map.Entry<String, String> detail : annotation.getDetails()) {
				if (!KEYS.contains(detail.getKey())) {
					problems.add("Unknown application setting '" + detail.getKey() + "'. The settings are "
							+ String.join(", ", KEYS.stream().sorted().toList()) + ".");
				}
			}
			check(problems, genModel, "itemProviders", "generated", "reflective");
			check(problems, genModel, "validation", "annotations", "generated", "none");
			check(problems, genModel, "cdo", "true", "false");
			check(problems, genModel, "offline", "true", "false");
			if ("true".equals(setting(genModel, "offline")) && !cdo(genModel)) {
				problems.add("The application setting offline is for models on a CDO server; set cdo to 'true' too.");
			}
			check(problems, genModel, "webVellum", "true", "false");
		}
		if (rootClass(genModel) == null) {
			String configured = setting(genModel, "rootClass");
			problems.add(configured != null ? "The root class " + configured + " is not a class of this GenModel."
					: "This GenModel has no class that can be the root of a document. Set rootClass.");
		}
		return problems;
	}

	/**
	 * What CDO can't store of the model, in words, if the application is to open
	 * models on a CDO server: the feature maps its objects would be saved with.
	 */
	static List<String> cdoProblems(GenModel genModel) {
		if (!cdo(genModel)) {
			return List.of();
		}
		Set<EStructuralFeature> featureMaps = new LinkedHashSet<>();
		for (GenPackage genPackage : packages(genModel)) {
			for (GenClass genClass : genPackage.getGenClasses()) {
				if (genClass.isAbstract() || genClass.isInterface()) {
					continue;
				}
				for (EStructuralFeature feature : genClass.getEcoreClass().getEAllStructuralFeatures()) {
					if (FeatureMapUtil.isFeatureMap(feature) && !feature.isTransient()) {
						featureMaps.add(feature);
					}
				}
			}
		}
		return featureMaps.stream()
				.map(feature -> feature.getEContainingClass().getName() + "." + feature.getName()
						+ " is a feature map, which CDO can't store, so models with it can't be saved on a CDO server."
						+ " Use one list of a common supertype instead.")
				.toList();
	}

	private static void check(List<String> problems, GenModel genModel, String key, String... allowed) {
		String value = setting(genModel, key);
		if (value != null && !List.of(allowed).contains(value)) {
			problems.add("The application setting " + key + " is '" + value + "'; it must be one of "
					+ String.join(", ", allowed) + ".");
		}
	}

	private static boolean isContainable(EClass eClass, List<GenClass> classes) {
		for (GenClass owner : classes) {
			for (EReference reference : owner.getEcoreClass().getEReferences()) {
				if (reference.isContainment() && reference.getEReferenceType() != null
						&& reference.getEReferenceType().isSuperTypeOf(eClass)) {
					return true;
				}
			}
		}
		return false;
	}

	static String setting(GenModel genModel, String key) {
		GenAnnotation annotation = genModel.getGenAnnotation(SOURCE);
		if (annotation == null) {
			return null;
		}
		String value = annotation.getDetails().get(key);
		return value == null || value.isBlank() ? null : value.trim();
	}
}
