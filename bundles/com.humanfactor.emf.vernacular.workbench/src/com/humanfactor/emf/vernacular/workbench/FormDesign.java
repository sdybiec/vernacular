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
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.impl.DynamicEObjectImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.ChangeCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.Field;
import com.humanfactor.emf.vernacular.model.Section;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.WizardPage;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * The pages of one class's form or new-object wizard, as an application's model
 * files have them now, and the commands that arrange them.
 * <p>
 * The pages needn't be the class's own: a class without any shows those of a
 * superclass, a form those of its wizard, and else pages made from the model.
 * The first change writes them to the file, in the same command. If they are
 * {@linkplain #isShared() shared}, each command takes whether to change them
 * where they are, for every class that shows them, or in a copy for this class.
 * <p>
 * It isn't updated: make another after the file changes. The result of a command
 * is the {@link Item} it was about.
 */
public final class FormDesign {

	/** A form for existing objects, or the wizard for new ones. */
	public enum Kind {
		FORM, WIZARD
	}

	/**
	 * A page, a section or a field.
	 *
	 * @param setting its page, section or field in the file, or for a feature that a
	 *                page lists, that page. It is in no file while the pages are
	 *                made from the model
	 * @param index   the position of a listed feature, or -1
	 */
	public record Item(EObject setting, int index) {

		public Item(EObject setting) {
			this(setting, -1);
		}

		/** Whether this is a feature that a page lists, which has no settings of its own. */
		public boolean isListed() {
			return index >= 0;
		}

		public boolean isPage() {
			return setting instanceof WizardPage && !isListed();
		}

		public boolean isSection() {
			return setting instanceof Section;
		}

		public boolean isField() {
			return isListed() || setting instanceof Field;
		}

		/** The feature or path a field shows, or {@code null} for a page or section. */
		public String getFeature() {
			return isListed() ? ((WizardPage) setting).getFeatures().get(index)
					: setting instanceof Field field ? field.getFeature() : null;
		}
	}

	private final Application application;
	private final EClass eClass;
	private final Kind kind;
	private EClass owner;
	private Kind ownerKind;
	private EList<WizardPage> written;
	private List<WizardPage> pages = List.of();
	private String mistake;

	/** @param eClass a class of one of the application's packages, as its model has it */
	public FormDesign(Application application, EClass eClass, Kind kind) {
		this.application = Objects.requireNonNull(application, "application");
		this.eClass = Objects.requireNonNull(eClass, "eClass");
		this.kind = Objects.requireNonNull(kind, "kind");
		owner = eClass;
		ownerKind = kind;
		find();
	}

	private void find() {
		List<EClass> classes = new ArrayList<>(eClass.getEAllSuperTypes());
		classes.add(eClass);
		for (EClass each : classes.reversed()) {
			for (Kind from : kind == Kind.FORM ? List.of(Kind.FORM, Kind.WIZARD) : List.of(Kind.WIZARD)) {
				EList<WizardPage> inFile = pagesOf(entryOf(each), from);
				String annotated = inFile != null && !inFile.isEmpty() ? null : annotation(each, from);
				if (inFile != null && !inFile.isEmpty()) {
					written = inFile;
					pages = inFile;
				} else if (annotated != null) {
					pages = parse(annotated, each, from);
				} else {
					continue;
				}
				owner = each;
				ownerKind = from;
				return;
			}
		}
		EObject object = new DynamicEObjectImpl(eClass);
		Initialization byDefault = Initialization.empty();
		pages = toFile(kind == Kind.FORM ? byDefault.getFormPages(object, null) : byDefault.getPages(object, null), eClass);
	}

	private static String annotation(EClass eClass, Kind kind) {
		EAnnotation annotation = eClass.getEAnnotation(Presentation.SOURCE);
		String pages = annotation == null ? null
				: annotation.getDetails().get(kind == Kind.FORM ? Initialization.FORM : Initialization.WIZARD);
		return pages == null || pages.isBlank() ? null : pages;
	}

	private List<WizardPage> parse(String annotated, EClass from, Kind fromKind) {
		try {
			Initialization parsed = Initialization.empty();
			return toFile(fromKind == Kind.FORM
					? parsed.form(from, annotated).getFormPages(new DynamicEObjectImpl(from), null)
					: Initialization.parse(annotated, from), from);
		} catch (IllegalArgumentException e) {
			mistake = e.getMessage();
			return List.of();
		}
	}

	/** Pages of features as they would be in a file; a single page needs no title to have the class's name. */
	private static List<WizardPage> toFile(List<Page> pages, EClass eClass) {
		List<WizardPage> made = new ArrayList<>();
		for (Page page : pages) {
			WizardPage filePage = VernacularFactory.eINSTANCE.createWizardPage();
			if (pages.size() > 1 || !page.title().equals(DisplayNames.name(eClass))) {
				filePage.setTitle(page.title());
			}
			page.features().forEach(feature -> filePage.getFeatures().add(feature.getName()));
			made.add(filePage);
		}
		return made;
	}

	// --- what there is

	public EClass getEClass() {
		return eClass;
	}

	public Kind getKind() {
		return kind;
	}

	/** The class whose pages these are: this one, or a superclass. */
	public EClass getOwner() {
		return owner;
	}

	/** Whether the pages are the owner's form's or its wizard's, which a form without pages shows. */
	public Kind getOwnerKind() {
		return ownerKind;
	}

	/** Whether the pages are in a file, rather than in the model's annotations or made from the model. */
	public boolean isWritten() {
		return written != null;
	}

	/** Whether other classes, or the class's wizard, show the same pages because they aren't this class's own. */
	public boolean isShared() {
		return owner != eClass || ownerKind != kind;
	}

	/** Whether shared pages can be changed where they are: their class is in a package with a file. */
	public boolean canChangeShared() {
		return isEditable(fileOf(owner));
	}

	/** What is wrong with the annotation that has the pages, or {@code null}. */
	public String getMistake() {
		return mistake;
	}

	/** The class's pages, in order. */
	public List<Item> getPages() {
		return pages.stream().map(Item::new).toList();
	}

	/** The fields that a page lists and its sections, or a section's fields. */
	public static List<Item> getChildren(Item item) {
		List<Item> children = new ArrayList<>();
		if (item.isPage()) {
			WizardPage page = (WizardPage) item.setting();
			for (int i = 0; i < page.getFeatures().size(); i++) {
				children.add(new Item(page, i));
			}
			page.getSections().forEach(section -> children.add(new Item(section)));
		} else if (item.setting() instanceof Section section) {
			section.getFields().forEach(field -> children.add(new Item(field)));
		}
		return children;
	}

	/** The page or section that something is in, or {@code null} for a page. */
	public static Item getParent(Item item) {
		if (item.isListed()) {
			return new Item(item.setting());
		}
		return item.isPage() || item.setting().eContainer() == null ? null : new Item(item.setting().eContainer());
	}

	/** Every field, page by page. */
	public List<Item> getFields() {
		List<Item> fields = new ArrayList<>();
		for (Item page : getPages()) {
			for (Item child : getChildren(page)) {
				if (child.isField()) {
					fields.add(child);
				} else {
					fields.addAll(getChildren(child));
				}
			}
		}
		return fields;
	}

	/** The features that the form or wizard could show and doesn't, in the model's order. */
	public List<EStructuralFeature> getUnplaced() {
		Set<String> placed = new HashSet<>();
		getFields().stream().map(Item::getFeature).filter(Objects::nonNull).forEach(name -> placed.add(name.strip()));
		return eClass.getEAllStructuralFeatures().stream()
				.filter(feature -> accepts(feature) && !placed.contains(feature.getName())).toList();
	}

	/** Whether the form or wizard can have a field for a feature, by the rules files are checked by. */
	public boolean accepts(EStructuralFeature feature) {
		return kind == Kind.FORM ? Initialization.shownOnForms(feature) : Initialization.fillsInPage(feature);
	}

	/** The positions of a page, of what is in it, and of a field in a section, that lead to an item; empty if it isn't here. */
	public List<Integer> pathOf(Item item) {
		List<Integer> path = new ArrayList<>();
		Item at = item;
		while (at != null) {
			Item parent = getParent(at);
			int index = (parent == null ? getPages() : getChildren(parent)).indexOf(at);
			if (index < 0) {
				return List.of();
			}
			path.addFirst(index);
			at = parent;
		}
		return path;
	}

	/** The item that positions lead to, or the last one on the way there is; {@code null} if there is none. */
	public Item at(List<Integer> path) {
		Item found = null;
		List<Item> among = getPages();
		for (int index : path) {
			if (index >= among.size()) {
				break;
			}
			found = among.get(index);
			among = getChildren(found);
		}
		return found;
	}

	// --- changing it

	/**
	 * Adds a page after the one something is on, or at the end for {@code null}.
	 *
	 * @param shared whether to change shared pages where they are, rather than in
	 *               a copy for this class; it makes no difference to pages that
	 *               aren't shared
	 */
	public Command newPage(Item after, boolean shared) {
		return change("New Page", after, shared, (list, item) -> {
			WizardPage page = VernacularFactory.eINSTANCE.createWizardPage();
			page.setTitle("New Page");
			list.add(item == null ? list.size() : list.indexOf(pageOf(item)) + 1, page);
			return new Item(page);
		});
	}

	/** Adds a section to a page, or after the section something is or is in. */
	public Command newSection(Item where, boolean shared) {
		if (where == null) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("New Section", where, shared, (list, item) -> {
			Section section = VernacularFactory.eINSTANCE.createSection();
			section.setTitle("New Section");
			insertSection(section, item, false);
			return new Item(section);
		});
	}

	/** Adds a field for a feature: at the end of a page or section, or after a field; on a first page if there is none. */
	public Command place(EStructuralFeature feature, Item where, boolean shared) {
		return place(feature, where, false, shared);
	}

	/** Adds a field for a feature, before a field rather than after it if so asked. */
	public Command place(EStructuralFeature feature, Item where, boolean before, boolean shared) {
		if (!accepts(feature)) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("Add " + DisplayNames.name(feature), where, shared, (list, item) -> {
			Item at = item;
			if (at == null) {
				if (list.isEmpty()) {
					list.add(VernacularFactory.eINSTANCE.createWizardPage());
				}
				at = new Item(list.getLast());
			}
			return insertField(feature.getName(), null, at, before);
		});
	}

	/**
	 * What something would be put before, after or in, if it were dropped on another
	 * thing: a page goes beside pages, a section beside sections or in a page, and a
	 * field beside fields or in a section or page.
	 *
	 * @param dragged an {@link Item}, or a feature to place
	 */
	public static Item targetOf(Object dragged, Item over) {
		Item target = over;
		if (dragged instanceof Item item && !item.isField()) {
			while (target != null && (target.isField() || item.isPage() && target.isSection())) {
				target = getParent(target);
			}
		}
		return target;
	}

	/** Whether something dropped on another thing goes before or after it, rather than in it. */
	public static boolean isBeside(Object dragged, Item target) {
		return dragged instanceof Item item && (item.isPage() ? target.isPage() : item.isSection() && target.isSection())
				|| target.isField();
	}

	/**
	 * Whether something can be dropped there, and it would change anything.
	 *
	 * @param before whether it goes before the target rather than after it, if it
	 *               {@linkplain #isBeside goes beside} it
	 */
	public boolean canDrop(Object dragged, Item target, boolean before) {
		if (dragged instanceof EStructuralFeature feature) {
			return accepts(feature);
		}
		if (!(dragged instanceof Item item) || !canMove(item, target)) {
			return false;
		}
		if (!isBeside(item, target)) {
			List<Item> there = getChildren(target);
			return there.isEmpty() || !there.getLast().equals(item);
		}
		List<Item> among = siblings(target);
		int from = among.indexOf(item);
		int to = among.indexOf(target) + (before ? 0 : 1);
		return from < 0 || to != from && to != from + 1;
	}

	/** Whether something can be moved to where something else is. */
	public boolean canMove(Item item, Item to) {
		if (item == null || to == null || item.equals(to)) {
			return false;
		}
		for (Item at = to; at != null; at = getParent(at)) {
			if (at.equals(item)) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Moves a page after the one something is on; a section to the end of a page,
	 * or after the section something is or is in; a field to the end of a page or
	 * section, or after a field.
	 */
	public Command move(Item item, Item to, boolean shared) {
		return move(item, to, false, shared);
	}

	/** Moves something, before what it goes beside rather than after it if so asked. */
	public Command move(Item item, Item to, boolean before, boolean shared) {
		if (!canMove(item, to) || pathOf(item).isEmpty()) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("Move", List.of(item, to), shared, (list, items) -> move(list, items.get(0), items.get(1), before));
	}

	private static Item move(EList<WizardPage> list, Item item, Item to, boolean before) {
		if (item.isPage()) {
			WizardPage page = (WizardPage) item.setting();
			WizardPage after = pageOf(to);
			list.remove(page);
			list.add(list.indexOf(after) + (before ? 0 : 1), page);
			return item;
		}
		if (item.isSection()) {
			Section section = (Section) item.setting();
			remove(section);
			insertSection(section, to, before);
			return item;
		}
		String name = item.getFeature();
		Item target = to;
		if (item.isListed()) {
			WizardPage page = (WizardPage) item.setting();
			page.getFeatures().remove(item.index());
			if (to.isListed() && to.setting() == page && to.index() > item.index()) {
				target = new Item(page, to.index() - 1);
			}
			return insertField(name, null, target, before);
		}
		Field field = (Field) item.setting();
		remove(field);
		return insertField(name, field, target, before);
	}

	/** Whether something can change places with the one before or after it. */
	public boolean canShift(Item item, boolean up) {
		if (item == null) {
			return false;
		}
		List<Item> among = siblings(item);
		int to = among.indexOf(item) + (up ? -1 : 1);
		return among.contains(item) && to >= 0 && to < among.size() && among.get(to).isField() == item.isField();
	}

	/** Has something change places with the one before or after it, within its page or section. */
	public Command shift(Item item, boolean up, boolean shared) {
		if (!canShift(item, up)) {
			return UnexecutableCommand.INSTANCE;
		}
		return change(up ? "Move Up" : "Move Down", item, shared, (list, found) -> {
			int by = up ? -1 : 1;
			if (found.isListed()) {
				((WizardPage) found.setting()).getFeatures().move(found.index() + by, found.index());
				return new Item(found.setting(), found.index() + by);
			}
			EList<EObject> among = listOf(list, found.setting());
			among.move(among.indexOf(found.setting()) + by, found.setting());
			return found;
		});
	}

	/** Removes a page, section or field. */
	public Command delete(Item item, boolean shared) {
		if (item == null) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("Delete", item, shared, (list, found) -> {
			Item parent = getParent(found);
			EObject entry = pageOf(found).eContainer();
			if (found.isListed()) {
				((WizardPage) found.setting()).getFeatures().remove(found.index());
			} else {
				listOf(list, found.setting()).remove(found.setting());
			}
			if (list.isEmpty()) {
				removeIfEmpty(entry);
			}
			return parent;
		});
	}

	/** Whether something has settings to change in the file as it is: {@link #customize} gives it some. */
	public boolean isCustomized(Item item) {
		return isWritten() && !item.isListed();
	}

	/**
	 * Gives something settings of its own in the file: writes the pages if they
	 * aren't there, and makes a page's list of features a section of fields for a
	 * feature that is listed.
	 */
	public Command customize(Item item, boolean shared) {
		if (item == null || isCustomized(item) && (shared || !isShared())) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("Customize", item, shared, (list, found) -> found.isListed()
				? new Item(toSection((WizardPage) found.setting()).getFields().get(found.index()))
				: found);
	}

	/** Whether the class has pages of its own in the file for this. */
	public boolean canReset() {
		return isWritten() && !isShared();
	}

	/** Removes the class's own pages, so it shows a superclass's, its wizard's or those made from the model again. */
	public Command reset() {
		if (!canReset() || !isEditable(fileOf(eClass))) {
			return UnexecutableCommand.INSTANCE;
		}
		return new Change("Reset to Default", () -> {
			EObject entry = entryOf(eClass);
			written.clear();
			removeIfEmpty(entry);
			return null;
		});
	}

	private static void removeIfEmpty(EObject entry) {
		if (entry != null && SettingsIndex.isEmpty(entry)) {
			EcoreUtil.remove(entry);
		}
	}

	/** Changes the pages, given those in the file and what an item is among them. */
	private interface Edit<T> {
		Item apply(EList<WizardPage> pages, T found);
	}

	private Command change(String text, Item item, boolean shared, Edit<Item> edit) {
		return change(text, item == null ? List.of() : List.of(item), shared,
				(list, found) -> edit.apply(list, found.isEmpty() ? null : found.get(0)));
	}

	private Command change(String text, List<Item> items, boolean shared, Edit<List<Item>> edit) {
		boolean there = shared || !isShared();
		EClass changed = there ? owner : eClass;
		Kind changedKind = there ? ownerKind : kind;
		List<List<Integer>> paths = items.stream().map(this::pathOf).toList();
		if (!isEditable(fileOf(changed)) || paths.stream().anyMatch(List::isEmpty)) {
			return UnexecutableCommand.INSTANCE;
		}
		return new Change(text, () -> {
			if (!there || written == null) {
				EList<WizardPage> list = pagesOf(entryFor(changed), changedKind);
				list.addAll(EcoreUtil.copyAll(pages));
				written = list;
				pages = list;
				owner = changed;
				ownerKind = changedKind;
			}
			return edit.apply(written, paths.stream().map(this::at).toList());
		});
	}

	/** One undoable change to the application's files, with the item it was about as its result. */
	private final class Change extends ChangeCommand {

		private final Supplier<Item> change;
		private Item result;

		Change(String text, Supplier<Item> change) {
			super(List.copyOf(ApplicationIcons.filesOf(application)));
			this.change = change;
			setLabel(text);
		}

		@Override
		protected void doExecute() {
			result = change.get();
		}

		@Override
		public Collection<?> getResult() {
			return result == null ? List.of() : List.of(result);
		}

		@Override
		public Collection<?> getAffectedObjects() {
			return result == null ? List.of() : List.of(result.setting());
		}
	}

	private static WizardPage pageOf(Item item) {
		EObject at = item.setting();
		while (!(at instanceof WizardPage)) {
			at = at.eContainer();
		}
		return (WizardPage) at;
	}

	private List<Item> siblings(Item item) {
		Item parent = getParent(item);
		return parent == null ? getPages() : getChildren(parent);
	}

	@SuppressWarnings("unchecked")
	private static EList<EObject> listOf(EList<WizardPage> pages, EObject setting) {
		return setting instanceof WizardPage ? (EList<EObject>) (EList<?>) pages
				: (EList<EObject>) setting.eContainer().eGet(setting.eContainmentFeature());
	}

	private static void remove(EObject setting) {
		EcoreUtil.remove(setting);
	}

	private static void insertSection(Section section, Item at, boolean before) {
		WizardPage page = pageOf(at);
		EObject setting = at.setting() instanceof Field field ? field.eContainer() : at.setting();
		int index = setting instanceof Section after ? page.getSections().indexOf(after) + (before ? 0 : 1)
				: at.isListed() ? 0 : page.getSections().size();
		page.getSections().add(index, section);
	}

	/**
	 * Adds a field: to a page's list if that can say it, else to a section.
	 *
	 * @param field  its settings, or {@code null} if it has none
	 * @param before whether it goes before a field rather than after it
	 */
	private static Item insertField(String name, Field field, Item at, boolean before) {
		boolean plain = field == null || isPlain(field);
		if (at.isListed() || at.isPage() && ((WizardPage) at.setting()).getSections().isEmpty()) {
			WizardPage page = (WizardPage) at.setting();
			int index = at.isListed() ? at.index() + (before ? 0 : 1) : page.getFeatures().size();
			if (plain) {
				page.getFeatures().add(index, name);
				return new Item(page, index);
			}
			Section section = toSection(page);
			section.getFields().add(index, field);
			return new Item(field);
		}
		Section section;
		int index;
		if (at.setting() instanceof Field after) {
			section = (Section) after.eContainer();
			index = section.getFields().indexOf(after) + (before ? 0 : 1);
		} else {
			section = at.setting() instanceof WizardPage page ? page.getSections().getLast() : (Section) at.setting();
			index = section.getFields().size();
		}
		Field added = field;
		if (added == null) {
			added = VernacularFactory.eINSTANCE.createField();
			added.setFeature(name);
		}
		section.getFields().add(index, added);
		return new Item(added);
	}

	/** Whether a field says nothing but its feature, so that a page can list it. */
	private static boolean isPlain(Field field) {
		return field.getFeature() != null && !field.getFeature().contains(".") && !field.getFeature().strip().startsWith("^")
				&& field.eClass().getEAllAttributes().stream()
						.noneMatch(each -> !"feature".equals(each.getName()) && field.eIsSet(each));
	}

	/** Makes the features a page lists an untitled section of fields, its first. */
	private static Section toSection(WizardPage page) {
		Section section = VernacularFactory.eINSTANCE.createSection();
		for (String name : page.getFeatures()) {
			Field field = VernacularFactory.eINSTANCE.createField();
			field.setFeature(name);
			section.getFields().add(field);
		}
		page.getFeatures().clear();
		page.getSections().add(0, section);
		return section;
	}

	// --- the files

	private VernacularModel fileOf(EClass described) {
		return ApplicationDesign.packagesOf(application).stream()
				.filter(each -> each.getDescribed() == described.getEPackage()).map(DomainPackage::getFile)
				.filter(Objects::nonNull).findFirst().orElse(null);
	}

	private static boolean isEditable(VernacularModel file) {
		if (file == null) {
			return false;
		}
		EditingDomain domain = AdapterFactoryEditingDomain.getEditingDomainFor(file);
		return domain == null || file.eResource() == null || !domain.isReadOnly(file.eResource());
	}

	/** A class's entry in its package's file, the last if there are several, whose pages win; or {@code null}. */
	private ClassForms entryOf(EClass described) {
		VernacularModel file = fileOf(described);
		if (file == null) {
			return null;
		}
		List<ClassForms> entries = file.getForms().stream().filter(each -> described.getName().equals(each.getName()))
				.toList();
		return entries.isEmpty() ? null : entries.getLast();
	}

	private ClassForms entryFor(EClass described) {
		ClassForms entry = entryOf(described);
		if (entry == null) {
			entry = VernacularFactory.eINSTANCE.createClassForms();
			entry.setName(described.getName());
			fileOf(described).getForms().add(entry);
		}
		return entry;
	}

	private static EList<WizardPage> pagesOf(ClassForms entry, Kind kind) {
		return entry == null ? null : kind == Kind.FORM ? entry.getForm() : entry.getWizard();
	}
}
