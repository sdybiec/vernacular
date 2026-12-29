/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.ide.ResourceUtil;

import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.edit.ui.ModelStyledLabelProvider;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * Edits a Vernacular model file by the parts of the model it describes: every
 * class, feature and enumeration, customized or not, with its entry in each
 * context below it, beside the form of what is selected. The form also follows
 * what is selected in views of the same file, such as the
 * {@link ModelFileNavigator}, which shows the file by context.
 * <p>
 * The editor needs no perspective of its own. A file that can't be read says
 * why, and opens as soon as it can; one whose model isn't in the workspace can
 * still be edited, by context.
 */
public class ModelFileEditor extends DocumentEditor<ModelFileDocument> {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.editor";

	private static final DesignPackage D = DesignPackage.eINSTANCE;
	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	@Override
	ModelFileDocument openInput(IEditorInput input) throws PartInitException {
		IFile file = ResourceUtil.getFile(input);
		if (file == null) {
			throw new PartInitException(input.getName()
					+ " isn't in the workspace. Import it into a project, or use Open With > Text Editor.");
		}
		return ModelFileDocument.open(file, DocumentEditor::activeShell);
	}

	/** The application the file is about, or {@code null} if its model isn't in the workspace. */
	public Application getApplication() {
		return getFile().getApplication();
	}

	@Override
	EObject getRoot() {
		return getApplication() != null ? getApplication() : getFile().getModel();
	}

	@Override
	String getNothingShown() {
		return "Select a class, a feature or a setting to see it here.";
	}

	@Override
	void configure(TreeViewer viewer, AdapterFactory labels) {
		viewer.setLabelProvider(new DelegatingStyledCellLabelProvider(new Labels(labels, viewer)));
		viewer.addFilter(new ViewerFilter() {
			/** A feature's entry is below the feature, so not again below its class's entry. */
			@Override
			public boolean select(Viewer filtered, Object parent, Object element) {
				Application application = getApplication();
				return !(element instanceof FeatureEntry entry) || parent instanceof DomainElement || application == null
						|| ApplicationDesign.subjectOf(application, entry) == null;
			}
		});
	}

	@Override
	void configure(EditorContextMenu menu) {
		// The file's own lists are filled by customizing the model's parts; only preferences are the file's alone.
		menu.setEmptySelectionTarget(getFile()::getModel);
		menu.setChildFilter(child -> {
			EStructuralFeature feature = child.getEStructuralFeature();
			return getApplication() == null || feature == null
					|| feature.getEContainingClass() != P.getVernacularModel()
					|| feature == P.getVernacularModel_Preferences();
		});
	}

	/** One tree of everything: the model's parts, its other packages, then what the file has beside them. */
	@Override
	Tab getTab(EObject root) {
		return new Tab("Model", root instanceof Application || root == null
				? List.of(D.getDomainPackage_Types(), D.getApplication_Packages(), D.getDomainPackage_Unresolved(),
						D.getDomainPackage_Preferences())
				: List.<EReference>copyOf(root.eClass().getEAllContainments()));
	}

	/** An entry is below what it is about. */
	@Override
	Object treeParent(Object element, Object standard) {
		Application application = getApplication();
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

	/** An entry's label is its context, since what it is about is above it. */
	private final class Labels extends ModelStyledLabelProvider {

		Labels(AdapterFactory adapterFactory, TreeViewer viewer) {
			super(adapterFactory, viewer);
		}

		@Override
		public StyledString getStyledText(Object element) {
			Application application = getApplication();
			if (application != null && element instanceof EObject entry && ApplicationDesign.isEntry(entry)) {
				String context = DisplayNames.name(ApplicationDesign.contextOf(entry));
				if (ApplicationDesign.subjectOf(application, entry) != null) {
					return new StyledString(context);
				}
				StyledString text = super.getStyledText(element);
				text.append(entry instanceof FeatureEntry ? "  not in the model" : "  " + context + ", not in the model",
						ModelColors.QUALIFIER_STYLER);
				return text;
			}
			return super.getStyledText(element);
		}
	}
}
