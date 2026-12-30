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

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.core.runtime.ILog;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.IdentityCommand;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.gef.EditDomain;
import org.eclipse.gef.EditPart;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;

import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramPane;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramPositions;
import com.humanfactor.emf.vernacular.edit.diagram.ConditionalStyle;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularPackage.Literals;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign.Choice;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign.EdgeChoice;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign.NodeChoice;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;

/**
 * The diagrams of the application whose model file was edited last, each drawn
 * as the application draws it, beside an outline of what is on it and could be.
 * A figure stands for the node or edge that declares it: selecting one selects
 * that, with every figure it declares, and its settings show beside the diagram.
 * What the user changes are commands in the file. Where figures are moved to
 * isn't one: that is each user's own.
 */
public class DiagramDesignerView extends ModelFileView {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.diagrams";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to arrange its application's diagrams.";

	/** Shown while the application has no diagram. */
	public static final String NO_DIAGRAM = "The application has no diagram yet. New Diagram... makes one, of a class that contains others.";

	/** What the outline has what could be added under. */
	public static final String NOT_SHOWN = "Not Shown";

	private static final String NO_SETTINGS = "Select a figure to see its settings.";
	private static final String NOT_WRITTEN = "This is declared in the model's annotations. Customize writes the diagram to the file as it is, which then comes first.";

	private Combo names;
	private SashForm parts;
	private TreeViewer outline;
	private Composite area;
	private Label notDrawn;
	private Label settingsNote;
	private Button customize;
	private ObjectFormPane settings;

	private final List<EditAction> actions = new ArrayList<>();
	/** The actions of the diagram's own menu that change the file. */
	private List<EditAction> figureMenu;
	private Action arrangeAll;
	/** Makes a diagram, which can be done while there is none. */
	private EditAction create;
	private ApplicationPreview preview;
	private final DiagramPositions positions = DiagramPositions.unsaved();
	private List<FileProblem> problems = List.of();
	private List<DiagramDesign> designs = List.of();
	private DiagramDesign design;
	private DiagramPane pane;
	/** The diagram's settings, or one of its parts. */
	private EObject selected;
	/** Where that is in the diagram, to find it in another version of the diagram. */
	private String place = "";
	/** What is selected among what could be added, or {@code null}. */
	private Choice choice;
	private boolean updating;
	private String failure;

	/** Something to do with what is selected. */
	private final class EditAction extends Action {

		private final Supplier<Command> command;
		private final Function<EditAction, Command> ask;

		EditAction(String text, String tooltip, Supplier<Command> command) {
			this(text, tooltip, command, action -> command.get());
		}

		/** @param ask what to run, after a question, if that is more than {@code command} */
		EditAction(String text, String tooltip, Supplier<Command> command, Function<EditAction, Command> ask) {
			super(text);
			setToolTipText(tooltip);
			this.command = command;
			this.ask = ask;
			actions.add(this);
		}

		void update() {
			Command can = design == null && this != create ? UnexecutableCommand.INSTANCE : command.get();
			setEnabled(can.canExecute());
			can.dispose();
		}

		@Override
		public void run() {
			change(ask.apply(this));
		}
	}

	@Override
	Control createContent(Composite parent, IActionBars bars) {
		Composite content = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(content);
		Composite choices = new Composite(content, SWT.NONE);
		names = new Combo(choices, SWT.READ_ONLY | SWT.DROP_DOWN);
		ControlNames.set(names, "Diagram");
		names.setToolTipText("The diagram that shows, after the class whose objects can be opened as it");
		names.addListener(SWT.Selection, e -> show(designs.get(names.getSelectionIndex())));
		GridLayoutFactory.swtDefaults().margins(5, 2).applyTo(choices);
		parts = new SashForm(content, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(parts);
		createOutline(parts, bars);
		area = new Composite(parts, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		notDrawn = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).indent(6, 4).hint(100, SWT.DEFAULT).applyTo(notDrawn);
		show(notDrawn, false);
		createSettings(parts);
		parts.setWeights(3, 7, 4);
		return content;
	}

	private void createOutline(Composite parent, IActionBars bars) {
		Composite side = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(side);
		outline = new TreeViewer(side, SWT.BORDER | SWT.H_SCROLL | SWT.V_SCROLL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(outline.getControl());
		ControlNames.set(outline.getControl(), "Outline");
		outline.setContentProvider(new Outline());
		outline.setLabelProvider(new OutlineLabels());
		outline.setAutoExpandLevel(TreeViewer.ALL_LEVELS);
		outline.addSelectionChangedListener(event -> {
			if (updating) {
				return;
			}
			Object chosen = event.getStructuredSelection().getFirstElement();
			if (chosen instanceof EObject part) {
				selectPart(part, true);
			} else {
				choice = chosen instanceof Choice could ? could : null;
				updateActions();
			}
		});
		outline.addDoubleClickListener(event -> {
			if (choice != null) {
				run("Add");
			}
		});
		EditAction add = new EditAction("Add", "Show it on the diagram",
				() -> choice == null ? UnexecutableCommand.INSTANCE : design.place(choice, selected));
		EditAction up = new EditAction("Move Up", "Move it before the one before it: the first node that reaches an object shows it",
				() -> design.shift(placed(), true));
		EditAction down = new EditAction("Move Down", "Move it after the one after it: the last style whose condition holds wins",
				() -> design.shift(placed(), false));
		EditAction style = new EditAction("New Style...", "Have the figures look different while a condition holds",
				() -> design.newStyle(placed(), "true"), action -> newStyle());
		EditAction delete = new EditAction("Delete", "Take it off the diagram, with the lines that need it",
				() -> design.delete(placed()));
		EditAction toolIcon = new EditAction("Tool Icon...", "Design the icon of its tool in the palette",
				() -> design.hasTool(placed()) ? IdentityCommand.INSTANCE : UnexecutableCommand.INSTANCE,
				action -> designToolIcon());
		EditAction hideTool = new EditAction("Hide Tool", "Take its tool off the palette",
				() -> design.showTool(placed(), false));
		EditAction showTool = new EditAction("Show Tool", "Put its tool on the palette again",
				() -> design.showTool(placed(), true));
		create = new EditAction("New Diagram...", "Make a diagram of a class: what it contains, and the lines between",
				() -> getPossibleOwners().isEmpty() ? UnexecutableCommand.INSTANCE : IdentityCommand.INSTANCE,
				action -> newDiagram());
		EditAction deleteDiagram = new EditAction("Delete Diagram", "Remove the whole diagram from the file",
				() -> design.deleteDiagram());
		Action arrange = action("Arrange All", "Lay the diagram out again", () -> {
			if (pane != null) {
				pane.arrangeAll();
			}
		});

		Composite buttons = new Composite(side, SWT.NONE);
		for (IAction action : List.of(add, up, down)) {
			Button button = new Button(buttons, SWT.PUSH);
			button.setText(action.getText());
			button.setToolTipText(action.getToolTipText());
			button.addListener(SWT.Selection, e -> action.run());
			action.addPropertyChangeListener(event -> {
				if (IAction.ENABLED.equals(event.getProperty()) && !button.isDisposed()) {
					button.setEnabled(action.isEnabled());
				}
			});
		}
		GridLayoutFactory.swtDefaults().margins(5, 3).numColumns(3).applyTo(buttons);

		MenuManager menu = new MenuManager();
		addTo(menu, List.of(add, style), List.of(toolIcon, hideTool, showTool), List.of(up, down, delete),
				List.of(create, deleteDiagram));
		outline.getControl().setMenu(menu.createContextMenu(outline.getControl()));
		outline.getControl().addListener(SWT.KeyDown, event -> deleteOn(event.keyCode, event.stateMask));
		for (IAction action : List.of(create, style, delete, arrange)) {
			bars.getToolBarManager().add(action);
		}
		addTo(bars.getMenuManager(), List.of(create, deleteDiagram), List.of(style, delete, arrange),
				List.of(toolIcon, hideTool, showTool));
		bars.getMenuManager().add(new Separator());
		bars.getMenuManager().add(action("Open Document...", "Show one of the application's documents, read-only", () -> {
			URI chosen = PreviewView.chooseDocument(getSite().getShell());
			if (chosen != null) {
				showDocument(chosen);
			}
		}));
		bars.getMenuManager().add(action("Made-up Objects", "Show objects made up from the model", () -> {
			if (preview != null && design != null) {
				failure = null;
				clearPane();
				preview.showSample(preview.getRootClasses().get(0));
				draw();
				updateNote();
			}
		}));
		figureMenu = List.of(style, toolIcon, hideTool, showTool, up, down, delete);
		arrangeAll = arrange;
	}

	@SafeVarargs
	private static void addTo(IMenuManager menu, List<? extends IAction>... groups) {
		for (List<? extends IAction> group : groups) {
			menu.add(new Separator());
			group.forEach(menu::add);
		}
	}

	private void deleteOn(int keyCode, int stateMask) {
		if (keyCode == SWT.DEL && stateMask == 0) {
			run("Delete");
		}
	}

	private void createSettings(Composite parent) {
		Composite side = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(side);
		settingsNote = new Label(side, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).indent(6, 4).hint(100, SWT.DEFAULT).applyTo(settingsNote);
		customize = new Button(side, SWT.PUSH);
		customize.setText("Customize");
		GridDataFactory.swtDefaults().indent(6, 0).applyTo(customize);
		customize.addListener(SWT.Selection, e -> change(design.customize(selected)));
		settings = new ObjectFormPane(side) {
			@Override
			protected String getNothingShown() {
				return "";
			}
		};
		GridDataFactory.fillDefaults().grab(true, true).applyTo(settings.getControl());
	}

	// --- the outline

	private final class Outline implements ITreeContentProvider {

		@Override
		public Object[] getElements(Object input) {
			return design.getChoices().isEmpty() ? new Object[] { design.getDiagram() }
					: new Object[] { design.getDiagram(), NOT_SHOWN };
		}

		@Override
		public Object[] getChildren(Object parent) {
			List<Object> children = new ArrayList<>();
			if (parent == NOT_SHOWN) {
				children.addAll(design.getChoices());
			} else if (parent instanceof DiagramSettings diagram) {
				children.addAll(diagram.getNodes());
				children.addAll(diagram.getEdges());
			} else if (parent instanceof NodeSettings node) {
				children.addAll(node.getStyles());
				children.addAll(node.getNodes());
			} else if (parent instanceof EdgeSettings edge) {
				children.addAll(edge.getStyles());
			}
			return children.toArray();
		}

		@Override
		public Object getParent(Object element) {
			return element instanceof Choice ? NOT_SHOWN
					: element instanceof EObject part && !(part instanceof DiagramSettings) ? part.eContainer() : null;
		}

		@Override
		public boolean hasChildren(Object element) {
			return getChildren(element).length > 0;
		}
	}

	private final class OutlineLabels extends ColumnLabelProvider {

		@Override
		public String getText(Object element) {
			return element instanceof EObject part ? name(part) + (hasMistake(part) ? " (mistake)" : "") : switch (element) {
			case NodeChoice node when node.parent() != null -> node.path() + ", in " + name(node.parent());
			case NodeChoice node -> node.path();
			case EdgeChoice edge -> edge.source().getName() + "." + edge.reference().getName();
			default -> String.valueOf(element);
			};
		}

		@Override
		public Color getForeground(Object element) {
			return element == NOT_SHOWN
					? ModelColors.get(ModelColors.QUALIFIER)
					: null;
		}
	}

	private static String name(EObject part) {
		return switch (part) {
		case DiagramSettings diagram -> or(diagram.getName(), "(no name)");
		case NodeSettings node -> or(node.getPath(), "(no path)")
				+ (node.getType() == null || node.getType().isBlank() ? "" : " as " + node.getType());
		case EdgeSettings edge -> or(edge.getSource(), "(no class)") + "." + or(edge.getReference(), "(no reference)");
		case StyleSettings style -> "when " + or(style.getCondition(), "(no condition)");
		default -> part.toString();
		};
	}

	private static String or(String text, String otherwise) {
		return text == null || text.isBlank() ? otherwise : text;
	}

	private boolean hasMistake(EObject part) {
		return mistakes().stream().anyMatch(each -> preview.getOriginal(each.object()) == part);
	}

	/** What is wrong with the diagram, which keeps the application from showing it. */
	private List<FileProblem> mistakes() {
		return problems.stream().filter(each -> each.isError() && each.object() != null
				&& preview.getOriginal(each.object()) instanceof EObject original && design.has(original)).toList();
	}

	// --- what shows

	@Override
	void show(Application application) {
		if (application == null) {
			clear();
			return;
		}
		if (preview == null || preview.getDescribed() != application.getDescribed()) {
			URI document = preview == null ? null : preview.getDocument();
			clearPane();
			disposePreview();
			preview = new ApplicationPreview(application.getDescribed());
			problems = preview.apply(application);
			if (document != null) {
				showDocument(document);
			}
		} else {
			problems = preview.apply(application);
		}
		designs = DiagramDesign.of(application);
		String[] shown = designs.stream().map(each -> each.getOwner().getName() + ": " + or(each.getName(), "(no name)"))
				.toArray(String[]::new);
		if (!List.of(shown).equals(List.of(names.getItems()))) {
			names.setItems(shown);
			names.getParent().getParent().layout(true, true);
		}
		DiagramDesign before = design;
		// A diagram just made has what is selected; otherwise it is the one that was shown.
		design = before == null && selected == null ? null : designs.stream().filter(each -> selected != null && each.has(selected))
				.findFirst().or(() -> designs.stream().filter(each -> before != null && each.getDiagram() == before.getDiagram()).findFirst())
				.or(() -> designs.stream().filter(each -> before != null && isSame(each, before)).findFirst()).orElse(null);
		if (design == null) {
			design = designs.isEmpty() ? null : designs.get(0);
			selected = null;
			place = "";
		}
		names.getParent().setVisible(design != null);
		parts.setVisible(design != null);
		if (design == null) {
			clearPane();
			clearOutline();
			choice = null;
			showSettings();
			updateActions();
			return;
		}
		showDesign();
	}

	private static boolean isSame(DiagramDesign one, DiagramDesign other) {
		return one.getName().equals(other.getName()) && one.getOwner().getName().equals(other.getOwner().getName())
				&& one.getOwner().getEPackage().getNsURI().equals(other.getOwner().getEPackage().getNsURI());
	}

	/** Shows one of the {@linkplain #getDesigns() diagrams}. */
	public void show(DiagramDesign newDesign) {
		if (newDesign != design) {
			design = newDesign;
			selected = null;
			place = "";
			choice = null;
			clearPane();
			showDesign();
			updateNote();
		}
	}

	private void showDesign() {
		names.select(designs.indexOf(design));
		if (choice != null && !design.getChoices().contains(choice)) {
			choice = null;
		}
		EObject part = selected != null && design.has(selected) ? selected : find(place);
		selected = part;
		draw();
		updating = true;
		try {
			outline.setInput(design);
		} finally {
			updating = false;
		}
		selectPart(part, false);
	}

	private EObject find(String path) {
		EObject found = null;
		if (!path.isEmpty()) {
			try {
				found = EcoreUtil.getEObject(design.getDiagram(), path);
			} catch (RuntimeException e) {
				// The diagram has no such part now.
			}
		}
		return found == null ? design.getDiagram() : found;
	}

	/** Draws the diagram of an object, or says why it can't be. */
	private void draw() {
		String why = null;
		DiagramDefinition definition = mistakes().stream().anyMatch(each -> !isAboutTool(each)) ? null
				: Diagrams.fromAnnotations().getDiagram(preview.getCopy(design.getOwner()), design.getName());
		if (definition == null) {
			why = "The application can't show this diagram: "
					+ mistakes().stream().map(FileProblem::message).findFirst().orElse("it has a mistake.");
		}
		EObject root = definition == null ? null : rootOf(definition);
		if (definition != null && root == null) {
			why = "There is no " + design.getOwner().getName() + " to show the diagram of.";
		}
		notDrawn.setText(why == null ? "" : why);
		show(notDrawn, why != null);
		if (why != null) {
			clearPane();
		} else if (pane == null || pane.getRoot() != root || !pane.getDiagram().name().equals(definition.name())) {
			clearPane();
			open(root, definition);
		}
		area.layout(true, true);
	}

	/** Whether a problem only costs a tool its own name or icon. */
	private static boolean isAboutTool(FileProblem problem) {
		return problem.feature() != null && List.of("toolImage", "toolLabel").contains(problem.feature().getName());
	}

	private void open(EObject root, DiagramDefinition definition) {
		pane = new DiagramPane(area, new EditDomain(), preview.getEditingDomain(), preview.getLabelAdapterFactory(), root,
				definition, positions) {
			@Override
			public boolean directEdit(EObject object) {
				// A second click on a figure must not rename an object that was made up.
				return false;
			}

			@Override
			protected void rootRemoved() {
				draw();
			}

			@Override
			protected void refreshed() {
				if (pane == this) {
					selectFigures();
				}
			}
		};
		pane.getPaletteViewer().addPaletteListener((palette, tool) -> {
			Object made = DiagramPane.getDefinition(tool);
			EObject part = made == null || pane == null || design == null ? null
					: design.getPart(pane.getDiagram(), made);
			if (part != null && part != selected) {
				selectPart(part, true);
			}
		});
		pane.setStatus(text -> getViewSite().getActionBars().getStatusLineManager().setMessage(text));
		Control canvas = pane.getViewer().getControl();
		canvas.addListener(SWT.MouseUp, e -> readFiguresLater());
		canvas.addListener(SWT.KeyUp, e -> readFiguresLater());
		canvas.addListener(SWT.KeyDown, event -> deleteOn(event.keyCode, event.stateMask));
		MenuManager menu = new MenuManager();
		menu.setRemoveAllWhenShown(true);
		menu.addMenuListener(shown -> {
			readFigures();
			addTo(shown, figureMenu, List.of(pane.getMoveNodeAction(), arrangeAll));
		});
		pane.getViewer().setContextMenu(menu);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(pane.getControl());
	}

	/** An object to open the diagram on: one with something in it, if there is any. */
	private EObject rootOf(DiagramDefinition definition) {
		if (preview.getRoot() == null) {
			preview.showSample(preview.getRootClasses().get(0));
		}
		EObject found = rootIn(definition);
		if (found == null && preview.getDocument() == null) {
			EClass owner = definition.rootClass();
			if (!owner.isAbstract() && !owner.isInterface()) {
				preview.showSample(owner);
				return preview.getRoot();
			}
			for (EClass root : preview.getRootClasses()) {
				preview.showSample(root);
				found = rootIn(definition);
				if (found != null) {
					break;
				}
			}
		}
		return found;
	}

	private EObject rootIn(DiagramDefinition definition) {
		List<EObject> objects = new ArrayList<>(List.of(preview.getRoot()));
		preview.getRoot().eAllContents().forEachRemaining(objects::add);
		// A subclass can have another diagram of the same name.
		objects.removeIf(each -> !definition.rootClass().isInstance(each)
				|| Diagrams.fromAnnotations().getDiagram(each.eClass(), definition.name()).rootClass() != definition.rootClass());
		return objects.stream().filter(each -> !definition.content(each).nodes().isEmpty()).findFirst()
				.orElse(objects.isEmpty() ? null : objects.get(0));
	}

	/** Shows the diagram of one of the application's documents; if it can't be read, the view says why. */
	public void showDocument(URI uri) {
		if (preview == null) {
			return;
		}
		failure = null;
		try {
			preview.showDocument(uri);
			clearPane();
			if (design != null) {
				draw();
				selectFigures();
			}
		} catch (IOException e) {
			failure = PreviewView.failed(uri, e);
		}
		updateNote();
	}

	private void clear() {
		clearPane();
		clearOutline();
		disposePreview();
		problems = List.of();
		designs = List.of();
		design = null;
		selected = null;
		place = "";
		choice = null;
		failure = null;
		showSettings();
		updateActions();
	}

	private void clearOutline() {
		updating = true;
		try {
			outline.setInput(null);
		} finally {
			updating = false;
		}
	}

	private void clearPane() {
		if (pane != null) {
			Control control = pane.getControl();
			pane = null;
			control.dispose();
		}
	}

	private void disposePreview() {
		if (preview != null) {
			preview.dispose();
			preview = null;
		}
	}

	// --- what is selected

	/** Shows the diagram or a part of it as selected everywhere. */
	private void selectPart(EObject part, boolean tell) {
		selected = part;
		place = part == design.getDiagram() ? "" : EcoreUtil.getRelativeURIFragmentPath(design.getDiagram(), part);
		if (tell) {
			choice = null;
		}
		updating = true;
		try {
			outline.setSelection(new StructuredSelection(choice != null ? choice : part), true);
		} finally {
			updating = false;
		}
		selectFigures();
		showSettings();
		updateActions();
		select(design.isWritten() ? part : null, tell && design.isWritten());
	}

	/** Selects every figure that the part selected declares, or for a style those that it changes. */
	private void selectFigures() {
		if (pane == null || design == null) {
			return;
		}
		List<EditPart> figures = new ArrayList<>();
		DiagramContent content = pane.getContent();
		for (DiagramContent.Node node : content.nodes()) {
			if (isSelected(node.definition(), node.definition().styles(), node.object())) {
				addFigure(node, figures);
			}
		}
		for (DiagramContent.Edge edge : content.edges()) {
			if (isSelected(edge.definition(), edge.definition().styles(), edge.source())) {
				addFigure(edge, figures);
			}
		}
		pane.getViewer().setSelection(new StructuredSelection(figures));
	}

	private void addFigure(Object model, List<EditPart> figures) {
		if (pane.getViewer().getEditPartRegistry().get(model) instanceof EditPart part) {
			figures.add(part);
		}
	}

	private boolean isSelected(Object definition, List<ConditionalStyle> styles, EObject object) {
		EObject part = design.getPart(pane.getDiagram(), definition);
		if (!(selected instanceof StyleSettings style) || part == null || style.eContainer() != part) {
			return part != null && part == selected;
		}
		int index = (part instanceof NodeSettings node ? node.getStyles() : ((EdgeSettings) part).getStyles()).indexOf(style);
		return index < styles.size() && styles.get(index).condition().test(object);
	}

	private void readFiguresLater() {
		area.getDisplay().asyncExec(this::readFigures);
	}

	/** Selects what declares the figure that the user selected, or else the diagram. */
	private void readFigures() {
		if (pane == null || design == null || pane.getViewer().getControl() == null) {
			return;
		}
		EObject part = design.getDiagram();
		List<? extends EditPart> figures = pane.getViewer().getSelectedEditParts();
		if (!figures.isEmpty()) {
			Object shown = figures.get(figures.size() - 1).getModel();
			Object definition = shown instanceof DiagramContent.Node node ? node.definition()
					: shown instanceof DiagramContent.Edge edge ? edge.definition() : null;
			EObject found = definition == null ? null : design.getPart(pane.getDiagram(), definition);
			part = found == null ? part : found;
		}
		if (part != selected && !(selected instanceof StyleSettings && figures.size() > 1)) {
			selectPart(part, true);
		} else {
			selectFigures();
		}
	}

	private void showSettings() {
		boolean own = selected != null && design != null && design.isWritten();
		settings.show(own ? getFile().getDocument() : null, own ? selected : null);
		settingsNote.setText(own ? "" : design == null ? NO_SETTINGS : NOT_WRITTEN);
		show(settingsNote, !own);
		show(customize, design != null && !own);
		settingsNote.getParent().layout(true, true);
	}

	private static void show(Control control, boolean visible) {
		control.setVisible(visible);
		((GridData) control.getLayoutData()).exclude = !visible;
	}

	private void updateActions() {
		actions.forEach(EditAction::update);
	}

	/** The part selected in the outline; the diagram itself, which can't be moved or removed, for what isn't shown. */
	private EObject placed() {
		return choice == null ? selected : design.getDiagram();
	}

	/** Shows the diagram that what the user selected in the editor is in, or that its class has. */
	@Override
	void selectedElsewhere(EObject object) {
		if (preview == null || design == null) {
			return;
		}
		for (EObject at = object; at != null; at = at.eContainer()) {
			EObject part = at;
			DiagramDesign found = designs.stream().filter(each -> each.has(part)).findFirst().orElse(null);
			if (found != null) {
				show(found);
				choice = null;
				selectPart(part, false);
				return;
			}
		}
		DomainElement element = object instanceof DomainElement shown ? shown
				: ApplicationDesign.isEntry(object) ? ApplicationDesign.subjectOf(getApplication(), object) : null;
		if (element instanceof DomainClass && element.getElement() != design.getOwner()) {
			designs.stream().filter(each -> each.getOwner() == element.getElement()).findFirst().ifPresent(this::show);
		}
	}

	// --- changing it

	private Command newStyle() {
		EObject of = placed();
		EClass eClass = design.classOf(of);
		String condition = ExpressionDialog.compose(getSite().getShell(),
				eClass == null ? null : ExpressionComposer.ofStyle(getApplication(), eClass), "");
		return condition == null || !design.has(of) ? UnexecutableCommand.INSTANCE : design.newStyle(of, condition);
	}

	private List<EClass> getPossibleOwners() {
		return getApplication() == null ? List.of() : DiagramDesign.getPossibleOwners(getApplication());
	}

	private Command newDiagram() {
		List<EClass> owners = getPossibleOwners();
		boolean several = owners.stream().map(EClass::getEPackage).distinct().count() > 1;
		ElementListSelectionDialog dialog = new ElementListSelectionDialog(getSite().getShell(), new LabelProvider() {
			@Override
			public String getText(Object element) {
				EClass owner = (EClass) element;
				return owner.getName() + (several ? " (" + owner.getEPackage().getName() + ")" : "");
			}
		});
		dialog.setTitle("New Diagram");
		dialog.setMessage("Whose contents are to be shown? Any object of the class can then be opened as the diagram.");
		dialog.setElements(owners.toArray());
		dialog.setMultipleSelection(false);
		return dialog.open() == Window.OK && dialog.getFirstResult() instanceof EClass owner
				? DiagramDesign.newDiagram(getApplication(), owner)
				: UnexecutableCommand.INSTANCE;
	}

	/** Shows the icon of a tool in the icon designer, once it has a design. */
	private Command designToolIcon() {
		change(design.newToolIcon(placed()));
		EObject of = placed();
		area.getDisplay().asyncExec(() -> {
			try {
				if (!area.isDisposed() && getSite().getPage().showView(IconDesignerView.ID) instanceof IconDesignerView icons) {
					// It reads the file again once other events are done, and so later than this.
					area.getDisplay().asyncExec(() -> {
						if (icons.getViewSite().getPage().findView(IconDesignerView.ID) == icons) {
							icons.select(of, of instanceof NodeSettings ? Literals.NODE_SETTINGS__TOOL_ICON
									: Literals.EDGE_SETTINGS__TOOL_ICON);
						}
					});
				}
			} catch (PartInitException e) {
				ILog.of(DiagramDesignerView.class).log(e.getStatus());
			}
		});
		return null;
	}

	private void change(Command change) {
		if (change == null) {
			return;
		}
		execute(change);
		if (!change.getResult().isEmpty()) {
			// The diagram is shown again after the change, with this selected.
			selected = (EObject) change.getResult().iterator().next();
			choice = null;
		}
	}

	// --- what it says

	@Override
	String getNoFileNote() {
		return NO_FILE;
	}

	@Override
	String describe(Application application) {
		if (design == null) {
			return NO_DIAGRAM;
		}
		List<String> said = new ArrayList<>();
		if (failure != null) {
			said.add(failure);
		}
		said.add("Any " + design.getOwner().getName() + " can be opened as this diagram.");
		if (!design.isWritten()) {
			said.add("It is declared in the model's annotations. The first change writes it to the file.");
		}
		said.add("Every figure of a kind changes together. Where you move them isn't in the file: each user arranges their own.");
		return String.join(" ", said);
	}

	// --- for tests and other parts

	/** The application's diagrams. */
	public List<DiagramDesign> getDesigns() {
		return designs;
	}

	/** The diagram shown, or {@code null}. */
	public DiagramDesign getDesign() {
		return design;
	}

	/** The part selected, or the diagram's settings; {@code null} while there is no diagram. */
	public EObject getSelected() {
		return selected;
	}

	/** Selects the diagram's settings or one of its parts, as a click on a figure does. */
	public void selectPart(EObject part) {
		selectPart(part, true);
	}

	public TreeViewer getOutline() {
		return outline;
	}

	/** The diagram as drawn, or {@code null}. */
	public DiagramPane getPane() {
		return pane;
	}

	/** Why the diagram isn't drawn, or an empty text. */
	public String getWhyNotDrawn() {
		return notDrawn.getText();
	}

	/** The settings of the part selected. */
	public ObjectFormPane getSettings() {
		return settings;
	}

	/** Does what an action of the outline's menu does, such as {@code Move Up}, if it can be done. */
	public void run(String action) {
		actions.stream().filter(each -> each.getText().equals(action) && each.isEnabled()).findFirst()
				.ifPresent(EditAction::run);
	}

	@Override
	public void dispose() {
		super.dispose();
		if (area != null) {
			clearPane();
			settings.dispose();
			disposePreview();
		}
	}
}
