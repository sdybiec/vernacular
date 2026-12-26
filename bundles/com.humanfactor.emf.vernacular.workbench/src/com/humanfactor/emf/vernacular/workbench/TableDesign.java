/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.edit.DefaultColumns;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.LabelColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/**
 * The columns of a table of one class's objects, or of the tree-table below one
 * of them, as an application's model files have them now, and the commands that
 * arrange them.
 * <p>
 * The columns needn't be the class's own: a class without any shows those of a
 * superclass, and else columns made from the model. The first change writes them
 * to the file, in the same command. If they are {@linkplain #isShared() a
 * superclass's}, each command takes whether to change them there, for every class
 * that shows them, or in a copy for this class.
 * <p>
 * It isn't updated: make another after the file changes. The result of a command
 * is the {@link Column} it was about.
 */
public final class TableDesign {

	/** A table of the class's objects, or a tree-table of what is below one of them. */
	public enum Kind {
		TABLE, TREE
	}

	private final Application application;
	private final EClass eClass;
	private final Kind kind;
	private EClass owner;
	private EList<Column> written;
	private List<Column> columns;

	/** @param eClass a class of one of the application's packages, as its model has it */
	public TableDesign(Application application, EClass eClass, Kind kind) {
		this.application = Objects.requireNonNull(application, "application");
		this.eClass = Objects.requireNonNull(eClass, "eClass");
		this.kind = Objects.requireNonNull(kind, "kind");
		owner = eClass;
		find();
	}

	/** As the application finds them: a file's come before any annotation. */
	private void find() {
		List<EClass> classes = new ArrayList<>(eClass.getEAllSuperTypes());
		classes.add(eClass);
		for (EClass each : classes.reversed()) {
			EList<Column> inFile = columnsOf(entryOf(each));
			if (inFile != null && !inFile.isEmpty()) {
				owner = each;
				written = inFile;
				columns = inFile;
				return;
			}
		}
		for (EClass each : classes.reversed()) {
			String annotated = EcoreUtil.getAnnotation(each, Presentation.SOURCE, kind == Kind.TABLE ? "columns" : "treeColumns");
			if (annotated != null) {
				owner = each;
				columns = parse(annotated);
				return;
			}
		}
		columns = new ArrayList<>(List.of(VernacularFactory.eINSTANCE.createLabelColumn()));
		(kind == Kind.TABLE ? DefaultColumns.of(eClass) : DefaultColumns.below(eClass))
				.forEach(feature -> columns.add(column(feature.getName())));
	}

	private static List<Column> parse(String annotated) {
		List<Column> parsed = new ArrayList<>();
		for (String name : annotated.split(",")) {
			if (!name.isBlank()) {
				parsed.add(name.strip().equals("label") ? VernacularFactory.eINSTANCE.createLabelColumn() : column(name.strip()));
			}
		}
		return parsed;
	}

	private static Column column(String feature) {
		FeatureColumn column = VernacularFactory.eINSTANCE.createFeatureColumn();
		column.setFeature(feature);
		return column;
	}

	// --- what there is

	public EClass getEClass() {
		return eClass;
	}

	public Kind getKind() {
		return kind;
	}

	/** The class whose columns these are: this one, or a superclass. */
	public EClass getOwner() {
		return owner;
	}

	/** Whether the columns are in a file, rather than in the model's annotations or made from the model. */
	public boolean isWritten() {
		return written != null;
	}

	/** Whether the columns are a superclass's, which other classes show too. */
	public boolean isShared() {
		return owner != eClass;
	}

	/** Whether shared columns can be changed where they are: their class is in a package with a file. */
	public boolean canChangeShared() {
		return ApplicationDesign.isEditable(fileOf(owner));
	}

	/** The columns, in order. They are in no file while they are made from the model. */
	public List<Column> getColumns() {
		return List.copyOf(columns);
	}

	/** The classes the rows can be of: this one, or for a tree-table those below it. */
	public List<EClass> getRowClasses() {
		return kind == Kind.TABLE ? List.of(eClass) : ModelPackages.descendants(eClass);
	}

	/** Whether a column shows the objects' labels. */
	public boolean hasLabel() {
		return columns.stream().anyMatch(LabelColumn.class::isInstance);
	}

	/**
	 * The attributes and non-containment references that could have a column and
	 * don't, in the model's order; for a tree-table, once per name.
	 */
	public List<EStructuralFeature> getUnplaced() {
		Set<String> placed = new HashSet<>();
		for (Column column : columns) {
			if (column instanceof FeatureColumn feature && feature.getFeature() != null) {
				placed.add(feature.getFeature().strip());
			}
		}
		Map<String, EStructuralFeature> unplaced = new LinkedHashMap<>();
		for (EClass rowClass : getRowClasses()) {
			for (EStructuralFeature feature : rowClass.getEAllStructuralFeatures()) {
				if (!placed.contains(feature.getName()) && isShowable(feature)) {
					unplaced.putIfAbsent(feature.getName(), feature);
				}
			}
		}
		return List.copyOf(unplaced.values());
	}

	private static boolean isShowable(EStructuralFeature feature) {
		return feature.getEContainingClass() != EcorePackage.Literals.EOBJECT
				&& !(feature instanceof EReference reference && (reference.isContainment() || reference.isContainer()));
	}

	// --- changing it

	/**
	 * Adds a column for a feature.
	 *
	 * @param beside the column it goes beside, or {@code null} for the end
	 * @param before whether it goes before that one rather than after it
	 * @param shared whether to change a superclass's columns there, rather than in a
	 *               copy for this class; it makes no difference to the class's own
	 */
	public Command place(EStructuralFeature feature, Column beside, boolean before, boolean shared) {
		return getUnplaced().contains(feature)
				? add("Add " + DisplayNames.name(feature), () -> column(feature.getName()), beside, before, shared)
				: UnexecutableCommand.INSTANCE;
	}

	/** Adds the column of the objects' labels, if there is none. */
	public Command newLabel(Column beside, boolean shared) {
		return hasLabel() ? UnexecutableCommand.INSTANCE
				: add("New Label Column", VernacularFactory.eINSTANCE::createLabelColumn, beside, beside == null, shared);
	}

	/** Adds a column whose feature or path is still to be given in its settings. */
	public Command newColumn(Column beside, boolean shared) {
		return add("New Column", VernacularFactory.eINSTANCE::createFeatureColumn, beside, false, shared);
	}

	private Command add(String text, Supplier<Column> column, Column beside, boolean before, boolean shared) {
		return change(text, beside == null ? List.of() : List.of(beside), shared, (list, found) -> {
			Column added = column.get();
			list.add(found.isEmpty() ? list.size() : list.indexOf(found.get(0)) + (before ? 0 : 1), added);
			return added;
		});
	}

	/** Whether a column can go beside another, and that would change anything. */
	public boolean canMove(Column column, Column beside, boolean before) {
		int from = columns.indexOf(column);
		int at = columns.indexOf(beside);
		int to = at + (before ? 0 : 1);
		return from >= 0 && at >= 0 && to != from && to != from + 1;
	}

	/** Moves a column beside another. */
	public Command move(Column column, Column beside, boolean before, boolean shared) {
		return !canMove(column, beside, before) ? UnexecutableCommand.INSTANCE
				: change("Move Column", List.of(column, beside), shared, (list, found) -> {
					list.remove(found.get(0));
					list.add(list.indexOf(found.get(1)) + (before ? 0 : 1), found.get(0));
					return found.get(0);
				});
	}

	/** Has a column change places with the one before or after it. */
	public Command shift(Column column, boolean left, boolean shared) {
		int to = columns.indexOf(column) + (left ? -1 : 1);
		return !columns.contains(column) || to < 0 || to >= columns.size() ? UnexecutableCommand.INSTANCE
				: move(column, columns.get(to), left, shared);
	}

	/** Sets how wide a column is, or with 0 has it be as wide as usual. */
	public Command setWidth(Column column, int width, boolean shared) {
		return !columns.contains(column) || width < 0 || width == column.getWidth() ? UnexecutableCommand.INSTANCE
				: change("Set Width", List.of(column), shared, (list, found) -> {
					found.get(0).setWidth(width);
					return found.get(0);
				});
	}

	/** Removes a column. The last one can't be: a class without columns has those made from the model. */
	public Command delete(Column column, boolean shared) {
		return !columns.contains(column) || columns.size() == 1 ? UnexecutableCommand.INSTANCE
				: change("Delete Column", List.of(column), shared, (list, found) -> {
					int index = list.indexOf(found.get(0));
					list.remove(index);
					return list.get(Math.min(index, list.size() - 1));
				});
	}

	/** Writes the columns to the file as they are, so that one's settings can be changed there. */
	public Command customize(Column column, boolean shared) {
		return !columns.contains(column) || isWritten() && (shared || !isShared()) ? UnexecutableCommand.INSTANCE
				: change("Customize", List.of(column), shared, (list, found) -> found.get(0));
	}

	/** Whether the class has columns of its own in the file. */
	public boolean canReset() {
		return isWritten() && !isShared();
	}

	/** Removes the class's own columns, so it shows a superclass's or those made from the model again. */
	public Command reset() {
		if (!canReset() || !ApplicationDesign.isEditable(fileOf(eClass))) {
			return UnexecutableCommand.INSTANCE;
		}
		return new Change("Reset to Default", () -> {
			for (ClassTables entry : entriesOf(eClass)) {
				columnsOf(entry).clear();
				if (SettingsIndex.isEmpty(entry)) {
					EcoreUtil.remove(entry);
				}
			}
			return null;
		});
	}

	/** Changes the columns, given those in the file and the ones it is about among them. */
	private interface Edit {
		Column apply(EList<Column> columns, List<Column> found);
	}

	private Command change(String text, List<Column> about, boolean shared, Edit edit) {
		EClass changed = shared ? owner : eClass;
		List<Integer> places = about.stream().map(columns::indexOf).toList();
		if (!ApplicationDesign.isEditable(fileOf(changed)) || places.contains(-1)) {
			return UnexecutableCommand.INSTANCE;
		}
		return new Change(text, () -> {
			if (written == null || changed != owner) {
				EList<Column> list = columnsOf(entryFor(changed));
				list.addAll(EcoreUtil.copyAll(columns));
				written = list;
				columns = list;
				owner = changed;
			}
			return edit.apply(written, places.stream().map(written::get).toList());
		});
	}

	private final class Change extends FilesChange<Column> {

		Change(String text, Supplier<Column> change) {
			super(application, text, change);
		}

		@Override
		public Collection<?> getAffectedObjects() {
			return getResult();
		}
	}

	// --- the files

	private VernacularModel fileOf(EClass described) {
		return ApplicationDesign.fileOf(application, described.getEPackage());
	}

	private List<ClassTables> entriesOf(EClass described) {
		VernacularModel file = fileOf(described);
		return file == null ? List.of()
				: file.getTables().stream().filter(each -> described.getName().equals(each.getName())).toList();
	}

	/** A class's entry: if there are several, the last that has columns, whose columns win; or {@code null}. */
	private ClassTables entryOf(EClass described) {
		List<ClassTables> entries = entriesOf(described);
		return entries.reversed().stream().filter(each -> !columnsOf(each).isEmpty()).findFirst()
				.orElse(entries.isEmpty() ? null : entries.getLast());
	}

	private ClassTables entryFor(EClass described) {
		ClassTables entry = entryOf(described);
		if (entry == null) {
			entry = VernacularFactory.eINSTANCE.createClassTables();
			entry.setName(described.getName());
			fileOf(described).getTables().add(entry);
		}
		return entry;
	}

	private EList<Column> columnsOf(ClassTables entry) {
		return entry == null ? null : kind == Kind.TABLE ? entry.getColumns() : entry.getTreeColumns();
	}
}
