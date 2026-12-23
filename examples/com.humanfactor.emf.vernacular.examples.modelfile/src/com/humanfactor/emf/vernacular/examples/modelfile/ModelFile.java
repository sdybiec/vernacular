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

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;

import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.VernacularFileCheck;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.FileReferences;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.path.ModelPackages;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.DesignItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * The application's document and what it says about the model file's own model:
 * the presentation in {@code model/modelfile.vernacular}, and names offered
 * from the model being presented.
 */
public final class ModelFile {

	/** The classes and features a file may name; set by whoever opens one, since a file doesn't say where its model is. */
	private static EPackage target;

	/** The form view, which needs no class of its own. */
	static final String FORM_ID = "com.humanfactor.emf.vernacular.examples.modelfile.form";

	private static ModelDocument document;

	/** The open file, and those beside it, by the parts of the model they describe. */
	private static Application application;

	private ModelFile() {
	}

	/** Sets the model that the open file presents. */
	public static void setTarget(EPackage ePackage) {
		target = ePackage;
	}

	/** The model that the open file presents, or {@code null}. */
	public static EPackage getTarget() {
		return target;
	}

	/** The editors that offer names for text that can also be a path; other names have references to pick. */
	private static ValueEditors createEditors() {
		VernacularPackage p = VernacularPackage.eINSTANCE;
		ValueEditor features = suggest(settings -> featuresOf(settings));
		return ValueEditors.fromAnnotations()
				.feature(p.getFeatureColumn_Feature(), features)
				.feature(p.getField_Feature(), features)
				.feature(p.getFeatureNavigation_Order(), suggest(ModelFile::orderedBy));
	}

	private static ValueEditor suggest(Function<EObject, List<String>> names) {
		return ValueEditor.suggest(settings -> describedBy(settings) == null ? List.of() : names.apply(settings));
	}

	private static List<String> featuresOf(EObject settings) {
		EClass eClass = classOf(settings);
		return eClass == null ? List.of() : eClass.getEAllStructuralFeatures().stream().map(ENamedElement::getName).toList();
	}

	/** The class a setting is about: that of the class entry it is in. */
	private static EClass classOf(EObject settings) {
		for (EObject o = settings; o != null; o = Behavior.parentOf(o)) {
			if (o instanceof ClassEntry entry) {
				return entry.getName() != null && describedBy(settings).getEClassifier(entry.getName()) instanceof EClass c ? c : null;
			}
		}
		return null;
	}

	private static List<String> orderedBy(EObject settings) {
		EClass owner = classOf(settings);
		String name = ((FeatureEntry) settings).getName();
		EStructuralFeature feature = owner == null || name == null ? null : owner.getEStructuralFeature(name);
		List<String> names = new ArrayList<>(List.of("label"));
		if (feature != null && feature.getEType() instanceof EClass type) {
			type.getEAllAttributes().forEach(attribute -> names.add(attribute.getName()));
		}
		return names;
	}

	/** Shows classes, features and values of the target model by name where they are picked. */
	private static Presentation presentation() {
		return Presentation.fromAnnotations().label(EcorePackage.Literals.ENAMED_ELEMENT, "{name}");
	}

	/** The application's document. */
	public static synchronized ModelDocument getDocument() {
		if (document == null) {
			VernacularFiles.load(VernacularPackage.eINSTANCE, URI.createPlatformPluginURI(
					"/com.humanfactor.emf.vernacular.examples.modelfile/model/modelfile.vernacular", true));
			PresentationAdapterFactory adapterFactory = new PresentationAdapterFactory(
					new ComposedAdapterFactory(List.of(new DesignItemProviderAdapterFactory(),
							new VernacularItemProviderAdapterFactory(),
							new ReflectiveItemProviderAdapterFactory())),
					presentation());
			document = new ModelDocument(VernacularPackage.eINSTANCE.getVernacularModel(), adapterFactory,
					DeletionRules.fromAnnotations());
			document.enableValidation(new VernacularValidator(ModelRules.registry(VernacularPackage.eINSTANCE)
					.registerModelCheck(new VernacularFileCheck(ModelFile::describedBy))));
			document.setValueEditors(createEditors());
			document.setInteraction(Interaction.fromAnnotations());
			ApplicationDesign.addActions(document.getInteraction());
			document.setBehavior(ApplicationDesign.addTo(FileReferences.addTo(Behavior.create(), ModelFile::describedBy)));
			document.addListener(new DocumentListener() {
				@Override
				public void opened(ModelDocument opened) {
					application = target == null ? null
							: ApplicationDesign.open(getModel(), target, otherFiles(getModel()));
					// The files beside it have just been read, and are checked against their own packages.
					document.getValidation().getTracker().revalidateAll();
				}

				@Override
				public void closed(ModelDocument closed) {
					application = null;
				}
			});
		}
		return document;
	}

	/**
	 * The package that a setting's file describes: the target, or for a file
	 * opened with it, another of its model's packages.
	 */
	static EPackage describedBy(EObject setting) {
		EObject at = setting;
		for (EObject up = at; up != null; up = Behavior.parentOf(up)) {
			at = up;
		}
		DomainPackage domain = application == null ? null : ApplicationDesign.packageOf(application, at);
		return domain == null ? target : domain.getDescribed();
	}

	/**
	 * Opens the model files beside a file that describe the other packages of
	 * its model, in the same document, so they are edited, undone and saved with
	 * it.
	 */
	private static VernacularModel[] otherFiles(VernacularModel file) {
		URI uri = file.eResource().getURI();
		File[] beside = uri.isFile() ? new File(uri.trimSegments(1).toFileString())
				.listFiles((folder, name) -> name.endsWith(".vernacular") && !name.equals(URI.decode(uri.lastSegment())))
				: null;
		List<VernacularModel> others = new ArrayList<>();
		if (beside != null) {
			Arrays.sort(beside);
			List<EPackage> packages = ModelPackages.of(target);
			for (File each : beside) {
				URI other = URI.createFileURI(each.getPath());
				// Read apart first: a file of another application isn't part of this document.
				if (read(VernacularFiles.newResourceSet(), other) instanceof VernacularModel model && packages.stream()
						.anyMatch(p -> p != target && ApplicationDesign.describes(model, p))) {
					others.add((VernacularModel) read(file.eResource().getResourceSet(), other));
				}
			}
		}
		return others.toArray(VernacularModel[]::new);
	}

	private static EObject read(ResourceSet resourceSet, URI uri) {
		try {
			Resource resource = resourceSet.getResource(uri, true);
			return resource.getContents().isEmpty() ? null : resource.getContents().get(0);
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** The application the open file is about: its classes, features and enumerations, or {@code null}. */
	public static Application getApplication() {
		return application;
	}

	/** The open model file. */
	public static VernacularModel getModel() {
		return (VernacularModel) getDocument().getRoot();
	}
}
