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

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.part.ViewPart;

import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.app.ui.TabContentProvider;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider;
import com.humanfactor.emf.vernacular.edit.ui.ObjectFormControl;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable;
import com.humanfactor.emf.vernacular.edit.ui.table.TableColumns;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * The application of the model file edited last, as its users will see it: its
 * navigator, with the form of what is selected there and the table of the list
 * it is in. It follows every change to the file, saved or not, and to its
 * model.
 * <p>
 * It shows objects made up from the model, which can be changed to see how
 * conditions follow, or a document the developer chooses, read-only. Nothing
 * here is saved. A setting with a mistake is left out until it is right, and a
 * file that can't be read leaves the preview as it was. See
 * {@link ApplicationPreview}.
 */
public class PreviewView extends ViewPart {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.preview";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to preview its application.";

	private ModelFileDocument file;
	private CommandStack stack;
	private ApplicationPreview preview;
	private List<EClass> rootClasses = List.of();
	private int mistakes;
	private String failure;
	private boolean updatePending;

	private Combo roots;
	private Label note;
	private SashForm content;
	private CTabFolder folder;
	private CTabFolder details;
	private Composite formArea;
	private Composite tableArea;
	private List<Tab> tabs = List.of();
	private ObjectForm form;
	private ObjectFormControl formControl;
	private ModelTable table;
	private final List<IAction> filterActions = new ArrayList<>();
	private Action openDocument;
	private Action madeUp;

	private final CommandStackListener stackListener = event -> scheduleUpdate();
	private final Runnable follower = this::scheduleUpdate;

	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partActivated(IWorkbenchPartReference reference) {
			follow(reference.getPart(false));
		}

		@Override
		public void partBroughtToTop(IWorkbenchPartReference reference) {
			follow(reference.getPart(false));
		}

		@Override
		public void partClosed(IWorkbenchPartReference reference) {
			if (reference.getPart(false) instanceof ModelFileEditor) {
				// Another editor of the file, or of another, may be there to follow.
				ModelFileDocument still = editedFile(reference.getPart(false));
				show(still);
			}
		}
	};

	@Override
	public void createPartControl(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(area);
		roots = new Combo(area, SWT.READ_ONLY | SWT.DROP_DOWN);
		roots.setToolTipText("The class a document of the application holds one of");
		GridDataFactory.fillDefaults().align(SWT.BEGINNING, SWT.CENTER).applyTo(roots);
		roots.addListener(SWT.Selection, e -> showSample(rootClasses.get(roots.getSelectionIndex())));
		note = new Label(area, SWT.WRAP);
		GridDataFactory.fillDefaults().align(SWT.FILL, SWT.CENTER).grab(true, false).hint(200, SWT.DEFAULT)
				.applyTo(note);
		content = new SashForm(area, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).span(2, 1).applyTo(content);
		folder = new CTabFolder(content, SWT.BOTTOM | SWT.FLAT);
		folder.addListener(SWT.Selection, e -> showSelected());
		details = new CTabFolder(content, SWT.BOTTOM | SWT.FLAT);
		formArea = detail("Form");
		tableArea = detail("Table");
		details.setSelection(0);
		content.setWeights(2, 3);
		createActions();
		getSite().getPage().addPartListener(partListener);
		show(editedFile(null));
		update();
	}

	private Composite detail(String title) {
		Composite area = new Composite(details, SWT.NONE);
		area.setLayout(new FillLayout());
		CTabItem item = new CTabItem(details, SWT.NONE);
		item.setText(title);
		item.setControl(area);
		return area;
	}

	private void createActions() {
		openDocument = new Action("Open Document...") {
			@Override
			public void run() {
				FileDialog dialog = new FileDialog(getSite().getShell(), SWT.OPEN);
				dialog.setText("Preview with a Document");
				String chosen = dialog.open();
				if (chosen != null) {
					showDocument(URI.createFileURI(new File(chosen).getAbsolutePath()));
				}
			}
		};
		openDocument.setToolTipText("Preview with one of the application's documents, read-only");
		madeUp = new Action("Made-up Objects") {
			@Override
			public void run() {
				showMadeUpObjects();
			}
		};
		madeUp.setToolTipText("Preview with objects made up from the model, made afresh");
		for (IAction action : List.of(openDocument, madeUp)) {
			getViewSite().getActionBars().getToolBarManager().add(action);
			getViewSite().getActionBars().getMenuManager().add(action);
		}
	}

	// --- the file

	private void follow(IWorkbenchPart part) {
		if (part instanceof ModelFileEditor editor && editor.getFile() != null) {
			show(editor.getFile());
		}
	}

	/** The file of the active editor or else of another one, leaving out an editor that is closing. */
	private ModelFileDocument editedFile(IWorkbenchPart closing) {
		List<IWorkbenchPart> editors = new ArrayList<>();
		editors.add(getSite().getPage().getActiveEditor());
		for (var reference : getSite().getPage().getEditorReferences()) {
			editors.add(reference.getPart(false));
		}
		return editors.stream().filter(part -> part != closing).filter(ModelFileEditor.class::isInstance)
				.map(part -> ((ModelFileEditor) part).getFile()).filter(java.util.Objects::nonNull).findFirst()
				.orElse(null);
	}

	private void show(ModelFileDocument newFile) {
		if (newFile == file) {
			return;
		}
		if (file != null) {
			file.removeFollower(follower);
		}
		file = newFile;
		if (file != null) {
			file.addFollower(follower);
		}
		listenTo(null);
		clear();
		scheduleUpdate();
	}

	private void listenTo(CommandStack newStack) {
		if (newStack == stack) {
			return;
		}
		if (stack != null) {
			stack.removeCommandStackListener(stackListener);
		}
		stack = newStack;
		if (stack != null) {
			stack.addCommandStackListener(stackListener);
		}
	}

	/** Shows the file as it is now, once for changes close together, after they are over. */
	private void scheduleUpdate() {
		if (updatePending || content == null || content.isDisposed()) {
			return;
		}
		updatePending = true;
		content.getDisplay().asyncExec(() -> {
			updatePending = false;
			if (!content.isDisposed()) {
				update();
			}
		});
	}

	private void update() {
		if (file != null && file.getModel() == null && preview != null) {
			// It can't be read just now: what it last said stays.
			return;
		}
		listenTo(file == null || file.getModel() == null ? null
				: file.getDocument().getEditingDomain().getCommandStack());
		Application application = file == null ? null : file.getApplication();
		if (application == null) {
			clear();
			showNote();
			return;
		}
		Map<EPackage, VernacularModel> files = new HashMap<>();
		for (DomainPackage each : ApplicationDesign.packagesOf(application)) {
			if (each.getFile() != null) {
				files.put(each.getDescribed(), each.getFile());
			}
		}
		if (preview == null || preview.getDescribed() != application.getDescribed()) {
			String shownRoot = preview == null || preview.getRoot() == null ? null
					: preview.getRoot().eClass().getName();
			URI document = preview == null ? null : preview.getDocument();
			clear();
			preview = new ApplicationPreview(application.getDescribed());
			apply(files);
			showAgain(shownRoot, document);
		} else {
			apply(files);
			showSettings();
		}
		showNote();
	}

	private void apply(Map<EPackage, VernacularModel> files) {
		mistakes = (int) preview.apply(files).stream().filter(FileProblem::isError).count();
	}

	/** Shows the changed model with what was shown before, if that is still possible. */
	private void showAgain(String rootName, URI document) {
		rootClasses = preview.getRootClasses();
		roots.setItems(rootClasses.stream().map(DisplayNames::name).toArray(String[]::new));
		if (document != null) {
			try {
				preview.showDocument(document);
				showModel();
				return;
			} catch (IOException e) {
				failure = failed(document, e);
			}
		}
		if (!rootClasses.isEmpty()) {
			preview.showSample(rootClasses.stream().filter(each -> each.getName().equals(rootName)).findFirst()
					.orElse(rootClasses.get(0)));
			showModel();
		}
	}

	private void clear() {
		clearDetails();
		replaceTabs(List.of());
		if (preview != null) {
			preview.dispose();
			preview = null;
		}
		replaceFilters();
		rootClasses = List.of();
		roots.removeAll();
		mistakes = 0;
		failure = null;
	}

	// --- what to preview with

	/** Previews with objects made up from the model, below one of a class. */
	private void showSample(EClass rootClass) {
		failure = null;
		preview.showSample(rootClass);
		showModel();
		showNote();
	}

	/** Previews with objects made up from the model, made afresh. */
	public void showMadeUpObjects() {
		if (preview != null && !rootClasses.isEmpty()) {
			EClass shown = preview.getRoot() == null ? null : preview.getRoot().eClass();
			showSample(rootClasses.contains(shown) ? shown : rootClasses.get(0));
		}
	}

	/** Previews with one of the application's documents, read-only; if it can't be read, the view says why. */
	public void showDocument(URI uri) {
		if (preview == null) {
			return;
		}
		failure = null;
		try {
			preview.showDocument(uri);
			showModel();
		} catch (IOException e) {
			failure = failed(uri, e);
		}
		showNote();
	}

	private static String failed(URI document, IOException e) {
		return URI.decode(document.lastSegment()) + " can't be shown. " + e.getMessage();
	}

	// --- the application

	/** Shows another model from the top. */
	private void showModel() {
		clearDetails();
		EClass rootClass = preview.getRoot().eClass();
		roots.select(rootClasses.indexOf(rootClass));
		replaceTabs(NavigatorTabs.fromAnnotations().getTabs(rootClass));
		replaceFilters();
		selectFirst();
	}

	/** Shows the same model as the changed settings say. The trees refresh by themselves. */
	private void showSettings() {
		replaceFilters();
		if (preview.getRoot() == null) {
			return;
		}
		List<Tab> now = NavigatorTabs.fromAnnotations().getTabs(preview.getRoot().eClass());
		if (!now.equals(tabs)) {
			Tab showing = folder.getSelectionIndex() < 0 ? null : tabs.get(folder.getSelectionIndex());
			List<Object> expanded = new ArrayList<>();
			for (CTabItem item : folder.getItems()) {
				expanded.addAll(List.of(((TreeViewer) item.getData()).getExpandedElements()));
			}
			IStructuredSelection selection = getViewer() == null ? StructuredSelection.EMPTY
					: getViewer().getStructuredSelection();
			if (showing != null && !showing.showsRoot()) {
				// If the tabs show the root now, it opens on what they showed before.
				expanded.add(preview.getRoot());
			}
			replaceTabs(now);
			for (CTabItem item : folder.getItems()) {
				((TreeViewer) item.getData()).setExpandedElements(expanded.toArray());
			}
			for (int i = 0; showing != null && i < now.size(); i++) {
				if (now.get(i).equals(showing) || now.get(i).title().equals(showing.title())) {
					folder.setSelection(i);
				}
			}
			if (getViewer() != null) {
				getViewer().setSelection(selection);
			}
		}
		showForm(form == null ? null : form.getObject());
		if (table != null) {
			table.setColumns(TableColumns.fromAnnotations().getColumns(table.getReference().getEReferenceType()));
		}
	}

	private void replaceTabs(List<Tab> now) {
		for (CTabItem item : folder.getItems()) {
			((TreeViewer) item.getData()).getControl().dispose();
			item.dispose();
		}
		tabs = now;
		for (Tab tab : now) {
			TreeViewer viewer = new TreeViewer(folder, SWT.H_SCROLL | SWT.V_SCROLL);
			viewer.setContentProvider(new TabContentProvider(preview.getAdapterFactory(), tab, (element, up) -> up));
			ModelLabelProvider.install(viewer, preview.getAdapterFactory());
			viewer.addSelectionChangedListener(event -> showSelected());
			if (tab.showsRoot()) {
				viewer.setAutoExpandLevel(2);
			}
			viewer.setInput(TabContentProvider.input(tab, preview.getRoot()));
			CTabItem item = new CTabItem(folder, SWT.NONE);
			item.setText(tab.title());
			item.setControl(viewer.getControl());
			item.setData(viewer);
		}
		if (!now.isEmpty()) {
			folder.setSelection(0);
		}
	}

	private void selectFirst() {
		TreeViewer viewer = getViewer();
		if (viewer != null && viewer.getTree().getItemCount() > 0) {
			viewer.setSelection(new StructuredSelection(viewer.getTree().getItem(0).getData()));
		}
	}

	private void showSelected() {
		if (getViewer() == null) {
			return;
		}
		Object selected = getViewer().getStructuredSelection().getFirstElement();
		if (selected == null) {
			selectFirst();
			return;
		}
		if (selected instanceof FeatureGroup group) {
			showTable(group.getOwner(), group.getReference());
		} else if (selected instanceof Partition partition) {
			showTable(partition.getGroup().getOwner(), partition.getGroup().getReference());
		} else if (selected instanceof EObject object) {
			if (form == null || form.getObject() != object) {
				showForm(object);
			}
			if (object.eContainer() != null && object.eContainmentFeature().isMany()) {
				showTable(object.eContainer(), object.eContainmentFeature());
			}
		}
	}

	/** Shows an object's form, on the page that shows now if it has it. */
	private void showForm(EObject object) {
		String page = formControl == null || formControl.getTabFolder().getSelectionIndex() < 0 ? null
				: formControl.getTabFolder().getItem(formControl.getTabFolder().getSelectionIndex()).getText();
		clearForm();
		if (object == null) {
			return;
		}
		form = ObjectForm.of(object, preview.getEditingDomain(), Initialization.fromAnnotations(),
				preview.getAdapterFactory());
		formControl = new ObjectFormControl(formArea, form);
		for (TabItem item : formControl.getTabFolder().getItems()) {
			if (item.getText().equals(page)) {
				formControl.getTabFolder().setSelection(item);
			}
		}
		formArea.layout(true, true);
	}

	private void showTable(EObject owner, EReference reference) {
		if (table != null && table.getOwner() == owner && table.getReference() == reference) {
			return;
		}
		clearTable();
		table = new ModelTable(tableArea, preview.getEditingDomain(), preview.getAdapterFactory(),
				TableColumns.fromAnnotations().getColumns(reference.getEReferenceType()));
		table.setInput(owner, reference);
		tableArea.layout(true, true);
	}

	private void clearDetails() {
		clearForm();
		clearTable();
	}

	private void clearForm() {
		if (formControl != null) {
			formControl.getControl().dispose();
			formControl = null;
			form.dispose();
			form = null;
		}
	}

	private void clearTable() {
		if (table != null) {
			table.getViewer().getControl().dispose();
			table = null;
		}
	}

	/** Offers the application's filters in the view menu, as its navigator does. */
	private void replaceFilters() {
		IMenuManager menu = getViewSite().getActionBars().getMenuManager();
		filterActions.forEach(action -> menu.remove(action.getId()));
		filterActions.clear();
		if (preview != null && preview.getRoot() != null) {
			for (TreeFilter filter : preview.getAdapterFactory().getPresentation()
					.getFilters(preview.getRoot().eClass().getEPackage())) {
				Action action = new Action(filter.name(), IAction.AS_CHECK_BOX) {
					@Override
					public void run() {
						preview.getAdapterFactory().setFilterOn(filter.name(), isChecked());
						for (CTabItem item : folder.getItems()) {
							((TreeViewer) item.getData()).refresh();
						}
					}
				};
				action.setId(ID + ".filter." + filter.name());
				action.setChecked(preview.getAdapterFactory().isFilterOn(filter));
				menu.add(action);
				filterActions.add(action);
			}
		}
		getViewSite().getActionBars().updateActionBars();
	}

	/** Says what the preview shows, and what of it isn't as the application will have it. */
	private void showNote() {
		note.setText(describe());
		roots.setVisible(!rootClasses.isEmpty());
		content.setVisible(preview != null);
		openDocument.setEnabled(preview != null);
		madeUp.setEnabled(preview != null);
		note.getParent().layout(true, true);
	}

	private String describe() {
		if (file == null) {
			return NO_FILE;
		}
		if (preview == null) {
			return file.getFailure() != null ? file.getFile().getName() + " can't be read: " + file.getFailure()
					: file.getNotice() == null ? "" : file.getNotice();
		}
		List<String> parts = new ArrayList<>();
		if (failure != null) {
			parts.add(failure);
		}
		if (preview.getRoot() == null) {
			parts.add("The model has no class to show.");
		} else {
			parts.add(preview.getDocument() == null ? "Objects made up from the model. Changes to them aren't saved."
					: URI.decode(preview.getDocument().lastSegment()) + ", read-only.");
		}
		if (mistakes > 0) {
			parts.add(mistakes == 1 ? "1 setting with a mistake is left out." : mistakes + " settings with mistakes are left out.");
		}
		List<String> computed = preview.getPlaceholders();
		if (!computed.isEmpty()) {
			parts.add("Computed by code, so only placeholders here: " + String.join(", ", computed) + ".");
		}
		return String.join(" ", parts);
	}

	/** What the view says about what it shows. */
	public String getNote() {
		return note.getText();
	}

	/** What is shown, or {@code null} while there is no application to show. */
	public ApplicationPreview getPreview() {
		return preview;
	}

	/** The titles of the navigator's tabs. */
	public List<String> getTabTitles() {
		return tabs.stream().map(Tab::title).toList();
	}

	/** The tree of the navigator's tab that shows, or {@code null}. */
	public TreeViewer getViewer() {
		CTabItem item = folder == null ? null : folder.getSelection();
		return item == null ? null : (TreeViewer) item.getData();
	}

	/** The form of the object selected, or {@code null}. */
	public ObjectFormControl getForm() {
		return formControl;
	}

	/** The table of the list selected, or {@code null}. */
	public ModelTable getTable() {
		return table;
	}

	@Override
	public void setFocus() {
		if (getViewer() != null) {
			getViewer().getControl().setFocus();
		} else {
			note.getParent().setFocus();
		}
	}

	@Override
	public void dispose() {
		getSite().getPage().removePartListener(partListener);
		listenTo(null);
		if (file != null) {
			file.removeFollower(follower);
			file = null;
		}
		if (form != null) {
			form.dispose();
		}
		if (preview != null) {
			preview.dispose();
			preview = null;
		}
		super.dispose();
	}
}
