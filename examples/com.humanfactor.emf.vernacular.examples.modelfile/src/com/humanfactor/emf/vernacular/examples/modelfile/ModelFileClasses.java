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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.part.ISetSelectionTarget;
import org.eclipse.ui.part.ViewPart;

import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.EnumLanguage;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * The model file by the classes of the model it presents: every class and
 * enumeration, customized or not, with its entry in each context below it.
 * The navigator shows the same entries the other way round, by context.
 */
public class ModelFileClasses extends ViewPart implements ISetSelectionTarget {

	public static final String ID = "com.humanfactor.emf.vernacular.examples.modelfile.classes";

	/**
	 * A class or enumeration the file is about: one of the model's, or a name
	 * the file uses that the model doesn't have.
	 */
	public record Subject(String name, EClassifier classifier) {
	}

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private final ModelDocument document = ModelFile.getDocument();
	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			menu.setEditingDomain(opened.getEditingDomain());
			viewer.setInput(opened.getRoot());
		}

		@Override
		public void closed(ModelDocument closed) {
			viewer.setInput(null);
		}
	};
	private TreeViewer viewer;
	private EditorContextMenu menu;

	@Override
	public void createPartControl(Composite parent) {
		viewer = new TreeViewer(parent, SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL);
		viewer.setContentProvider(new Content(document.getEditingDomain().getAdapterFactory()));
		viewer.setLabelProvider(new DelegatingStyledCellLabelProvider(new Labels(document.getLabelAdapterFactory(), viewer)));
		menu = new EditorContextMenu(document.getEditingDomain(), Initialization.fromAnnotations());
		menu.setInteraction(document.getInteraction());
		MenuManager manager = menu.hook(viewer);
		manager.addMenuListener(this::addContexts);
		getSite().registerContextMenu(manager, viewer);
		getSite().setSelectionProvider(viewer);
		document.addListener(documentListener);
		viewer.setInput(document.getRoot());
	}

	/** Offers to customize the selected class in each context it has no entry in. */
	private void addContexts(IMenuManager manager) {
		if (!(viewer.getStructuredSelection().getFirstElement() instanceof Subject subject)
				|| viewer.getStructuredSelection().size() != 1 || subject.classifier() == null) {
			return;
		}
		MenuManager customize = new MenuManager("Customize");
		for (EReference context : missing(subject)) {
			customize.add(new Action(DisplayNames.name(context)) {
				@Override
				public void run() {
					customize(subject, context);
				}
			});
		}
		manager.add(customize);
	}

	/** The contexts a class or enumeration has no entry in. */
	public static List<EReference> missing(Subject subject) {
		Set<EStructuralFeature> present = new LinkedHashSet<>();
		entries(ModelFile.getModel(), subject.name()).forEach(entry -> present.add(entry.eContainmentFeature()));
		return contexts().stream().filter(context -> !present.contains(context)
				&& P.getEnumLanguage().isSuperTypeOf(context.getEReferenceType()) == subject.classifier() instanceof EEnum)
				.toList();
	}

	/** Adds a class's entry to a context, as one undoable command, and selects it. */
	public void customize(Subject subject, EReference context) {
		EObject entry = EcoreUtil.create(context.getEReferenceType());
		entry.eSet(entry.eClass().getEStructuralFeature("name"), subject.name());
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), context, entry));
		selectReveal(new StructuredSelection(entry));
	}

	/** The root's lists of entries for classes and enumerations, one per context. */
	private static List<EReference> contexts() {
		return P.getVernacularModel().getEAllContainments().stream()
				.filter(reference -> P.getClassEntry().isSuperTypeOf(reference.getEReferenceType())
						|| reference.getEReferenceType() == P.getEnumLanguage())
				.toList();
	}

	private static String nameOf(Object entry) {
		return entry instanceof ClassEntry classEntry ? classEntry.getName()
				: entry instanceof EnumLanguage enumEntry ? enumEntry.getName() : null;
	}

	private static boolean isEntry(Object object) {
		return object instanceof ClassEntry || object instanceof EnumLanguage;
	}

	/** What the file says about a class or enumeration, in the order of the contexts. */
	private static List<EObject> entries(EObject root, String name) {
		List<EObject> entries = new ArrayList<>();
		if (root != null) {
			for (EReference context : contexts()) {
				for (Object entry : (List<?>) root.eGet(context)) {
					if (name.equals(text(nameOf(entry)))) {
						entries.add((EObject) entry);
					}
				}
			}
		}
		return entries;
	}

	private static String text(String name) {
		return name == null ? "" : name;
	}

	private static Subject subject(String name) {
		EPackage target = ModelFile.getTarget();
		return new Subject(name, target == null ? null : target.getEClassifier(name));
	}

	/** The model's classes and enumerations, then the names in the file that aren't in the model. */
	private static List<Subject> subjects(EObject root) {
		Set<Subject> subjects = new LinkedHashSet<>();
		if (ModelFile.getTarget() != null) {
			ModelFile.getTarget().getEClassifiers().stream()
					.filter(classifier -> classifier instanceof EClass || classifier instanceof EEnum)
					.forEach(classifier -> subjects.add(new Subject(classifier.getName(), classifier)));
		}
		for (EReference context : contexts()) {
			((List<?>) root.eGet(context)).forEach(entry -> subjects.add(subject(text(nameOf(entry)))));
		}
		return List.copyOf(subjects);
	}

	private static class Content extends AdapterFactoryContentProvider {

		private EObject root;

		Content(AdapterFactory adapterFactory) {
			super(adapterFactory);
		}

		@Override
		public void inputChanged(org.eclipse.jface.viewers.Viewer changed, Object oldInput, Object newInput) {
			super.inputChanged(changed, oldInput, newInput);
			root = (EObject) newInput;
			if (root != null) {
				// Nothing asks for the root's own children here, so ask, to hear about entries added to it.
				super.getChildren(root);
			}
		}

		@Override
		public Object[] getElements(Object input) {
			return input instanceof EObject object ? subjects(object).toArray() : new Object[0];
		}

		@Override
		public Object[] getChildren(Object element) {
			return element instanceof Subject subject ? entries(root, subject.name()).toArray() : super.getChildren(element);
		}

		@Override
		public boolean hasChildren(Object element) {
			return element instanceof Subject ? getChildren(element).length > 0 : super.hasChildren(element);
		}

		@Override
		public Object getParent(Object element) {
			return element instanceof Subject ? null : isEntry(element) ? subject(text(nameOf(element))) : super.getParent(element);
		}

		@Override
		public void notifyChanged(Notification notification) {
			super.notifyChanged(notification);
			if (isEntry(notification.getNotifier()) && viewer != null && !viewer.getControl().isDisposed()
					&& notification.getFeature() instanceof EStructuralFeature feature && feature.getName().equals("name")) {
				viewer.refresh(); // the entry now belongs to another class
			}
		}
	}

	/** An entry's label is its context, since the class is above it; a class lists the contexts that customize it. */
	private static class Labels extends AdapterFactoryLabelProvider.StyledLabelProvider {

		Labels(AdapterFactory adapterFactory, TreeViewer viewer) {
			super(adapterFactory, viewer);
		}

		@Override
		public StyledString getStyledText(Object element) {
			if (element instanceof Subject subject) {
				StyledString text = new StyledString(subject.name());
				if (subject.classifier() == null) {
					text.append(" not in the model", StyledString.QUALIFIER_STYLER);
				} else if (entries(ModelFile.getModel(), subject.name()).isEmpty()) {
					text.append(" not customized", StyledString.QUALIFIER_STYLER);
				}
				return text;
			}
			if (isEntry(element) && ((EObject) element).eContainmentFeature() != null) {
				return new StyledString(DisplayNames.name(((EObject) element).eContainmentFeature()));
			}
			return super.getStyledText(element);
		}

		@Override
		public org.eclipse.swt.graphics.Image getImage(Object element) {
			return element instanceof Subject ? null : super.getImage(element);
		}
	}

	/** The tree. */
	public TreeViewer getViewer() {
		return viewer;
	}

	@Override
	public void selectReveal(ISelection selection) {
		viewer.setSelection(selection, true);
	}

	@Override
	public <T> T getAdapter(Class<T> type) {
		return type == ModelDocument.class ? type.cast(document) : super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void dispose() {
		document.removeListener(documentListener);
		super.dispose();
	}
}
