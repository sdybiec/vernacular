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
import java.util.function.Supplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider.IStyledLabelProvider;
import org.eclipse.jface.viewers.IColorProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.jface.viewers.ViewerDropAdapter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.TreeEditor;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IActionBars;

import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.edit.ui.ModelStyledLabelProvider;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign.Place;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;

/**
 * Arranges the navigator of the model file edited last: its tabs, the lists on
 * each, and below them the tree as the application shows it, over made-up objects
 * or a document. What the application would leave out shows too, in gray, so
 * that it can be brought back. Beside it are the settings of what is
 * selected. Each change is one command in the editor.
 */
public class NavigatorDesignerView extends ModelFileView {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.navigatordesigner";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to arrange its application's navigator.";

	/** What the lists are under that no tab shows. */
	public static final String NOT_IN_A_TAB = "Not in a Tab";

	private Combo roots;
	private TreeViewer tree;
	private NavigatorSettings settings;
	private Action openDocument;
	private Action madeUp;
	private EditAction rename;

	private final DesignDrag drag = new DesignDrag(() -> {
	});
	private final List<EditAction> actions = new ArrayList<>();
	private ApplicationPreview preview;
	private List<EClass> rootClasses = List.of();
	private NavigatorDesign design;
	/** What the application calls its tabs, by their position here. */
	private List<String> titles = List.of();
	/** The lists on each tab as last read: the design's own follow the file. */
	private List<List<Place>> shownLists = List.of();
	private AdapterFactoryContentProvider children;
	private int mistakes;
	private String failure;
	private Place cut;
	/** What to select once the change that was just made shows. */
	private Place next;
	private boolean updating;

	/** Something to do with the tab or list selected. */
	private class EditAction extends Action {

		private final Supplier<Command> command;

		EditAction(String text, String tooltip, Supplier<Command> command) {
			super(text);
			setToolTipText(tooltip);
			this.command = command;
			actions.add(this);
		}

		void update() {
			setEnabled(design != null && canExecute(command.get()));
		}

		@Override
		public void run() {
			change(command.get());
		}
	}

	private static boolean canExecute(Command command) {
		boolean can = command.canExecute();
		command.dispose();
		return can;
	}

	// --- the controls

	@Override
	Control createContent(Composite parent, IActionBars bars) {
		Composite content = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(content);
		roots = new Combo(content, SWT.READ_ONLY | SWT.DROP_DOWN);
		ControlNames.set(roots, "Class");
		roots.setToolTipText("The class a document of the application holds one of, which has the tabs");
		GridDataFactory.swtDefaults().indent(6, 0).applyTo(roots);
		roots.addListener(SWT.Selection, e -> showSample(rootClasses.get(roots.getSelectionIndex())));
		SashForm parts = new SashForm(content, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(parts);
		tree = new TreeViewer(parts, SWT.BORDER | SWT.H_SCROLL | SWT.V_SCROLL);
		ControlNames.set(tree.getControl(), "Navigator");
		tree.setUseHashlookup(true);
		tree.setContentProvider(new Content());
		tree.addSelectionChangedListener(event -> {
			if (!updating) {
				showSelected(true);
			}
		});
		ColumnViewerToolTipSupport.enableFor(tree);
		createDragging();
		createActions(bars);
		settings = new NavigatorSettings(parts, this::change);
		parts.setWeights(3, 2);
		return content;
	}

	private void createDragging() {
		drag.from(tree.getControl(), point -> {
			ViewerCell cell = tree.getCell(tree.getControl().toControl(point));
			return cell != null && cell.getElement() instanceof Place place && !(place.isTab() && place.isLeftOut()) ? place
					: null;
		});
		DropTarget target = new DropTarget(tree.getControl(), DND.DROP_MOVE);
		target.setTransfer(DesignDrag.getTransfer());
		target.addDropListener(new TreeDrop());
	}

	private void createActions(IActionBars bars) {
		EditAction newTab = new EditAction("New Tab", "Add a tab after this one", () -> design.newTab(place()));
		rename = new EditAction("Rename", "Give the tab another title", () -> UnexecutableCommand.INSTANCE) {
			@Override
			void update() {
				setEnabled(design != null && place() != null && place().isTab() && design.has(place())
						&& design.isEditable(design.getRoot()));
			}

			@Override
			public void run() {
				editTitle();
			}
		};
		EditAction up = new EditAction("Move Up", "Move it before the one before it", () -> design.shift(place(), true));
		EditAction down = new EditAction("Move Down", "Move it after the one after it", () -> design.shift(place(), false));
		EditAction cutAction = new EditAction("Cut", "Have Paste move it to where it is next selected",
				() -> UnexecutableCommand.INSTANCE) {
			@Override
			void update() {
				setEnabled(design != null && design.has(place()));
			}

			@Override
			public void run() {
				cut = place();
				tree.refresh();
				updateActions();
			}
		};
		EditAction paste = new EditAction("Paste", "Move what was cut to this tab or after this list",
				() -> cut == null || place() == null ? UnexecutableCommand.INSTANCE : design.move(cut, place(), false));
		EditAction delete = new EditAction("Delete", "Remove the tab, or take the list off it", () -> design.delete(place()));
		EditAction reset = new EditAction("Reset to Default", "Remove the tabs from the file", () -> design.reset());

		MenuManager menu = new MenuManager();
		for (List<? extends IAction> group : List.of(List.of(newTab, rename), List.of(up, down, cutAction, paste, delete),
				List.of(reset))) {
			group.forEach(menu::add);
			menu.add(new Separator());
		}
		tree.getControl().setMenu(menu.createContextMenu(tree.getControl()));
		tree.getControl().addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent event) {
				EditAction pressed = event.stateMask == 0
						? event.keyCode == SWT.DEL ? delete : event.keyCode == SWT.F2 ? rename : null
						: event.stateMask != SWT.MOD1 ? null
								: event.keyCode == 'x' ? cutAction : event.keyCode == 'v' ? paste : null;
				if (pressed != null && pressed.isEnabled()) {
					pressed.run();
				}
			}
		});
		openDocument = action("Open Document...", "Show one of the application's documents, read-only", () -> {
			URI chosen = PreviewView.chooseDocument(getSite().getShell());
			if (chosen != null) {
				showDocument(chosen);
			}
		});
		madeUp = action("Made-up Objects", "Show objects made up from the model",
				() -> showSample(rootClasses.get(Math.max(roots.getSelectionIndex(), 0))));
		for (IAction action : List.of(newTab, delete, reset)) {
			bars.getToolBarManager().add(action);
			bars.getMenuManager().add(action);
		}
		bars.getMenuManager().add(new Separator());
		bars.getMenuManager().add(openDocument);
		bars.getMenuManager().add(madeUp);
	}

	/** Has the selected tab's title typed where it is. */
	private void editTitle() {
		TreeItem item = tree.getTree().getSelection()[0];
		Place tab = place();
		TreeEditor editor = new TreeEditor(tree.getTree());
		editor.horizontalAlignment = SWT.LEFT;
		editor.grabHorizontal = true;
		editor.minimumWidth = 80;
		Text text = new Text(tree.getTree(), SWT.BORDER | SWT.SINGLE);
		ControlNames.set(text, "Title");
		String own = design.getOwnTitle(tab.tab());
		text.setText(own != null ? own : titles.get(tab.tab()));
		text.setData(text.getText());
		text.selectAll();
		Runnable finish = () -> {
			if (!text.isDisposed()) {
				String title = text.getText();
				boolean changed = !title.equals(text.getData());
				text.setData(title);
				text.dispose();
				editor.dispose();
				if (changed && design != null) {
					change(design.rename(tab, title));
				}
			}
		};
		text.addListener(SWT.FocusOut, e -> finish.run());
		text.addListener(SWT.Traverse, e -> {
			if (e.detail == SWT.TRAVERSE_ESCAPE) {
				text.setText((String) text.getData());
			}
			if (e.detail == SWT.TRAVERSE_ESCAPE || e.detail == SWT.TRAVERSE_RETURN) {
				e.doit = false;
				tree.getTree().setFocus();
				finish.run();
			}
		});
		editor.setEditor(text, item);
		text.setFocus();
	}

	/** Has a tab or list go where it is dropped. */
	private final class TreeDrop extends ViewerDropAdapter {

		TreeDrop() {
			super(tree);
		}

		private Command command() {
			if (design == null || !(drag.getDragged() instanceof Place dragged) || !(getCurrentTarget() instanceof Place over)) {
				return UnexecutableCommand.INSTANCE;
			}
			boolean before = getCurrentLocation() == LOCATION_BEFORE;
			if (over.isLeftOut()) {
				return design.move(dragged, new Place(NavigatorDesign.NO_TAB), false);
			}
			// A tab dropped right on another takes its place.
			return design.move(dragged, dragged.isTab() ? new Place(over.tab()) : over,
					before || dragged.isTab() && getCurrentLocation() == LOCATION_ON && over.tab() < dragged.tab());
		}

		@Override
		public boolean validateDrop(Object over, int operation, TransferData transferType) {
			return DesignDrag.getTransfer().isSupportedType(transferType) && canExecute(command());
		}

		@Override
		public boolean performDrop(Object data) {
			Command command = command();
			drag.dropped(() -> change(command));
			return true;
		}
	}

	// --- the tree

	/** The tabs, the lists on each, and what the application shows in them. */
	private final class Content implements ITreeContentProvider {

		@Override
		public void inputChanged(Viewer viewer, Object oldInput, Object newInput) {
			if (children != null) {
				children.inputChanged(viewer, oldInput, newInput);
			}
		}

		@Override
		public Object[] getElements(Object input) {
			List<Place> places = new ArrayList<>(design.getTabs());
			if (!design.getLists(NavigatorDesign.NO_TAB).isEmpty()) {
				places.add(new Place(NavigatorDesign.NO_TAB));
			}
			return places.toArray();
		}

		@Override
		public Object[] getChildren(Object parent) {
			if (!(parent instanceof Place place)) {
				return children.getChildren(parent);
			}
			if (place.isTab()) {
				return design.getLists(place.tab()).toArray();
			}
			if (place.list().isMany()) {
				return groupOf(place).getNodes().toArray();
			}
			Object value = preview.getRoot().eGet(preview.getCopy(place.list()));
			return value == null ? new Object[0] : new Object[] { value };
		}

		@Override
		public Object getParent(Object element) {
			if (element instanceof Place place) {
				return place.isTab() ? null : new Place(place.tab());
			}
			Object parent = children.getParent(element);
			EReference list = parent instanceof FeatureGroup group && group.getOwner() == preview.getRoot()
					? group.getReference()
					: parent == preview.getRoot() ? listOf(element) : null;
			return list == null ? parent : placeOf(preview.getDescribed(list));
		}

		@Override
		public boolean hasChildren(Object element) {
			return element instanceof Place ? getChildren(element).length > 0 : children.hasChildren(element);
		}
	}

	private static EReference listOf(Object element) {
		return element instanceof Partition partition ? partition.getGroup().getReference()
				: element instanceof FeatureGroup group ? group.getReference()
						: element instanceof EObject object ? object.eContainmentFeature() : null;
	}

	private FeatureGroup groupOf(Place place) {
		return preview.getAdapterFactory().getGroup(preview.getRoot(), preview.getCopy(place.list()));
	}

	/** Where a list of the root is first, or {@code null} if it isn't one. */
	private Place placeOf(EReference list) {
		List<Place> places = new ArrayList<>(design.getTabs());
		places.add(new Place(NavigatorDesign.NO_TAB));
		return places.stream().map(tab -> new Place(tab.tab(), list)).filter(design::has).findFirst().orElse(null);
	}

	/** Why the application leaves something out, or {@code null}. */
	private String whyHidden(Object element) {
		if (element instanceof Place place) {
			return place.isLeftOut() ? "No tab shows it."
					: place.isTab() || !place.list().isMany() ? null : preview.whyHidden(groupOf(place));
		}
		if (element instanceof FeatureGroup group) {
			return preview.whyHidden(group);
		}
		return element instanceof EObject object ? preview.whyHidden(object) : null;
	}

	private boolean isLeftOut(Object element) {
		Object at = element;
		while (at != null) {
			// A group is left out for what is in it, which says so itself.
			if (whyHidden(at) != null) {
				return true;
			}
			at = ((ITreeContentProvider) tree.getContentProvider()).getParent(at);
		}
		return false;
	}

	/** The application's own labels, gray for what it leaves out, which the label says too. */
	private final class Labels implements IStyledLabelProvider, IColorProvider {

		private final ModelStyledLabelProvider labels = new ModelStyledLabelProvider(
				preview.getAdapterFactory(), tree);

		@Override
		public StyledString getStyledText(Object element) {
			StyledString text = new StyledString();
			String more = null;
			if (element instanceof Place place && place.isTab()) {
				text.append(place.isLeftOut() ? NOT_IN_A_TAB : titles.get(place.tab()));
				more = !place.isLeftOut() && design.getLists(place.tab()).isEmpty() ? "empty" : null;
			} else if (element instanceof Place place) {
				boolean group = place.list().isMany() && groupOf(place).isShown();
				text.append(group ? labels.getStyledText(groupOf(place))
						: new StyledString(DisplayNames.name(preview.getCopy(place.list()))));
				more = !place.isLeftOut() && whyHidden(place) != null ? "hidden"
						: group || !place.list().isMany() ? null : "no group";
			} else {
				text.append(labels.getStyledText(element));
				more = whyHidden(element) != null ? "hidden" : null;
			}
			return more == null ? text : text.append("  (" + more + ")", ModelColors.QUALIFIER_STYLER);
		}

		@Override
		public Image getImage(Object element) {
			return element instanceof Place place
					? place.isTab() || !place.list().isMany() || !groupOf(place).isShown() ? null : labels.getImage(groupOf(place))
					: labels.getImage(element);
		}

		@Override
		public Color getForeground(Object element) {
			return element.equals(cut) || isLeftOut(element)
					? ModelColors.get(ModelColors.QUALIFIER)
					: null;
		}

		@Override
		public Color getBackground(Object element) {
			return null;
		}

		@Override
		public void addListener(ILabelProviderListener listener) {
			labels.addListener(listener);
		}

		@Override
		public void removeListener(ILabelProviderListener listener) {
			labels.removeListener(listener);
		}

		@Override
		public boolean isLabelProperty(Object element, String property) {
			return true;
		}

		@Override
		public void dispose() {
			labels.dispose();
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
			String shownRoot = preview == null || preview.getRoot() == null ? null : preview.getRoot().eClass().getName();
			URI document = preview == null ? null : preview.getDocument();
			clear();
			preview = new ApplicationPreview(application.getDescribed(), true);
			apply(application);
			rootClasses = preview.getRootClasses();
			roots.setItems(rootClasses.stream().map(DisplayNames::name).toArray(String[]::new));
			roots.getParent().layout(true, true);
			if (rootClasses.isEmpty()) {
				return;
			}
			showSample(rootClasses.stream().filter(each -> each.getName().equals(shownRoot)).findFirst()
					.orElseGet(() -> firstRoot(application)));
			if (document != null) {
				showDocument(document);
			}
			return;
		}
		apply(application);
		if (preview.getRoot() != null) {
			showDesign();
		}
	}

	private void apply(Application application) {
		mistakes = (int) preview.apply(application).stream().filter(FileProblem::isError).count();
	}

	/** The first class whose tabs the file has, or else the likeliest one. */
	private EClass firstRoot(Application application) {
		List<String> arranged = application.getFile().getNavigation().stream().filter(each -> !each.getTabs().isEmpty())
				.map(ClassNavigation::getName).toList();
		return rootClasses.stream().filter(each -> arranged.contains(each.getName())).findFirst().orElse(rootClasses.get(0));
	}

	/** Shows the navigator with objects made up from the model, below one of a class. */
	private void showSample(EClass rootClass) {
		failure = null;
		preview.showSample(rootClass);
		showModel();
	}

	/** Shows the navigator with one of the application's documents; if it can't be read, the view says why. */
	public void showDocument(URI uri) {
		if (preview == null) {
			return;
		}
		failure = null;
		try {
			preview.showDocument(uri);
			showModel();
		} catch (IOException e) {
			failure = PreviewView.failed(uri, e);
			updateNote();
		}
	}

	private void showModel() {
		cut = null;
		updating = true;
		try {
			tree.setInput(null);
			children = new AdapterFactoryContentProvider(preview.getAdapterFactory());
			tree.setLabelProvider(new DelegatingStyledCellLabelProvider(new Labels()) {
				@Override
				public String getToolTipText(Object element) {
					return whyHidden(element);
				}
			});
			roots.select(rootClasses.indexOf(preview.getRoot().eClass()));
			readDesign();
			tree.setInput(preview.getRoot());
			tree.expandToLevel(2);
			if (tree.getTree().getItemCount() > 0) {
				tree.setSelection(new StructuredSelection(tree.getTree().getItem(0).getData()));
			}
		} finally {
			updating = false;
		}
		showSelected(false);
		updateNote();
	}

	private void readDesign() {
		design = new NavigatorDesign(getApplication(), preview.getDescribed(preview.getRoot().eClass()));
		titles = new ArrayList<>();
		// The application translates its titles, and leaves out tabs with nothing to show.
		List<String> shown = new ArrayList<>(NavigatorTabs.fromAnnotations().getTabs(preview.getRoot().eClass()).stream()
				.map(NavigatorTabs.Tab::title).toList());
		boolean all = design.getTabs().stream().filter(tab -> !design.getLists(tab.tab()).isEmpty()).count() == shown.size();
		for (Place tab : design.getTabs()) {
			titles.add(all && !design.getLists(tab.tab()).isEmpty() ? shown.removeFirst() : design.getTitle(tab.tab()));
		}
		shownLists = design.getTabs().stream().map(tab -> design.getLists(tab.tab())).toList();
		if (!design.has(cut)) {
			cut = null;
		}
	}

	/** Shows the same objects as the changed settings say. */
	private void showDesign() {
		List<List<Place>> before = shownLists;
		readDesign();
		updating = true;
		try {
			tree.refresh();
			if (!shownLists.equals(before)) {
				// What was open may have another position now.
				tree.expandToLevel(2);
			}
			if (next != null) {
				tree.setSelection(new StructuredSelection(next), true);
				next = null;
			}
		} finally {
			updating = false;
		}
		showSelected(false);
	}

	private void clear() {
		updating = true;
		try {
			tree.setInput(null);
		} finally {
			updating = false;
		}
		design = null;
		titles = List.of();
		cut = null;
		next = null;
		failure = null;
		mistakes = 0;
		rootClasses = List.of();
		roots.removeAll();
		if (preview != null) {
			preview.dispose();
			preview = null;
		}
		showSelected(false);
	}

	private Object selected() {
		return tree.getStructuredSelection().getFirstElement();
	}

	/** The tab or list selected, or {@code null}. */
	private Place place() {
		return selected() instanceof Place place ? place : null;
	}

	/** Shows the settings of what is selected. @param tell whether the user selected it */
	private void showSelected(boolean tell) {
		Object selected = design == null ? null : selected();
		settings.show(design, design == null ? null : getFile().getDocument(), subject(selected));
		updateActions();
		EObject setting = settingOf(selected);
		select(setting, tell && setting != null);
	}

	private NavigatorSettings.Subject subject(Object selected) {
		if (selected == null) {
			return NavigatorSettings.Subject.NOTHING;
		}
		String why = whyHidden(selected);
		String note = why == null ? null : "The application leaves this out. " + why;
		EClass root = design.getRoot();
		if (selected instanceof Place place) {
			if (place.isTab()) {
				return new NavigatorSettings.Subject(place.isLeftOut() ? null : place, null, null, root,
						place.isLeftOut() ? "No tab shows these lists. Drag one onto a tab to have it there." : note);
			}
			if (note == null && place.list().isMany() && groupOf(place).isShown() && design.getLists(place.tab()).size() == 1) {
				note = "It is the only list on its tab, so the application shows what is in the group without the group.";
			}
			return new NavigatorSettings.Subject(null, place.list(), root, root, note);
		}
		FeatureGroup group = selected instanceof FeatureGroup shown ? shown
				: selected instanceof Partition partition ? partition.getGroup() : null;
		if (group != null) {
			EClass owner = preview.getDescribed(group.getOwner().eClass());
			return new NavigatorSettings.Subject(null, preview.getDescribed(group.getReference()), owner, owner, note);
		}
		if (!(selected instanceof EObject object)) {
			return NavigatorSettings.Subject.NOTHING;
		}
		EReference list = object.eContainer() == null ? null : preview.getDescribed(object.eContainmentFeature());
		return new NavigatorSettings.Subject(null, list,
				list == null ? null : preview.getDescribed(object.eContainer().eClass()),
				preview.getDescribed(object.eClass()), note);
	}

	/** What the file has for something of the navigator, or {@code null}. */
	private EObject settingOf(Object selected) {
		if (selected instanceof Place place) {
			return place.isTab() ? design.getSetting(place.tab()) : design.getSettings(place.list());
		}
		EReference list = selected instanceof FeatureGroup || selected instanceof Partition ? listOf(selected) : null;
		return list != null ? design.getSettings(preview.getDescribed(list))
				: selected instanceof EObject object ? design.getSettings(preview.getDescribed(object.eClass())) : null;
	}

	private void updateActions() {
		actions.forEach(EditAction::update);
		openDocument.setEnabled(preview != null);
		madeUp.setEnabled(preview != null && !rootClasses.isEmpty());
	}

	/** Shows the tab, list or first object that something selected in the editor is about. */
	@Override
	void selectedElsewhere(EObject object) {
		if (design == null) {
			return;
		}
		Object found = null;
		FilterSettings filter = object instanceof FilterSettings shown ? shown : null;
		DomainElement element = object instanceof DomainElement shown ? shown : null;
		for (EObject at = object; element == null && found == null && at != null; at = at.eContainer()) {
			found = at instanceof NavigatorTab tab ? design.placeOf(tab) : null;
			element = ApplicationDesign.isEntry(at) ? ApplicationDesign.subjectOf(getApplication(), at) : null;
		}
		if (found == null && element != null) {
			found = element.getElement() instanceof EReference list ? placeOf(list)
					: element.getElement() instanceof EClass eClass ? firstOf(eClass) : null;
		}
		if (found != null) {
			updating = true;
			try {
				tree.setSelection(new StructuredSelection(found), true);
			} finally {
				updating = false;
			}
			showSelected(false);
			if (filter != null) {
				settings.show(filter);
			}
		}
	}

	/** The object selected if it is of a class, or else the first one shown that is. */
	private EObject firstOf(EClass eClass) {
		if (preview.getCopy(eClass.getEPackage()) == null) {
			return null;
		}
		EClass shown = preview.getCopy(eClass);
		if (selected() instanceof EObject object && shown.isInstance(object)) {
			return object;
		}
		TreeIterator<EObject> all = preview.getRoot().eAllContents();
		while (all.hasNext()) {
			EObject object = all.next();
			if (shown.isInstance(object)) {
				return object;
			}
		}
		return null;
	}

	// --- changing it

	/** Executes a command, and gives its result; what it was about is selected. */
	private Object change(Command command) {
		if (command == null || !command.canExecute()) {
			return null;
		}
		execute(command);
		Collection<?> result = command.getResult();
		Object about = result.isEmpty() ? null : result.iterator().next();
		if (about instanceof Place place) {
			next = place;
			cut = null;
		}
		return about;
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
		String root = design.getRoot().getName();
		if (design.getMistake() != null) {
			parts.add(design.getMistake() + ".");
		} else if (!design.isWritten()) {
			parts.add((design.isAnnotated() ? root + "'s tabs are from the model's annotations."
					: "There is a tab for each of " + root + "'s lists.") + " The first change to them writes them to the file.");
		} else {
			parts.add(root + "'s own tabs.");
		}
		parts.add("What the application leaves out is gray.");
		if (mistakes > 0) {
			parts.add(mistakes == 1 ? "1 setting with a mistake has no effect." : mistakes + " settings with mistakes have no effect.");
		}
		return String.join(" ", parts);
	}

	// --- for tests and other parts

	/** The navigator shown, or {@code null}. */
	public NavigatorDesign getDesign() {
		return design;
	}

	/** What the navigator is shown with, or {@code null}. */
	public ApplicationPreview getPreview() {
		return preview;
	}

	public TreeViewer getViewer() {
		return tree;
	}

	/** The controls with the settings of what is selected. */
	public Control getSettings() {
		return settings.getControl();
	}

	/** Does what an action of the tree's menu does, such as {@code Move Up}, if it can be done. */
	public void run(String action) {
		actions.stream().filter(each -> each.getText().equals(action) && each.isEnabled()).findFirst()
				.ifPresent(EditAction::run);
	}

	@Override
	public void dispose() {
		super.dispose();
		if (tree != null) {
			settings.dispose();
			if (preview != null) {
				preview.dispose();
				preview = null;
			}
		}
	}
}
