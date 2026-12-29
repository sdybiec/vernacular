/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.IBaseLabelProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.swt.graphics.Image;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider;

/**
 * The References view: the objects that refer to the selected one, grouped by
 * the reference, such as the books whose author is the selected writer.
 * Containment is not shown; the navigator shows that.
 */
public class ReferencesView extends ModelSelectionView {

	/** The view's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.app.ui.references";

	/**
	 * A row for one reference: the objects whose {@code reference} holds the
	 * selected object.
	 *
	 * @param reference the reference
	 * @param name      the reference's name as the property sheet shows it
	 * @param referrers the objects, in model order
	 */
	public record Referrers(EReference reference, String name, List<EObject> referrers) {
	}

	private AdapterFactory adapterFactory;

	@Override
	protected ITreeContentProvider createContentProvider(AdapterFactory factory) {
		this.adapterFactory = factory;
		return new ITreeContentProvider() {
			@Override
			public Object[] getElements(Object input) {
				return input instanceof EObject object ? referrers(object).toArray() : new Object[0];
			}

			@Override
			public Object[] getChildren(Object element) {
				return element instanceof Referrers group ? group.referrers().toArray() : new Object[0];
			}

			@Override
			public Object getParent(Object element) {
				return null;
			}

			@Override
			public boolean hasChildren(Object element) {
				return element instanceof Referrers;
			}
		};
	}

	@Override
	protected IBaseLabelProvider createLabelProvider(ModelLabelProvider documentLabels) {
		DelegatingStyledCellLabelProvider.IStyledLabelProvider objects = documentLabels.getStyledStringProvider();
		return new DelegatingStyledCellLabelProvider(new DelegatingStyledCellLabelProvider.IStyledLabelProvider() {
			@Override
			public StyledString getStyledText(Object element) {
				if (element instanceof Referrers group) {
					StyledString text = new StyledString(group.name());
					text.append(" (" + group.referrers().size() + ")", ModelColors.COUNTER_STYLER);
					return text;
				}
				return objects.getStyledText(element);
			}

			@Override
			public Image getImage(Object element) {
				return element instanceof Referrers ? null : objects.getImage(element);
			}

			@Override
			public void addListener(ILabelProviderListener listener) {
				objects.addListener(listener);
			}

			@Override
			public void removeListener(ILabelProviderListener listener) {
				objects.removeListener(listener);
			}

			@Override
			public boolean isLabelProperty(Object element, String property) {
				return objects.isLabelProperty(element, property);
			}

			@Override
			public void dispose() {
				// The document's labels are disposed of by the view.
			}
		}) {
			@Override
			public String getToolTipText(Object element) {
				return element instanceof Referrers ? null : documentLabels.getToolTipText(element);
			}
		};
	}

	/** The groups of objects that refer to an object, in the order the references are first met. */
	public List<Referrers> referrers(EObject object) {
		Collection<EStructuralFeature.Setting> usages = object.eResource() != null
				&& object.eResource().getResourceSet() != null
						? EcoreUtil.UsageCrossReferencer.find(object, object.eResource().getResourceSet())
						: EcoreUtil.UsageCrossReferencer.find(object, EcoreUtil.getRootContainer(object));
		Map<EReference, List<EObject>> byReference = new LinkedHashMap<>();
		for (EStructuralFeature.Setting usage : usages) {
			if (usage.getEStructuralFeature() instanceof EReference reference && !reference.isContainment()
					&& !reference.isContainer() && !FeatureMaps.isComputed(reference)) {
				List<EObject> referrers = byReference.computeIfAbsent(reference, key -> new ArrayList<>());
				if (!referrers.contains(usage.getEObject())) {
					referrers.add(usage.getEObject());
				}
			}
		}
		List<Referrers> groups = new ArrayList<>();
		byReference.forEach((reference, referrers) -> groups
				.add(new Referrers(reference, name(referrers.get(0), reference), List.copyOf(referrers))));
		return groups;
	}

	/** A reference's display name from its item property descriptor, or from its name. */
	private String name(EObject referrer, EReference reference) {
		String explicit = DisplayNames.explicitName(reference);
		if (explicit != null) {
			return explicit;
		}
		if (adapterFactory != null
				&& adapterFactory.adapt(referrer, IItemPropertySource.class) instanceof IItemPropertySource source) {
			IItemPropertyDescriptor descriptor = source.getPropertyDescriptor(referrer, reference);
			if (descriptor != null) {
				return descriptor.getDisplayName(referrer);
			}
		}
		return DisplayNames.name(reference);
	}
}
