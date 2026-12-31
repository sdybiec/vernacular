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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.eclipse.core.runtime.ListenerList;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.gef.EditDomain;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.KeyHandler;
import org.eclipse.gef.KeyStroke;
import org.eclipse.gef.MouseWheelHandler;
import org.eclipse.gef.MouseWheelZoomHandler;
import org.eclipse.gef.editparts.ScalableFreeformRootEditPart;
import org.eclipse.gef.editparts.ZoomManager;
import org.eclipse.gef.palette.PaletteEntry;
import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.gef.palette.ToolEntry;
import org.eclipse.gef.requests.CreationFactory;
import org.eclipse.gef.tools.CreationTool;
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
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.actions.ActionFactory;

import com.humanfactor.emf.vernacular.diagram.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.edit.ui.InitializingCreateChildAction;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider;

/**
 * One diagram of one object with its palette, for an editor such as
 * {@link DiagramEditor} or a view to show. It shows the diagram's nodes and
 * edges with a model's labels, icons, decorators and tooltips, and follows
 * every command, undo and redo in the editing domain, label changes, and the
 * model's files. The palette, the lines' ends, a node's name and the context
 * menu edit the model, on the domain's command stack. Its control disposes of
 * it.
 */
public class DiagramPane {

	private final EditingDomain domain;
	private final CommandStack stack;
	private final AdapterFactory labelFactory;
	private final EObject root;
	private DiagramDefinition diagram;
	private final DiagramModel model;
	private final DiagramPositions positions;
	private final SashForm control;
	private final ScrollingGraphicalViewer viewer;
	private final AdapterFactoryLabelProvider labels;
	private final PaletteRoot palette;
	private volatile boolean refreshPending;
	private EditorContextMenu contextMenu;
	private MenuManager menuManager;
	private IAction zoomIn;
	private IAction zoomOut;
	private Predicate<InitializationForm> newObjectForm;
	private final ObjectSelection selection = new ObjectSelection();
	private final Action removeLines = new Action(Messages.DiagramPane_removeLine) {
		@Override
		public void run() {
			removeLines(selectedEdges());
		}
	};
	private final Action rename = new Action(Messages.DiagramPane_rename) {
		@Override
		public void run() {
			List<EObject> objects = selection.objects();
			if (objects.size() == 1) {
				directEdit(objects.get(0));
			}
		}
	};

	private final Action moveNode = new Action(Messages.DiagramPane_moveNode) {
		@Override
		public void run() {
			List<EObject> objects = selection.objects();
			if (objects.size() == 1 && getLocation(objects.get(0)) != null) {
				placing = new DiagramTools.PlaceTool(DiagramPane.this, objects.get(0));
				viewer.getEditDomain().setActiveTool(placing);
			}
		}
	};
	private final Action moveStart = moveEnd(Messages.DiagramPane_moveStart, true);
	private final Action moveEnd = moveEnd(Messages.DiagramPane_moveEnd, false);
	private DiagramTools.PlaceTool placing;
	private Consumer<String> status = text -> {
	};

	private Action moveEnd(String text, boolean start) {
		return new Action(text) {
			@Override
			public void run() {
				List<DiagramContent.Edge> edges = selectedEdges();
				if (edges.size() == 1) {
					viewer.getEditDomain().setActiveTool(new DiagramTools.LineEndTool(DiagramPane.this, edges.get(0), start));
				}
			}
		};
	}

	private final ILabelProviderListener labelListener = event -> scheduleRefresh();
	private final CommandStackListener commandStackListener = event -> scheduleRefresh();

	/**
	 * Shows a diagram.
	 *
	 * @param editDomain   GEF's domain for the diagram and its palette
	 * @param domain       where changes to the model run
	 * @param labelFactory gives the labels, icons and tooltips
	 * @param root         the object the diagram is of, in a resource
	 * @param positions    where nodes were moved by hand
	 */
	public DiagramPane(Composite parent, EditDomain editDomain, EditingDomain domain, AdapterFactory labelFactory,
			EObject root, DiagramDefinition diagram, DiagramPositions positions) {
		this.domain = domain;
		this.stack = domain.getCommandStack();
		this.labelFactory = labelFactory;
		this.root = root;
		this.diagram = diagram;
		this.positions = positions;
		model = new DiagramModel(diagram, root, labelFactory);
		labels = new ModelItemLabelProvider(labelFactory);
		// Label changes alone, such as another user taking a lock, refresh the diagram too.
		labels.setFireLabelUpdateNotifications(true);
		labels.addListener(labelListener);
		control = new SashForm(parent, SWT.HORIZONTAL);
		PaletteViewer paletteViewer = new PaletteViewer();
		paletteViewer.setColorProvider(new PaletteColors());
		paletteViewer.createControl(control);
		ControlNames.set(paletteViewer.getControl(), Messages.DiagramPane_palette);
		viewer = new ScrollingGraphicalViewer();
		viewer.createControl(control);
		control.setWeights(1, 5);
		ScalableFreeformRootEditPart rootPart = new ScalableFreeformRootEditPart();
		viewer.setRootEditPart(rootPart);
		viewer.setEditPartFactory(new DiagramParts(this));
		viewer.setProperty(MouseWheelHandler.KeyGenerator.getKey(SWT.MOD1), MouseWheelZoomHandler.SINGLETON);
		editDomain.addViewer(viewer);
		palette = DiagramPalette.create(this, diagram, labelFactory);
		editDomain.setPaletteRoot(palette);
		editDomain.setPaletteViewer(paletteViewer);
		viewer.setContents(model);
		place(false);
		createContextMenu(rootPart.getZoomManager());
		KeyHandler keys = new KeyHandler();
		keys.put(KeyStroke.getPressed(SWT.F2, 0), rename);
		viewer.setKeyHandler(new GraphicalViewerKeyHandler(viewer).setParent(keys));
		viewer.addSelectionChangedListener(selection);
		FilesFollower.follow(control, () -> root.eClass().getEPackage(), this::filesChanged);
		stack.addCommandStackListener(commandStackListener);
		ModelColors.follow(control, this::themeChanged);
		control.addDisposeListener(event -> dispose());
	}

	/** The palette's parts take their colors when they are made, so they are made again, with the same tool in use. */
	private void themeChanged() {
		PaletteViewer paletteViewer = getPaletteViewer();
		ToolEntry tool = paletteViewer.getActiveTool();
		paletteViewer.setColorProvider(new PaletteColors());
		paletteViewer.setContents(palette);
		paletteViewer.setActiveTool(null);
		paletteViewer.setActiveTool(tool);
		refresh();
	}

	private void dispose() {
		stack.removeCommandStackListener(commandStackListener);
		labels.removeListener(labelListener);
		labels.dispose();
		contextMenu.dispose();
		model.dispose();
	}

	/** The control holding the palette and the diagram. */
	public Composite getControl() {
		return control;
	}

	/** The domain changes to the model run in. */
	public EditingDomain getEditingDomain() {
		return domain;
	}

	/** The diagrams the model has now, asked for after its files change; by default from annotations and files. */
	protected Diagrams getDiagrams() {
		return Diagrams.fromAnnotations();
	}

	/** How new objects are initialized; by default as annotations say, as in the navigator. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/** The object actions on the context menu; by default from annotations and files. */
	protected Interaction getInteraction() {
		return Interaction.fromAnnotations();
	}

	/** Adds the application's menu contributions to the diagram's context menu. */
	protected void configureMenu(EditorContextMenu menu) {
	}

	/** Called instead of a refresh once the object the diagram is of has been removed from the model. */
	protected void rootRemoved() {
	}

	/** Called after each refresh. */
	protected void refreshed() {
	}

	private void createContextMenu(ZoomManager zoom) {
		contextMenu = new EditorContextMenu(domain, getInitialization());
		contextMenu.setInteraction(getInteraction());
		contextMenu.setEmptySelectionTarget(() -> root);
		configureMenu(contextMenu);
		selection.addSelectionChangedListener(contextMenu);
		MenuManager manager = new MenuManager("#PopUp");
		manager.setRemoveAllWhenShown(true);
		manager.addMenuListener(contextMenu);
		Action arrange = new Action(Messages.DiagramPane_arrangeAll) {
			@Override
			public void run() {
				arrangeAll();
			}
		};
		zoomIn = new ZoomInAction(zoom);
		zoomOut = new ZoomOutAction(zoom);
		manager.addMenuListener(menu -> {
			List<DiagramContent.Edge> edges = selectedEdges();
			removeLines.setEnabled(!edges.isEmpty() && removeLinesCommand(edges).canExecute());
			if (!edges.isEmpty() && selection.objects().isEmpty()) {
				menu.appendToGroup(EditorContextMenu.GROUP_DELETE, removeLines);
				boolean movable = edges.size() == 1 && edges.get(0).definition().canConnect() && removeLines.isEnabled();
				moveStart.setEnabled(movable);
				moveEnd.setEnabled(movable);
				menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, moveStart);
				menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, moveEnd);
			}
			rename.setEnabled(selection.objects().size() == 1
					&& DiagramCommands.nameAttribute(getEditingDomain(), selection.objects().get(0)) != null);
			menu.appendToGroup(EditorContextMenu.GROUP_DELETE, rename);
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, new Separator());
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, getMoveNodeAction());
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, arrange);
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, zoomIn);
			menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, zoomOut);
			menu.add(new Separator(IWorkbenchActionConstants.MB_ADDITIONS));
		});
		viewer.setContextMenu(manager);
		menuManager = manager;
		contextMenu.setSelection(selection.getSelection());
	}

	/**
	 * Move Node…, for the selected node as it is now: moves it with the arrow keys
	 * until Enter, or to where a click says, instead of dragging it. It is on the
	 * context menu.
	 */
	public IAction getMoveNodeAction() {
		moveNode.setEnabled(selection.objects().size() == 1 && getLocation(selection.objects().get(0)) != null);
		return moveNode;
	}

	/** Sets where to show what the tool in use asks the user to do next, such as a status line; {@code null} text for nothing. */
	public void setStatus(Consumer<String> show) {
		status = Objects.requireNonNull(show);
	}

	void say(String text) {
		if (!control.isDisposed()) {
			status.accept(text);
		}
	}

	/** An object's label, as its node shows it. */
	String text(EObject object) {
		return model.text(object);
	}

	/** Creates an object as Enter does with a palette tool: placed by the layout, selected, and with the focus. */
	void createAndShow(EObject owner, NodeDefinition definition) {
		EObject child = createNode(owner, definition, null);
		if (child != null) {
			refresh();
			selection.setSelection(new StructuredSelection(child));
			viewer.getControl().setFocus();
		}
	}

	/** Makes the diagram's edit and zoom actions handle the workbench's global ones. */
	public void setGlobalActionHandlers(IActionBars bars) {
		contextMenu.setGlobalActionHandlers(bars);
		bars.setGlobalActionHandler(ActionFactory.DELETE.getId(), new DeleteAction(contextMenu.getDeleteAction()));
		bars.setGlobalActionHandler(GEFActionConstants.ZOOM_IN, zoomIn);
		bars.setGlobalActionHandler(GEFActionConstants.ZOOM_OUT, zoomOut);
		bars.updateActionBars();
	}

	/** The context menu's manager, for a part to register with its site. */
	public MenuManager getMenuManager() {
		return menuManager;
	}

	/** The selection as the model's objects: those of the selected nodes. */
	public ISelectionProvider getSelectionProvider() {
		return selection;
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
				ControlNames.set(text, Messages.DiagramPane_name);
				text.selectAll();
			}
		}
	}

	/** The palette: selection tools, then a tool per node that can be created and per edge that can connect. */
	public PaletteRoot getPalette() {
		return palette;
	}

	/** The control showing the palette. */
	public PaletteViewer getPaletteViewer() {
		return viewer.getEditDomain().getPaletteViewer();
	}

	/**
	 * What a tool of the palette creates or connects: a node or edge of the
	 * {@linkplain #getDiagram diagram}, or {@code null} for other tools.
	 */
	public static Object getDefinition(ToolEntry tool) {
		return tool != null && tool.getToolProperty(CreationTool.PROPERTY_CREATION_FACTORY) instanceof CreationFactory factory
				? factory.getNewObject()
				: null;
	}

	/** The context menu. */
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
			stack.execute(command);
		}
	}

	private org.eclipse.emf.common.command.Command removeLinesCommand(List<DiagramContent.Edge> edges) {
		CompoundCommand compound = new CompoundCommand(edges.size() == 1 ? Messages.DiagramPane_removeLine2
				: Messages.DiagramPane_removeLines);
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

	/** Shows the diagram as the model is, once the changes being made are over. */
	public void scheduleRefresh() {
		if (refreshPending || control.isDisposed()) {
			return;
		}
		refreshPending = true;
		control.getDisplay().asyncExec(() -> {
			refreshPending = false;
			refresh();
		});
	}

	/** Shows the diagram as the model is now; changes refresh it by themselves. */
	public void refresh() {
		// A refresh waits its turn, and the diagram may have closed by then: its viewer has no control any more.
		if (viewer.getControl() == null || viewer.getControl().isDisposed()) {
			return;
		}
		if (root.eResource() == null) {
			rootRemoved();
			return;
		}
		model.recompute();
		DiagramParts.refreshAll(viewer.getContents());
		place(false);
		refreshed();
	}

	/**
	 * Shows the diagram as the model's files declare it now, laid out again if
	 * its layout changed. If they no longer declare it, it stays as it was.
	 */
	private void filesChanged() {
		DiagramDefinition now = getDiagrams().getDiagrams(root.eClass()).stream()
				.filter(other -> other.name().equals(diagram.name())).findFirst().orElse(null);
		if (now != null && now != diagram) {
			boolean arranged = now.layout() == diagram.layout();
			diagram = now;
			model.setDiagram(now);
			if (!arranged) {
				model.locations.clear();
			}
			// Select stays the same: GEF goes back to it when the tool in use is gone, and can't leave one that isn't shown.
			List<PaletteEntry> tools = new ArrayList<>(DiagramPalette.create(this, now, labelFactory).getChildren());
			tools.set(0, palette.getChildren().get(0));
			palette.setChildren(tools);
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
			if (placing != null && placing.getObject() == node.object() && model.locations.containsKey(node.object())) {
				continue; // it is on its way elsewhere
			}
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

	/** Shows a top-level node elsewhere, without keeping it there. */
	void show(EObject object, Point location) {
		DiagramContent.Node node = model.content.node(object);
		if (node != null && !control.isDisposed() && viewer.getEditPartRegistry().get(node) instanceof GraphicalEditPart part) {
			model.locations.put(object, location);
			part.refresh();
			viewer.reveal(part);
		}
	}

	/** Move Node… is over. */
	void placed() {
		placing = null;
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

	/** The viewer. */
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

	/** Where a top-level node of an object is now, or null if it isn't shown. */
	public Point getLocation(EObject object) {
		Point point = model.locations.get(object);
		return point == null ? null : point.getCopy();
	}

	/** The figure showing an object, or null if the diagram doesn't show it. */
	public NodeFigure getFigure(EObject object) {
		DiagramContent.Node node = model.content.node(object);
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
}
