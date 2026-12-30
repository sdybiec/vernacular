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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DragSource;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;
import org.osgi.framework.FrameworkUtil;

import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.icons.IconFilter;
import com.humanfactor.emf.vernacular.icons.IconLibrary;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.icons.LibraryEntry;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationIcons;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;

/**
 * Folders of SVG icons to use in applications: the icons of one at a time, by
 * folder, category, tag and text, with what is known about each, which is kept
 * in the folder's registry and saved with the view. An icon is used in the
 * application whose model file was edited last.
 */
public class IconLibraryView extends ModelFileView implements ISaveablePart {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.library";

	/** Shown while there is no library. */
	public static final String NO_LIBRARY = "Open a folder of SVG icons to use them in applications.";

	private static final String SETTINGS = "IconLibraryView";
	private static final String FOLDERS = "folders";
	private static final String SHOWN = "shown";
	private static final int NAMED = 5;

	private final Map<Path, IconLibrary> libraries = new LinkedHashMap<>();
	private IconLibrary library;
	private LibraryEntry icon;
	private EObject elsewhere;
	private String failure;

	private SvgImages images;
	private Combo choice;
	private Text search;
	private Combo folder;
	private Table categories;
	private Table tags;
	private IconGallery gallery;
	private IconSizes sizes;
	private Label path;
	private Button useFor;
	private final List<Field> fields = new ArrayList<>();
	private Action reload;
	private Action close;
	private Action describe;
	private Action save;

	@Override
	Control createContent(Composite parent, IActionBars bars) {
		images = new SvgImages(parent.getDisplay());
		SashForm content = new SashForm(parent, SWT.HORIZONTAL);
		createFilters(content);
		gallery = new IconGallery(content, images);
		gallery.onSelect(() -> show((LibraryEntry) gallery.getSelection().key()));
		gallery.onOpen(this::chooseTarget);
		DragSource drag = new DragSource(gallery.getControl(), DND.DROP_COPY);
		drag.setTransfer(LocalSelectionTransfer.getTransfer());
		drag.addDragListener(new LibraryDrag(() -> icon));
		createDetails(content);
		content.setWeights(3, 6, 4);

		Action open = action("Open Library...", "Add a folder of SVG icons to the libraries", this::chooseLibrary);
		reload = action("Reload", "Look for icons in the library's folder again", this::reload);
		close = action("Close Library", "Take the folder off the libraries; it stays as it is", this::closeLibrary);
		describe = action("Describe Shown Icons...", "Say the source, license, categories or tags of all icons shown",
				this::describeShown);
		save = action("Save Library", "Write what is said about the icons to the folder's registry", this::saveLibraries);
		for (IAction action : List.of(open, reload, describe, save)) {
			bars.getToolBarManager().add(action);
			bars.getMenuManager().add(action);
		}
		bars.getMenuManager().add(new Separator());
		bars.getMenuManager().add(close);
		restore();
		return content;
	}

	private void createFilters(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.swtDefaults().numColumns(2).margins(5, 5).applyTo(area);
		choice = combo(area, "Library:");
		choice.addListener(SWT.Selection, e -> show(List.copyOf(libraries.values()).get(choice.getSelectionIndex())));
		folder = combo(area, "Folder:");
		folder.addListener(SWT.Selection, e -> filter());
		search = new Text(area, SWT.SEARCH | SWT.ICON_SEARCH | SWT.ICON_CANCEL | SWT.BORDER);
		search.setMessage("Name, category or tag");
		ControlNames.set(search, "Search");
		search.addListener(SWT.Modify, e -> filter());
		GridDataFactory.fillDefaults().span(2, 1).grab(true, false).applyTo(search);
		categories = checks(area, "Categories");
		tags = checks(area, "Tags");
	}

	private static Combo combo(Composite parent, String label) {
		new Label(parent, SWT.NONE).setText(label);
		Combo combo = new Combo(parent, SWT.READ_ONLY | SWT.DROP_DOWN);
		GridDataFactory.fillDefaults().grab(true, false).hint(80, SWT.DEFAULT).applyTo(combo);
		return combo;
	}

	private Table checks(Composite parent, String title) {
		Group group = new Group(parent, SWT.NONE);
		group.setText(title);
		group.setToolTipText("Shows the icons that have any of those checked");
		GridLayoutFactory.fillDefaults().applyTo(group);
		GridDataFactory.fillDefaults().span(2, 1).grab(true, true).applyTo(group);
		Table table = new Table(group, SWT.CHECK | SWT.V_SCROLL);
		ControlNames.set(table, title);
		table.addListener(SWT.Selection, e -> {
			if (e.detail == SWT.CHECK) {
				filter();
			}
		});
		GridDataFactory.fillDefaults().grab(true, true).hint(80, 60).applyTo(table);
		return table;
	}

	private void createDetails(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.swtDefaults().numColumns(2).margins(5, 5).applyTo(area);
		sizes = new IconSizes(area, images);
		GridDataFactory.fillDefaults().span(2, 1).grab(true, false).hint(80, 120).applyTo(sizes.getControl());
		path = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().span(2, 1).grab(true, false).hint(80, SWT.DEFAULT).applyTo(path);
		new Field(area, "Name", LibraryEntry::getName, LibraryEntry::setName);
		new Field(area, "Categories", each -> String.join(", ", each.getCategories()),
				(each, text) -> each.setCategories(ShownIconsDialog.words(text)));
		new Field(area, "Tags", each -> String.join(", ", each.getTags()),
				(each, text) -> each.setTags(ShownIconsDialog.words(text)));
		new Field(area, "Source", LibraryEntry::getSource, LibraryEntry::setSource);
		new Field(area, "License", LibraryEntry::getLicense, LibraryEntry::setLicense);
		useFor = new Button(area, SWT.PUSH);
		useFor.setText("Use for...");
		useFor.setToolTipText("Give a class, group, action or anything else this icon");
		useFor.addListener(SWT.Selection, e -> chooseTarget());
		GridDataFactory.swtDefaults().span(2, 1).applyTo(useFor);
	}

	/** What is said about the icon selected, taken when the user leaves the field or presses Enter. */
	private final class Field {

		private final String name;
		private final Text text;
		private final Function<LibraryEntry, String> get;
		private final BiConsumer<LibraryEntry, String> set;

		Field(Composite parent, String name, Function<LibraryEntry, String> get, BiConsumer<LibraryEntry, String> set) {
			this.name = name;
			this.get = get;
			this.set = set;
			new Label(parent, SWT.NONE).setText(name + ":");
			text = new Text(parent, SWT.BORDER);
			if (name.equals("Categories") || name.equals("Tags")) {
				text.setMessage("With commas between");
			}
			GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
			text.addListener(SWT.FocusOut, e -> apply());
			text.addListener(SWT.DefaultSelection, e -> apply());
			fields.add(this);
		}

		void show() {
			String now = icon == null ? "" : get.apply(icon);
			if (!now.equals(text.getText())) {
				text.setText(now);
			}
			text.setEnabled(icon != null);
		}

		void apply() {
			if (icon != null && !text.getText().equals(get.apply(icon))) {
				set.accept(icon, text.getText());
				described();
			}
		}
	}

	// --- the libraries

	private IDialogSettings settings() {
		IDialogSettings all = PlatformUI.getDialogSettingsProvider(FrameworkUtil.getBundle(IconLibraryView.class))
				.getDialogSettings();
		IDialogSettings own = all.getSection(SETTINGS);
		return own == null ? all.addNewSection(SETTINGS) : own;
	}

	/** Opens the libraries that were open before. One that is no longer there is left out. */
	private void restore() {
		String[] folders = settings().getArray(FOLDERS);
		String shown = settings().get(SHOWN);
		for (String each : folders == null ? new String[0] : folders) {
			try {
				Path at = Path.of(each);
				libraries.put(at, IconLibrary.open(at));
			} catch (IOException | IllegalArgumentException e) {
				failure = "The icon library " + each + " can't be opened: " + e.getMessage();
			}
		}
		showLibraries(libraries.values().stream().filter(each -> each.getFolder().toString().equals(shown)).findFirst()
				.orElseGet(() -> libraries.values().stream().findFirst().orElse(null)));
	}

	private void remember() {
		settings().put(FOLDERS, libraries.keySet().stream().map(Path::toString).toArray(String[]::new));
		settings().put(SHOWN, library == null ? "" : library.getFolder().toString());
	}

	private void chooseLibrary() {
		DirectoryDialog dialog = new DirectoryDialog(getSite().getShell());
		dialog.setText("Open Icon Library");
		dialog.setMessage("A folder with SVG icons, in it or in its subfolders");
		String chosen = dialog.open();
		if (chosen != null) {
			open(Path.of(chosen));
		}
	}

	/** Shows the icons in a folder, and keeps it among the libraries. */
	public void open(Path at) {
		applyFields();
		Path normal = at.toAbsolutePath().normalize();
		if (!libraries.containsKey(normal) && !read(normal)) {
			return;
		}
		showLibraries(libraries.get(normal));
		remember();
	}

	private boolean read(Path at) {
		failure = null;
		BusyIndicator.showWhile(gallery.getControl().getDisplay(), () -> {
			try {
				libraries.put(at, IconLibrary.open(at));
			} catch (IOException e) {
				failure = "The icon library " + at + " can't be opened: " + e.getMessage();
			}
		});
		updateNote();
		return failure == null;
	}

	private void reload() {
		applyFields();
		if (library.isChanged() && !MessageDialog.openQuestion(getSite().getShell(), "Reload Icon Library",
				"What you said about the icons of " + library.getName() + " isn't saved. Reload and give it up?")) {
			return;
		}
		Path at = library.getFolder();
		if (read(at)) {
			showLibraries(libraries.get(at));
		}
	}

	private void closeLibrary() {
		applyFields();
		if (library.isChanged() && !MessageDialog.openQuestion(getSite().getShell(), "Close Icon Library",
				"What you said about the icons of " + library.getName() + " isn't saved. Close it and give that up?")) {
			return;
		}
		libraries.remove(library.getFolder());
		showLibraries(libraries.values().stream().findFirst().orElse(null));
		remember();
	}

	private void showLibraries(IconLibrary shown) {
		choice.setItems(libraries.values().stream().map(this::label).toArray(String[]::new));
		choice.select(new ArrayList<>(libraries.values()).indexOf(shown));
		show(shown);
	}

	/** A library's name, and where it is when another has the same. */
	private String label(IconLibrary each) {
		boolean shared = libraries.values().stream().anyMatch(other -> other != each && other.getName().equals(each.getName()));
		return shared ? each.getName() + " (" + each.getFolder().getParent() + ")" : each.getName();
	}

	private void show(IconLibrary shown) {
		if (library != null) {
			applyFields();
		}
		boolean other = library == null || shown == null || !library.getFolder().equals(shown.getFolder());
		library = shown;
		String in = folder.getText();
		folder.setItems(library == null ? new String[0]
				: Stream.concat(Stream.of("All"), library.getFolders().stream()).toArray(String[]::new));
		folder.select(other ? 0 : Math.max(0, folder.indexOf(in)));
		if (other) {
			show(categories, List.of());
			show(tags, List.of());
			search.setText("");
		}
		showWords();
		filter();
		for (Control each : List.of(choice, folder, search, categories, tags)) {
			each.setEnabled(library != null);
		}
		reload.setEnabled(library != null);
		close.setEnabled(library != null);
		if (library != null) {
			remember();
		}
	}

	// --- which icons to show

	private void showWords() {
		show(categories, library == null ? List.of() : library.getCategories());
		show(tags, library == null ? List.of() : library.getTags());
	}

	/** Shows words to check, with those checked that were. */
	private static void show(Table table, List<String> words) {
		if (Stream.of(table.getItems()).map(TableItem::getText).toList().equals(words)) {
			return;
		}
		Set<String> checked = checked(table);
		table.removeAll();
		for (String word : words) {
			TableItem item = new TableItem(table, SWT.NONE);
			item.setText(word);
			item.setChecked(checked.contains(word));
		}
	}

	private static Set<String> checked(Table table) {
		Set<String> checked = new HashSet<>();
		for (TableItem item : table.getItems()) {
			if (item.getChecked()) {
				checked.add(item.getText());
			}
		}
		return checked;
	}

	private void filter() {
		IconFilter filter = new IconFilter(folder.getSelectionIndex() <= 0 ? null : folder.getText(), checked(categories),
				checked(tags), search.getText());
		List<LibraryEntry> found = library == null ? List.of() : library.getIcons().stream().filter(filter).toList();
		if (!found.equals(gallery.getItems().stream().map(IconGallery.Item::key).toList())
				|| gallery.getItems().stream().anyMatch(each -> !each.label().equals(((LibraryEntry) each.key()).getName()))) {
			gallery.setItems(found.stream()
					.map(each -> new IconGallery.Item(each, each.getName(), each.getPath(), each::getSvg)).toList());
		}
		show(icon != null && found.contains(icon) ? icon : null);
	}

	private void show(LibraryEntry selected) {
		if (selected != icon) {
			applyFields();
		}
		icon = selected;
		gallery.select(icon);
		sizes.show(icon == null ? null : icon.getSvg(), null);
		path.setText(icon == null ? "" : icon.getPath() + (icon.getSvg() == null ? " can't be read as SVG" : ""));
		path.getParent().layout(true, true);
		fields.forEach(Field::show);
		updateActions();
		updateNote();
	}

	private void updateActions() {
		useFor.setEnabled(icon != null && icon.getSvg() != null && getApplication() != null);
		save.setEnabled(isDirty() || library != null && !library.getGone().isEmpty());
		describe.setEnabled(!gallery.getItems().isEmpty());
	}

	/** Shows what was said about icons, and that it is to be saved. */
	private void described() {
		showWords();
		filter();
		firePropertyChange(PROP_DIRTY);
	}

	private void applyFields() {
		// Taking one field may show the icon again, so what all of them say is got first.
		LibraryEntry said = icon;
		if (said == null) {
			return;
		}
		Map<Field, String> typed = new LinkedHashMap<>();
		fields.forEach(field -> typed.put(field, field.text.getText()));
		boolean any = false;
		for (Map.Entry<Field, String> each : typed.entrySet()) {
			if (!each.getValue().equals(each.getKey().get.apply(said))) {
				each.getKey().set.accept(said, each.getValue());
				any = true;
			}
		}
		if (any) {
			firePropertyChange(PROP_DIRTY);
		}
	}

	private void describeShown() {
		applyFields();
		ShownIconsDialog dialog = new ShownIconsDialog(getSite().getShell(), gallery.getItems().size());
		if (dialog.open() == Window.OK) {
			describeShown(dialog.get("Source"), dialog.get("License"), ShownIconsDialog.words(dialog.get("Categories")),
					ShownIconsDialog.words(dialog.get("Tags")));
		}
	}

	/** Says the same about all icons shown; empty texts leave what each has. */
	public void describeShown(String source, String license, List<String> newCategories, List<String> newTags) {
		for (IconGallery.Item item : gallery.getItems()) {
			LibraryEntry each = (LibraryEntry) item.key();
			unlessEmpty(source, each::setSource);
			unlessEmpty(license, each::setLicense);
			each.setCategories(Stream.concat(each.getCategories().stream(), newCategories.stream()).toList());
			each.setTags(Stream.concat(each.getTags().stream(), newTags.stream()).toList());
		}
		fields.forEach(Field::show);
		described();
	}

	private static void unlessEmpty(String text, Consumer<String> set) {
		if (!text.isBlank()) {
			set.accept(text);
		}
	}

	// --- using an icon

	private void chooseTarget() {
		if (!useFor.isEnabled()) {
			return;
		}
		List<IconTarget> targets = ApplicationIcons.of(getApplication()).targets();
		ElementListSelectionDialog dialog = new ElementListSelectionDialog(getSite().getShell(), new LabelProvider() {
			@Override
			public String getText(Object element) {
				return ((IconTarget) element).what();
			}
		});
		dialog.setTitle("Use Icon");
		dialog.setMessage("What is to have the icon " + icon.getName() + "?");
		dialog.setElements(targets.toArray());
		dialog.setMultipleSelection(false);
		targets.stream().filter(this::isElsewhere).findFirst()
				.ifPresent(target -> dialog.setInitialSelections(target));
		if (dialog.open() == Window.OK) {
			useFor((IconTarget) dialog.getFirstResult());
		}
	}

	/** Whether something is what was selected last in the editor or another view. */
	private boolean isElsewhere(IconTarget target) {
		EObject settings = target.holder() == null ? null : target.holder().settings();
		return elsewhere instanceof DomainElement element
				? element.getElement() == target.eClass() && target.eClass() != null || element.getEntries().contains(settings)
				: elsewhere != null && settings != null && (elsewhere == settings || elsewhere == target.holder().getDesign()
						|| target.eClass() != null && elsewhere instanceof ClassEntry entry
								&& target.eClass().getName().equals(entry.getName()));
	}

	/** Gives something of the application the icon selected. */
	public void useFor(IconTarget target) {
		applyFields();
		use(icon, target);
	}

	/** What can be given an icon in the application whose model file was edited last. */
	public List<IconTarget> getTargets() {
		return getApplication() == null ? List.of()
				: ApplicationIcons.of(getApplication()).targets().stream().sorted(Comparator.comparing(IconTarget::what)).toList();
	}

	// --- following the model file

	@Override
	boolean showsWithoutFile() {
		return true;
	}

	@Override
	void show(Application application) {
		if (application == null) {
			elsewhere = null;
		}
		updateActions();
	}

	@Override
	void selectedElsewhere(EObject object) {
		elsewhere = object;
		for (EObject at = object; at != null; at = at.eContainer()) {
			if (at instanceof IconDesign) {
				elsewhere = at;
			}
		}
	}

	@Override
	String note() {
		List<String> parts = new ArrayList<>();
		if (failure != null) {
			parts.add(failure);
		}
		if (library == null) {
			parts.add(NO_LIBRARY);
			return String.join(" ", parts);
		}
		int all = library.getIcons().size(), shown = gallery.getItems().size();
		parts.add(all == 0 ? "There are no SVG icons in " + library.getFolder() + "."
				: (shown == all ? all : shown + " of " + all) + (all == 1 ? " icon." : " icons."));
		List<String> gone = library.getGone();
		if (!gone.isEmpty()) {
			parts.add("No longer there: " + String.join(", ", gone.stream().limit(NAMED).toList())
					+ (gone.size() > NAMED ? " and " + (gone.size() - NAMED) + " more" : "") + ". Saving the library forgets them.");
		}
		if (icon != null && icon.getLicense().isEmpty()) {
			parts.add("Nobody has said the license of " + icon.getName() + ".");
		}
		if (all > 0 && getApplication() == null) {
			parts.add("Open a Vernacular model file to use icons in its application.");
		}
		return String.join(" ", parts);
	}

	@Override
	String describe(Application application) {
		return note();
	}

	@Override
	String getNoFileNote() {
		return note();
	}

	// --- saving

	private void saveLibraries() {
		applyFields();
		failure = null;
		for (IconLibrary each : libraries.values()) {
			if (each.isChanged() || each == library && !each.getGone().isEmpty()) {
				try {
					each.save();
				} catch (IOException e) {
					failure = "The icon library " + each.getName() + " can't be saved: " + e.getMessage() + ".";
				}
			}
		}
		firePropertyChange(PROP_DIRTY);
		showWords();
		filter();
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
		saveLibraries();
		if (failure != null) {
			monitor.setCanceled(true); // so that the view stays open
		}
	}

	@Override
	public void doSaveAs() {
		// A registry belongs in its folder.
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	@Override
	public boolean isDirty() {
		return libraries.values().stream().anyMatch(IconLibrary::isChanged);
	}

	@Override
	public boolean isSaveOnCloseNeeded() {
		applyFields();
		return isDirty();
	}

	// --- for tests and other parts

	/** The library shown, or {@code null}. */
	public IconLibrary getLibrary() {
		return library;
	}

	/** The icon selected, or {@code null}. */
	public LibraryEntry getIcon() {
		return icon;
	}

	/** The paths of the icons shown. */
	public List<String> getIcons() {
		return gallery.getItems().stream().map(IconGallery.Item::tooltip).toList();
	}

	/** Selects the icon at a path in the library, if it is shown. */
	public void select(String iconPath) {
		gallery.getItems().stream().map(item -> (LibraryEntry) item.key())
				.filter(each -> Objects.equals(each.getPath(), iconPath)).findFirst().ifPresent(this::show);
	}

	/** The field that says something about the icon selected, such as {@code License}. */
	public Text getField(String name) {
		return fields.stream().filter(field -> field.name.equals(name)).findFirst().orElseThrow().text;
	}

	@Override
	public void dispose() {
		super.dispose();
		if (images != null) {
			images.dispose();
		}
	}
}
