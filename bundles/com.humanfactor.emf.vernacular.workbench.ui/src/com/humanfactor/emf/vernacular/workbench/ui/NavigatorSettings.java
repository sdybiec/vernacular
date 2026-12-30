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
import java.util.function.Function;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.assist.ExpressionAssist;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist;
import com.humanfactor.emf.vernacular.edit.ui.AssistedText;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.model.ClassifiedPartitions;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.FixedSizePartitions;
import com.humanfactor.emf.vernacular.model.Grouping;
import com.humanfactor.emf.vernacular.model.NoPartitions;
import com.humanfactor.emf.vernacular.model.Partitioning;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer;
import com.humanfactor.emf.vernacular.workbench.ModelFileValueEditors;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign.Inherited;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign.Place;

/**
 * The navigator's settings for what is selected in the Navigator Designer: its
 * tab, the list it is in, and its class or any superclass. Each says what it is
 * while the file doesn't, and where that comes from.
 */
final class NavigatorSettings {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	/** Room beside a control for the light bulb that says it completes text. */
	private static final int INDENT = 6;
	/** How wide controls are at least; they fill the pane. */
	private static final int NARROW = 60;

	/** What to show the settings of; each part may be {@code null}. */
	record Subject(Place tab, EReference list, EClass listOwner, EClass eClass, String note) {

		static final Subject NOTHING = new Subject(null, null, null, null, "Select a tab, a list or an object to see its settings.");
	}

	private final Function<Command, Object> execute;
	private final ScrolledComposite scrolled;
	private final Composite area;
	private final Label note;
	private Group tabGroup;
	private Text title;
	private Group listGroup;
	private Choice grouped;
	private Text groupLabel;
	private Button composeLabel;
	private Choice partitions;
	private Text partitionBy;
	private Text order;
	private Group classGroup;
	private Combo classes;
	private final List<ClassSetting> classSettings = new ArrayList<>();
	private Label inherits;
	private org.eclipse.swt.widgets.List filters;
	private Button deleteFilter;
	private Label inheritedFilters;
	private ObjectFormPane filterForm;

	private NavigatorDesign design;
	private ModelDocument document;
	private Subject subject = Subject.NOTHING;
	private List<EClass> shownClasses = List.of();
	private EClass eClass;
	private FilterSettings filter;

	/** @param execute runs a command on the file, and gives its result */
	NavigatorSettings(Composite parent, Function<Command, Object> execute) {
		this.execute = execute;
		scrolled = new ScrolledComposite(parent, SWT.V_SCROLL);
		scrolled.setExpandHorizontal(true);
		scrolled.setExpandVertical(true);
		area = new Composite(scrolled, SWT.NONE);
		GridLayoutFactory.swtDefaults().applyTo(area);
		note = note(area);
		createTab();
		createList();
		createClass();
		scrolled.setContent(area);
		scrolled.addListener(SWT.Resize, e -> layout());
		show(null, null, Subject.NOTHING);
	}

	private void createTab() {
		tabGroup = group("Tab");
		title = text(tabGroup, "Title", "Without one, the tab has its first list's name", null,
				value -> design.rename(subject.tab(), value));
	}

	private void createList() {
		listGroup = group("List");
		grouped = new Choice(listGroup, "Group", "Whether the list is under a node of its own",
				index -> design.setGrouped(subject.list(), index == 0 ? null : index == 1));
		groupLabel = text(listGroup, "Label", "What the group is called. It can show the owner's values, such as Books ({books#})",
				P.getGrouping_Label(), value -> design.setGroupLabel(subject.list(), value));
		composeLabel = compose(groupLabel);
		partitions = new Choice(listGroup, "Partitions", "How a long list is split", index -> switch (index) {
		case 1 -> design.setPartitioning(subject.list(), VernacularFactory.eINSTANCE.createNoPartitions());
		case 2 -> design.setPartitioning(subject.list(), NavigatorDesign.ofSize(NavigatorDesign.USUAL_SIZE));
		case 3 -> design.setPartitioning(subject.list(), NavigatorDesign.by(Presentation.FIRST_LETTER));
		default -> design.setPartitioning(subject.list(), null);
		});
		partitionBy = text(listGroup, "By", "How many objects each partition holds, or the classifier that sorts them into partitions",
				null, this::partition);
		order = text(listGroup, "Order", "label, or a feature such as title, and then descending if it is to be",
				P.getFeatureNavigation_Order(), value -> design.setOrder(subject.list(), value));
	}

	private Command partition(String value) {
		if (partitions.combo.getSelectionIndex() == 3) {
			return design.setPartitioning(subject.list(), NavigatorDesign.by(value.strip()));
		}
		try {
			return design.setPartitioning(subject.list(), NavigatorDesign.ofSize(Integer.parseInt(value.strip())));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private void createClass() {
		classGroup = group("Class");
		label(classGroup, "Class");
		classes = new Combo(classGroup, SWT.READ_ONLY | SWT.DROP_DOWN);
		classes.setToolTipText("The object's class, or a superclass, whose settings count for all of its subclasses");
		GridDataFactory.fillDefaults().grab(true, false).indent(INDENT, 0).hint(NARROW, SWT.DEFAULT).applyTo(classes);
		classes.addListener(SWT.Selection, e -> {
			eClass = shownClasses.get(classes.getSelectionIndex());
			filter = null;
			update();
		});
		classSettings.add(new ClassSetting("Hidden", "Whether the navigator leaves its objects out", P.getClassNavigation_Hidden()));
		classSettings.add(new ClassSetting("Group its lists", "Whether each list in its objects is in a group, unless the list says otherwise",
				P.getClassNavigation_GroupReferences()));
		classSettings.add(new ClassSetting("Hide empty groups", "Whether a group is left out until it has something to show",
				P.getClassNavigation_HideEmptyGroups()));
		classSettings.add(new ClassSetting("On every tab", "Whether the root object itself is at the top of each tab",
				P.getClassNavigation_ShowRoot()));
		inherits = note(classGroup);
		label(classGroup, "Filters");
		filters = new org.eclipse.swt.widgets.List(classGroup, SWT.BORDER | SWT.SINGLE | SWT.V_SCROLL);
		GridDataFactory.fillDefaults().grab(true, false).indent(INDENT, 0).hint(NARROW, 50).applyTo(filters);
		filters.addListener(SWT.Selection, e -> {
			filter = design.getFilters(eClass).get(filters.getSelectionIndex());
			update();
		});
		label(classGroup, "");
		Composite buttons = new Composite(classGroup, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(buttons);
		GridDataFactory.swtDefaults().indent(INDENT, 0).applyTo(buttons);
		button(buttons, "New", "Add something the user can switch on to hide the objects that meet a condition", () -> {
			if (execute.apply(design.newFilter(eClass)) instanceof FilterSettings added) {
				filter = added;
				update();
				scrolled.showControl(filterForm.getControl());
			}
		});
		deleteFilter = button(buttons, "Delete", "Remove the selected filter", () -> {
			execute.apply(design.deleteFilter(filter));
			filter = null;
			update();
		});
		inheritedFilters = note(classGroup);
		filterForm = new ObjectFormPane(classGroup) {
			@Override
			protected String getNothingShown() {
				return "";
			}
		};
		GridDataFactory.fillDefaults().grab(true, false).span(2, 1).applyTo(filterForm.getControl());
	}

	// --- controls

	private Group group(String text) {
		Group group = new Group(area, SWT.NONE);
		group.setText(text);
		GridLayoutFactory.swtDefaults().numColumns(2).applyTo(group);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(group);
		return group;
	}

	private static Label label(Composite parent, String text) {
		Label label = new Label(parent, SWT.NONE);
		label.setText(text);
		GridDataFactory.swtDefaults().applyTo(label);
		return label;
	}

	private static Label note(Composite parent) {
		Label label = new Label(parent, SWT.WRAP);
		GridDataFactory.fillDefaults().grab(true, false).span(2, 1).hint(100, SWT.DEFAULT).applyTo(label);
		return label;
	}

	private static Button button(Composite parent, String text, String tooltip, Runnable run) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(text);
		button.setToolTipText(tooltip);
		button.addListener(SWT.Selection, e -> run.run());
		return button;
	}

	/** A text that is set when the user leaves it or presses Enter. */
	private Text text(Composite parent, String name, String tooltip, EStructuralFeature assisted, Function<String, Command> change) {
		label(parent, name);
		Text text = new Text(parent, SWT.BORDER | SWT.SINGLE);
		text.setToolTipText(tooltip);
		GridDataFactory.fillDefaults().grab(true, false).indent(INDENT, 0).hint(NARROW, SWT.DEFAULT).applyTo(text);
		Runnable set = () -> {
			if (design != null && text.isEnabled() && !text.getText().equals(text.getData())) {
				execute.apply(change.apply(text.getText()));
				update();
			}
		};
		AssistedText assist = assisted == null ? null
				: AssistedText.on(text, ValueEditors.empty().feature(assisted, ValueEditor.text().withAssist(assistOf(assisted)))
						.edit(assisted, assisted), set);
		text.addListener(SWT.FocusOut, e -> {
			if (assist == null || !assist.isOpen()) {
				set.run();
			}
		});
		text.addListener(SWT.DefaultSelection, e -> set.run());
		return text;
	}

	/** Puts a button beside the group's label that opens the dialog to compose it. */
	private Button compose(Text label) {
		Composite both = new Composite(label.getParent(), SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(both);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(both);
		label.setParent(both);
		Button button = button(both, "...", "Compose the label with the result in view", () -> {
			String made = ExpressionDialog.compose(label.getShell(),
					ExpressionComposer.ofGroupLabel(design.getApplication(), subject.list()), label.getText());
			if (made != null) {
				label.setText(made);
				label.notifyListeners(SWT.DefaultSelection, new Event());
			}
		});
		ControlNames.setAll(both, "Label");
		return button;
	}

	private TextAssist assistOf(EStructuralFeature setting) {
		return (object, text, caret) -> subject.list() == null ? List.of()
				: setting == P.getFeatureNavigation_Order()
						? ExpressionAssist.order(subject.list().getEReferenceType(), text, caret)
						: ExpressionAssist.template(subject.list().getEContainingClass(),
								ModelFileValueEditors.preferences(document.getRoot()), text, caret);
	}

	/** A drop-down whose first choice is not to say anything. */
	private final class Choice {

		private final Combo combo;

		Choice(Composite parent, String name, String tooltip, Function<Integer, Command> change) {
			label(parent, name);
			combo = new Combo(parent, SWT.READ_ONLY | SWT.DROP_DOWN);
			combo.setToolTipText(tooltip);
			GridDataFactory.fillDefaults().grab(true, false).indent(INDENT, 0).hint(NARROW, SWT.DEFAULT).applyTo(combo);
			combo.addListener(SWT.Selection, e -> {
				execute.apply(change.apply(combo.getSelectionIndex()));
				update();
			});
		}

		void show(int index, String... items) {
			if (!List.of(items).equals(List.of(combo.getItems()))) {
				combo.setItems(items);
			}
			combo.select(index);
		}
	}

	/** One of a class's settings that is yes, no, or not said. */
	private final class ClassSetting {

		private final EAttribute setting;
		private final Choice choice;

		ClassSetting(String name, String tooltip, EAttribute setting) {
			this.setting = setting;
			choice = new Choice(classGroup, name, tooltip,
					index -> design.set(eClass, setting, index == 0 ? null : (Boolean) (index == 1)));
		}

		void update() {
			Boolean own = design.get(eClass, setting);
			Inherited inherited = design.getInherited(eClass, setting);
			choice.show(own == null ? 0 : own ? 1 : 2, "Default: " + (inherited.value() ? "Yes" : "No") + from(inherited), "Yes", "No");
			choice.combo.setEnabled(design.isEditable(eClass)
					&& (setting != P.getClassNavigation_ShowRoot() || eClass == design.getRoot()));
		}
	}

	private String from(Inherited inherited) {
		return inherited.from() == null ? ""
				: inherited.from().equals(eClass.getName()) ? ", from its annotation" : ", from " + inherited.from();
	}

	// --- what shows

	/** Shows the settings of something, as the file has them now, or nothing for {@code null}. */
	void show(NavigatorDesign newDesign, ModelDocument newDocument, Subject newSubject) {
		design = newDesign;
		document = newDocument;
		if (eClass == null || newSubject.eClass() != subject.eClass()) {
			eClass = newSubject.eClass();
			filter = null;
		}
		subject = newSubject;
		update();
	}

	/** Shows a filter of a class of the subject's, or of one of its superclasses. */
	void show(FilterSettings shown) {
		shownClasses.stream().filter(each -> design.getFilters(each).contains(shown)).findFirst().ifPresent(each -> {
			eClass = each;
			filter = shown;
			update();
		});
	}

	private void update() {
		note.setText(subject.note() == null ? "" : subject.note());
		visible(note, subject.note() != null);
		visible(tabGroup, design != null && subject.tab() != null);
		visible(listGroup, design != null && subject.list() != null);
		visible(classGroup, design != null && eClass != null);
		if (design != null && subject.tab() != null && design.has(subject.tab())) {
			String own = design.getOwnTitle(subject.tab().tab());
			set(title, own);
			title.setMessage(own != null ? "" : design.getTitle(subject.tab().tab()));
			title.setEnabled(design.isEditable(design.getRoot()));
		}
		if (design != null && subject.list() != null) {
			updateList();
		}
		if (design != null && eClass != null) {
			updateClass();
		} else {
			filterForm.show(null, null);
		}
		layout();
	}

	private void updateList() {
		EReference list = subject.list();
		listGroup.setText("List: " + list.getEContainingClass().getName() + "'s " + list.getName());
		boolean editable = design.isEditable(list.getEContainingClass());
		boolean groupable = editable && NavigatorDesign.isGroupable(list);
		FeatureNavigation entry = design.getSettings(list);
		Grouping grouping = entry == null ? null : entry.getGrouping();
		boolean groups = isGroupedByDefault(list);
		grouped.show(grouping == null ? 0 : grouping.isGrouped() ? 1 : 2,
				"Default: " + (groups ? "Yes" : "No") + groupedFrom(list), "Yes", "No");
		grouped.combo.setEnabled(groupable);
		set(groupLabel, grouping == null ? null : grouping.getLabel());
		groupLabel.setEnabled(groupable && (grouping == null ? groups : grouping.isGrouped()));
		composeLabel.setEnabled(groupLabel.isEnabled());

		Partitioning partitioning = entry == null ? null : entry.getPartitioning();
		String annotated = NavigatorDesign.getAnnotated(list, Presentation.PARTITION);
		partitions.show(partitioning == null ? 0 : partitioning instanceof NoPartitions ? 1
				: partitioning instanceof FixedSizePartitions ? 2 : 3,
				"Default: " + (annotated == null ? "None" : annotated + ", from its annotation"), "None", "Of a number", "By a classifier");
		partitions.combo.setEnabled(groupable);
		set(partitionBy, partitioning instanceof FixedSizePartitions fixed ? String.valueOf(fixed.getSize())
				: partitioning instanceof ClassifiedPartitions classified ? classified.getClassifier() : null);
		partitionBy.setEnabled(groupable && partitioning != null && !(partitioning instanceof NoPartitions));

		String ordered = NavigatorDesign.getAnnotated(list, Presentation.ORDER);
		set(order, entry == null ? null : entry.getOrder());
		order.setMessage(ordered == null ? "as in the model" : ordered + ", from its annotation");
		order.setEnabled(editable && list.isMany());
	}

	private boolean isGroupedByDefault(EReference list) {
		String annotated = NavigatorDesign.getAnnotated(list, Presentation.GROUP);
		if (annotated != null) {
			return !"false".equalsIgnoreCase(annotated);
		}
		Boolean own = design.get(subject.listOwner(), P.getClassNavigation_GroupReferences());
		return NavigatorDesign.isGroupable(list) && (own != null ? own
				: design.getInherited(subject.listOwner(), P.getClassNavigation_GroupReferences()).value());
	}

	private String groupedFrom(EReference list) {
		return NavigatorDesign.getAnnotated(list, Presentation.GROUP) != null ? ", from its annotation"
				: NavigatorDesign.isGroupable(list) ? ", from " + subject.listOwner().getName() : "";
	}

	private void updateClass() {
		List<EClass> now = new ArrayList<>(subject.eClass().getEAllSuperTypes()).reversed();
		now.addFirst(subject.eClass());
		shownClasses = List.copyOf(now);
		String[] names = now.stream().map(EClass::getName).toArray(String[]::new);
		if (!List.of(names).equals(List.of(classes.getItems()))) {
			classes.setItems(names);
		}
		classes.select(shownClasses.indexOf(eClass));
		classSettings.forEach(ClassSetting::update);
		Inherited hidden = design.getInherited(eClass, P.getClassNavigation_Hidden());
		boolean above = hidden.value() && !hidden.from().equals(eClass.getName());
		inherits.setText(!design.isEditable(eClass) ? "Its package has no model file here, or one that can't be changed."
				: above ? "With " + hidden.from() + " hidden, all of its subclasses are. Choose it above to change that." : "");
		visible(inherits, !inherits.getText().isEmpty());

		List<FilterSettings> own = design.getFilters(eClass);
		if (filter != null && !own.contains(filter)) {
			filter = null;
		}
		String[] shown = own.stream().map(each -> String.valueOf(each.getName())).toArray(String[]::new);
		if (!List.of(shown).equals(List.of(filters.getItems()))) {
			filters.setItems(shown);
		}
		filters.setSelection(filter == null ? -1 : own.indexOf(filter));
		filters.setEnabled(design.isEditable(eClass));
		deleteFilter.setEnabled(filter != null);
		List<String> elsewhere = design.getInheritedFilters(eClass);
		inheritedFilters.setText("Also: " + String.join("; ", elsewhere) + ".");
		visible(inheritedFilters, !elsewhere.isEmpty());
		filterForm.show(document, filter);
		visible(filterForm.getControl(), filter != null);
	}

	/** Shows a value, which isn't set again until the user changes it. */
	private static void set(Text text, String value) {
		String shown = value == null ? "" : value;
		text.setData(shown);
		if (!text.getText().equals(shown)) {
			text.setText(shown);
		}
	}

	private static void visible(Control control, boolean visible) {
		control.setVisible(visible);
		((GridData) control.getLayoutData()).exclude = !visible;
	}

	private void layout() {
		area.layout(true, true);
		scrolled.setMinSize(area.computeSize(Math.max(scrolled.getClientArea().width, 1), SWT.DEFAULT));
	}

	Control getControl() {
		return scrolled;
	}

	void dispose() {
		filterForm.dispose();
	}
}
