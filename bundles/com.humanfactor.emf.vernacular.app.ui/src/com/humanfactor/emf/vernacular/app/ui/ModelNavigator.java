/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IWorkbenchPartConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.edit.ui.dnd.EditingDomainViewerDropAdapter;
import org.eclipse.emf.edit.ui.dnd.LocalTransfer;
import org.eclipse.emf.edit.ui.dnd.ViewerDragAdapter;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.ISaveablePart;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import org.eclipse.ui.part.ISetSelectionTarget;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.ISaveablesSource;
import org.eclipse.ui.Saveable;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider;
import com.humanfactor.emf.vernacular.edit.ui.ModelTreeViewer;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.MoveToAction;

/**
 * The model navigator: the application's model in a tree, one tab per
 * bounded context ({@link NavigatorTabs}). It is where users find, create,
 * move and delete objects and open editors on them.
 * <p>
 * Each tab has the {@link EditorContextMenu}, with New Child on an empty tab
 * adding to the tab's list, and drag and drop. The navigator shows the
 * document's dirty state and saves it. Subclass it to give it the
 * application's document, and register the subclass as a view. Where several
 * documents can be open, don't give it one: it then shows that of the editor
 * used last ({@link ShownDocument}), and keeps each document's tab, selection
 * and expanded elements while the user works in another.
 *
 * <pre>
 * public class LibraryNavigator extends ModelNavigator {
 *     protected ModelDocument getDocument() {
 *         return LibraryApplication.getDocument();
 *     }
 * }
 * </pre>
 */
public abstract class ModelNavigator extends ViewPart
		implements ISaveablePart, ISaveablesSource, IEditingDomainProvider, IViewerProvider, ISetSelectionTarget {

	private final Map<EClass, Consumer<EObject>> openers = new HashMap<>();
	private boolean listsOpenInTables;
	private static final String OPEN_IN_TABLE = "com.humanfactor.emf.vernacular.app.ui.openInTable";
	private final IAction openInTableAction = new Action(Messages.ModelNavigator_openInTable) {
		{
			setId(OPEN_IN_TABLE);
			setToolTipText(Messages.ModelNavigator_openThisTabsListsInTables);
		}

		@Override
		public void run() {
			openTabInTables();
		}
	};
	/** Shown while there is no document, in a navigator that follows the editors. */
	public static final String NO_DOCUMENT = Messages.ModelNavigator_openAModelToSeeIt;

	/** The document this navigator listens to, or {@code null}. */
	private ModelDocument document;
	/** Which document to show, where the subclass doesn't say. */
	private ShownDocument followed;
	/** How the trees of open documents not showing now were left. */
	private final Map<ModelDocument, TreeState> left = new HashMap<>();

	private record TreeState(Tab tab, ISelection selection, List<Object> expanded) {
	}

	private final List<TreeViewer> viewers = new ArrayList<>();
	private final List<EditorContextMenu> menus = new ArrayList<>();
	private final SelectionProvider selectionProvider = new SelectionProvider();
	private final MoveToAction moveTo = new MoveToAction(this::getEditingDomain,
			text -> getViewSite().getActionBars().getStatusLineManager().setMessage(text), this::revealMoved);
	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void opened(ModelDocument document) {
			domainChanged();
			setInput(getNavigatedRoot());
			showBranch();
		}

		@Override
		public void closed(ModelDocument document) {
			domainChanged();
			setInput(null);
			showBranch();
		}

		@Override
		public void branchChanged(ModelDocument document, String branch) {
			showBranch();
		}

		@Override
		public void dirtyChanged(ModelDocument document, boolean dirty) {
			firePropertyChange(PROP_DIRTY);
		}
	};
	private DocumentBars bars;
	private CTabFolder folder;
	private List<Tab> tabs = List.of();
	/** The filters the user switched, by name, kept across the models the document opens. */
	private final Map<String, Boolean> switchedFilters = new HashMap<>();
	private final List<IAction> filterActions = new ArrayList<>();
	private com.humanfactor.emf.vernacular.edit.Interaction objectInteraction;

	/**
	 * The application's document, or {@code null}, the default, to show the
	 * document of the editor used last. It doesn't change from one to the other.
	 */
	protected ModelDocument getDocument() {
		return null;
	}

	/**
	 * The document this navigator shows: its window's, if the window was
	 * {@linkplain ModelWorkbenchAdvisor#openWindow opened on a document} such
	 * as a past commit's model, else {@link #getDocument()}, else that of the
	 * editor used last; {@code null} if there is none.
	 */
	public ModelDocument getShownDocument() {
		return shown();
	}

	private ModelDocument shown() {
		ModelDocument own = getSite() == null ? null
				: ModelWorkbenchAdvisor.getWindowDocument(getSite().getWorkbenchWindow());
		if (own != null) {
			return own;
		}
		ModelDocument given = getDocument();
		return given != null || followed == null ? given : followed.get();
	}

	private com.humanfactor.emf.vernacular.edit.Interaction interaction() {
		if (objectInteraction == null) {
			objectInteraction = getInteraction();
		}
		return objectInteraction;
	}

	/**
	 * The object whose children the tabs show, or {@code null} while there is
	 * none; by default the open model's root. A navigator can show another
	 * object of the document instead, such as one computed from the model that
	 * arranges it another way: also give its {@link #getNavigatedClass() class}.
	 */
	protected EObject getNavigatedRoot() {
		return shown().getRoot();
	}

	/** The class of the object the tabs are for; by default the document's root class. */
	protected EClass getNavigatedClass() {
		return shown().getRootClass();
	}

	/**
	 * The element above another in the trees; by default the one that contains
	 * it, or its group. A tree that shows an object under one that only refers
	 * to it says so here, so the object can be selected and revealed.
	 *
	 * @param element  an element of a tree
	 * @param standard its parent by default
	 */
	protected Object getTreeParent(Object element, Object standard) {
		return standard;
	}

	/** Sets up a tab's tree once it has its content and labels, such as with a label provider or viewer filters of its own. */
	protected void configureViewer(TreeViewer viewer, Tab tab) {
	}

	/** The tabs; by default from the root class's annotations. */
	protected NavigatorTabs getNavigatorTabs() {
		return NavigatorTabs.fromAnnotations();
	}

	/** How new objects are filled in; by default from the model's annotations. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/**
	 * The object actions offered in context menus and to commands
	 * ({@link com.humanfactor.emf.vernacular.edit.ui.ObjectActionHandler}); by default the
	 * document's ({@link ModelDocument#getInteraction()}).
	 */
	protected com.humanfactor.emf.vernacular.edit.Interaction getInteraction() {
		return shown().getInteraction();
	}

	/** Adds the application's menu contributions to a tab's context menu. */
	protected void configureMenu(EditorContextMenu menu, Tab tab) {
	}

	/**
	 * Sets what double-clicking an object of a class (or a subclass) does, such
	 * as opening an editor on it. Without one, double-clicking expands or
	 * collapses the object.
	 */
	public ModelNavigator setOpener(EClass eClass, Consumer<EObject> opener) {
		openers.put(eClass, opener);
		return this;
	}

	/**
	 * Sets whether double-clicking a list's group node, such as "Books", opens
	 * the list in a {@link ModelTableEditor}. By default it expands or collapses
	 * the node.
	 */
	public ModelNavigator setListsOpenInTables(boolean open) {
		listsOpenInTables = open;
		IToolBarManager toolBar = getViewSite().getActionBars().getToolBarManager();
		if (open && toolBar.find(OPEN_IN_TABLE) == null) {
			toolBar.add(openInTableAction);
		} else if (!open) {
			toolBar.remove(OPEN_IN_TABLE);
		}
		toolBar.update(true);
		return this;
	}

	/** The tool bar action opening the showing tab's lists in table editors, once lists open in tables. */
	public IAction getOpenInTableAction() {
		return openInTableAction;
	}

	private void openTabInTables() {
		Tab tab = getShowingTab();
		if (tab == null || shown() == null || !shown().isOpen()) {
			return;
		}
		for (EReference reference : tab.references()) {
			try {
				ModelTableEditor.open(getSite().getPage(), shown(), getNavigatedRoot(), reference);
			} catch (PartInitException e) {
				org.eclipse.jface.dialogs.ErrorDialog.openError(getSite().getShell(),
						Messages.ModelNavigator_cannotOpenTable, null,
						e.getStatus());
			}
		}
	}

	@Override
	public EditingDomain getEditingDomain() {
		return shown() == null ? null : shown().getEditingDomain();
	}

	private AdapterFactory adapterFactory() {
		return shown().getEditingDomain().getAdapterFactory();
	}

	@Override
	public void createPartControl(Composite parent) {
		if (getDocument() == null) {
			followed = new ShownDocument(getSite().getPage(), this::documentChanged);
		}
		document = shown();
		bars = new DocumentBars(parent, getSite().getPage());
		bars.setDocument(document);
		folder = new CTabFolder(bars.getBody(), SWT.BOTTOM | SWT.FLAT);
		createTabs(tabsNow());
		folder.addListener(SWT.Selection, e -> tabChanged());
		getSite().setSelectionProvider(selectionProvider);
		createFilterMenu();
		if (document != null) {
			document.addListener(documentListener);
			setInput(getNavigatedRoot());
		}
		tabChanged();
		showBranch();
		PartActions.addFind(getViewSite().getActionBars(), getSite(), this::getShownDocument);
		FilesFollower.follow(folder, () -> shown() == null ? null : getNavigatedClass().getEPackage(), this::filesChanged);
	}

	private List<Tab> tabsNow() {
		return shown() == null ? List.of() : getNavigatorTabs().getTabs(getNavigatedClass());
	}

	/** Shows the document of the editor used last, as it was left, in place of another. */
	private void documentChanged() {
		if (folder == null || folder.isDisposed() || shown() == document) {
			return;
		}
		if (document != null) {
			document.removeListener(documentListener);
			if (document.isOpen()) {
				left.put(document, treeState());
			}
		}
		left.keySet().removeIf(other -> !other.isOpen());
		document = shown();
		bars.setDocument(document);
		objectInteraction = null;
		replaceFilterMenu();
		if (document != null) {
			document.addListener(documentListener);
			domainChanged();
		}
		replaceTabs(tabsNow(), left.remove(document));
		showBranch();
		firePropertyChange(PROP_DIRTY);
		// The Problems view lists the problems of the model shown now.
		firePropertyChange(IWorkbenchPartConstants.PROP_INPUT);
	}

	private void createTabs(List<Tab> newTabs) {
		tabs = newTabs;
		for (Tab tab : tabs) {
			CTabItem item = new CTabItem(folder, SWT.NONE);
			item.setText(tab.title());
			TreeViewer viewer = new ModelTreeViewer(folder, SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL);
			ControlNames.set(viewer.getControl(), () -> item.isDisposed() ? null : item.getText());
			viewer.setContentProvider(new TabContentProvider(adapterFactory(), tab, this::getTreeParent));
			ModelLabelProvider.install(viewer, shown().getLabelAdapterFactory());
			if (tab.showsRoot()) {
				viewer.setAutoExpandLevel(2);
			}
			configureViewer(viewer, tab);
			viewer.addDoubleClickListener(event -> open(event.getSelection(), viewer));
			viewer.addSelectionChangedListener(selectionProvider);
			item.setControl(viewer.getControl());
			item.setData(viewer);
			hookMenu(viewer, tab);
			hookDragAndDrop(viewer);
			viewers.add(viewer);
		}
		if (!tabs.isEmpty()) {
			folder.setSelection(0);
		}
	}

	/**
	 * Offers the filters the model's files have now, and makes the tabs afresh
	 * if they differ, keeping the one showing, the selection and what is
	 * expanded. The trees themselves refresh through the presentation.
	 */
	private void filesChanged() {
		if (shown() == null) {
			return;
		}
		replaceFilterMenu();
		List<Tab> now = tabsNow();
		if (!now.equals(tabs)) {
			replaceTabs(now, treeState());
		}
	}

	private void replaceFilterMenu() {
		IMenuManager menu = getViewSite().getActionBars().getMenuManager();
		filterActions.forEach(action -> menu.remove(action.getId()));
		filterActions.clear();
		createFilterMenu();
	}

	private TreeState treeState() {
		List<Object> expanded = new ArrayList<>();
		for (TreeViewer viewer : viewers) {
			expanded.addAll(List.of(viewer.getExpandedElements()));
		}
		return new TreeState(getShowingTab(), selectionProvider.getSelection(), expanded);
	}

	/** Makes the tabs afresh for the document shown now, and shows them as they were left, if they were. */
	private void replaceTabs(List<Tab> now, TreeState state) {
		folder.setRedraw(false);
		try {
			for (CTabItem item : folder.getItems()) {
				((TreeViewer) item.getData()).getControl().dispose();
				item.dispose();
			}
			viewers.clear();
			menus.clear();
			createTabs(now);
			if (document != null) {
				setInput(getNavigatedRoot());
			}
			Tab showing = state == null ? null : state.tab();
			if (state != null) {
				List<Object> expanded = new ArrayList<>(state.expanded());
				EObject root = document == null ? null : getNavigatedRoot();
				if (root != null && showing != null && !showing.showsRoot()) {
					// If the tabs show the root now, it opens on what they showed before.
					expanded.add(root);
				}
				for (TreeViewer viewer : viewers) {
					viewer.setExpandedElements(expanded.toArray());
				}
			}
			if (showing != null) {
				tabs.stream().filter(tab -> tab.equals(showing)).findFirst()
						.or(() -> tabs.stream().filter(tab -> tab.title().equals(showing.title())).findFirst())
						.ifPresent(this::showTab);
			}
			tabChanged();
			if (state != null && getViewer() != null) {
				getViewer().setSelection(state.selection());
			}
		} finally {
			folder.setRedraw(true);
		}
	}

	/** Shows the shared model's branch above the tree, if its repository has branches. */
	private void showBranch() {
		if (shown() == null) {
			setContentDescription(NO_DOCUMENT);
			return;
		}
		String branch = shown().getBranch();
		setContentDescription(branch == null ? "" : NLS.bind(Messages.ModelNavigator_branch, branch));
	}

	private void hookMenu(TreeViewer viewer, Tab tab) {
		EditorContextMenu menu = new EditorContextMenu(getEditingDomain(), getInitialization());
		menu.setInteraction(interaction());
		TabMenus.configure(menu, tab, viewer, this::getNavigatedClass, this::adapterFactory);
		menu.setMoveToAction(moveTo);
		moveTo.addTo(viewer);
		configureMenu(menu, tab);
		MenuManager manager = menu.hook(viewer);
		getSite().registerContextMenu(manager, viewer);
		menus.add(menu);
	}

	private void hookDragAndDrop(TreeViewer viewer) {
		int operations = DND.DROP_COPY | DND.DROP_MOVE | DND.DROP_LINK;
		Transfer[] transfers = { LocalTransfer.getInstance() };
		viewer.addDragSupport(operations, transfers, new ViewerDragAdapter(viewer));
		viewer.addDropSupport(operations, transfers, new EditingDomainViewerDropAdapter(getEditingDomain(), viewer) {
			@Override
			public void dragEnter(DropTargetEvent event) {
				// Each open model has its own domain: drop into the one open now.
				domain = getEditingDomain();
				super.dragEnter(event);
			}
		});
	}

	/** Shows what Move To… moved, copied or linked once the trees show it there, ready for the next key. */
	private void revealMoved(List<?> objects) {
		folder.getDisplay().asyncExec(() -> {
			if (!folder.isDisposed()) {
				selectReveal(new StructuredSelection(objects));
				setFocus();
			}
		});
	}

	/** Move To…, which does what dragging in the tabs does without dragging. */
	public MoveToAction getMoveToAction() {
		return moveTo;
	}

	/** Each open model has its own editing domain: the menus run commands in the one open now. */
	private void domainChanged() {
		for (EditorContextMenu menu : menus) {
			menu.setEditingDomain(getEditingDomain());
		}
		PresentationAdapterFactory presentation = presentationFactory();
		if (presentation != null) {
			switchedFilters.forEach(presentation::setFilterOn);
		}
	}

	/** Offers the presentation's filters for the packages of the root's model in the view menu, to switch on and off. */
	private void createFilterMenu() {
		PresentationAdapterFactory presentation = presentationFactory();
		if (presentation == null) {
			return;
		}
		IMenuManager menu = getViewSite().getActionBars().getMenuManager();
		for (TreeFilter filter : presentation.getPresentation()
				.getFilters(getNavigatedClass().getEPackage())) {
			IAction action = new Action(filter.name(), IAction.AS_CHECK_BOX) {
				@Override
				public void run() {
					setFilterOn(filter.name(), isChecked());
				}
			};
			action.setId(FILTER_PREFIX + filter.name());
			action.setChecked(presentation.isFilterOn(filter));
			menu.add(action);
			filterActions.add(action);
		}
		getViewSite().getActionBars().updateActionBars();
	}

	/** The view menu's actions switching filters, in the order the presentation declares them. */
	public List<IAction> getFilterActions() {
		return List.copyOf(filterActions);
	}

	/** Switches the filters with a name on or off, and shows the tree again. */
	public void setFilterOn(String name, boolean on) {
		switchedFilters.put(name, on);
		PresentationAdapterFactory presentation = presentationFactory();
		if (presentation != null) {
			presentation.setFilterOn(name, on);
		}
		for (IAction action : filterActions) {
			if (action.getId().equals(FILTER_PREFIX + name)) {
				action.setChecked(on);
			}
		}
		for (TreeViewer viewer : viewers) {
			if (!viewer.getControl().isDisposed()) {
				viewer.refresh();
			}
		}
	}

	private static final String FILTER_PREFIX = "com.humanfactor.emf.vernacular.app.ui.navigator.filter.";

	/** The presentation adapter factory under any decorating factories, such as validation's. */
	private PresentationAdapterFactory presentationFactory() {
		if (shown() == null) {
			return null;
		}
		AdapterFactory factory = adapterFactory();
		while (!(factory instanceof PresentationAdapterFactory)
				&& factory instanceof org.eclipse.emf.edit.provider.DecoratorAdapterFactory decorator) {
			factory = decorator.getDecoratedAdapterFactory();
		}
		return factory instanceof PresentationAdapterFactory presentation ? presentation : null;
	}

	private void open(ISelection selection, TreeViewer viewer) {
		if (!(selection instanceof IStructuredSelection structured) || structured.size() != 1 || moveTo.isWaiting()) {
			return;
		}
		Object element = structured.getFirstElement();
		if (listsOpenInTables && element instanceof FeatureGroup group) {
			try {
				ModelTableEditor.open(getSite().getPage(), shown(), group.getOwner(), group.getReference());
			} catch (PartInitException e) {
				org.eclipse.jface.dialogs.ErrorDialog.openError(getSite().getShell(),
						Messages.ModelNavigator_cannotOpenTable, null,
						e.getStatus());
			}
			return;
		}
		Consumer<EObject> opener = element instanceof EObject object ? opener(object.eClass()) : null;
		if (opener != null) {
			opener.accept((EObject) element);
		} else {
			viewer.setExpandedState(element, !viewer.getExpandedState(element));
		}
	}

	private Consumer<EObject> opener(EClass eClass) {
		Consumer<EObject> opener = openers.get(eClass);
		List<EClass> superTypes = eClass.getEAllSuperTypes();
		for (int i = superTypes.size() - 1; opener == null && i >= 0; i--) {
			opener = openers.get(superTypes.get(i));
		}
		return opener;
	}

	private void setInput(EObject root) {
		for (int i = 0; i < viewers.size(); i++) {
			TreeViewer viewer = viewers.get(i);
			if (!viewer.getControl().isDisposed()) {
				viewer.setInput(TabContentProvider.input(tabs.get(i), root));
			}
		}
	}

	private void tabChanged() {
		TreeViewer viewer = getViewer();
		selectionProvider.setCurrent(viewer);
		int index = viewers.indexOf(viewer);
		if (index >= 0) {
			moveTo.selectionChanged(viewer.getStructuredSelection());
			menus.get(index).setGlobalActionHandlers(getViewSite().getActionBars());
		} else {
			IActionBars bars = getViewSite().getActionBars();
			for (ActionFactory action : List.of(ActionFactory.UNDO, ActionFactory.REDO, ActionFactory.CUT,
					ActionFactory.COPY, ActionFactory.PASTE, ActionFactory.DELETE)) {
				bars.setGlobalActionHandler(action.getId(), null);
			}
			bars.setGlobalActionHandler(MoveToAction.ID, null);
			bars.updateActionBars();
		}
	}

	/** The tree of the tab that is showing. */
	@Override
	public TreeViewer getViewer() {
		CTabItem item = folder == null ? null : folder.getSelection();
		return item == null ? null : (TreeViewer) item.getData();
	}

	/**
	 * Answers {@link com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker} and
	 * the other validation services when the document validates, so the Model
	 * Problems view lists its problems.
	 */
	@Override
	public <T> T getAdapter(Class<T> type) {
		if (shown() == null) {
			return super.getAdapter(type);
		}
		if (type == ModelDocument.class) {
			return type.cast(shown());
		}
		if (type == IPropertySheetPage.class) {
			return type.cast(createPropertySheetPage());
		}
		if (type == com.humanfactor.emf.vernacular.edit.Interaction.class) {
			return type.cast(interaction());
		}
		EditorValidation validation = shown().getValidation();
		T adapter = validation == null ? null : validation.getAdapter(type);
		return adapter != null ? adapter : super.getAdapter(type);
	}

	/**
	 * Shows the tab with the first selected object, and selects and reveals the
	 * objects there, such as a problem's object opened from the Problems view.
	 */
	@Override
	public void selectReveal(ISelection selection) {
		if (!(selection instanceof IStructuredSelection structured) || structured.isEmpty()) {
			return;
		}
		Tab tab = tabShowing(structured.getFirstElement());
		if (tab != null && tab != getShowingTab()) {
			showTab(tab);
		}
		TreeViewer viewer = getViewer();
		if (viewer != null) {
			viewer.setSelection(selection, true);
		}
	}

	/** The tab whose lists contain an object, or {@code null}. */
	private Tab tabShowing(Object element) {
		if (!(element instanceof EObject object)) {
			return null;
		}
		EObject root = getNavigatedRoot();
		Object at = object;
		while (at != null) {
			Object parent = getTreeParent(at, at instanceof EObject o ? o.eContainer() : null);
			if (parent == root) {
				Object child = at;
				return tabs.stream().filter(tab -> tab.references().stream()
						.anyMatch(reference -> TabContentProvider.holds(root, reference, child))).findFirst().orElse(null);
			}
			at = parent;
		}
		return null;
	}

	/** The tab that is showing, or {@code null}. */
	public Tab getShowingTab() {
		TreeViewer viewer = getViewer();
		int index = viewers.indexOf(viewer);
		return index < 0 ? null : tabs.get(index);
	}

	/** The tabs, in order. */
	public List<Tab> getTabs() {
		return tabs;
	}

	/** The tree of a tab. */
	public TreeViewer getViewer(Tab tab) {
		int index = tabs.indexOf(tab);
		return index < 0 ? null : viewers.get(index);
	}

	/** Shows a tab. */
	public void showTab(Tab tab) {
		int index = tabs.indexOf(tab);
		if (index >= 0) {
			folder.setSelection(index);
			tabChanged();
		}
	}

	/** The context menu of a tab. */
	public EditorContextMenu getMenu(Tab tab) {
		int index = tabs.indexOf(tab);
		return index < 0 ? null : menus.get(index);
	}

	@Override
	public void setFocus() {
		TreeViewer viewer = getViewer();
		if (viewer != null) {
			viewer.getControl().setFocus();
		} else if (folder != null) {
			folder.setFocus();
		}
	}

	@Override
	public void dispose() {
		if (followed != null) {
			followed.dispose();
		}
		if (document != null) {
			document.removeListener(documentListener);
		}
		super.dispose();
	}

	// --- saving: the document's state, not the view's

	@Override
	public boolean isDirty() {
		return shown() != null && shown().isDirty();
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
		if (shown() == null) {
			return;
		}
		Diagnostic diagnostic = shown().save();
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			if (diagnostic.getSeverity() != Diagnostic.CANCEL) {
				org.eclipse.jface.dialogs.ErrorDialog.openError(getSite().getShell(), Messages.ModelNavigator_saveFailed,
						null,
						org.eclipse.emf.common.util.BasicDiagnostic.toIStatus(diagnostic));
			}
			if (monitor != null) {
				monitor.setCanceled(true);
			}
		}
	}

	@Override
	public void doSaveAs() {
		// Save As belongs to the application's File menu.
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	/** Closing the navigator leaves the model open, so it does not ask to save. */
	@Override
	public boolean isSaveOnCloseNeeded() {
		return false;
	}

	/**
	 * The document, shared with every editor showing part of it. None where the
	 * navigator follows the editors: they keep their documents open, so the
	 * workbench asks about unsaved changes when they close, whatever this shows.
	 */
	@Override
	public Saveable[] getSaveables() {
		return getDocument() == null && followed != null ? new Saveable[0] : getActiveSaveables();
	}

	/** The document shown, which Save saves while the navigator is active. */
	@Override
	public Saveable[] getActiveSaveables() {
		return shown() != null && shown().isOpen() ? new Saveable[] { new DocumentSaveable(shown()) }
				: new Saveable[0];
	}

	/** Forwards the selection of the tab that is showing. */
	private static final class SelectionProvider implements ISelectionProvider, ISelectionChangedListener {

		private final List<ISelectionChangedListener> listeners = new ArrayList<>();
		private Viewer current;

		void setCurrent(Viewer viewer) {
			current = viewer;
			fire(getSelection());
		}

		@Override
		public void selectionChanged(SelectionChangedEvent event) {
			if (event.getSelectionProvider() == current) {
				fire(event.getSelection());
			}
		}

		private void fire(ISelection selection) {
			SelectionChangedEvent event = new SelectionChangedEvent(this, selection);
			for (ISelectionChangedListener listener : List.copyOf(listeners)) {
				listener.selectionChanged(event);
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
		public ISelection getSelection() {
			return current == null ? StructuredSelection.EMPTY : current.getSelection();
		}

		@Override
		public void setSelection(ISelection selection) {
			if (current != null) {
				current.setSelection(selection, true);
			}
		}
	}

	/**
	 * Makes the Properties view's page for this part: by default a
	 * {@link DocumentPropertySheetPage} with editors chosen by annotations.
	 */
	protected IPropertySheetPage createPropertySheetPage() {
		return new DocumentPropertySheetPage(shown());
	}
}
