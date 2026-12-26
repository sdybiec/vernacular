/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.vernacular.edit.file.WrittenBefore;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.workbench.KeyDetails.Declared;
import com.humanfactor.emf.vernacular.workbench.RuleDetails.Content;
import com.humanfactor.emf.vernacular.workbench.rules.RuledClass;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RuledFeature;
import com.humanfactor.emf.vernacular.workbench.rules.RuledPackage;
import com.humanfactor.emf.vernacular.workbench.rules.RulesFactory;

/**
 * An {@code .ecore} file as the validation rules and key policies it declares. Its content is a
 * {@link RuledPackage}, read from the file's annotations and its references'
 * {@code eKeys}, and saving writes only those that changed.
 * <p>
 * It saves into the file as it is then. What another editor changed in the
 * model since this was read stays, and so do the rules of classes and features
 * that weren't changed here. Tags that say the same as before keep their
 * layout; comments are lost, unless nothing changed.
 */
public final class RulesResource extends ResourceImpl {

	/** Makes these resources, for a resource set of a document of rules. */
	public static final Resource.Factory FACTORY = RulesResource::new;

	/** What each class and feature declared when it was last read or saved, by where it is. */
	private final Map<String, Map<String, String>> base = new HashMap<>();

	/** What each reference declared about its key, likewise. */
	private final Map<String, Declared> baseKeys = new HashMap<>();

	/** What was in the file when it was last read or saved. */
	private byte[] known;
	private boolean merged;

	public RulesResource(URI uri) {
		super(uri);
	}

	/**
	 * Whether the file had changed when it was last saved, so that it now has
	 * more than what is shown here. Reading it again shows that.
	 */
	public boolean isMerged() {
		return merged;
	}

	/** The rules' package, or {@code null} before it is read. */
	public RuledPackage getRules() {
		return getContents().isEmpty() ? null : (RuledPackage) getContents().get(0);
	}

	// --- reading

	@Override
	protected void doLoad(InputStream in, Map<?, ?> options) throws IOException {
		known = in.readAllBytes();
		merged = false;
		Resource ecore = readEcore(new ByteArrayInputStream(known));
		List<RuledPackage> packages = new ArrayList<>();
		for (EObject root : ecore.getContents()) {
			if (root instanceof EPackage ePackage) {
				packages.add(create(ePackage));
			}
		}
		if (packages.isEmpty()) {
			throw new IOException(getURI().lastSegment() + " holds no package.");
		}
		RuledPackage first = packages.get(0);
		first.getPackages().addAll(packages.subList(1, packages.size()));
		connect(first);
		getContents().add(first);
		remember(ecore);
	}

	/**
	 * The model as the file has it now, with the annotations that were saved.
	 *
	 * @throws IOException if it can't be read
	 */
	public EPackage readModel() throws IOException {
		try (InputStream in = getURIConverter().createInputStream(getURI())) {
			for (EObject root : readEcore(in).getContents()) {
				if (root instanceof EPackage ePackage) {
					return ePackage;
				}
			}
		}
		throw new IOException(getURI().lastSegment() + " holds no package.");
	}

	private Resource readEcore(InputStream in) throws IOException {
		ResourceSet resources = new ResourceSetImpl();
		resources.getResourceFactoryRegistry().getExtensionToFactoryMap().put("ecore", new EcoreResourceFactoryImpl());
		Resource ecore = new EcoreResourceFactoryImpl().createResource(getURI());
		resources.getResources().add(ecore);
		ecore.load(in, null);
		return ecore;
	}

	private static RuledPackage create(EPackage ePackage) {
		RuledPackage created = RulesFactory.eINSTANCE.createRuledPackage();
		created.setDescribed(ePackage);
		for (EClassifier classifier : ePackage.getEClassifiers()) {
			if (classifier instanceof EClass eClass) {
				RuledClass type = RulesFactory.eINSTANCE.createRuledClass();
				fill(type, eClass);
				for (EStructuralFeature declared : eClass.getEStructuralFeatures()) {
					RuledFeature feature = RulesFactory.eINSTANCE.createRuledFeature();
					fill(feature, declared);
					feature.setKeyPolicy(KeyDetails.read(KeyDetails.of(declared)));
					type.getFeatures().add(feature);
				}
				created.getTypes().add(type);
			}
		}
		ePackage.getESubpackages().forEach(nested -> created.getPackages().add(create(nested)));
		return created;
	}

	private static void fill(RuledElement ruled, ENamedElement element) {
		ruled.setElement(element);
		Content content = RuleDetails.read(element instanceof EClass, detailsOf(element));
		ruled.getRules().addAll(content.rules());
		ruled.getOthers().addAll(content.others());
	}

	private static void connect(RuledPackage root) {
		Map<ENamedElement, RuledClass> classes = new HashMap<>();
		each(root, ruled -> {
			if (ruled instanceof RuledClass type) {
				classes.put(type.getElement(), type);
			}
		});
		classes.forEach((eClass, type) -> ((EClass) eClass).getEAllSuperTypes().stream().map(classes::get)
				.filter(superType -> superType != null && superType != type).forEach(type.getSuperTypes()::add));
	}

	/** Every class and feature, in order. */
	static void each(RuledPackage root, Consumer<RuledElement> action) {
		for (RuledClass type : root.getTypes()) {
			action.accept(type);
			type.getFeatures().forEach(action);
		}
		root.getPackages().forEach(nested -> each(nested, action));
	}

	static Map<String, String> detailsOf(ENamedElement element) {
		EAnnotation annotation = element.getEAnnotation(ModelRules.SOURCE);
		Map<String, String> details = new LinkedHashMap<>();
		if (annotation != null) {
			// The list, since its map isn't in order.
			annotation.getDetails().forEach(detail -> details.put(detail.getKey(), detail.getValue()));
		}
		return details;
	}

	private void remember(Resource ecore) {
		base.clear();
		baseKeys.clear();
		ecore.getAllContents().forEachRemaining(object -> {
			if (object instanceof EClass || object instanceof EStructuralFeature) {
				base.put(ecore.getURIFragment(object), detailsOf((ENamedElement) object));
			}
			if (object instanceof EReference reference) {
				baseKeys.put(ecore.getURIFragment(reference), KeyDetails.of(reference));
			}
		});
	}

	// --- finding

	/** The class or feature at a place in the {@code .ecore}, such as {@code //Book/title}, or {@code null}. */
	public RuledElement find(String fragment) {
		RuledElement[] found = new RuledElement[1];
		if (getRules() != null) {
			each(getRules(), ruled -> {
				if (EcoreUtil.getURI(ruled.getElement()).fragment().equals(fragment)) {
					found[0] = ruled;
				}
			});
		}
		return found[0];
	}

	private static String place(RuledElement ruled) {
		return ruled.getElement().eResource().getURIFragment(ruled.getElement());
	}

	// --- saving

	@Override
	public void save(Map<?, ?> options) throws IOException {
		// The file is read first, since opening it for writing can empty it.
		Written written = write();
		try (OutputStream out = getURIConverter().createOutputStream(getURI(), options)) {
			out.write(written.content());
		}
		noteWritten(written);
		setModified(false);
	}

	@Override
	protected void doSave(OutputStream out, Map<?, ?> options) throws IOException {
		Written written = write();
		out.write(written.content());
		noteWritten(written);
	}

	/** What to write, over what is there, and the details and keys that differ from when they were last read or saved. */
	private record Written(byte[] content, byte[] over, Map<String, Map<String, String>> changes,
			Map<String, Declared> keys) {
	}

	/**
	 * What another editor changed isn't noted, since the rules here don't have
	 * it: to them, that would look like a change made here.
	 */
	private void noteWritten(Written written) {
		base.putAll(written.changes());
		baseKeys.putAll(written.keys());
		merged |= !Arrays.equals(written.over(), known);
		known = written.content();
	}

	private Written write() throws IOException {
		byte[] now = known;
		// A file that is gone is written again as it was.
		if (getURIConverter().exists(getURI(), null)) {
			try (InputStream in = getURIConverter().createInputStream(getURI())) {
				now = in.readAllBytes();
			}
		}
		Resource ecore = readEcore(new ByteArrayInputStream(now));
		List<String> gone = new ArrayList<>();
		Map<String, Map<String, String>> changes = new HashMap<>();
		Map<String, Declared> keys = new HashMap<>();
		boolean[] changed = new boolean[1];
		each(getRules(), ruled -> {
			if (ruled instanceof RuledFeature feature) {
				changed[0] |= writeKeys(feature, ecore, keys, gone);
			}
			String place = place(ruled);
			boolean onClass = RuleDetails.isOnClass(ruled);
			Content content = Content.of(ruled);
			if (RuleDetails.read(onClass, base.getOrDefault(place, Map.of())).sameAs(content)) {
				return;
			}
			EObject at = ecore.getEObject(place);
			if (at instanceof ENamedElement element && at.eClass() == ruled.getElement().eClass()) {
				Map<String, String> before = detailsOf(element);
				Map<String, String> after = RuleDetails.write(onClass, content, before);
				changes.put(place, after);
				if (after != before) {
					set(element, ModelRules.SOURCE, after);
					changed[0] = true;
				}
			} else {
				gone.add(nameOf(ruled.getElement()));
			}
		});
		if (!gone.isEmpty()) {
			throw new IOException(getURI().lastSegment() + " no longer has " + String.join(" and ", new LinkedHashSet<>(gone))
					+ ", whose rules were changed here.");
		}
		byte[] written = now;
		if (changed[0]) {
			Map<Object, Object> options = new HashMap<>();
			WrittenBefore before = WrittenBefore.of(now);
			before.addOptions(options);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			ecore.save(out, options);
			written = before.keepIn(out.toByteArray(), EcorePackage.eINSTANCE);
		}
		return new Written(written, now, changes, keys);
	}

	/** Writes a changed key policy into the model as it is in the file now, and says whether that changed the model. */
	private boolean writeKeys(RuledFeature ruled, Resource ecore, Map<String, Declared> changes, List<String> gone) {
		String place = place(ruled);
		Declared known = baseKeys.getOrDefault(place, Declared.NOTHING);
		if (KeyDetails.write(ruled.getKeyPolicy(), known).equals(known)) {
			return false;
		}
		if (!(ecore.getEObject(place) instanceof EReference reference)) {
			gone.add(nameOf(ruled.getElement()));
			return false;
		}
		Declared before = KeyDetails.of(reference);
		Declared after = KeyDetails.write(ruled.getKeyPolicy(), before);
		if (!after.eKeys().equals(before.eKeys())) {
			List<EAttribute> eKeys = KeyDetails.attributes(after.eKeys(), reference);
			if (eKeys == null) {
				gone.add("an attribute " + String.join(" or ", after.eKeys()) + " for " + nameOf(reference));
				return false;
			}
			reference.getEKeys().clear();
			reference.getEKeys().addAll(eKeys);
		}
		set(reference, EDocumentKeyPolicies.ANNOTATION, after.details());
		changes.put(place, after);
		return !after.equals(before);
	}

	static String nameOf(ENamedElement element) {
		return element instanceof EStructuralFeature feature
				? feature.getEContainingClass().getName() + "." + feature.getName()
				: element.getName();
	}

	private static void set(ENamedElement element, String source, Map<String, String> details) {
		EAnnotation annotation = element.getEAnnotation(source);
		if (annotation == null) {
			if (details.isEmpty()) {
				return;
			}
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(source);
			element.getEAnnotations().add(annotation);
		}
		annotation.getDetails().clear();
		details.forEach(annotation.getDetails()::put);
		if (details.isEmpty() && annotation.getContents().isEmpty() && annotation.getReferences().isEmpty()) {
			element.getEAnnotations().remove(annotation);
		}
	}
}
