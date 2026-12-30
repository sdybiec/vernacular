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
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.jface.viewers.ViewerDropAdapter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.DropTargetAdapter;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IActionBars;

import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.edit.ui.table.TableColumns;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.TableDesign.Kind;
import com.humanfactor.emf.vernacular.workbench.TableDesign;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * Arranges the columns of a class's tables, or of its tree-table, in the model
 * file edited last: on the table as the application shows it, with a list of its
 * columns and of what has none, and the settings of the one selected. It shows
 * the class of what is selected in the editor. Each change is one command there.
 */
public class TableDesignerView extends ModelFileView {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.tables";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to arrange its application's tables.";

	/** What the outline has the features under that have no column. */
	public static final String NOT_SHOWN = "Not Shown";

	private static final String NO_SETTINGS = "Select a column to see its settings.";
	private static final String NOT_WRITTEN = "This isn't in the file yet. Customize writes the columns there as they are.";

	private Combo classes;
	private Button forTable;
	private Button forTree;
	private TreeViewer outline;
	private Composite tableArea;
	private TableCanvas canvas;
	private Label settingsNote;
	private Button customize;
	private ObjectFormPane settings;

	private final DesignDrag drag = new DesignDrag(() -> canvas.showInsertion(null, false));
	private final List<EditAction> actions = new ArrayList<>();
	private ApplicationPreview preview;
	private List<EClass> shownClasses = List.of();
	private EClass eClass;
	private Kind kind = Kind.TABLE;
	private TableDesign design;
	private Column selected;
	private int place;
	/** The feature selected among those without a column, or {@code null}. */
	private EStructuralFeature feature;
	/** Whether the user said to change the superclass's columns shown where they are. */
	private boolean sharing;
	private boolean updating;
	private String failure;

	/** Something to do with what is selected. */
	private final class EditAction extends Action {

		private final Function<Boolean, Command> command;

		/** @param command given whether to change shared columns where they are */
		EditAction(String text, String tooltip, Function<Boolean, Command> command) {
			super(text);
			setToolTipText(tooltip);
			this.command = command;
			actions.add(this);
		}

		void update() {
			Command can = design == null ? UnexecutableCommand.INSTANCE : command.apply(false);
			setEnabled(can.canExecute());
			can.dispose();
		}

		@Override
		public void run() {
			change(command);
		}
	}

	@Override
	Control createContent(Composite parent, IActionBars bars) {
		Composite content = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(content);
		createChoices(content);
		SashForm parts = new SashForm(content, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(parts);
		createOutline(parts, bars);
		tableArea = new Composite(parts, SWT.NONE);
		tableArea.setLayout(new FillLayout());
		canvas = new TableCanvas(tableArea, new TableCanvas.Changes() {
			@Override
			public void selected(Column column) {
				select(column, true);
			}

			@Override
			public void moved(Column column, Column beside, boolean before) {
				change(shared -> design.move(column, beside, before, shared));
			}

			@Override
			public void resized(Column column, int width) {
				change(shared -> design.setWidth(column, width, shared));
			}
		}, this::acceptDrops);
		createSettings(parts);
		parts.setWeights(4, 7, 3);
		return content;
	}

	private void createChoices(Composite content) {
		Composite choices = new Composite(content, SWT.NONE);
		classes = new Combo(choices, SWT.READ_ONLY | SWT.DROP_DOWN);
		ControlNames.set(classes, "Class");
		classes.setToolTipText("The class whose columns show");
		classes.addListener(SWT.Selection, e -> show(shownClasses.get(classes.getSelectionIndex()), kind));
		forTable = radio(choices, "Table", "A table that lists the class's objects", Kind.TABLE);
		forTree = radio(choices, "Tree-table", "A tree-table of what is below an object of the class", Kind.TREE);
		forTable.setSelection(true);
		GridDataFactory.swtDefaults().indent(12, 0).applyTo(forTable);
		GridLayoutFactory.swtDefaults().margins(5, 2).numColumns(3).applyTo(choices);
	}

	private Button radio(Composite parent, String text, String tooltip, Kind shown) {
		Button button = new Button(parent, SWT.RADIO);
		button.setText(text);
		button.setToolTipText(tooltip);
		button.addListener(SWT.Selection, e -> {
			if (button.getSelection()) {
				show(eClass, shown);
			}
		});
		return button;
	}

	private void createOutline(Composite parent, IActionBars bars) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		outline = new TreeViewer(area, SWT.BORDER | SWT.H_SCROLL | SWT.V_SCROLL);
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
			if (chosen instanceof Column column) {
				select(column, true);
			} else {
				feature = chosen instanceof EStructuralFeature unplaced ? unplaced : null;
				updateActions();
			}
		});
		outline.addDoubleClickListener(event -> {
			if (feature != null) {
				run("Add");
			}
		});
		drag.from(outline.getControl(), point -> {
			ViewerCell cell = outline.getCell(outline.getControl().toControl(point));
			Object at = cell == null ? null : cell.getElement();
			return at == NOT_SHOWN ? null : at;
		});
		DropTarget target = new DropTarget(outline.getControl(), DND.DROP_MOVE);
		target.setTransfer(DesignDrag.getTransfer());
		target.addDropListener(new OutlineDrop());

		EditAction add = new EditAction("Add", "Add a column for the feature, after the one selected",
				shared -> feature == null ? UnexecutableCommand.INSTANCE : design.place(feature, selected, false, shared));
		EditAction left = new EditAction("Move Left", "Move the column before the one before it",
				shared -> design.shift(placed(), true, shared));
		EditAction right = new EditAction("Move Right", "Move the column after the one after it",
				shared -> design.shift(placed(), false, shared));
		EditAction newColumn = new EditAction("New Column", "Add a column after this one, for a path that its settings give",
				shared -> design.newColumn(selected, shared));
		EditAction newLabel = new EditAction("New Label Column", "Add a column of the objects' labels and icons",
				shared -> design.newLabel(null, shared));
		EditAction delete = new EditAction("Delete", "Remove the column", shared -> design.delete(placed(), shared));
		EditAction usual = new EditAction("Usual Width", "Have the column be as wide as usual",
				shared -> placed() == null ? UnexecutableCommand.INSTANCE : design.setWidth(placed(), 0, shared));
		EditAction reset = new EditAction("Reset to Default", "Remove the class's own columns from the file",
				shared -> design.reset());

		Composite buttons = new Composite(area, SWT.NONE);
		for (IAction action : List.of(add, left, right)) {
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
		for (IAction action : List.of(add, newColumn, newLabel)) {
			menu.add(action);
		}
		menu.add(new Separator());
		for (IAction action : List.of(left, right, usual, delete)) {
			menu.add(action);
		}
		menu.add(new Separator());
		menu.add(reset);
		outline.getControl().setMenu(menu.createContextMenu(outline.getControl()));
		outline.getControl().addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent event) {
				if (event.keyCode == SWT.DEL && event.stateMask == 0 && delete.isEnabled()) {
					delete.run();
				}
			}
		});
		for (IAction action : List.of(newColumn, newLabel, delete, reset)) {
			bars.getToolBarManager().add(action);
			bars.getMenuManager().add(action);
		}
		bars.getMenuManager().add(new Separator());
		bars.getMenuManager().add(action("Open Document...", "Show one of the application's documents, read-only", () -> {
			URI chosen = PreviewView.chooseDocument(getSite().getShell());
			if (chosen != null) {
				showDocument(chosen);
			}
		}));
		bars.getMenuManager().add(action("Made-up Objects", "Show objects made up from the model", () -> {
			if (preview != null && !preview.getRootClasses().isEmpty()) {
				failure = null;
				preview.showSample(preview.getRootClasses().get(0));
				canvas.clear();
				draw();
				updateNote();
			}
		}));
	}

	private void createSettings(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		settingsNote = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).indent(6, 4).hint(100, SWT.DEFAULT).applyTo(settingsNote);
		customize = new Button(area, SWT.PUSH);
		customize.setText("Customize");
		GridDataFactory.swtDefaults().indent(6, 0).applyTo(customize);
		customize.addListener(SWT.Selection, e -> change(shared -> design.customize(selected, shared)));
		settings = new ObjectFormPane(area) {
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
			List<Object> elements = new ArrayList<>(design.getColumns());
			if (!design.getUnplaced().isEmpty()) {
				elements.add(NOT_SHOWN);
			}
			return elements.toArray();
		}

		@Override
		public Object[] getChildren(Object parent) {
			return parent == NOT_SHOWN ? design.getUnplaced().toArray() : new Object[0];
		}

		@Override
		public Object getParent(Object element) {
			return element instanceof EStructuralFeature ? NOT_SHOWN : null;
		}

		@Override
		public boolean hasChildren(Object element) {
			return element == NOT_SHOWN;
		}
	}

	private final class OutlineLabels extends ColumnLabelProvider {

		@Override
		public String getText(Object element) {
			if (element instanceof EStructuralFeature unplaced) {
				return unplaced.getName();
			}
			if (!(element instanceof Column column)) {
				return String.valueOf(element);
			}
			String text = column instanceof FeatureColumn shown ? Objects.requireNonNullElse(shown.getFeature(), "(no feature)")
					: "label";
			return text + (column.getWidth() > 0 ? ", " + column.getWidth() + " wide" : "")
					+ (canvas.draws(column) ? "" : " (mistake)");
		}

		@Override
		public Color getForeground(Object element) {
			return element == NOT_SHOWN
					? ModelColors.get(ModelColors.QUALIFIER)
					: null;
		}
	}

	/** Has what is dragged go where it is dropped in the outline; a column dropped on what isn't shown is removed. */
	private final class OutlineDrop extends ViewerDropAdapter {

		OutlineDrop() {
			super(outline);
		}

		private boolean isBefore() {
			return getCurrentLocation() == LOCATION_BEFORE;
		}

		private boolean takesAway(Object over) {
			return (over == NOT_SHOWN || over instanceof EStructuralFeature) && drag.getDragged() instanceof Column
					&& design.getColumns().size() > 1;
		}

		@Override
		public boolean validateDrop(Object over, int operation, TransferData transferType) {
			return drag.getDragged() != null && DesignDrag.getTransfer().isSupportedType(transferType)
					&& (takesAway(over) || over instanceof Column beside && canDrop(beside, isBefore()));
		}

		@Override
		public boolean performDrop(Object data) {
			if (takesAway(getCurrentTarget())) {
				Column column = (Column) drag.getDragged();
				drag.dropped(() -> change(shared -> design.delete(column, shared)));
			} else {
				dropped((Column) getCurrentTarget(), isBefore());
			}
			return true;
		}
	}

	/** Lets features and columns of the outline be dropped on the table. */
	private void acceptDrops(Control table) {
		DropTarget target = new DropTarget(table, DND.DROP_MOVE);
		target.setTransfer(DesignDrag.getTransfer());
		target.addDropListener(new DropTargetAdapter() {
			@Override
			public void dragEnter(DropTargetEvent event) {
				dragOver(event);
			}

			@Override
			public void dragOver(DropTargetEvent event) {
				TableCanvas.Gap gap = canvas.gapAt(table.toControl(event.x, event.y).x);
				boolean can = gap != null && canDrop(gap.beside(), gap.before());
				event.detail = can ? DND.DROP_MOVE : DND.DROP_NONE;
				canvas.showInsertion(can ? gap.beside() : null, gap != null && gap.before());
			}

			@Override
			public void dragLeave(DropTargetEvent event) {
				canvas.showInsertion(null, false);
			}

			@Override
			public void drop(DropTargetEvent event) {
				TableCanvas.Gap gap = canvas.gapAt(table.toControl(event.x, event.y).x);
				if (gap != null && canDrop(gap.beside(), gap.before())) {
					dropped(gap.beside(), gap.before());
				}
			}
		});
	}

	private boolean canDrop(Column beside, boolean before) {
		return drag.getDragged() instanceof EStructuralFeature
				|| drag.getDragged() instanceof Column column && design.canMove(column, beside, before);
	}

	/** Has what is being dragged go beside a column, once the drag has finished. */
	private void dropped(Column beside, boolean before) {
		Object dragged = drag.getDragged();
		drag.dropped(() -> change(shared -> dragged instanceof Column column ? design.move(column, beside, before, shared)
				: design.place((EStructuralFeature) dragged, beside, before, shared)));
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
			canvas.clear();
			disposePreview();
			preview = new ApplicationPreview(application.getDescribed());
			preview.apply(application);
			if (document != null) {
				showDocument(document);
			}
		} else {
			preview.apply(application);
		}
		List<DomainPackage> packages = ApplicationDesign.packagesOf(application).stream()
				.filter(each -> each.getFile() != null).toList();
		shownClasses = packages.stream().flatMap(each -> each.getTypes().stream()).filter(DomainClass.class::isInstance)
				.map(each -> (EClass) each.getElement()).toList();
		String[] names = shownClasses.stream()
				.map(each -> packages.size() == 1 ? each.getName() : each.getEPackage().getName() + "." + each.getName())
				.toArray(String[]::new);
		if (!List.of(names).equals(List.of(classes.getItems()))) {
			classes.setItems(names);
			classes.getParent().layout(true, true);
		}
		EClass still = eClass == null ? null
				: shownClasses.stream().filter(each -> each.getName().equals(eClass.getName())
						&& Objects.equals(each.getEPackage().getNsURI(), eClass.getEPackage().getNsURI())).findFirst()
						.orElse(null);
		eClass = still != null ? still : first(application);
		if (eClass == null) {
			clear();
			return;
		}
		showDesign();
	}

	/** The first class whose columns the file has, or else the first one. */
	private EClass first(Application application) {
		List<String> arranged = application.getFile().getTables().stream().filter(each -> !each.getColumns().isEmpty())
				.map(ClassTables::getName).toList();
		return shownClasses.stream().filter(each -> arranged.contains(each.getName())).findFirst()
				.orElse(shownClasses.isEmpty() ? null : shownClasses.get(0));
	}

	/** Shows the table of a class of the application, or its tree-table. */
	public void show(EClass newClass, Kind newKind) {
		if (newClass == null || newClass == eClass && newKind == kind) {
			return;
		}
		eClass = newClass;
		kind = newKind;
		sharing = false;
		selected = null;
		place = 0;
		showDesign();
		updateNote();
	}

	private void showDesign() {
		design = new TableDesign(getApplication(), eClass, kind);
		if (!design.isShared()) {
			sharing = false;
		}
		classes.select(shownClasses.indexOf(eClass));
		forTable.setSelection(kind == Kind.TABLE);
		forTree.setSelection(kind == Kind.TREE);
		if (feature != null && !design.getUnplaced().contains(feature)) {
			feature = null;
		}
		List<Column> columns = design.getColumns();
		Column column = selected != null && columns.contains(selected) ? selected : columns.get(Math.min(place, columns.size() - 1));
		draw();
		updating = true;
		try {
			outline.setInput(design);
		} finally {
			updating = false;
		}
		select(column, false);
	}

	private void draw() {
		if (design == null) {
			return;
		}
		EClass copy = (EClass) preview.getCopy(eClass.getEPackage()).getEClassifier(eClass.getName());
		List<EClass> rowClasses = kind == Kind.TABLE ? List.of(copy) : ModelPackages.descendants(copy);
		List<Column> drawn = new ArrayList<>();
		List<com.humanfactor.emf.vernacular.edit.ui.table.Column> live = new ArrayList<>();
		for (Column column : design.getColumns()) {
			var each = resolve(column, rowClasses);
			if (each != null) {
				drawn.add(column);
				live.add(each);
			}
		}
		if (kind == Kind.TREE) {
			canvas.showTree(preview, rootOf(copy), drawn, live);
		} else {
			canvas.showTable(preview, copy, listOf(copy), drawn, live);
		}
		canvas.select(selected);
	}

	/** A column as the application would show it, or {@code null} if it would leave it out. */
	private static com.humanfactor.emf.vernacular.edit.ui.table.Column resolve(Column column, List<EClass> rowClasses) {
		try {
			return TableColumns.fromFile(column, rowClasses);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** An object of a class to show what is below, or {@code null}. */
	private EObject rootOf(EClass copy) {
		EObject found = objects().stream().filter(copy::isInstance).filter(each -> !each.eContents().isEmpty()).findFirst()
				.orElse(null);
		if (found == null && preview.getDocument() == null && !copy.isAbstract() && !copy.isInterface()) {
			preview.showSample(copy);
			found = preview.getRoot();
		}
		return found;
	}

	/** A list of objects of a class, one that isn't empty if there is any; or {@code null}. */
	private TableCanvas.Rows listOf(EClass copy) {
		TableCanvas.Rows found = listIn(objects(), copy);
		if (found == null && preview.getDocument() == null) {
			for (EClass root : preview.getRootClasses()) {
				preview.showSample(root);
				found = listIn(objects(), copy);
				if (found != null) {
					break;
				}
			}
		}
		return found;
	}

	private static TableCanvas.Rows listIn(List<EObject> objects, EClass copy) {
		TableCanvas.Rows empty = null;
		for (EObject object : objects) {
			for (EReference list : object.eClass().getEAllContainments()) {
				if (list.isMany() && list.getEReferenceType() == copy) {
					TableCanvas.Rows rows = new TableCanvas.Rows(object, list);
					if (!((Collection<?>) object.eGet(list)).isEmpty()) {
						return rows;
					}
					empty = empty == null ? rows : empty;
				}
			}
		}
		return empty;
	}

	private List<EObject> objects() {
		if (preview.getRoot() == null && !preview.getRootClasses().isEmpty()) {
			preview.showSample(preview.getRootClasses().get(0));
		}
		List<EObject> objects = new ArrayList<>();
		if (preview.getRoot() != null) {
			objects.add(preview.getRoot());
			preview.getRoot().eAllContents().forEachRemaining(objects::add);
		}
		return objects;
	}

	/** Shows the table with one of the application's documents; if it can't be read, the view says why. */
	public void showDocument(URI uri) {
		if (preview == null) {
			return;
		}
		failure = null;
		try {
			preview.showDocument(uri);
			canvas.clear();
			draw();
		} catch (IOException e) {
			failure = PreviewView.failed(uri, e);
		}
		updateNote();
	}

	private void clear() {
		canvas.clear();
		disposePreview();
		design = null;
		selected = null;
		place = 0;
		feature = null;
		failure = null;
		outline.setInput(null);
		showSettings();
		updateActions();
	}

	private void disposePreview() {
		if (preview != null) {
			preview.dispose();
			preview = null;
		}
	}

	/** Shows a column as selected everywhere. */
	private void select(Column column, boolean tell) {
		selected = column;
		place = Math.max(0, design.getColumns().indexOf(column));
		if (tell) {
			feature = null;
		}
		updating = true;
		try {
			outline.setSelection(new StructuredSelection(feature != null ? feature : column), true);
		} finally {
			updating = false;
		}
		canvas.select(column);
		showSettings();
		updateActions();
		select(design.isWritten() ? (EObject) column : null, tell && design.isWritten());
	}

	/** Shows the settings of what is selected, if it has any that are this class's to change. */
	private void showSettings() {
		boolean own = selected != null && design.isWritten() && (!design.isShared() || sharing);
		settings.show(own ? getFile().getDocument() : null, own ? selected : null);
		settingsNote.setText(own ? "" : design == null || selected == null ? NO_SETTINGS
				: design.isShared() ? sharedNote() + " Customize asks where to change them." : NOT_WRITTEN);
		show(settingsNote, !own);
		show(customize, selected != null && !own);
		settingsNote.getParent().layout(true, true);
	}

	private static void show(Control control, boolean visible) {
		control.setVisible(visible);
		((GridData) control.getLayoutData()).exclude = !visible;
	}

	private void updateActions() {
		actions.forEach(EditAction::update);
	}

	/** The column selected in the outline, unless that is a feature without one. */
	private Column placed() {
		return feature == null ? selected : null;
	}

	/** Shows the class of what the user selected in the editor, and the column that it is, if any. */
	@Override
	void selectedElsewhere(EObject object) {
		if (preview == null || design == null) {
			return;
		}
		DomainElement element = object instanceof DomainElement shown ? shown : null;
		Kind newKind = kind;
		Column column = null;
		for (EObject at = object; element == null && at != null; at = at.eContainer()) {
			if (at instanceof Column found) {
				column = found;
				newKind = at.eContainmentFeature() == VernacularPackage.Literals.CLASS_TABLES__TREE_COLUMNS ? Kind.TREE : Kind.TABLE;
			}
			element = ApplicationDesign.isEntry(at) ? ApplicationDesign.subjectOf(getApplication(), at) : null;
		}
		String about = element instanceof DomainFeature ? element.getElement().getName() : null;
		if (about != null) {
			element = (DomainElement) element.eContainer();
		}
		if (!(element instanceof DomainClass) || !shownClasses.contains(element.getElement())) {
			return;
		}
		show((EClass) element.getElement(), newKind);
		Column found = column != null ? column
				: design.getColumns().stream().filter(each -> about != null && each instanceof FeatureColumn shown
						&& about.equals(shown.getFeature())).findFirst().orElse(null);
		if (found != null && design.getColumns().contains(found)) {
			select(found, false);
		}
	}

	// --- changing it

	private void change(Function<Boolean, Command> command) {
		Boolean shared = design.isShared() ? askWhere() : Boolean.FALSE;
		if (shared == null) {
			// The user may have moved a header, which goes back.
			canvas.clear();
			draw();
			return;
		}
		sharing = shared;
		Command change = command.apply(shared);
		execute(change);
		if (!change.getResult().isEmpty()) {
			selected = (Column) change.getResult().iterator().next();
			feature = null;
		} else {
			// It may only have been allowed to show the settings.
			showSettings();
		}
	}

	/** Asks whether to change a superclass's columns there; {@code null} for neither. Says it once for the class shown. */
	private Boolean askWhere() {
		if (sharing) {
			return true;
		}
		String copy = "Copy to " + eClass.getName();
		List<String> answers = new ArrayList<>();
		if (design.canChangeShared()) {
			answers.add("Change " + design.getOwner().getName() + "'s Columns");
		}
		answers.add(copy);
		answers.add(IDialogConstants.CANCEL_LABEL);
		int answer = new MessageDialog(getSite().getShell(), "Shared Columns", null,
				sharedNote() + (design.canChangeShared() ? " Change them there, for every class that shows them, or change a copy?"
						: " They can't be changed there, so this changes a copy."),
				MessageDialog.QUESTION, 0, answers.toArray(String[]::new)).open();
		String said = answer < 0 ? null : answers.get(answer);
		return said == null || said.equals(IDialogConstants.CANCEL_LABEL) ? null : (Boolean) !said.equals(copy);
	}

	private String sharedNote() {
		return "These columns are " + design.getOwner().getName() + "'s.";
	}

	// --- what it says

	@Override
	String getNoFileNote() {
		return NO_FILE;
	}

	@Override
	String describe(Application application) {
		if (design == null) {
			return "The model has no class to show.";
		}
		List<String> parts = new ArrayList<>();
		if (failure != null) {
			parts.add(failure);
		}
		if (design.isShared()) {
			parts.add(sharedNote());
		} else if (!design.isWritten()) {
			parts.add("These columns are made from the model. The first change writes them to the file, "
					+ "and from then on a new feature is listed as not shown.");
		} else {
			parts.add(eClass.getName() + "'s own columns.");
		}
		if (canvas.isEmpty()) {
			parts.add(kind == Kind.TABLE ? "There is no list of these to show rows from." : "There is nothing to show below one.");
		}
		if (!design.getColumns().stream().allMatch(canvas::draws)) {
			parts.add("What has a mistake is only in the outline.");
		}
		parts.add("Columns that the application's code adds or computes don't show here.");
		return String.join(" ", parts);
	}

	// --- for tests and other parts

	/** The columns shown, or {@code null}. */
	public TableDesign getDesign() {
		return design;
	}

	/** The column selected, or {@code null}. */
	public Column getColumn() {
		return selected;
	}

	/** Selects a column, as a click on its header does. */
	public void select(Column column) {
		select(Objects.requireNonNull(column), true);
	}

	public TreeViewer getOutline() {
		return outline;
	}

	/** The table or tree as drawn, or {@code null}. */
	public Composite getTable() {
		return canvas.getControl();
	}

	/** The settings of the column selected. */
	public ObjectFormPane getSettings() {
		return settings;
	}

	/** Does what an action of the outline's menu does, such as {@code Move Left}, if it can be done. */
	public void run(String action) {
		actions.stream().filter(each -> each.getText().equals(action) && each.isEnabled()).findFirst()
				.ifPresent(EditAction::run);
	}

	@Override
	public void dispose() {
		super.dispose();
		if (canvas != null) {
			canvas.clear();
			settings.dispose();
			disposePreview();
		}
	}
}
