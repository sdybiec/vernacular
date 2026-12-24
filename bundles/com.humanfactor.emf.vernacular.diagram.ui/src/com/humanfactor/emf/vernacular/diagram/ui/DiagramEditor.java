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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.eclipse.core.runtime.ListenerList;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.gef.DefaultEditDomain;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.KeyHandler;
import org.eclipse.gef.KeyStroke;
import org.eclipse.gef.MouseWheelHandler;
import org.eclipse.gef.MouseWheelZoomHandler;
import org.eclipse.gef.editparts.ScalableFreeformRootEditPart;
import org.eclipse.gef.editparts.ZoomManager;
import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.gef.tools.DirectEditManager;
import org.eclipse.gef.ui.actions.GEFActionConstants;
import org.eclipse.gef.ui.actions.ZoomInAction;
import org.eclipse.gef.ui.actions.ZoomOutAction;
import org.eclipse.gef.ui.palette.PaletteViewer;
import org.eclipse.gef.ui.parts.GraphicalViewerKeyHandler;
import org.eclipse.gef.ui.parts.ScrollingGraphicalViewer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.ISaveablesSource;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.Saveable;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.part.EditorPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import org.osgi.framework.FrameworkUtil;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.DocumentSaveable;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramLayout;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.InitializingCreateChildAction;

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
	private DiagramModel model;
	private DiagramPositions positions;
	private ScrollingGraphicalViewer viewer;
	private AdapterFactoryLabelProvider labels;
	private volatile boolean refreshPending;
	private boolean closing;
	private PaletteRoot palette;
	private EditorContextMenu contextMenu;
	private Interaction interaction;
	private Predicate<InitializationForm> newObjectForm;
	private final ObjectSelection selection = new ObjectSelection();
	private final Action removeLines = new Action("Remove &Line") {
		@Override
		public void run() {
			removeLines(selectedEdges());
		}
	};
	private final Action rename = new Action("Re&name") {
		@Override
		public void run() {
			List<EObject> objects = selection.objects();
			if (objects.size() == 1) {
				directEdit(objects.get(0));
			}
		}
	};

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
		// Label changes alone, such as another user taking a lock, refresh the diagram too.
		labels.setFireLabelUpdateNotifications(true);
		labels.addListener(labelListener);
		SashForm sash = new SashForm(parent, SWT.HORIZONTAL);
		PaletteViewer paletteViewer = new PaletteViewer();
		paletteViewer.createControl(sash);
		viewer = new ScrollingGraphicalViewer();
		viewer.createControl(sash);
		sash.setWeights(1, 5);
		ScalableFreeformRootEditPart rootPart = new ScalableFreeformRootEditPart();
		viewer.setRootEditPart(rootPart);
		viewer.setEditPartFactory(new DiagramParts(this));
		viewer.setProperty(MouseWheelHandler.KeyGenerator.getKey(SWT.MOD1), MouseWheelZoomHandler.SINGLETON);
		DefaultEditDomain editDomain = new DefaultEditDomain(this);
		editDomain.addViewer(viewer);
		palette = DiagramPalette.create(diagram, document.getLabelAdapterFactory());
		editDomain.setPaletteRoot(palette);
		editDomain.setPaletteViewer(paletteViewer);
		viewer.setContents(model);
		place(false);
		createContextMenu(rootPart.getZoomManager());
		KeyHandler keys = new KeyHandler();
		keys.put(KeyStroke.getPressed(SWT.F2, 0), rename);
		viewer.setKeyHandler(new GraphicalViewerKeyHandler(viewer).setParent(keys));
		viewer.addSelectionChangedListener(selection);
		getSite().setSelectionProvider(selection);
		FilesFollower.follow(viewer.getControl(), () -> root.eClass().getEPackage(), this::filesChanged);
		document.addListener(documentListener);
		document.getEditingDomain().getCommandStack().addCommandStackListener(commandStackListener);
	}

	private void createContextMenu(ZoomManager zoom) {
		contextMenu = new EditorContextMenu(getEditingDomain(), getInitialization());
		contextMenu.setInteraction(interaction());
		contextMenu.setEmptySelectionTarget(() -> root);
		configureMenu(contextMenu);
		selection.addSelectionChangedListener(contextMenu);
		MenuManager manager = new MenuManager("#PopUp");
		manager.setRemoveAllWhenShown(true);
		manager.addMenuListener(contextMenu);
		Action arrange = new Action("Arrange &All") {
			@Override
			public void run() {
				arrangeAll();
			}
		};
		IAction zoomIn = new ZoomInAction(zoom);
		IAction zoomOut = new ZoomOutAction(zoom);
		manager.addMenuListener(menu -> {
			List<DiagramContent.Edge> edges = selectedEdges();
			removeLines.setEnabled(!edges.isEmpty() && removeLinesCommand(edges).canExecute());
			if (!edges.isEmpty() && selection.objects().isEmpty()) {
				menu.appendToGroup(EditorContextMenu.GROUP_DELETE, removeLines);
			}
			rename.setEnabled(selection.objects().size() == 1
					&& DiagramCommands.nameAttribute(getEditingDomain(), selection.objects().get(0)) != null);
			menu.appendToGroup(EditorContextMenu.GROUP_DELETE, rename);
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, new Separator());
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, arrange);
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, zoomIn);
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, zoomOut);
			menu.add(new Separator(IWorkbenchActionConstants.MB_ADDITIONS));
		});
		viewer.setContextMenu(manager);
		getSite().registerContextMenu(manager, selection);
		IActionBars bars = getEditorSite().getActionBars();
		contextMenu.setGlobalActionHandlers(bars);
		IAction delete = new DeleteAction(contextMenu.getDeleteAction());
		bars.setGlobalActionHandler(ActionFactory.DELETE.getId(), delete);
		bars.setGlobalActionHandler(GEFActionConstants.ZOOM_IN, zoomIn);
		bars.setGlobalActionHandler(GEFActionConstants.ZOOM_OUT, zoomOut);
		bars.updateActionBars();
		contextMenu.setSelection(selection.getSelection());
	}

	/** Deletes the selected objects as the navigator does, or, when only lines are selected, the lines. */
	private final class DeleteAction extends Action implements ISelectionChangedListener {
		private final IAction objects;

		DeleteAction(IAction objects) {
			super(objects.getText(), objects.getImageDescriptor());
			this.objects = objects;
			setActionDefinitionId(objects.getActionDefinitionId());
			selection.addSelectionChangedListener(this);
			selectionChanged(null);
		}

		@Override
		public void selectionChanged(SelectionChangedEvent event) {
			List<DiagramContent.Edge> edges = selectedEdges();
			setEnabled(selection.objects().isEmpty() ? !edges.isEmpty() && removeLinesCommand(edges).canExecute()
					: objects.isEnabled());
		}

		@Override
		public void run() {
			if (selection.objects().isEmpty()) {
				removeLines(selectedEdges());
			} else {
				objects.run();
			}
		}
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

	/**
	 * Creates an object of a node in an owner, as the palette does: through the
	 * new-object wizard where the class has one, as one command on the document's
	 * stack. A new top-level node is placed at a location, when one is given.
	 *
	 * @return the new object, or {@code null} if it wasn't created (the wizard was
	 *         cancelled, or the owner can't hold it)
	 */
	public EObject createNode(EObject owner, NodeDefinition definition, Point location) {
		EReference reference = definition.creationReference();
		if (reference == null || !reference.getEContainingClass().isInstance(owner)) {
			return null;
		}
		EObject child = EcoreUtil.create(definition.objectClass());
		CommandParameter parameter = new CommandParameter(null, reference, child);
		InitializingCreateChildAction action = new InitializingCreateChildAction(getEditingDomain(),
				new StructuredSelection(owner), parameter, getInitialization()) {
			@Override
			protected boolean initialize(InitializationForm form) {
				return newObjectForm != null ? newObjectForm.test(form) : super.initialize(form);
			}
		};
		if (!action.isEnabled()) {
			return null;
		}
		action.run();
		if (child.eResource() == null) {
			return null;
		}
		if (location != null && owner == root && diagram.nodes().contains(definition)) {
			model.recompute();
			if (model.content.node(child) != null) {
				move(child, location);
			}
		}
		return child;
	}

	/**
	 * Fills new objects' forms instead of the wizard: for tests, and applications
	 * that ask for new objects' values their own way. The function returns whether
	 * to create the object; {@code null} brings the wizard back.
	 */
	public void setNewObjectForm(Predicate<InitializationForm> fill) {
		newObjectForm = fill;
	}

	/**
	 * Edits a node's name in place: the first attribute of its label template.
	 *
	 * @return whether editing started; not when the object has no node, or no
	 *         name to edit
	 */
	public boolean directEdit(EObject object) {
		DiagramContent.Node node = model.content.node(object);
		Object part = node == null ? null : viewer.getEditPartRegistry().get(node);
		if (!(part instanceof GraphicalEditPart graphical)
				|| DiagramCommands.nameAttribute(getEditingDomain(), object) == null) {
			return false;
		}
		viewer.reveal(graphical);
		new RenameManager(graphical, DiagramCommands.nameText(getEditingDomain(), object)).show();
		return true;
	}

	/** Edits a node's name in a text field over its label; Enter commits it as one command. */
	private static final class RenameManager extends DirectEditManager {
		private final String initial;

		RenameManager(GraphicalEditPart part, String initial) {
			super(part, TextCellEditor.class, cellEditor -> {
				NodeFigure figure = (NodeFigure) part.getFigure();
				org.eclipse.draw2d.geometry.Rectangle bounds = figure.getLabel().getBounds().getCopy();
				figure.getLabel().translateToAbsolute(bounds);
				cellEditor.getControl().setBounds(bounds.x, bounds.y, Math.max(bounds.width + 20, 80),
						Math.max(bounds.height, 16) + 4);
			});
			this.initial = initial;
		}

		@Override
		protected void initCellEditor() {
			getCellEditor().setValue(initial);
			if (getCellEditor().getControl() instanceof Text text) {
				text.selectAll();
			}
		}
	}

	/** The palette: selection tools, then a tool per node that can be created and per edge that can connect. */
	public PaletteRoot getPalette() {
		return palette;
	}

	/** The context menu, once the editor's controls exist. */
	public EditorContextMenu getMenu() {
		return contextMenu;
	}

	/** The zoom, where 1 is actual size. */
	public double getZoom() {
		return ((ScalableFreeformRootEditPart) viewer.getRootEditPart()).getZoomManager().getZoom();
	}

	public void setZoom(double zoom) {
		((ScalableFreeformRootEditPart) viewer.getRootEditPart()).getZoomManager().setZoom(zoom);
	}

	/** Removes lines from the model, as one command on the document's stack. */
	public void removeLines(List<DiagramContent.Edge> edges) {
		org.eclipse.emf.common.command.Command command = removeLinesCommand(edges);
		if (command.canExecute()) {
			getEditingDomain().getCommandStack().execute(command);
		}
	}

	private org.eclipse.emf.common.command.Command removeLinesCommand(List<DiagramContent.Edge> edges) {
		CompoundCommand compound = new CompoundCommand(edges.size() == 1 ? "Remove Line" : "Remove Lines");
		for (DiagramContent.Edge edge : edges) {
			compound.append(DiagramCommands.disconnect(getEditingDomain(), edge));
		}
		return compound.isEmpty() ? org.eclipse.emf.common.command.UnexecutableCommand.INSTANCE : compound;
	}

	/** The selected lines. */
	public List<DiagramContent.Edge> selectedEdges() {
		List<DiagramContent.Edge> edges = new ArrayList<>();
		if (viewer == null) {
			return edges;
		}
		for (Object part : viewer.getSelectedEditParts()) {
			if (((EditPart) part).getModel() instanceof DiagramContent.Edge edge) {
				edges.add(edge);
			}
		}
		return edges;
	}

	/** Selects lines in the diagram. */
	public void selectEdges(List<DiagramContent.Edge> edges) {
		List<EditPart> parts = new ArrayList<>();
		for (DiagramContent.Edge edge : edges) {
			if (viewer.getEditPartRegistry().get(edge) instanceof EditPart part) {
				parts.add(part);
			}
		}
		viewer.setSelection(new StructuredSelection(parts));
	}

	/**
	 * The diagram's selection as the model's objects: the selected nodes'
	 * objects. Selecting objects selects their nodes, and selecting the root
	 * selects the diagram itself, which is no object: the context menu's New
	 * Child then adds to the root, as on an empty navigator.
	 */
	private final class ObjectSelection implements ISelectionProvider, ISelectionChangedListener {
		private final ListenerList<ISelectionChangedListener> listeners = new ListenerList<>();

		List<EObject> objects() {
			List<EObject> objects = new ArrayList<>();
			if (viewer == null) {
				return objects;
			}
			for (Object part : viewer.getSelectedEditParts()) {
				Object shown = ((EditPart) part).getModel();
				if (shown instanceof DiagramContent.Node node) {
					objects.add(node.object());
				}
			}
			return objects;
		}

		@Override
		public ISelection getSelection() {
			return new StructuredSelection(objects());
		}

		@Override
		public void setSelection(ISelection newSelection) {
			List<EditPart> parts = new ArrayList<>();
			if (newSelection instanceof IStructuredSelection structured) {
				for (Object object : structured) {
					DiagramContent.Node node = object instanceof EObject eObject ? model.content.node(eObject) : null;
					if (node != null && viewer.getEditPartRegistry().get(node) instanceof EditPart part) {
						parts.add(part);
					} else if (object == root) {
						parts.add(viewer.getContents());
					}
				}
			}
			viewer.setSelection(new StructuredSelection(parts));
			if (!parts.isEmpty()) {
				viewer.reveal(parts.get(parts.size() - 1));
			}
		}

		@Override
		public void addSelectionChangedListener(ISelectionChangedListener listener) {
			listeners.add(listener);
		}

		@Override
		public void removeSelectionChangedListener(ISelectionChangedListener listener) {
			listeners.remove(listener);
		}

		@Override
		public void selectionChanged(SelectionChangedEvent event) {
			SelectionChangedEvent converted = new SelectionChangedEvent(this, getSelection());
			for (ISelectionChangedListener listener : listeners) {
				listener.selectionChanged(converted);
			}
		}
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
		// A refresh waits its turn, and the editor may have closed by then: its viewer has no control any more.
		if (viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed()) {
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

	/**
	 * Shows the diagram as the model's files declare it now, laid out again if
	 * its layout changed. If they no longer declare it, it stays as it was.
	 */
	private void filesChanged() {
		DiagramDefinition now = document.getDiagrams().getDiagrams(root.eClass()).stream()
				.filter(other -> other.name().equals(diagram.name())).findFirst().orElse(null);
		if (now != null && now != diagram) {
			boolean arranged = now.layout() == diagram.layout();
			diagram = now;
			model.setDiagram(now);
			if (!arranged) {
				model.locations.clear();
			}
			palette.setChildren(new ArrayList<>(DiagramPalette.create(now, document.getLabelAdapterFactory()).getChildren()));
		}
		refresh();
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

	void moved(DiagramContent.Node node, Point location) {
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
		if (type == IPropertySheetPage.class && document != null) {
			return type.cast(createPropertySheetPage());
		}
		if (type == Interaction.class && document != null) {
			return type.cast(interaction());
		}
		if (type == ZoomManager.class && viewer != null) {
			return type.cast(((ScalableFreeformRootEditPart) viewer.getRootEditPart()).getZoomManager());
		}
		return super.getAdapter(type);
	}

	/** The Properties view's page for this part: by default a {@link DocumentPropertySheetPage}. */
	protected IPropertySheetPage createPropertySheetPage() {
		return new DocumentPropertySheetPage(document);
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
