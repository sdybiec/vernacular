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
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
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
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Rectangle;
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
import com.humanfactor.emf.vernacular.edit.ui.ObjectFormControl;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.Field;
import com.humanfactor.emf.vernacular.model.Section;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.WizardPage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.FormDesign;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Item;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Kind;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * Arranges the form of a class, or the wizard for its new objects, in the model
 * file edited last: the form as the application draws it, with an outline of its
 * pages, sections and fields, and the settings of the one selected. It shows
 * the class of what is selected in the editor. Each change is one command there.
 */
public class FormDesignerView extends ModelFileView {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.forms";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to arrange its application's forms and wizards.";

	/** What the outline has the features under that the pages don't show. */
	public static final String NOT_PLACED = "Not Placed Yet";

	private static final String NO_SETTINGS = "Select a page, section or field to see its settings.";
	private static final String LISTED = "The page only lists this field, so it has the feature's own label and editor. "
			+ "Customize makes the page's list a section, whose fields have settings.";
	private static final String NOT_WRITTEN = "This isn't in the file yet. Customize writes the pages there as they are.";

	private Combo classes;
	private Button forForm;
	private Button forWizard;
	private Button arrange;
	private Button tryOut;
	private TreeViewer outline;
	private FormCanvas canvas;
	private Label settingsNote;
	private Button customize;
	private ObjectFormPane settings;

	private final DesignDrag drag = new DesignDrag(() -> canvas.dragFinished());
	private final List<EditAction> actions = new ArrayList<>();
	private ApplicationPreview preview;
	private List<EClass> shownClasses = List.of();
	private EClass eClass;
	private Kind kind = Kind.FORM;
	private FormDesign design;
	private Item selected;
	private List<Integer> path = List.of();
	/** The feature selected among those not placed yet, or {@code null}. */
	private EStructuralFeature feature;
	private Item cut;
	/** Whether the user said to change the shared pages of the class shown where they are. */
	private boolean sharing;
	private boolean updating;

	/** Something to do with what is selected. */
	private final class EditAction extends Action {

		private final Function<Boolean, Command> command;

		/** @param command given whether to change shared pages where they are */
		EditAction(String text, String tooltip, Function<Boolean, Command> command) {
			super(text);
			setToolTipText(tooltip);
			this.command = command;
			actions.add(this);
		}

		void update() {
			setEnabled(design != null && canExecute(command.apply(false)));
		}

		@Override
		public void run() {
			change(command);
		}
	}

	private static boolean canExecute(Command command) {
		boolean can = command.canExecute();
		command.dispose();
		return can;
	}

	@Override
	Control createContent(Composite parent, IActionBars bars) {
		Composite content = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(content);
		createChoices(content);
		SashForm parts = new SashForm(content, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(parts);
		createOutline(parts, bars);
		canvas = new FormCanvas(parts, item -> select(item, true), drag,
				this::dropped);
		createSettings(parts);
		parts.setWeights(3, 5, 3);
		return content;
	}

	private void createChoices(Composite content) {
		Composite choices = new Composite(content, SWT.NONE);
		classes = new Combo(choices, SWT.READ_ONLY | SWT.DROP_DOWN);
		ControlNames.set(classes, "Class");
		classes.setToolTipText("The class whose form or wizard shows");
		classes.addListener(SWT.Selection, e -> show(shownClasses.get(classes.getSelectionIndex()), kind));
		Composite kinds = new Composite(choices, SWT.NONE);
		forForm = radio(kinds, "Form", "The form of an object there is", () -> show(eClass, Kind.FORM));
		forWizard = radio(kinds, "Wizard", "The wizard for a new object", () -> show(eClass, Kind.WIZARD));
		Composite modes = new Composite(choices, SWT.NONE);
		arrange = radio(modes, "Arrange", "A click on the form selects", this::draw);
		tryOut = radio(modes, "Try", "The form works as in the application, to see what conditions do", this::draw);
		forForm.setSelection(true);
		arrange.setSelection(true);
		for (Composite each : List.of(kinds, modes)) {
			GridLayoutFactory.fillDefaults().numColumns(2).applyTo(each);
			GridDataFactory.swtDefaults().indent(12, 0).applyTo(each);
		}
		GridLayoutFactory.swtDefaults().margins(5, 2).numColumns(3).applyTo(choices);
	}

	private static Button radio(Composite parent, String text, String tooltip, Runnable run) {
		Button button = new Button(parent, SWT.RADIO);
		button.setText(text);
		button.setToolTipText(tooltip);
		button.addListener(SWT.Selection, e -> {
			if (button.getSelection()) {
				run.run();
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
			if (chosen instanceof Item item) {
				select(item, true);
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
			return at == NOT_PLACED ? null : at;
		});
		DropTarget target = new DropTarget(outline.getControl(), DND.DROP_MOVE);
		target.setTransfer(DesignDrag.getTransfer());
		target.addDropListener(new OutlineDrop());

		EditAction add = new EditAction("Add", "Add a field for the feature, after what is selected on the form",
				shared -> feature == null ? unexecutable() : design.place(feature, selected, shared));
		EditAction up = new EditAction("Move Up", "Move it before the one before it", shared -> design.shift(placed(), true, shared));
		EditAction down = new EditAction("Move Down", "Move it after the one after it", shared -> design.shift(placed(), false, shared));
		EditAction newPage = new EditAction("New Page", "Add a page after this one", shared -> design.newPage(selected, shared));
		EditAction newSection = new EditAction("New Section", "Add a section to the page, after this one",
				shared -> design.newSection(selected, shared));
		Action cutAction = new Action("Cut") {
			@Override
			public void run() {
				cut();
			}
		};
		cutAction.setToolTipText("Have Paste move it to where it is next selected");
		EditAction paste = new EditAction("Paste", "Move what was cut into or after this",
				shared -> cut == null ? unexecutable() : design.move(cut, placed(), shared));
		EditAction delete = new EditAction("Delete", "Remove it from the form", shared -> design.delete(placed(), shared));
		EditAction reset = new EditAction("Reset to Default", "Remove the class's own pages from the file", shared -> design.reset());

		Composite buttons = new Composite(area, SWT.NONE);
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
		menu.add(add);
		menu.add(newPage);
		menu.add(newSection);
		menu.add(new Separator());
		menu.add(up);
		menu.add(down);
		menu.add(cutAction);
		menu.add(paste);
		menu.add(delete);
		menu.add(new Separator());
		menu.add(reset);
		outline.getControl().setMenu(menu.createContextMenu(outline.getControl()));
		menu.addMenuListener(manager -> cutAction.setEnabled(placed() != null));
		outline.getControl().addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent event) {
				Action pressed = event.keyCode == SWT.DEL && event.stateMask == 0 ? delete
						: event.stateMask != SWT.MOD1 ? null
								: event.keyCode == 'x' ? cutAction : event.keyCode == 'v' ? paste : null;
				if (pressed == cutAction && placed() != null || pressed instanceof EditAction && pressed.isEnabled()) {
					pressed.run();
				}
			}
		});
		for (IAction action : List.of(newPage, newSection, delete, reset)) {
			bars.getToolBarManager().add(action);
			bars.getMenuManager().add(action);
		}
	}

	private static Command unexecutable() {
		return UnexecutableCommand.INSTANCE;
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
			List<Object> elements = new ArrayList<>(design.getPages());
			if (!design.getUnplaced().isEmpty()) {
				elements.add(NOT_PLACED);
			}
			return elements.toArray();
		}

		@Override
		public Object[] getChildren(Object parent) {
			return parent instanceof Item item ? FormDesign.getChildren(item).toArray()
					: parent == NOT_PLACED ? design.getUnplaced().toArray() : new Object[0];
		}

		@Override
		public Object getParent(Object element) {
			return element instanceof Item item ? FormDesign.getParent(item)
					: element instanceof EStructuralFeature ? NOT_PLACED : null;
		}

		@Override
		public boolean hasChildren(Object element) {
			return getChildren(element).length > 0;
		}
	}

	private final class OutlineLabels extends ColumnLabelProvider {

		@Override
		public String getText(Object element) {
			if (element instanceof EStructuralFeature unplaced) {
				return unplaced.getName();
			}
			if (!(element instanceof Item item)) {
				return String.valueOf(element);
			}
			if (item.isListed()) {
				return item.getFeature();
			}
			if (item.setting() instanceof Field field) {
				return Objects.requireNonNullElse(field.getFeature(), "(no feature)")
						+ (blank(field.getLabel()) ? "" : ", \"" + field.getLabel() + "\"") + when(field.getCondition());
			}
			String empty = FormDesign.getChildren(item).isEmpty() ? " (empty)" : "";
			if (item.setting() instanceof Section section) {
				return (blank(section.getTitle()) ? "Section" : section.getTitle()) + when(section.getCondition()) + empty;
			}
			WizardPage page = (WizardPage) item.setting();
			String title = !blank(page.getTitle()) ? page.getTitle()
					: design.getPages().size() == 1 ? design.getEClass().getName()
							: "Page " + (design.getPages().indexOf(item) + 1);
			return title + when(page.getCondition()) + empty;
		}

		@Override
		public Color getForeground(Object element) {
			return element.equals(cut) || element == NOT_PLACED
					? ModelColors.get(ModelColors.QUALIFIER)
					: null;
		}

		private static boolean blank(String text) {
			return text == null || text.isBlank();
		}

		private static String when(String condition) {
			return blank(condition) ? "" : " [when " + condition.strip() + "]";
		}
	}

	/** Has what is dragged go where it is dropped in the outline; a field dropped on what isn't placed is removed. */
	private final class OutlineDrop extends ViewerDropAdapter {

		OutlineDrop() {
			super(outline);
		}

		private Item target() {
			return getCurrentTarget() instanceof Item over ? FormDesign.targetOf(drag.getDragged(), over) : null;
		}

		private boolean isBefore() {
			return getCurrentLocation() == LOCATION_BEFORE;
		}

		private boolean takesAway(Object over) {
			return (over == NOT_PLACED || over instanceof EStructuralFeature) && drag.getDragged() instanceof Item item
					&& item.isField();
		}

		@Override
		public boolean validateDrop(Object over, int operation, TransferData transferType) {
			if (drag.getDragged() == null || !DesignDrag.getTransfer().isSupportedType(transferType)) {
				return false;
			}
			Item to = target();
			return takesAway(over) || to != null && design.canDrop(drag.getDragged(), to, isBefore());
		}

		@Override
		public boolean performDrop(Object data) {
			if (takesAway(getCurrentTarget())) {
				Item item = (Item) drag.getDragged();
				drag.dropped(() -> change(shared -> design.delete(item, shared)));
			} else {
				dropped(target(), isBefore());
			}
			return true;
		}
	}

	/** Has what is being dragged go somewhere, once the drag has finished. */
	private void dropped(Item target, boolean before) {
		Object dragged = drag.getDragged();
		drag.dropped(() -> drop(dragged, target, before));
	}

	/**
	 * Does what dropping something does.
	 *
	 * @param dragged a page, section or field, or a feature not placed yet
	 * @param before  whether it goes before the target rather than after it, if it
	 *                goes beside it
	 */
	private void drop(Object dragged, Item target, boolean before) {
		if (design != null && design.canDrop(dragged, target, before)) {
			change(shared -> dragged instanceof Item item ? design.move(item, target, before, shared)
					: design.place((EStructuralFeature) dragged, target, before, shared));
		}
	}

	// --- what shows

	@Override
	void show(Application application) {
		if (application == null) {
			clear();
			return;
		}
		if (preview == null || preview.getDescribed() != application.getDescribed()) {
			canvas.clear();
			disposePreview();
			preview = new ApplicationPreview(application.getDescribed());
		}
		preview.apply(application);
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

	/** The first class whose pages the file has, or else the first one. */
	private EClass first(Application application) {
		List<String> arranged = application.getFile().getForms().stream()
				.filter(each -> !each.getWizard().isEmpty() || !each.getForm().isEmpty()).map(ClassForms::getName).toList();
		return shownClasses.stream().filter(each -> arranged.contains(each.getName())).findFirst()
				.orElse(shownClasses.isEmpty() ? null : shownClasses.get(0));
	}

	/** Shows the form or wizard of a class of the application. */
	public void show(EClass newClass, Kind newKind) {
		if (newClass == null || newClass == eClass && newKind == kind) {
			return;
		}
		eClass = newClass;
		kind = newKind;
		sharing = false;
		cut = null;
		selected = null;
		path = List.of();
		showDesign();
		updateNote();
	}

	private void showDesign() {
		design = new FormDesign(getApplication(), eClass, kind);
		if (!design.isShared()) {
			sharing = false;
		}
		classes.select(shownClasses.indexOf(eClass));
		forForm.setSelection(kind == Kind.FORM);
		forWizard.setSelection(kind == Kind.WIZARD);
		// What a page lists has only its position, which may be another feature's now.
		if (cut != null && (cut.isListed() || design.pathOf(cut).isEmpty())) {
			cut = null;
		}
		if (feature != null && !design.getUnplaced().contains(feature)) {
			feature = null;
		}
		Item item = selected != null && !design.pathOf(selected).isEmpty() ? selected : design.at(path);
		updating = true;
		try {
			outline.setInput(design);
		} finally {
			updating = false;
		}
		draw();
		select(item != null || design.getPages().isEmpty() ? item : design.getPages().get(0), false);
	}

	/** Draws the form, to be arranged or tried. */
	private void draw() {
		if (design != null) {
			canvas.show(preview, design, arrange.getSelection());
			canvas.select(arrange.getSelection() ? selected : null);
		}
	}

	private void clear() {
		canvas.clear();
		disposePreview();
		design = null;
		selected = null;
		path = List.of();
		cut = null;
		feature = null;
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

	/** Shows a page, section or field as selected everywhere, or nothing. */
	private void select(Item item, boolean tell) {
		selected = item;
		path = item == null ? List.of() : design.pathOf(item);
		if (tell) {
			feature = null;
		}
		updating = true;
		try {
			Object shown = feature != null ? feature : item;
			outline.setSelection(shown == null ? StructuredSelection.EMPTY : new StructuredSelection(shown), true);
		} finally {
			updating = false;
		}
		canvas.select(arrange.getSelection() ? item : null);
		showSettings();
		updateActions();
		select(item != null && design.isWritten() ? item.setting() : null, tell && item != null && design.isWritten());
	}

	/** Shows the settings of what is selected, if it has any that are this class's to change. */
	private void showSettings() {
		boolean own = selected != null && design.isCustomized(selected) && (!design.isShared() || sharing);
		settings.show(own ? getFile().getDocument() : null, own ? selected.setting() : null);
		String note = own ? "" : design == null || selected == null ? NO_SETTINGS
				: design.isShared() ? sharedNote() + " Customize asks where to change them."
						: selected.isListed() ? LISTED : NOT_WRITTEN;
		settingsNote.setText(note);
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

	/** What is selected in the outline, unless that is a feature not placed yet. */
	private Item placed() {
		return feature == null ? selected : null;
	}

	/** Shows the class of what the user selected in the editor, and the part of its form that it is, if any. */
	@Override
	void selectedElsewhere(EObject object) {
		if (preview == null) {
			return;
		}
		DomainElement element = object instanceof DomainElement shown ? shown : null;
		Kind newKind = kind;
		Item item = null;
		for (EObject at = object; element == null && at != null; at = at.eContainer()) {
			if (item == null && (at instanceof WizardPage || at instanceof Section || at instanceof Field)) {
				item = new Item(at);
			}
			if (at instanceof WizardPage page) {
				newKind = page.eContainmentFeature() == VernacularPackage.Literals.CLASS_FORMS__WIZARD ? Kind.WIZARD : Kind.FORM;
			}
			element = ApplicationDesign.isEntry(at) ? ApplicationDesign.subjectOf(getApplication(), at) : null;
		}
		EStructuralFeature about = element instanceof DomainFeature ? (EStructuralFeature) element.getElement() : null;
		if (about != null) {
			element = (DomainElement) element.eContainer();
		}
		if (!(element instanceof DomainClass) || !shownClasses.contains(element.getElement())) {
			return;
		}
		if (item != null && !design.pathOf(item).isEmpty()) {
			// A form may show its wizard's pages.
			newKind = kind;
		}
		show((EClass) element.getElement(), newKind);
		Item found = item != null ? item
				: about == null ? null
						: design.getFields().stream().filter(each -> about.getName().equals(each.getFeature())).findFirst()
								.orElse(null);
		if (found != null && !design.pathOf(found).isEmpty()) {
			select(found, false);
		}
	}

	// --- changing it

	private void change(Function<Boolean, Command> command) {
		Boolean shared = design.isShared() ? askWhere() : Boolean.FALSE;
		if (shared == null) {
			return;
		}
		sharing = shared;
		Command change = command.apply(shared);
		execute(change);
		if (!change.getResult().isEmpty()) {
			selected = (Item) change.getResult().iterator().next();
			path = List.of();
			feature = null;
			cut = null;
		} else {
			// It may only have been allowed to show the settings.
			showSettings();
		}
	}

	/** Asks whether to change shared pages where they are; {@code null} for neither. Says it once for the class shown. */
	private Boolean askWhere() {
		if (sharing) {
			return true;
		}
		String copy = design.getOwner() == eClass ? "Give the Form Its Own" : "Copy to " + eClass.getName();
		List<String> answers = new ArrayList<>();
		if (design.canChangeShared()) {
			answers.add("Change " + ownerText());
		}
		answers.add(copy);
		answers.add(IDialogConstants.CANCEL_LABEL);
		int answer = new MessageDialog(getSite().getShell(), "Shared Pages", null,
				sharedNote() + (design.canChangeShared() ? " Change them there, for everything that shows them, or change a copy?"
						: " They can't be changed there, so this changes a copy."),
				MessageDialog.QUESTION, 0, answers.toArray(String[]::new)).open();
		String said = answer < 0 ? null : answers.get(answer);
		return said == null || said.equals(IDialogConstants.CANCEL_LABEL) ? null : (Boolean) !said.equals(copy);
	}

	private String ownerText() {
		return design.getOwner().getName() + "'s " + (design.getOwnerKind() == Kind.FORM ? "Form" : "Wizard");
	}

	private String sharedNote() {
		return "These pages are " + (design.getOwner() == eClass ? "the class's wizard's" : ownerText().replace("Form", "form's")
				.replace("Wizard", "wizard's")) + ".";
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
		if (design.getMistake() != null) {
			parts.add(design.getMistake() + ".");
		} else if (design.getPages().isEmpty()) {
			parts.add(kind == Kind.WIZARD ? "There is no wizard: new objects are made at once. Add a feature to start one."
					: "The class has nothing to show on a form.");
		} else if (design.isShared()) {
			parts.add(sharedNote());
		} else if (!design.isWritten()) {
			parts.add("These pages are made from the model. The first change writes them to the file, "
					+ "and from then on a new feature is listed as not placed yet.");
		} else {
			parts.add(eClass.getName() + "'s own " + (kind == Kind.FORM ? "form." : "wizard."));
		}
		if (canvas.getForm() != null && !drawsAll(design.getPages())) {
			parts.add("What is empty or has a mistake is only in the outline.");
		}
		return String.join(" ", parts);
	}

	private boolean drawsAll(List<Item> items) {
		return items.stream().allMatch(item -> canvas.draws(item) && drawsAll(FormDesign.getChildren(item)));
	}

	// --- for tests and other parts

	/** The pages shown, or {@code null}. */
	public FormDesign getDesign() {
		return design;
	}

	/** The page, section or field selected, or {@code null}. */
	public Item getItem() {
		return selected;
	}

	/** Selects a page, section or field, as a click does. */
	public void select(Item item) {
		select(Objects.requireNonNull(item), true);
	}

	public TreeViewer getOutline() {
		return outline;
	}

	/** The form as drawn, or {@code null}. */
	public ObjectFormControl getForm() {
		return canvas.getForm();
	}

	/** Where a section or field is drawn on the display, or {@code null} while its page doesn't show. */
	public Rectangle getBounds(Item item) {
		return canvas.getBounds(item);
	}

	/** Has the form work as in the application, or be arranged again. */
	public void setTrying(boolean trying) {
		tryOut.setSelection(trying);
		arrange.setSelection(!trying);
		draw();
	}

	/** The settings of what is selected. */
	public ObjectFormPane getSettings() {
		return settings;
	}

	/** Does what an action of the outline's menu does, such as {@code Move Up}, if it can be done. */
	public void run(String action) {
		actions.stream().filter(each -> each.getText().equals(action) && each.isEnabled()).findFirst()
				.ifPresent(EditAction::run);
	}

	/** Has Paste move what is selected. */
	public void cut() {
		cut = placed();
		outline.refresh();
		updateActions();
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
