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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EValidator;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.edit.ui.dnd.EditingDomainViewerDropAdapter;
import org.eclipse.emf.edit.ui.dnd.LocalTransfer;
import org.eclipse.emf.edit.ui.dnd.ViewerDragAdapter;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISaveablesSource;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.Saveable;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.ide.IGotoMarker;
import org.eclipse.ui.ide.ResourceUtil;
import org.eclipse.ui.part.EditorPart;
import org.eclipse.ui.part.FileEditorInput;
import org.eclipse.ui.part.ISetSelectionTarget;
import org.eclipse.ui.views.properties.IPropertySheetPage;

import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.DocumentSaveable;
import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.app.ui.PartActions;
import com.humanfactor.emf.vernacular.app.ui.TabContentProvider;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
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
public class ModelFileEditor extends EditorPart
		implements IEditingDomainProvider, IViewerProvider, ISaveablesSource, ISetSelectionTarget, IGotoMarker {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.editor";

	private static final String TEXT_EDITOR = "org.eclipse.ui.DefaultTextEditor";
	private static final DesignPackage D = DesignPackage.eINSTANCE;
	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private ModelFileDocument open;
	private Composite pages;
	private Composite failure;
	private Label failureText;
	private Composite content;
	private Label notice;
	private TreeViewer viewer;
	private EditorContextMenu menu;
	private ObjectFormPane form;
	private PartActions formActions;

	private final ModelFileDocument.Listener fileListener = new ModelFileDocument.Listener() {
		@Override
		public void statusChanged() {
			showStatus();
		}

		@Override
		public void outOfDate() {
			if (getSite().getPage().getActiveEditor() == ModelFileEditor.this) {
				open.resolveOutOfDate(getSite());
			}
		}

		@Override
		public void moved(IFile now) {
			if (now == null) {
				getSite().getPage().closeEditor(ModelFileEditor.this, false);
			} else {
				setInput(new FileEditorInput(now));
				setPartName(now.getName());
				firePropertyChange(PROP_INPUT);
			}
		}
	};

	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void dirtyChanged(ModelDocument document, boolean dirty) {
			firePropertyChange(PROP_DIRTY);
		}
	};

	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partActivated(IWorkbenchPartReference reference) {
			if (reference.getPart(false) == ModelFileEditor.this) {
				// Later: a question can't be asked while parts are still being activated.
				getSite().getShell().getDisplay().asyncExec(() -> {
					if (!pages.isDisposed()) {
						open.resolveOutOfDate(getSite());
					}
				});
			}
		}
	};

	private final ISelectionListener selectionListener = (part, selection) -> {
		if (part == this || part.getAdapter(ModelDocument.class) == getDocument()) {
			showInForm(selection);
		}
	};

	@Override
	public void init(IEditorSite site, IEditorInput input) throws PartInitException {
		IFile file = ResourceUtil.getFile(input);
		if (file == null) {
			throw new PartInitException(input.getName()
					+ " isn't in the workspace. Import it into a project, or use Open With > Text Editor.");
		}
		setSite(site);
		setInput(input);
		setPartName(input.getName());
		open = ModelFileDocument.open(file, ModelFileEditor::activeShell);
		open.addListener(fileListener);
		open.getDocument().addListener(documentListener);
		site.getPage().addPartListener(partListener);
	}

	/** Not one editor's: the file may be open in others when this one closes. */
	private static org.eclipse.swt.widgets.Shell activeShell() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		return window == null ? null : window.getShell();
	}

	@Override
	public void createPartControl(Composite parent) {
		pages = new Composite(parent, SWT.NONE);
		pages.setLayout(new StackLayout());
		createFailure();
		content = new Composite(pages, SWT.NONE);
		GridLayoutFactory.fillDefaults().spacing(0, 0).applyTo(content);
		notice = new Label(content, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).indent(6, 6).hint(200, SWT.DEFAULT).applyTo(notice);
		SashForm sash = new SashForm(content, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(sash);
		createTree(sash);
		createForm(sash);
		sash.setWeights(2, 3);
		getSite().setSelectionProvider(viewer);
		getSite().getPage().addPostSelectionListener(selectionListener);
		PartActions.addFind(getEditorSite().getActionBars(), getSite(), this::getDocument);
		showStatus();
	}

	private void createFailure() {
		failure = new Composite(pages, SWT.NONE);
		GridLayoutFactory.swtDefaults().margins(12, 12).applyTo(failure);
		failureText = new Label(failure, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).hint(200, SWT.DEFAULT).applyTo(failureText);
		Button text = new Button(failure, SWT.PUSH);
		text.setText("Open in Text Editor");
		text.addListener(SWT.Selection, event -> {
			try {
				IDE.openEditor(getSite().getPage(), open.getFile(), TEXT_EDITOR);
			} catch (PartInitException e) {
				ErrorDialog.openError(getSite().getShell(), "Cannot Open Text Editor", null, e.getStatus());
			}
		});
	}

	private void createTree(Composite parent) {
		viewer = new TreeViewer(parent, SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL);
		AdapterFactory labels = getDocument().getLabelAdapterFactory();
		viewer.setLabelProvider(new DelegatingStyledCellLabelProvider(new Labels(labels, viewer)));
		viewer.addFilter(new ViewerFilter() {
			/** A feature's entry is below the feature, so not again below its class's entry. */
			@Override
			public boolean select(Viewer filtered, Object parent, Object element) {
				Application application = open.getApplication();
				return !(element instanceof FeatureEntry entry) || parent instanceof DomainElement || application == null
						|| ApplicationDesign.subjectOf(application, entry) == null;
			}
		});
		viewer.addDoubleClickListener(event -> {
			Object element = ((IStructuredSelection) event.getSelection()).getFirstElement();
			viewer.setExpandedState(element, !viewer.getExpandedState(element));
		});
		menu = new EditorContextMenu(getEditingDomain(), Initialization.fromAnnotations());
		menu.setInteraction(getDocument().getInteraction());
		// The file's own lists are filled by customizing the model's parts; only preferences are the file's alone.
		menu.setEmptySelectionTarget(open::getModel);
		menu.setChildFilter(child -> {
			EStructuralFeature feature = child.getEStructuralFeature();
			return open.getApplication() == null || feature == null
					|| feature.getEContainingClass() != P.getVernacularModel()
					|| feature == P.getVernacularModel_Preferences();
		});
		getSite().registerContextMenu(menu.hook(viewer), viewer);
		int operations = DND.DROP_COPY | DND.DROP_MOVE | DND.DROP_LINK;
		Transfer[] transfers = { LocalTransfer.getInstance() };
		viewer.addDragSupport(operations, transfers, new ViewerDragAdapter(viewer));
		viewer.addDropSupport(operations, transfers, new EditingDomainViewerDropAdapter(getEditingDomain(), viewer) {
			@Override
			public void dragEnter(DropTargetEvent event) {
				// Reading the file again makes a new domain.
				domain = getEditingDomain();
				super.dragEnter(event);
			}
		});
	}

	private void createForm(Composite parent) {
		form = new ObjectFormPane(parent) {
			@Override
			protected String getNothingShown() {
				return "Select a class, a feature or a setting to see it here.";
			}

			@Override
			protected void commandDone() {
				formActions.update();
			}
		};
		IActionBars bars = getEditorSite().getActionBars();
		formActions = new PartActions(bars, form.getControl());
		// In the form's text, Cut, Copy, Paste and Delete are about the text, not about what the tree has selected.
		form.getControl().addListener(SWT.Activate, event -> {
			for (ActionFactory action : List.of(ActionFactory.CUT, ActionFactory.COPY, ActionFactory.PASTE,
					ActionFactory.DELETE)) {
				bars.setGlobalActionHandler(action.getId(), null);
			}
			formActions.setDocument(getDocument());
		});
		viewer.getControl().addListener(SWT.Activate, event -> menu.setGlobalActionHandlers(bars));
		menu.setGlobalActionHandlers(bars);
	}

	/** Shows the file as it is now: read, or why it couldn't be, and what to know about it. */
	private void showStatus() {
		if (pages == null || pages.isDisposed()) {
			return;
		}
		StackLayout stack = (StackLayout) pages.getLayout();
		if (open.getFailure() != null) {
			failureText.setText(open.getFile().getName() + " can't be read, so it can't be edited here.\n\n"
					+ open.getFailure() + "\n\nIt opens here as soon as it can be read.");
			failure.layout(true, true);
		}
		stack.topControl = open.getFailure() != null ? failure : content;
		String text = open.getNotice();
		notice.setText(text == null ? "" : text);
		((org.eclipse.swt.layout.GridData) notice.getLayoutData()).exclude = text == null;
		notice.setVisible(text != null);
		showTree();
		pages.layout(true, true);
	}

	private void showTree() {
		Application application = open.getApplication();
		EObject root = application != null ? application : open.getModel();
		if (viewer.getInput() == root) {
			return;
		}
		List<URI> expanded = uris(viewer.getExpandedElements());
		List<URI> selected = uris(viewer.getStructuredSelection().toArray());
		menu.setEditingDomain(getEditingDomain());
		viewer.getControl().setRedraw(false);
		try {
			if (viewer.getContentProvider() != null) {
				viewer.setInput(null);
			}
			viewer.setContentProvider(new TabContentProvider(getDocument().getEditingDomain().getAdapterFactory(), tab(root),
					this::treeParent));
			viewer.setInput(root);
			viewer.setExpandedElements(objects(expanded).toArray());
			viewer.setSelection(new StructuredSelection(objects(selected)), true);
		} finally {
			viewer.getControl().setRedraw(true);
		}
		showInForm(viewer.getSelection());
	}

	/** One tree of everything: the model's parts, its other packages, then what the file has beside them. */
	private static Tab tab(EObject root) {
		return new Tab("Model", root instanceof Application || root == null
				? List.of(D.getDomainPackage_Types(), D.getApplication_Packages(), D.getDomainPackage_Unresolved(),
						D.getDomainPackage_Preferences())
				: List.<EReference>copyOf(root.eClass().getEAllContainments()));
	}

	/** Objects by where they are, which finds them again once the file has been read again. */
	private static List<URI> uris(Object[] elements) {
		List<URI> uris = new ArrayList<>();
		for (Object element : elements) {
			if (element instanceof EObject object) {
				uris.add(EcoreUtil.getURI(object));
			}
		}
		return uris;
	}

	private List<EObject> objects(List<URI> uris) {
		List<EObject> objects = new ArrayList<>();
		for (URI uri : uris) {
			EObject object = object(uri);
			if (object != null) {
				objects.add(object);
			}
		}
		return objects;
	}

	private EObject object(URI uri) {
		try {
			return getEditingDomain().getResourceSet().getEObject(uri, false);
		} catch (RuntimeException e) {
			// There is no such place in the file any more.
			return null;
		}
	}

	/** An entry is below what it is about. */
	private Object treeParent(Object element, Object standard) {
		Application application = open.getApplication();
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

	private void showInForm(ISelection selection) {
		EObject selected = selection instanceof IStructuredSelection structured
				&& structured.getFirstElement() instanceof EObject object ? object : null;
		if (selected != null || !getDocument().isOpen()) {
			form.show(getDocument(), selected);
		}
	}

	/** An entry's label is its context, since what it is about is above it. */
	private final class Labels extends AdapterFactoryLabelProvider.StyledLabelProvider {

		Labels(AdapterFactory adapterFactory, TreeViewer viewer) {
			super(adapterFactory, viewer);
		}

		@Override
		public StyledString getStyledText(Object element) {
			Application application = open.getApplication();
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

	/** The open file. */
	ModelFileDocument getFile() {
		return open;
	}

	/** The file's document, shared with every other editor and view of the file. */
	public ModelDocument getDocument() {
		return open.getDocument();
	}

	/** The application the file is about, or {@code null} if its model isn't in the workspace. */
	public Application getApplication() {
		return open.getApplication();
	}

	/** Why the file couldn't be read, or {@code null}. */
	public String getFailure() {
		return open.getFailure();
	}

	/** What the editor says above the tree, or {@code null}. */
	public String getNotice() {
		return open.getNotice();
	}

	/** The form beside the tree. */
	public ObjectFormPane getForm() {
		return form;
	}

	@Override
	public TreeViewer getViewer() {
		return viewer;
	}

	@Override
	public EditingDomain getEditingDomain() {
		return getDocument().getEditingDomain();
	}

	@Override
	public void selectReveal(ISelection selection) {
		viewer.setSelection(selection, true);
	}

	/** Selects the setting a problem is about. */
	@Override
	public void gotoMarker(IMarker marker) {
		String uri = marker.getAttribute(EValidator.URI_ATTRIBUTE, null);
		EObject object = uri == null ? null : object(URI.createURI(uri));
		if (object != null) {
			selectReveal(new StructuredSelection(object));
		}
	}

	@Override
	public <T> T getAdapter(Class<T> type) {
		if (open == null) {
			return super.getAdapter(type);
		}
		if (type == ModelDocument.class) {
			return type.cast(getDocument());
		}
		if (type == IPropertySheetPage.class) {
			return type.cast(new DocumentPropertySheetPage(getDocument()));
		}
		if (type == Interaction.class) {
			return type.cast(getDocument().getInteraction());
		}
		EditorValidation validation = getDocument().getValidation();
		T adapter = validation == null ? null : validation.getAdapter(type);
		return adapter != null ? adapter : super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		if (open.getFailure() != null) {
			failure.setFocus();
		} else {
			viewer.getControl().setFocus();
		}
	}

	@Override
	public void dispose() {
		if (open != null) {
			getSite().getPage().removePartListener(partListener);
			getSite().getPage().removePostSelectionListener(selectionListener);
			if (form != null) {
				form.dispose();
				formActions.dispose();
			}
			open.removeListener(fileListener);
			getDocument().removeListener(documentListener);
			open.closeUnlessShown(this);
		}
		super.dispose();
	}

	// --- saving: the document's state, shared with every part showing it

	@Override
	public boolean isDirty() {
		return open != null && getDocument().isDirty();
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
		Diagnostic diagnostic = getDocument().save();
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			if (diagnostic.getSeverity() != Diagnostic.CANCEL) {
				ErrorDialog.openError(getSite().getShell(), "Save Failed", null, BasicDiagnostic.toIStatus(diagnostic));
			}
			if (monitor != null) {
				monitor.setCanceled(true);
			}
		}
	}

	@Override
	public void doSaveAs() {
		// Not offered: copy the file in the Project Explorer.
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	@Override
	public Saveable[] getSaveables() {
		return new Saveable[] { new DocumentSaveable(getDocument()) };
	}

	@Override
	public Saveable[] getActiveSaveables() {
		return getSaveables();
	}
}
