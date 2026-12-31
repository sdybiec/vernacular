/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.file;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import com.humanfactor.emf.vernacular.expression.path.ModelVersions;
import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * Loads Vernacular model files for a domain model, checks them, and
 * registers their combined settings on the model's package. An application
 * loads its files once, at startup:
 *
 * <pre>
 * VernacularFiles.load(LibraryPackage.eINSTANCE, URI.createPlatformPluginURI("/my.app/model/library.vernacular", true));
 * </pre>
 *
 * Then every reader that looks at annotations ({@code Presentation},
 * {@code TableColumns}, {@code NavigatorTabs}, {@code Initialization} and
 * {@code ValueEditors}, when made with {@code fromAnnotations()}) reads
 * the files first.
 */
public final class VernacularFiles {

	/** The file extension of Vernacular model files. */
	public static final String FILE_EXTENSION = "vernacular";

	private VernacularFiles() {
	}

	/**
	 * Loads files, checks them against a package, combines them in the order
	 * given (later files win), and registers the result on the package,
	 * replacing any files registered there before.
	 *
	 * @return the registered settings, with any warnings
	 * @throws VernacularFileException listing every mistake, if a file cannot
	 *                                 be read or does not fit the package;
	 *                                 nothing is registered then
	 */
	public static FileSettings load(EPackage ePackage, URI... files) {
		Objects.requireNonNull(ePackage);
		FileSettings settings = check(ePackage, read(List.of(files)));
		settings.register(List.of(files));
		return settings;
	}

	/**
	 * Registers only the translations beside files, so the messages of the
	 * package's validation rules can be shown without the files' settings. The
	 * files aren't read; later ones win. See {@link ModelTexts}.
	 */
	public static void registerTexts(EPackage ePackage, List<URI> files) {
		List<Translations> texts = new ArrayList<>();
		for (URI file : files) {
			texts.add(0, Translations.beside(file, URIConverter.INSTANCE, Locale.getDefault()));
		}
		ModelTexts.register(ePackage, key -> Translations.get(texts, key));
	}

	/**
	 * Registers what is right in files a package's settings were
	 * {@linkplain #load loaded} from, which have been {@linkplain #read read} again,
	 * as {@link #registerValid} does.
	 */
	static FileSettings reload(EPackage ePackage, List<URI> files, List<VernacularModel> models) {
		FileSettings settings = checker(ePackage, models).validResult();
		settings.register(files);
		return settings;
	}

	/** @throws VernacularFileException if a file cannot be read */
	static List<VernacularModel> read(List<URI> files) {
		List<FileProblem> problems = new ArrayList<>();
		ResourceSet resourceSet = newResourceSet();
		List<VernacularModel> models = new ArrayList<>();
		for (URI file : files) {
			try {
				Resource resource = resourceSet.getResource(file, true);
				EObject root = resource.getContents().isEmpty() ? null : resource.getContents().get(0);
				if (root instanceof VernacularModel model) {
					models.add(model);
				} else {
					problems.add(new FileProblem(file, FileProblem.Severity.ERROR, "is not a Vernacular model file"));
				}
			} catch (RuntimeException e) {
				Throwable cause = e.getCause() != null ? e.getCause() : e;
				problems.add(new FileProblem(file, FileProblem.Severity.ERROR, "cannot be read: " + cause.getMessage()));
			}
		}
		if (!problems.isEmpty()) {
			throw new VernacularFileException(problems);
		}
		return models;
	}

	/**
	 * Checks models of Vernacular model files against a package, combines them
	 * in the order given, and registers the result on the package.
	 *
	 * @throws VernacularFileException listing every mistake
	 */
	public static FileSettings register(EPackage ePackage, VernacularModel... models) {
		return register(ePackage, Arrays.asList(models));
	}

	/**
	 * Checks models of Vernacular model files against a package, combines them
	 * in the order given, and registers the result on the package.
	 *
	 * @throws VernacularFileException listing every mistake
	 */
	public static FileSettings register(EPackage ePackage, List<VernacularModel> models) {
		FileSettings settings = check(ePackage, models);
		settings.register();
		return settings;
	}

	/**
	 * Registers what is right in models of Vernacular model files and leaves
	 * out what isn't, for showing a file while it is being edited. A mistake
	 * costs only the smallest thing it is in, such as one column, decorator or
	 * field, or a condition, which then doesn't apply; the class then uses what
	 * it would without that setting. An application should load its own files
	 * with {@link #load}, which refuses mistakes.
	 *
	 * @return the registered settings; {@link FileSettings#getProblems()} lists
	 *         every mistake left out
	 */
	public static FileSettings registerValid(EPackage ePackage, List<VernacularModel> models) {
		FileSettings settings = checker(ePackage, models).validResult();
		settings.register();
		return settings;
	}

	/**
	 * Hears the package whose registered files change: loaded, replaced or
	 * removed. {@code Presentation} and the other readers made with
	 * {@code fromAnnotations()} already read the new settings then, and
	 * Vernacular's views show them by themselves. The listener is called by the
	 * thread that changes the files, which should be the one the model is
	 * edited on.
	 */
	public static void addListener(Consumer<EPackage> listener) {
		FileSettings.addListener(Objects.requireNonNull(listener));
	}

	public static void removeListener(Consumer<EPackage> listener) {
		FileSettings.removeListener(listener);
	}

	/**
	 * A number that changes whenever any package's registered files do, for
	 * readers that keep what they made of the settings.
	 */
	public static int revision() {
		return FileSettings.revision();
	}

	/**
	 * Checks models of Vernacular model files against a package and combines
	 * them, without registering them.
	 *
	 * @throws VernacularFileException listing every mistake
	 */
	public static FileSettings check(EPackage ePackage, List<VernacularModel> models) {
		return checker(ePackage, models).result();
	}

	/**
	 * Checks models of Vernacular model files against a package, without
	 * registering them, and lists what is wrong, the errors first. Each problem
	 * names the object and feature it is about, so an application that edits a
	 * file can show it there.
	 */
	public static List<FileProblem> problems(EPackage ePackage, List<VernacularModel> models) {
		return List.copyOf(checker(ePackage, models).problems());
	}

	private static FileChecker checker(EPackage ePackage, List<VernacularModel> models) {
		FileChecker checker = new FileChecker(ePackage);
		for (VernacularModel model : models) {
			checker.add(model);
		}
		return checker;
	}

	/**
	 * The package URI a Vernacular model file names for a package: its nsURI
	 * without the model version segment that model versions add.
	 */
	public static String packageURI(EPackage ePackage) {
		return ModelVersions.baseURI(ePackage);
	}

	/**
	 * A package's model version, the last segment of its nsURI, or
	 * {@code null} if it has none.
	 */
	public static String modelVersion(EPackage ePackage) {
		return ModelVersions.of(ePackage);
	}

	/**
	 * Compares two model versions such as {@code 1.10.0} and {@code 1.9},
	 * number by number.
	 *
	 * @return negative, zero or positive as {@code a} is older than, the same
	 *         as, or newer than {@code b}
	 */
	public static int compareVersions(String a, String b) {
		return ModelVersions.compare(a, b);
	}

	/** Removes the files registered on a package, so only code and annotations are used. */
	public static void unregister(EPackage ePackage) {
		FileSettings.unregister(ePackage);
	}

	/**
	 * A resource set that reads and writes Vernacular model files, also
	 * outside a running Eclipse.
	 */
	public static ResourceSet newResourceSet() {
		ResourceSet resourceSet = new ResourceSetImpl();
		resourceSet.getPackageRegistry().put(VernacularPackage.eNS_URI, VernacularPackage.eINSTANCE);
		resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put(FILE_EXTENSION,
				new XMIResourceFactoryImpl());
		return resourceSet;
	}
}
