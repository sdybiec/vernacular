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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.VernacularFileCheck;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.EnumLanguage;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;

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

	/** The editors that offer the target model's names. */
	private static ValueEditors createEditors() {
		VernacularPackage p = VernacularPackage.eINSTANCE;
		ValueEditor features = suggest(settings -> featuresOf(settings));
		return ValueEditors.fromAnnotations()
				.feature(p.getClassEntry_Name(), suggest(settings -> classifiers(EClass.class)))
				.feature(p.getEnumLanguage_Name(), suggest(settings -> classifiers(EEnum.class)))
				.feature(p.getLiteralLanguage_Name(), suggest(ModelFile::literalsOf))
				.feature(p.getFeatureEntry_Name(), features)
				.feature(p.getFeatureColumn_Feature(), features)
				.feature(p.getField_Feature(), features)
				.feature(p.getFeatureNavigation_Order(), suggest(ModelFile::orderedBy));
	}

	private static ValueEditor suggest(Function<EObject, List<String>> names) {
		return ValueEditor.suggest(settings -> target == null ? List.of() : names.apply(settings));
	}

	private static List<String> classifiers(Class<? extends EClassifier> kind) {
		return target.getEClassifiers().stream().filter(kind::isInstance).map(ENamedElement::getName).toList();
	}

	private static List<String> featuresOf(EObject settings) {
		EClass eClass = classOf(settings);
		return eClass == null ? List.of() : eClass.getEAllStructuralFeatures().stream().map(ENamedElement::getName).toList();
	}

	/** The class a setting is about: that of the class entry it is in. */
	private static EClass classOf(EObject settings) {
		for (EObject o = settings; o != null; o = o.eContainer()) {
			if (o instanceof ClassEntry entry) {
				return entry.getName() != null && target.getEClassifier(entry.getName()) instanceof EClass c
						? c : null;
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

	private static List<String> literalsOf(EObject settings) {
		return settings.eContainer() instanceof EnumLanguage owner && owner.getName() != null
				&& target.getEClassifier(owner.getName()) instanceof EEnum eEnum
						? eEnum.getELiterals().stream().map(ENamedElement::getName).toList() : List.of();
	}

	/** The application's document. */
	public static synchronized ModelDocument getDocument() {
		if (document == null) {
			VernacularFiles.load(VernacularPackage.eINSTANCE, URI.createPlatformPluginURI(
					"/com.humanfactor.emf.vernacular.examples.modelfile/model/modelfile.vernacular", true));
			PresentationAdapterFactory adapterFactory = new PresentationAdapterFactory(
					new VernacularItemProviderAdapterFactory(), Presentation.fromAnnotations());
			document = new ModelDocument(VernacularPackage.eINSTANCE.getVernacularModel(), adapterFactory,
					DeletionRules.fromAnnotations());
			document.enableValidation(new VernacularValidator(ModelRules.registry(VernacularPackage.eINSTANCE)
					.registerModelCheck(new VernacularFileCheck(ModelFile::getTarget))));
			document.setValueEditors(createEditors());
			document.setInteraction(Interaction.fromAnnotations());
			document.setBehavior(Behavior.create());
		}
		return document;
	}

	/** The open model file. */
	public static VernacularModel getModel() {
		return (VernacularModel) getDocument().getRoot();
	}
}
