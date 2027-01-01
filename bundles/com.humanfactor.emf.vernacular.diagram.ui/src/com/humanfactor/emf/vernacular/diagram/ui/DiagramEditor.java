/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.gef.DefaultEditDomain;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.editparts.ScalableFreeformRootEditPart;
import org.eclipse.gef.editparts.ZoomManager;
import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.ISaveablesSource;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.Saveable;
import org.eclipse.ui.part.EditorPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import org.osgi.framework.FrameworkUtil;

import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentBars;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.DocumentSaveable;
import com.humanfactor.emf.vernacular.diagram.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;

/**
 * One diagram of one object, as an editor tab beside the document's navigator
 * and tables. It shows the diagram's nodes and edges with the document's
 * labels, icons, decorators and tooltips, and follows every change: commands,
 * undo and redo, and other users' commits to a shared model. Top-level nodes
 * are placed by the diagram's layout, and can be moved by hand; where they were
 * moved is kept per user in a {@linkplain DiagramPositions layout file}, outside
 * the model. Arrange All, on the diagram's context menu, places them again.
 * <p>
 * The diagram edits the model as the navigator does. Its palette creates the
 * objects of its nodes, through the new-object wizard where a class has one,
 * and connects nodes with its edges' references. A line's ends can be moved to
 * other nodes, a node's name is edited in place (F2, or a click on a selected
 * node), and the context menu, Delete, Undo and Redo are the navigator's, on
 * the document's command stack. The selection is the model's objects, so the
 * Properties, Form and other views follow it.
 */
public class DiagramEditor extends EditorPart implements IEditingDomainProvider, ISaveablesSource {

	/** The editor's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.diagram.ui.diagramEditor";

	private ModelDocument document;
	private EObject root;
	private DiagramDefinition diagram;
	private DiagramPane pane;
	private boolean closing;
	private Interaction interaction;

	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void closing(ModelDocument closed) {
			close();
		}

		@Override
		public void opened(ModelDocument opened) {
			close();
		}

		@Override
		public void dirtyChanged(ModelDocument changed, boolean dirty) {
			firePropertyChange(PROP_DIRTY);
		}

		@Override
		public void changedByOthers(ModelDocument changed) {
			pane.scheduleRefresh();
		}
	};

	/** Opens a diagram of an object, or shows the editor already open on it. */
	public static DiagramEditor open(IWorkbenchPage page, ModelDocument document, EObject root,
			DiagramDefinition diagram) throws PartInitException {
		return (DiagramEditor) page.openEditor(new DiagramEditorInput(document, root, diagram), ID);
	}

	/**
	 * Where layout files of documents that aren't files are kept; by default this
	 * bundle's state folder.
	 */
	protected Path getStateFolder() {
		return Path.of(Platform.getStateLocation(FrameworkUtil.getBundle(DiagramEditor.class)).toOSString());
	}

	@Override
	public void init(IEditorSite site, IEditorInput input) throws PartInitException {
		if (!(input instanceof DiagramEditorInput diagramInput)) {
			throw new PartInitException("Not a diagram: " + input);
		}
		document = diagramInput.getDocument();
		root = diagramInput.getRoot();
		diagram = diagramInput.getDiagram();
		setSite(site);
		setInput(input);
		setPartName(input.getName());
	}

	@Override
	public void createPartControl(Composite parent) {
		DocumentBars bars = new DocumentBars(parent, getSite().getPage());
		bars.setDocument(document);
		pane = new DiagramPane(bars.getBody(), new DefaultEditDomain(this), getEditingDomain(), document.getLabelAdapterFactory(),
				root, diagram, DiagramPositions.load(DiagramPositions.location(document, getStateFolder()))) {
			@Override
			protected Diagrams getDiagrams() {
				return document.getDiagrams();
			}

			@Override
			protected Initialization getInitialization() {
				return DiagramEditor.this.getInitialization();
			}

			@Override
			protected Interaction getInteraction() {
				return interaction();
			}

			@Override
			protected void configureMenu(EditorContextMenu menu) {
				DiagramEditor.this.configureMenu(menu);
			}

			@Override
			protected void rootRemoved() {
				close();
			}

			@Override
			protected void refreshed() {
				setPartName(getEditorInput().getName());
			}
		};
		getSite().registerContextMenu(pane.getMenuManager(), pane.getSelectionProvider());
		pane.setStatus(text -> getEditorSite().getActionBars().getStatusLineManager().setMessage(text));
		pane.setGlobalActionHandlers(getEditorSite().getActionBars());
		getSite().setSelectionProvider(pane.getSelectionProvider());
		document.addListener(documentListener);
	}

	/** Adds the application's menu contributions to the diagram's context menu. */
	protected void configureMenu(EditorContextMenu menu) {
	}

	/** How new objects are initialized; by default as annotations say, as in the navigator. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/** The object actions on the context menu; by default the document's. */
	protected Interaction getInteraction() {
		return document.getInteraction();
	}

	private Interaction interaction() {
		if (interaction == null) {
			interaction = getInteraction();
		}
		return interaction;
	}

	/** The diagram and its palette, once the editor's controls exist. */
	public DiagramPane getPane() {
		return pane;
	}

	/** @see DiagramPane#createNode(EObject, NodeDefinition, Point) */
	public EObject createNode(EObject owner, NodeDefinition definition, Point location) {
		return pane.createNode(owner, definition, location);
	}

	/** @see DiagramPane#setNewObjectForm(Predicate) */
	public void setNewObjectForm(Predicate<InitializationForm> fill) {
		pane.setNewObjectForm(fill);
	}

	/** @see DiagramPane#directEdit(EObject) */
	public boolean directEdit(EObject object) {
		return pane.directEdit(object);
	}

	/** @see DiagramPane#getPalette() */
	public PaletteRoot getPalette() {
		return pane.getPalette();
	}

	/** The context menu, once the editor's controls exist. */
	public EditorContextMenu getMenu() {
		return pane.getMenu();
	}

	/** The zoom, where 1 is actual size. */
	public double getZoom() {
		return pane.getZoom();
	}

	public void setZoom(double zoom) {
		pane.setZoom(zoom);
	}

	/** Removes lines from the model, as one command on the document's stack. */
	public void removeLines(List<DiagramContent.Edge> edges) {
		pane.removeLines(edges);
	}

	/** The selected lines. */
	public List<DiagramContent.Edge> selectedEdges() {
		return pane.selectedEdges();
	}

	/** Selects lines in the diagram. */
	public void selectEdges(List<DiagramContent.Edge> edges) {
		pane.selectEdges(edges);
	}

	/** Shows the diagram as the model is now; changes refresh it by themselves. */
	public void refresh() {
		pane.refresh();
	}

	/** Forgets every position moved by hand, and lays the diagram out again. */
	public void arrangeAll() {
		pane.arrangeAll();
	}

	/** The viewer, once the editor's controls exist. */
	public GraphicalViewer getViewer() {
		return pane == null ? null : pane.getViewer();
	}

	/** Where the user moved nodes by hand. */
	public DiagramPositions getPositions() {
		return pane.getPositions();
	}

	public DiagramDefinition getDiagram() {
		return pane == null ? diagram : pane.getDiagram();
	}

	public EObject getRoot() {
		return root;
	}

	public ModelDocument getDocument() {
		return document;
	}

	/** Where a top-level node of an object is now, or null if it isn't shown. */
	public Point getLocation(EObject object) {
		return pane == null ? null : pane.getLocation(object);
	}

	/** The figure showing an object, or null if the diagram doesn't show it. */
	public NodeFigure getFigure(EObject object) {
		return pane == null ? null : pane.getFigure(object);
	}

	/** What the diagram shows now. */
	public DiagramContent getContent() {
		return pane.getContent();
	}

	/** Lays out a node at a place, as moving it by hand does. */
	public void move(EObject object, Point location) {
		pane.move(object, location);
	}

	private void close() {
		Control control = pane == null ? null : pane.getControl();
		if (!closing && control != null && !control.isDisposed()) {
			closing = true;
			control.getDisplay().asyncExec(() -> getSite().getPage().closeEditor(this, false));
		}
	}

	@Override
	public EditingDomain getEditingDomain() {
		return document.getEditingDomain();
	}

	@Override
	public <T> T getAdapter(Class<T> type) {
		if (type == ModelDocument.class && document != null) {
			return type.cast(document);
		}
		if (type == GraphicalViewer.class && pane != null) {
			return type.cast(pane.getViewer());
		}
		if (type == IPropertySheetPage.class && document != null) {
			return type.cast(createPropertySheetPage());
		}
		if (type == Interaction.class && document != null) {
			return type.cast(interaction());
		}
		if (type == ZoomManager.class && pane != null) {
			return type.cast(((ScalableFreeformRootEditPart) pane.getViewer().getRootEditPart()).getZoomManager());
		}
		return super.getAdapter(type);
	}

	/** The Properties view's page for this part: by default a {@link DocumentPropertySheetPage}. */
	protected IPropertySheetPage createPropertySheetPage() {
		return new DocumentPropertySheetPage(document);
	}

	@Override
	public void setFocus() {
		pane.getViewer().getControl().setFocus();
	}

	@Override
	public void dispose() {
		if (pane != null) {
			document.removeListener(documentListener);
		}
		super.dispose();
	}

	// --- saving: the document's state, shared with every part showing it

	@Override
	public boolean isDirty() {
		return document.isDirty();
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
		Diagnostic diagnostic = document.save();
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			if (diagnostic.getSeverity() != Diagnostic.CANCEL) {
				ErrorDialog.openError(getSite().getShell(), Messages.DiagramEditor_saveFailed, null,
						BasicDiagnostic.toIStatus(diagnostic));
			}
			if (monitor != null) {
				monitor.setCanceled(true);
			}
		}
	}

	@Override
	public void doSaveAs() {
		// Save As belongs to the application's File menu.
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	@Override
	public Saveable[] getSaveables() {
		return document.isOpen() ? new Saveable[] { new DocumentSaveable(document) } : new Saveable[0];
	}

	@Override
	public Saveable[] getActiveSaveables() {
		return getSaveables();
	}
}
