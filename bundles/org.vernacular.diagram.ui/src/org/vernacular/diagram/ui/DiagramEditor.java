/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.diagram.ui;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.gef.DefaultEditDomain;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.editparts.ScalableFreeformRootEditPart;
import org.eclipse.gef.ui.parts.ScrollingGraphicalViewer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.ISaveablesSource;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.Saveable;
import org.eclipse.ui.part.EditorPart;
import org.osgi.framework.FrameworkUtil;
import org.vernacular.app.DocumentListener;
import org.vernacular.app.ModelDocument;
import org.vernacular.app.ui.DocumentSaveable;
import org.vernacular.edit.diagram.DiagramContent;
import org.vernacular.edit.diagram.DiagramDefinition;
import org.vernacular.edit.diagram.DiagramLayout;

/**
 * One diagram of one object, as an editor tab beside the document's navigator
 * and tables. It shows the diagram's nodes and edges with the document's
 * labels, icons, decorators and tooltips, and follows every change: commands,
 * undo and redo, and other users' commits to a shared model. Top-level nodes
 * are placed by the diagram's layout, and can be moved by hand; where they were
 * moved is kept per user in a {@linkplain DiagramPositions layout file}, outside
 * the model. Arrange All, on the diagram's context menu, places them again.
 */
public class DiagramEditor extends EditorPart implements IEditingDomainProvider, ISaveablesSource {

	/** The editor's id. */
	public static final String ID = "org.vernacular.diagram.ui.diagramEditor";

	private ModelDocument document;
	private EObject root;
	private DiagramDefinition diagram;
	private DiagramModel model;
	private DiagramPositions positions;
	private ScrollingGraphicalViewer viewer;
	private AdapterFactoryLabelProvider labels;
	private boolean refreshPending;
	private boolean closing;

	private final ILabelProviderListener labelListener = event -> scheduleRefresh();
	private final CommandStackListener commandStackListener = event -> scheduleRefresh();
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
			scheduleRefresh();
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
		positions = DiagramPositions.load(DiagramPositions.location(document, getStateFolder()));
		model = new DiagramModel(diagram, root, document.getLabelAdapterFactory());
		labels = new AdapterFactoryLabelProvider(document.getLabelAdapterFactory());
		labels.addListener(labelListener);
		viewer = new ScrollingGraphicalViewer();
		viewer.createControl(parent);
		viewer.setRootEditPart(new ScalableFreeformRootEditPart());
		viewer.setEditPartFactory(new DiagramParts(this::moved));
		new DefaultEditDomain(this).addViewer(viewer);
		viewer.setContents(model);
		place(false);
		MenuManager menu = new MenuManager();
		menu.add(new Action("Arrange &All") {
			@Override
			public void run() {
				arrangeAll();
			}
		});
		viewer.setContextMenu(menu);
		document.addListener(documentListener);
		document.getEditingDomain().getCommandStack().addCommandStackListener(commandStackListener);
	}

	private void scheduleRefresh() {
		if (refreshPending || viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed()) {
			return;
		}
		refreshPending = true;
		viewer.getControl().getDisplay().asyncExec(() -> {
			refreshPending = false;
			refresh();
		});
	}

	/** Shows the diagram as the model is now; changes refresh it by themselves. */
	public void refresh() {
		if (viewer == null || viewer.getControl().isDisposed()) {
			return;
		}
		if (root.eResource() == null) {
			close(); // the object shown was removed
			return;
		}
		setPartName(getEditorInput().getName());
		model.recompute();
		DiagramParts.refreshAll(viewer.getContents());
		place(false);
	}

	/** Forgets every position moved by hand, and lays the diagram out again. */
	public void arrangeAll() {
		positions.clear(diagram, root);
		positions.save();
		place(true);
	}

	// Places top-level nodes: those moved by hand where they were moved, and the rest by the layout.
	private void place(boolean again) {
		List<DiagramContent.Node> nodes = model.topLevel();
		model.locations.keySet().retainAll(nodes.stream().map(DiagramContent.Node::object).toList());
		if (again) {
			model.locations.clear();
		}
		Map<EObject, Point> moved = new HashMap<>();
		boolean missing = false;
		for (DiagramContent.Node node : nodes) {
			Point point = positions.get(diagram, root, node.object());
			if (point != null) {
				moved.put(node.object(), point);
			} else if (!model.locations.containsKey(node.object())) {
				missing = true;
			}
		}
		model.locations.putAll(moved);
		if (missing) {
			DiagramLayouter<EObject> layouter = new DiagramLayouter<>();
			for (DiagramContent.Node node : nodes) {
				layouter.node(node.object(), size(node));
			}
			for (DiagramContent.Edge edge : model.content.edges()) {
				layouter.link(topLevel(edge.source()), topLevel(edge.target()));
			}
			Map<EObject, Point> arranged = layouter.arrange(diagram.layout());
			arranged.forEach(model.locations::putIfAbsent);
		}
		for (EditPart part : viewer.getContents().getChildren()) {
			part.refresh();
		}
	}

	private Dimension size(DiagramContent.Node node) {
		Object part = viewer.getEditPartRegistry().get(node);
		return part instanceof GraphicalEditPart graphical ? graphical.getFigure().getPreferredSize()
				: new Dimension(100, 40);
	}

	private EObject topLevel(EObject object) {
		DiagramContent.Node node = model.content.node(object);
		while (node != null && node.parent() != null) {
			node = model.content.node(node.parent());
		}
		return node == null ? object : node.object();
	}

	private void moved(DiagramContent.Node node, Point location) {
		model.locations.put(node.object(), location);
		positions.put(diagram, root, node.object(), location);
		positions.save();
		Object part = viewer.getEditPartRegistry().get(node);
		if (part instanceof EditPart editPart) {
			editPart.refresh();
		}
	}

	/** The viewer, once the editor's controls exist. */
	public GraphicalViewer getViewer() {
		return viewer;
	}

	/** Where the user moved nodes by hand. */
	public DiagramPositions getPositions() {
		return positions;
	}

	public DiagramDefinition getDiagram() {
		return diagram;
	}

	public EObject getRoot() {
		return root;
	}

	public ModelDocument getDocument() {
		return document;
	}

	/** Where a top-level node of an object is now, or null if it isn't shown. */
	public Point getLocation(EObject object) {
		Point point = model == null ? null : model.locations.get(object);
		return point == null ? null : point.getCopy();
	}

	/** The figure showing an object, or null if the diagram doesn't show it. */
	public NodeFigure getFigure(EObject object) {
		DiagramContent.Node node = model == null ? null : model.content.node(object);
		Object part = node == null ? null : viewer.getEditPartRegistry().get(node);
		return part instanceof GraphicalEditPart graphical ? (NodeFigure) graphical.getFigure() : null;
	}

	/** What the diagram shows now. */
	public DiagramContent getContent() {
		return model.content;
	}

	/** Lays out a node at a place, as moving it by hand does. */
	public void move(EObject object, Point location) {
		DiagramContent.Node node = model.content.node(object);
		if (node == null || node.parent() != null) {
			throw new IllegalArgumentException("Not a top-level node of the diagram: " + object);
		}
		moved(node, location);
	}

	private void close() {
		Control control = viewer == null ? null : viewer.getControl();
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
		if (type == GraphicalViewer.class && viewer != null) {
			return type.cast(viewer);
		}
		return super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void dispose() {
		if (viewer != null) {
			document.removeListener(documentListener);
			document.getEditingDomain().getCommandStack().removeCommandStackListener(commandStackListener);
			labels.removeListener(labelListener);
			labels.dispose();
			model.dispose();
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
				ErrorDialog.openError(getSite().getShell(), "Save Failed", null, BasicDiagnostic.toIStatus(diagnostic));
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
