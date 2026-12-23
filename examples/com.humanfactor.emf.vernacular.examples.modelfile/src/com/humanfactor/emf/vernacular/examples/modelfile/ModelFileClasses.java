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

import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.app.ui.ModelNavigator;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * The model file by the parts of the model it describes: every class, feature
 * and enumeration, customized or not, with its entry in each context below it.
 * {@link ModelFileNavigator} shows the same entries the other way round, by
 * context.
 */
public class ModelFileClasses extends ModelNavigator {

	public static final String ID = "com.humanfactor.emf.vernacular.examples.modelfile.classes";

	private static final DesignPackage D = DesignPackage.eINSTANCE;

	@Override
	protected ModelDocument getDocument() {
		return ModelFile.getDocument();
	}

	@Override
	protected EObject getNavigatedRoot() {
		return ModelFile.getApplication();
	}

	@Override
	protected EClass getNavigatedClass() {
		return D.getApplication();
	}

	/**
	 * One tree of everything: the classes and enumerations, the model's other
	 * packages with theirs, then what the file has beside them.
	 */
	@Override
	protected NavigatorTabs getNavigatorTabs() {
		return new NavigatorTabs(false) {
			@Override
			public List<Tab> getTabs(EClass rootClass) {
				return List.of(new Tab("Classes", List.of(D.getDomainPackage_Types(),
						D.getApplication_Packages(), D.getDomainPackage_Unresolved())),
						new Tab("Preferences", List.of(D.getDomainPackage_Preferences())));
			}
		};
	}

	/** An entry is below what it is about. */
	@Override
	protected Object getTreeParent(Object element, Object standard) {
		Application application = ModelFile.getApplication();
		if (application == null || !(element instanceof EObject entry) || element instanceof DomainElement) {
			return standard;
		}
		DomainElement subject = ApplicationDesign.subjectOf(application, entry);
		if (subject != null) {
			return subject;
		}
		DomainPackage domain = standard instanceof VernacularModel file ? ApplicationDesign.packageOf(application, file)
				: null;
		return domain != null ? domain : standard;
	}

	@Override
	protected void configureViewer(TreeViewer viewer, Tab tab) {
		viewer.setLabelProvider(new DelegatingStyledCellLabelProvider(
				new Labels(getShownDocument().getLabelAdapterFactory(), viewer)));
		viewer.addFilter(new ViewerFilter() {
			/** A feature's entry is below the feature, so not again below its class's entry. */
			@Override
			public boolean select(Viewer filtered, Object parent, Object element) {
				return !(element instanceof FeatureEntry entry) || parent instanceof DomainElement
						|| ModelFile.getApplication() == null
						|| ApplicationDesign.subjectOf(ModelFile.getApplication(), entry) == null;
			}
		});
	}

	/** An entry's label is its context, since what it is about is above it. */
	private static class Labels extends AdapterFactoryLabelProvider.StyledLabelProvider {

		Labels(org.eclipse.emf.common.notify.AdapterFactory adapterFactory, TreeViewer viewer) {
			super(adapterFactory, viewer);
		}

		@Override
		public StyledString getStyledText(Object element) {
			Application application = ModelFile.getApplication();
			if (application != null && element instanceof EObject entry && ApplicationDesign.isEntry(entry)) {
				String context = DisplayNames.name(ApplicationDesign.contextOf(entry));
				if (ApplicationDesign.subjectOf(application, entry) != null) {
					return new StyledString(context);
				}
				StyledString text = super.getStyledText(element);
				text.append(entry instanceof FeatureEntry ? "  not in the model" : "  " + context + ", not in the model",
						StyledString.QUALIFIER_STYLER);
				return text;
			}
			return super.getStyledText(element);
		}
	}
}
