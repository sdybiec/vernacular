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
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassifiedPartitions;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.FixedSizePartitions;
import com.humanfactor.emf.vernacular.model.Grouping;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.Partitioning;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/**
 * An application's navigator, as its model files have it now, and the commands
 * that arrange it: the tabs of one root class, how each list is grouped,
 * partitioned and ordered, and what each class hides.
 * <p>
 * The tabs needn't be in the file: without any there is one for each list in the
 * root, or those of the model's annotations. The first change to them writes
 * them to the file, in the same command. Classes and features are the model's
 * own, not a preview's copies.
 * <p>
 * It isn't updated: make another after the file changes. The result of a command
 * on the tabs is the {@link Place} it was about.
 */
public final class NavigatorDesign {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	/** The number of the place for the lists that no tab shows. */
	public static final int NO_TAB = -1;

	/** How many values a partition is given to hold at first. */
	public static final int USUAL_SIZE = 100;

	/**
	 * A tab, or a list on one.
	 *
	 * @param tab  the tab's position, or {@link #NO_TAB}
	 * @param list a containment reference of the root class, or {@code null} for the
	 *             tab itself
	 */
	public record Place(int tab, EReference list) {

		public Place(int tab) {
			this(tab, null);
		}

		public boolean isTab() {
			return list == null;
		}

		/** Whether this is where the lists are that no tab shows, or one of them. */
		public boolean isLeftOut() {
			return tab == NO_TAB;
		}
	}

	/**
	 * What a setting is without a value of its own.
	 *
	 * @param from the superclass it is inherited from, or the class whose
	 *             annotation has it; {@code null} if nothing says anything
	 */
	public record Inherited(boolean value, String from) {
	}

	private final Application application;
	private final EClass root;
	private List<NavigatorTab> tabs = List.of();
	private boolean written;
	private boolean annotated;
	private String mistake;

	/** @param root the class of the object at the top of the application's documents, as its model has it */
	public NavigatorDesign(Application application, EClass root) {
		this.application = Objects.requireNonNull(application, "application");
		this.root = Objects.requireNonNull(root, "root");
		ClassNavigation entry = getSettings(root);
		String annotation = annotation(root, NavigatorTabs.NAVIGATOR);
		if (entry != null && !entry.getTabs().isEmpty()) {
			written = true;
			tabs = entry.getTabs();
		} else if (annotation != null) {
			annotated = true;
			try {
				tabs = NavigatorTabs.parse(annotation, root).stream().map(tab -> tab(tab.title(), tab.references())).toList();
			} catch (IllegalArgumentException e) {
				mistake = e.getMessage();
			}
		} else {
			tabs = root.getEAllContainments().stream().map(list -> tab(null, List.of(list))).toList();
		}
	}

	/** A tab as it would be in a file; one named after its first list needs no title. */
	private static NavigatorTab tab(String title, List<EReference> lists) {
		NavigatorTab tab = VernacularFactory.eINSTANCE.createNavigatorTab();
		if (title != null && !title.equals(DisplayNames.name(lists.get(0)))) {
			tab.setTitle(title);
		}
		lists.forEach(list -> tab.getReferences().add(list.getName()));
		return tab;
	}

	// --- the tabs

	/** The application whose navigator it is. */
	public Application getApplication() {
		return application;
	}

	public EClass getRoot() {
		return root;
	}

	/** Whether the tabs are in the file, rather than in the model's annotations or made from the model. */
	public boolean isWritten() {
		return written;
	}

	/** Whether the tabs are those of the model's annotations. */
	public boolean isAnnotated() {
		return annotated;
	}

	/** What is wrong with the annotation that has the tabs, or {@code null}. */
	public String getMistake() {
		return mistake;
	}

	/** Every tab, in order, also one with nothing to show, which the application leaves out. */
	public List<Place> getTabs() {
		List<Place> places = new ArrayList<>();
		for (int i = 0; i < tabs.size(); i++) {
			places.add(new Place(i));
		}
		return places;
	}

	/** The lists on a tab, or for {@link #NO_TAB} those on none, in the model's order. Names with mistakes are left out. */
	public List<Place> getLists(int tab) {
		List<EReference> lists;
		if (tab == NO_TAB) {
			lists = root.getEAllContainments().stream()
					.filter(list -> tabs.stream().noneMatch(each -> each.getReferences().contains(list.getName()))).toList();
		} else {
			lists = tabs.get(tab).getReferences().stream().map(this::list).filter(Objects::nonNull).toList();
		}
		return lists.stream().map(list -> new Place(tab, list)).toList();
	}

	private EReference list(String name) {
		return root.getEStructuralFeature(name) instanceof EReference reference && reference.isContainment() ? reference
				: null;
	}

	/** Whether there is such a tab, or such a list on it. */
	public boolean has(Place place) {
		return place != null && (place.isTab() ? place.tab() >= 0 && place.tab() < tabs.size()
				: place.tab() < tabs.size() && getLists(place.tab()).contains(place));
	}

	/** The title a tab is written with, or {@code null} if it is named after its first list. */
	public String getOwnTitle(int tab) {
		return blankToNull(tabs.get(tab).getTitle());
	}

	/** What a tab is called. */
	public String getTitle(int tab) {
		String own = getOwnTitle(tab);
		List<Place> lists = getLists(tab);
		return own != null ? own : lists.isEmpty() ? "Tab " + (tab + 1) : DisplayNames.name(lists.get(0).list());
	}

	/** A tab's settings in the file, or {@code null} while they aren't there. */
	public NavigatorTab getSetting(int tab) {
		return written && tab >= 0 && tab < tabs.size() ? tabs.get(tab) : null;
	}

	/** Where a tab is that is in the file, or {@code null} if it isn't one of these. */
	public Place placeOf(NavigatorTab setting) {
		return written && tabs.contains(setting) ? new Place(tabs.indexOf(setting)) : null;
	}

	// --- changing the tabs

	/** Adds a tab after the one something is on, or at the end. It shows nothing until a list is moved to it. */
	public Command newTab(Place after) {
		return change("New Tab", list -> {
			NavigatorTab tab = VernacularFactory.eINSTANCE.createNavigatorTab();
			tab.setTitle("New Tab");
			int index = has(after) && !after.isLeftOut() ? after.tab() + 1 : list.size();
			list.add(index, tab);
			return new Place(index);
		});
	}

	/** Gives a tab a title; without one it is named after its first list. */
	public Command rename(Place tab, String title) {
		if (!has(tab)) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("Rename Tab", list -> {
			list.get(tab.tab()).setTitle(blankToNull(title));
			return new Place(tab.tab());
		});
	}

	/** Has a tab change places with the one before or after it, or a list with the one beside it on its tab. */
	public Command shift(Place place, boolean up) {
		if (!has(place) || place.isLeftOut()) {
			return UnexecutableCommand.INSTANCE;
		}
		List<Place> among = place.isTab() ? getTabs() : getLists(place.tab());
		int to = among.indexOf(place) + (up ? -1 : 1);
		return to < 0 || to >= among.size() ? UnexecutableCommand.INSTANCE
				: move(up ? "Move Up" : "Move Down", place, among.get(to), up);
	}

	/**
	 * Moves a tab beside the one something is on, or a list to the end of a tab or
	 * beside another list. A list moved to where those are that no tab shows is
	 * taken off its tab. A tab whose last list goes is removed.
	 *
	 * @param before whether it goes before what it goes beside, rather than after it
	 */
	public Command move(Place place, Place to, boolean before) {
		return move("Move", place, to, before);
	}

	private Command move(String text, Place place, Place to, boolean before) {
		if (!has(place) || to == null || !to.equals(new Place(NO_TAB)) && !has(to)
				|| place.isTab() && to.isLeftOut()) {
			return UnexecutableCommand.INSTANCE;
		}
		return change(text, list -> place.isTab() ? moveTab(list, place.tab(), to.tab(), before)
				: moveList(list, place, to, before));
	}

	private static Place moveTab(List<NavigatorTab> list, int tab, int beside, boolean before) {
		NavigatorTab moved = list.get(tab);
		if (tab != beside) {
			NavigatorTab other = list.get(beside);
			list.remove(moved);
			list.add(list.indexOf(other) + (before ? 0 : 1), moved);
		}
		return new Place(list.indexOf(moved));
	}

	private static Place moveList(List<NavigatorTab> list, Place place, Place to, boolean before) {
		String name = place.list().getName();
		NavigatorTab from = place.isLeftOut() ? null : list.get(place.tab());
		NavigatorTab target = to.isLeftOut() ? null : list.get(to.tab());
		if (from == target && place.equals(to)) {
			return place;
		}
		if (from != null) {
			from.getReferences().remove(name);
		}
		if (target != null) {
			target.getReferences().remove(name);
			int beside = to.isTab() ? -1 : target.getReferences().indexOf(to.list().getName());
			target.getReferences().add(beside < 0 ? target.getReferences().size() : beside + (before ? 0 : 1), name);
		}
		if (from != null && from.getReferences().isEmpty()) {
			list.remove(from);
		}
		return new Place(target == null ? NO_TAB : list.indexOf(target), place.list());
	}

	/** Removes a tab, whose lists are then on none, or takes a list off its tab. */
	public Command delete(Place place) {
		if (!has(place) || place.isLeftOut()) {
			return UnexecutableCommand.INSTANCE;
		}
		if (!place.isTab()) {
			return move("Take Off the Tab", place, new Place(NO_TAB), false);
		}
		return change("Delete Tab", list -> {
			list.remove(place.tab());
			return list.isEmpty() ? null : new Place(Math.min(place.tab(), list.size() - 1));
		});
	}

	/** Removes the tabs from the file, so there is one for each list again, or those of the model's annotations. */
	public Command reset() {
		if (!written || !isEditable(root)) {
			return UnexecutableCommand.INSTANCE;
		}
		return new FilesChange<Place>(application, "Reset to Default", () -> {
			ClassNavigation entry = getSettings(root);
			entry.getTabs().clear();
			removeIfEmpty(entry);
			return null;
		});
	}

	/** A command for a change to the tabs, which can't be executed if they would stay as they are. */
	private Command change(String text, Function<List<NavigatorTab>, Place> edit) {
		if (!isEditable(root)) {
			return UnexecutableCommand.INSTANCE;
		}
		List<NavigatorTab> tried = new ArrayList<>(EcoreUtil.copyAll(tabs));
		edit.apply(tried);
		if (EcoreUtil.equals(tabs, tried)) {
			return UnexecutableCommand.INSTANCE;
		}
		return new FilesChange<Place>(application, text, () -> {
			ClassNavigation entry = settingsFor(root);
			if (!written) {
				entry.getTabs().addAll(EcoreUtil.copyAll(tabs));
			}
			Place about = edit.apply(entry.getTabs());
			removeIfEmpty(entry);
			return about;
		}) {
			@Override
			public Collection<?> getAffectedObjects() {
				ClassNavigation entry = getSettings(root);
				return entry == null ? List.of() : List.of(entry);
			}
		};
	}

	// --- lists

	/** Whether a reference's values can be in a group and in partitions. */
	public static boolean isGroupable(EReference list) {
		return list.isContainment() && list.isMany();
	}

	/** How the file arranges a list, or {@code null} if it doesn't say. */
	public FeatureNavigation getSettings(EReference list) {
		ClassNavigation entry = getSettings(list.getEContainingClass());
		return entry == null ? null : entry.getFeatures().stream().filter(each -> list.getName().equals(each.getName()))
				.findFirst().orElse(null);
	}

	/** Whether the navigator can be changed for a class or for its lists: its package has a file that can be. */
	public boolean isEditable(EClass eClass) {
		return ApplicationDesign.isEditable(fileOf(eClass));
	}

	/**
	 * Has a list shown in a group or not.
	 *
	 * @param grouped {@code null} to leave it to the class
	 */
	public Command setGrouped(EReference list, Boolean grouped) {
		return set("Group", list, entry -> {
			if (grouped == null) {
				entry.setGrouping(null);
			} else {
				grouping(entry).setGrouped(grouped);
			}
		});
	}

	/** Gives a list a group with a label, which may be a template on its owner; without one it has the list's name. */
	public Command setGroupLabel(EReference list, String label) {
		return set("Group Label", list, entry -> {
			String text = blankToNull(label);
			if (text != null || entry.getGrouping() != null) {
				grouping(entry).setLabel(text);
			}
		});
	}

	private static Grouping grouping(FeatureNavigation entry) {
		if (entry.getGrouping() == null) {
			entry.setGrouping(VernacularFactory.eINSTANCE.createGrouping());
		}
		return entry.getGrouping();
	}

	/** Splits a list; {@code null} leaves it to the model's annotations. */
	public Command setPartitioning(EReference list, Partitioning partitioning) {
		return set("Partitions", list, entry -> {
			if (partitioning == null || !EcoreUtil.equals(partitioning, entry.getPartitioning())) {
				entry.setPartitioning(EcoreUtil.copy(partitioning));
			}
		});
	}

	/** Partitions of a number of values each. */
	public static Partitioning ofSize(int size) {
		FixedSizePartitions partitions = VernacularFactory.eINSTANCE.createFixedSizePartitions();
		partitions.setSize(size);
		return partitions;
	}

	/** The partitions that a classifier decides, such as {@link Presentation#FIRST_LETTER}. */
	public static Partitioning by(String classifier) {
		ClassifiedPartitions partitions = VernacularFactory.eINSTANCE.createClassifiedPartitions();
		partitions.setClassifier(classifier);
		return partitions;
	}

	/** Orders a list, such as by {@code title descending}; blank leaves it to the model. */
	public Command setOrder(EReference list, String order) {
		return !list.isMany() ? UnexecutableCommand.INSTANCE
				: set("Order", list, entry -> entry.setOrder(blankToNull(order)));
	}

	/** What a list's annotation says of its {@code group}, {@code partition} or {@code order}, or {@code null}. */
	public static String getAnnotated(EReference list, String key) {
		return annotation(list, key);
	}

	private Command set(String text, EReference list, Consumer<FeatureNavigation> edit) {
		EClass owner = list.getEContainingClass();
		if (!isEditable(owner)) {
			return UnexecutableCommand.INSTANCE;
		}
		FeatureNavigation now = getSettings(list);
		FeatureNavigation before = now == null ? newEntry(list) : EcoreUtil.copy(now);
		FeatureNavigation after = EcoreUtil.copy(before);
		edit.accept(after);
		if (EcoreUtil.equals(before, after)) {
			return UnexecutableCommand.INSTANCE;
		}
		return new FilesChange<EReference>(application, text, () -> {
			FeatureNavigation entry = getSettings(list);
			if (entry == null) {
				entry = newEntry(list);
				settingsFor(owner).getFeatures().add(entry);
			}
			edit.accept(entry);
			ClassNavigation holder = (ClassNavigation) entry.eContainer();
			removeIfEmpty(entry);
			removeIfEmpty(holder);
			return list;
		});
	}

	private static FeatureNavigation newEntry(EReference list) {
		FeatureNavigation entry = VernacularFactory.eINSTANCE.createFeatureNavigation();
		entry.setName(list.getName());
		return entry;
	}

	// --- classes

	/** What the file says of a class in the navigator, or {@code null}: its first entry, as a second is a mistake. */
	public ClassNavigation getSettings(EClass eClass) {
		VernacularModel file = fileOf(eClass);
		return file == null ? null : file.getNavigation().stream().filter(each -> eClass.getName().equals(each.getName()))
				.findFirst().orElse(null);
	}

	/** A class's own setting in the file, such as {@code hidden}, or {@code null}. */
	public Boolean get(EClass eClass, EAttribute setting) {
		ClassNavigation entry = getSettings(eClass);
		return entry == null ? null : (Boolean) entry.eGet(setting);
	}

	/** What a class's setting is without one of its own in the file. */
	public Inherited getInherited(EClass eClass, EAttribute setting) {
		String own = annotation(eClass, setting.getName());
		if (own != null) {
			return new Inherited(Boolean.parseBoolean(own.strip()), eClass.getName());
		}
		if (setting != P.getClassNavigation_ShowRoot()) {
			for (EClass superType : new ArrayList<>(eClass.getEAllSuperTypes()).reversed()) {
				Boolean value = get(superType, setting);
				String annotated = value != null ? null : annotation(superType, setting.getName());
				if (annotated != null) {
					value = Boolean.valueOf(annotated.strip());
				}
				// A class is hidden with any of its superclasses; for the rest the nearest decides.
				if (value != null && (value || setting != P.getClassNavigation_Hidden())) {
					return new Inherited(value, superType.getName());
				}
			}
		}
		List<EReference> lists = eClass.getEAllContainments();
		return new Inherited(setting == P.getClassNavigation_GroupReferences() && lists.size() > 1
				&& lists.stream().anyMatch(EReference::isMany), null);
	}

	/** Gives a class a setting in the file, or takes it away for {@code null}. */
	public Command set(EClass eClass, EAttribute setting, Boolean value) {
		if (!isEditable(eClass) || Objects.equals(value, get(eClass, setting))) {
			return UnexecutableCommand.INSTANCE;
		}
		return classChange(DisplayNames.name(setting), () -> {
			ClassNavigation entry = settingsFor(eClass);
			entry.eSet(setting, value);
			removeIfEmpty(entry);
			return eClass;
		});
	}

	/** A class's own filters in the file. */
	public List<FilterSettings> getFilters(EClass eClass) {
		ClassNavigation entry = getSettings(eClass);
		return entry == null ? List.of() : entry.getFilters();
	}

	/** The filters that a class's objects have from elsewhere, each with where: a superclass, or the model's annotations. */
	public List<String> getInheritedFilters(EClass eClass) {
		List<String> filters = new ArrayList<>();
		List<EClass> classes = new ArrayList<>(eClass.getEAllSuperTypes());
		classes.add(eClass);
		for (EClass each : classes.reversed()) {
			List<FilterSettings> own = getFilters(each);
			if (each != eClass) {
				own.forEach(filter -> filters.add(filter.getName() + ", from " + each.getName()));
			}
			String annotated = own.isEmpty() ? annotation(each, Presentation.FILTERS) : null;
			if (annotated != null) {
				try {
					TreeFilter.parseList(each, annotated)
							.forEach(filter -> filters.add(filter.name() + ", from " + each.getName() + "'s annotations"));
				} catch (IllegalArgumentException e) {
					filters.add(e.getMessage() + ", in " + each.getName() + "'s annotations");
				}
			}
		}
		return filters;
	}

	/** Adds a filter for a class's objects, for its condition to be filled in: the command's result. */
	public Command newFilter(EClass eClass) {
		if (!isEditable(eClass)) {
			return UnexecutableCommand.INSTANCE;
		}
		return classChange("New Filter", () -> {
			FilterSettings filter = VernacularFactory.eINSTANCE.createFilterSettings();
			filter.setName("New Filter");
			settingsFor(eClass).getFilters().add(filter);
			return filter;
		});
	}

	/** Removes a filter from the file. */
	public Command deleteFilter(FilterSettings filter) {
		return filter == null || !(filter.eContainer() instanceof ClassNavigation entry)
				? UnexecutableCommand.INSTANCE
				: classChange("Delete Filter", () -> {
					entry.getFilters().remove(filter);
					removeIfEmpty(entry);
					return null;
				});
	}

	private Command classChange(String text, Supplier<EObject> change) {
		return new FilesChange<>(application, text, change);
	}

	// --- the files

	private VernacularModel fileOf(EClass eClass) {
		return ApplicationDesign.fileOf(application, eClass.getEPackage());
	}

	private ClassNavigation settingsFor(EClass eClass) {
		ClassNavigation entry = getSettings(eClass);
		if (entry == null) {
			entry = VernacularFactory.eINSTANCE.createClassNavigation();
			entry.setName(eClass.getName());
			fileOf(eClass).getNavigation().add(entry);
		}
		return entry;
	}

	private static void removeIfEmpty(EObject entry) {
		if (entry != null && SettingsIndex.isEmpty(entry)) {
			EcoreUtil.remove(entry);
		}
	}

	private static String annotation(EModelElement element, String key) {
		EAnnotation annotation = element.getEAnnotation(Presentation.SOURCE);
		return annotation == null ? null : blankToNull(annotation.getDetails().get(key));
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}
}
