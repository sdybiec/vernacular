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
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTargetAdapter;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;

import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.FieldLayout;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Section;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormSection;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.ui.FormPageControl;
import com.humanfactor.emf.vernacular.edit.ui.ObjectFormControl;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.model.WizardPage;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.FormDesign;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Item;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Kind;

/**
 * A class's form or wizard drawn as the application draws it, with a made-up
 * object. While it is arranged, a click selects the page, section or field
 * there; else it can be filled in.
 */
final class FormCanvas {

	/** Shown for a class that no object can be made of. */
	static final String NO_OBJECT = "No object can be made of the class or a subclass, so only the outline shows its pages.";

	private static final int MARGIN = 3;
	private static final int TAB_DELAY = 500;
	private static final int SCROLL_EDGE = 20;
	private static final int SCROLL_STEP = 10;

	private final Composite area;
	private final Consumer<Item> select;
	private final DesignDrag drag;
	private final BiConsumer<Item, Boolean> drop;
	private final Map<Object, Item> items = new LinkedHashMap<>();
	private Label nothing;
	private ObjectForm form;
	private ObjectFormControl control;
	private FormDesign design;
	private Item selected;
	private Spot aimed;
	/** The tab a drag is over, and since when. */
	private int tab = -1;
	private long tabSince;

	/**
	 * Where a drop goes.
	 *
	 * @param before whether before the target rather than after it, if it goes
	 *               beside it
	 */
	record Spot(Item target, boolean before) {
	}

	/**
	 * @param select given what the user clicks
	 * @param drag   what is dragged within the designer
	 * @param drop   given what something is dropped on, and whether it goes before
	 *               it, while it is still being dragged
	 */
	FormCanvas(Composite parent, Consumer<Item> select, DesignDrag drag, BiConsumer<Item, Boolean> drop) {
		this.select = select;
		this.drag = drag;
		this.drop = drop;
		area = new Composite(parent, SWT.NONE);
		area.setLayout(new FillLayout());
	}

	Control getControl() {
		return area;
	}

	/** The form as drawn, or {@code null}. */
	ObjectFormControl getForm() {
		return control;
	}

	/** Draws the pages afresh, showing the same one. */
	void show(ApplicationPreview preview, FormDesign design, boolean arranging) {
		int page = control == null ? 0 : control.getTabFolder().getSelectionIndex();
		this.design = design;
		area.setRedraw(false);
		try {
			clear();
			EClass eClass = (EClass) preview.getCopy(design.getEClass().getEPackage())
					.getEClassifier(design.getEClass().getName());
			EObject object = design.getMistake() == null ? objectOf(preview, eClass) : null;
			if (object == null) {
				nothing = new Label(area, SWT.WRAP);
				nothing.setText(design.getMistake() == null ? NO_OBJECT : design.getMistake());
			} else {
				Initialization layouts = Initialization.fromAnnotations();
				List<Page> pages = design.getKind() == Kind.FORM
						? layouts.getFormPages(eClass, object, preview.getAdapterFactory())
						: wizardPages(layouts, eClass, object, preview);
				form = new ObjectForm(object, preview.getEditingDomain(), pages, preview.getAdapterFactory());
				control = new ObjectFormControl(area, form, arranging);
				trace(preview, design, pages);
				TabFolder folder = control.getTabFolder();
				if (page > 0 && page < folder.getItemCount()) {
					folder.setSelection(page);
				}
				if (arranging) {
					followMouse();
					takeDrops();
				}
			}
			area.layout(true, true);
		} finally {
			area.setRedraw(true);
		}
	}

	private static List<Page> wizardPages(Initialization layouts, EClass eClass, EObject object, ApplicationPreview preview) {
		List<Page> pages = layouts.getPages(eClass);
		return pages.isEmpty() ? Initialization.byCategory(object, preview.getAdapterFactory()) : pages;
	}

	/** An object of a class among those made up, or made up now, or of a subclass if it can have none itself. */
	private static EObject objectOf(ApplicationPreview preview, EClass eClass) {
		if (preview.getRoot() == null && !preview.getRootClasses().isEmpty()) {
			preview.showSample(preview.getRootClasses().get(0));
		}
		EObject found = find(preview.getRoot(), eClass);
		if (found != null) {
			return found;
		}
		List<EClass> candidates = new ArrayList<>(List.of(eClass));
		ModelPackages.classes(eClass.getEPackage()).stream().filter(eClass::isSuperTypeOf).forEach(candidates::add);
		for (EClass each : candidates) {
			if (!each.isAbstract() && !each.isInterface()) {
				preview.showSample(each);
				return preview.getRoot();
			}
		}
		return null;
	}

	private static EObject find(EObject root, EClass eClass) {
		if (root == null || root.eClass() == eClass) {
			return root;
		}
		EObject other = null;
		for (Iterator<EObject> all = EcoreUtil.getAllContents(root, false); all.hasNext();) {
			EObject each = all.next();
			if (each.eClass() == eClass) {
				return each;
			}
			if (other == null && eClass.isInstance(each)) {
				other = each;
			}
		}
		return other;
	}

	/** Finds what each part drawn is in the file. */
	private void trace(ApplicationPreview preview, FormDesign design, List<Page> pages) {
		List<Item> designed = design.getPages();
		for (int i = 0; i < pages.size(); i++) {
			Page page = pages.get(i);
			EObject original = page.setting() == null ? null : preview.getOriginal(page.setting());
			Item pageItem = original != null ? new Item(original) : i < designed.size() ? designed.get(i) : null;
			if (pageItem == null || !designed.contains(pageItem)) {
				continue;
			}
			FormPage drawn = form.getPages().get(i);
			items.put(drawn, pageItem);
			for (int j = 0; j < page.sections().size(); j++) {
				Section section = page.sections().get(j);
				FormSection drawnSection = drawn.sections().get(j);
				if (section.setting() != null) {
					items.put(drawnSection, new Item(preview.getOriginal(section.setting())));
				}
				Set<Integer> used = new HashSet<>();
				for (int k = 0; k < section.fields().size(); k++) {
					FieldLayout field = section.fields().get(k);
					Item item = field.setting() != null ? new Item(preview.getOriginal(field.setting()))
							: listed((WizardPage) pageItem.setting(), field, used);
					if (item != null) {
						items.put(drawnSection.fields().get(k), item);
					}
				}
			}
		}
	}

	private static Item listed(WizardPage page, FieldLayout field, Set<Integer> used) {
		for (int i = 0; i < page.getFeatures().size(); i++) {
			if (page.getFeatures().get(i).equals(field.feature().getName()) && used.add(i)) {
				return new Item(page, i);
			}
		}
		return null;
	}

	/** Whether something is drawn: what has a mistake or is empty isn't. */
	boolean draws(Item item) {
		return items.containsValue(item);
	}

	// --- selecting

	private void followMouse() {
		control.getTabFolder().addListener(SWT.Selection, e -> select.accept(shownPage()));
		for (FormPageControl page : control.getPageControls()) {
			// The page takes no input, so what it is in does.
			Composite around = page.getControl().getParent();
			around.addListener(SWT.MouseDown, e -> {
				if (e.button == 1) {
					Item at = at(around.toDisplay(e.x, e.y));
					if (at != null) {
						select.accept(at);
					}
				}
			});
			page.getControl().addListener(SWT.Paint, e -> {
				page.getPage().sections().forEach(section -> {
					Rectangle bounds = page.getSectionControl(section).getBounds();
					mark(e.gc, section, bounds);
					markSpot(e.gc, section, bounds, false);
				});
				Point size = page.getControl().getSize();
				markSpot(e.gc, page.getPage(), new Rectangle(2 * MARGIN, 2 * MARGIN, size.x - 4 * MARGIN, size.y - 4 * MARGIN),
						false);
			});
			for (FormSection section : page.getPage().sections()) {
				page.getSectionControl(section).addListener(SWT.Paint, e -> section.fields().forEach(field -> {
					mark(e.gc, field, boundsOf(page, field));
					markSpot(e.gc, field, boundsOf(page, field), section.columns() > 1);
				}));
			}
		}
	}

	private Item shownPage() {
		int index = control.getTabFolder().getSelectionIndex();
		return index < 0 ? null : items.get(control.getPageControls().get(index).getPage());
	}

	/** Draws a frame around what is selected. */
	private void mark(GC gc, Object part, Rectangle bounds) {
		if (selected == null || !selected.equals(items.get(part))) {
			return;
		}
		gc.setForeground(area.getDisplay().getSystemColor(SWT.COLOR_LIST_SELECTION));
		gc.setLineWidth(2);
		gc.drawRectangle(bounds.x - MARGIN, bounds.y - MARGIN, bounds.width + 2 * MARGIN, bounds.height + 2 * MARGIN);
	}

	/** Shows where a drop goes: a line beside something, or a frame around what it goes in. */
	private void markSpot(GC gc, Object part, Rectangle bounds, boolean across) {
		if (aimed == null || !aimed.target().equals(items.get(part))) {
			return;
		}
		gc.setForeground(area.getDisplay().getSystemColor(SWT.COLOR_LIST_SELECTION));
		if (!FormDesign.isBeside(drag.getDragged(), aimed.target())) {
			gc.setLineWidth(1);
			gc.setLineStyle(SWT.LINE_DASH);
			gc.drawRectangle(bounds.x - MARGIN, bounds.y - MARGIN, bounds.width + 2 * MARGIN, bounds.height + 2 * MARGIN);
			gc.setLineStyle(SWT.LINE_SOLID);
			return;
		}
		gc.setLineWidth(3);
		if (across) {
			int x = aimed.before() ? bounds.x - 2 : bounds.x + bounds.width + 2;
			gc.drawLine(x, bounds.y, x, bounds.y + bounds.height);
		} else {
			int y = aimed.before() ? bounds.y - 2 : bounds.y + bounds.height + 2;
			gc.drawLine(bounds.x, y, bounds.x + bounds.width, y);
		}
	}

	// --- dragging

	private void takeDrops() {
		TabFolder folder = control.getTabFolder();
		DesignDrag.onto(folder, Drops::new);
		for (FormPageControl page : control.getPageControls()) {
			drag.from(page.getControl().getParent(), point -> {
				Item at = at(point);
				return at == null || at.isPage() ? null : at;
			});
		}
	}

	/** Shows where what is dragged over the form would go, and has it go there. */
	private final class Drops extends DropTargetAdapter {

		@Override
		public void dragEnter(DropTargetEvent event) {
			dragOver(event);
		}

		@Override
		public void dragOperationChanged(DropTargetEvent event) {
			dragOver(event);
		}

		@Override
		public void dragOver(DropTargetEvent event) {
			Point point = new Point(event.x, event.y);
			turnTo(point);
			scrollNear(point);
			aim(spotAt(point));
			event.detail = aimed == null ? DND.DROP_NONE : DND.DROP_MOVE;
			event.feedback = DND.FEEDBACK_NONE;
		}

		@Override
		public void dragLeave(DropTargetEvent event) {
			aim(null);
		}

		@Override
		public void drop(DropTargetEvent event) {
			Spot spot = spotAt(new Point(event.x, event.y));
			if (spot != null) {
				drop.accept(spot.target(), spot.before());
			}
		}
	}

	/** Shows a page once a drag has stayed on its tab for a while. */
	private void turnTo(Point point) {
		TabFolder folder = control.getTabFolder();
		TabItem over = folder.getItem(folder.toControl(point));
		int index = over == null ? -1 : folder.indexOf(over);
		if (index != tab) {
			tab = index;
			tabSince = System.currentTimeMillis();
		} else if (index >= 0 && index != folder.getSelectionIndex()
				&& System.currentTimeMillis() - tabSince >= TAB_DELAY) {
			folder.setSelection(index);
		}
	}

	/** Scrolls a long page while a drag is near its top or bottom. */
	private void scrollNear(Point point) {
		int index = control.getTabFolder().getSelectionIndex();
		if (index < 0 || !(control.getPageControls().get(index).getControl().getParent() instanceof ScrolledComposite scrolled)) {
			return;
		}
		Rectangle shown = scrolled.getClientArea();
		int y = scrolled.toControl(point).y;
		int by = y >= 0 && y < SCROLL_EDGE ? -SCROLL_STEP
				: y <= shown.height && y > shown.height - SCROLL_EDGE ? SCROLL_STEP : 0;
		if (by != 0) {
			Point origin = scrolled.getOrigin();
			scrolled.setOrigin(origin.x, origin.y + by);
		}
	}

	private void aim(Spot spot) {
		if (!Objects.equals(aimed, spot)) {
			aimed = spot;
			redraw();
		}
	}

	/** Where what is being dragged would go at a point of the display, or {@code null} if nowhere. */
	private Spot spotAt(Point point) {
		return drag.getDragged() == null ? null : spotAt(drag.getDragged(), point);
	}

	/** Where something would go if it were dropped at a point of the display, or {@code null} if nowhere. */
	Spot spotAt(Object dragged, Point point) {
		Item over = at(point);
		if (over == null || !area.getDisplay().map(shown().getControl().getParent(), null,
				((Composite) shown().getControl().getParent()).getClientArea()).contains(point)) {
			return null;
		}
		FormSection section = over.isPage() ? listAt(point) : null;
		if (over.isSection() || section != null) {
			Item near = nearest(section != null ? section : sectionOf(over), point);
			over = near == null ? over : near;
		}
		Item target = FormDesign.targetOf(dragged, over);
		if (target == null) {
			return null;
		}
		boolean before = false;
		Rectangle bounds = FormDesign.isBeside(dragged, target) ? getBounds(target) : null;
		if (bounds != null) {
			before = target.isField() && columnsOf(target) > 1 ? point.x < bounds.x + bounds.width / 2
					: point.y < bounds.y + bounds.height / 2;
		}
		return design.canDrop(dragged, target, before) ? new Spot(target, before) : null;
	}

	/** The section drawn for the features a page lists, if the point is in it. */
	private FormSection listAt(Point point) {
		FormPageControl page = shown();
		return page.getPage().sections().stream().filter(each -> !items.containsKey(each)
				&& page.getSectionControl(each).getBounds().contains(page.getControl().toControl(point))).findFirst()
				.orElse(null);
	}

	private FormSection sectionOf(Item item) {
		return shown().getPage().sections().stream().filter(each -> item.equals(items.get(each))
				|| each.fields().stream().anyMatch(field -> item.equals(items.get(field)))).findFirst().orElse(null);
	}

	private int columnsOf(Item field) {
		FormSection section = sectionOf(field);
		return section == null ? 1 : section.columns();
	}

	/** The field of a section that is nearest to a point of the display, or {@code null} if it has none. */
	private Item nearest(FormSection section, Point point) {
		FormPageControl page = shown();
		Point local = page.getSectionControl(section).toControl(point);
		Item nearest = null;
		int least = Integer.MAX_VALUE;
		for (Field field : section.fields()) {
			Rectangle at = boundsOf(page, field);
			int distance = Math.max(0, Math.max(at.x - local.x, local.x - at.x - at.width))
					+ Math.max(0, Math.max(at.y - local.y, local.y - at.y - at.height));
			if (distance < least && items.containsKey(field)) {
				least = distance;
				nearest = items.get(field);
			}
		}
		return nearest;
	}

	/** Forgets where a drag was, once it has finished. */
	void dragFinished() {
		tab = -1;
		aim(null);
	}

	private FormPageControl shown() {
		return control.getPageControls().get(control.getTabFolder().getSelectionIndex());
	}

	/** Where a field and its label are in their section. */
	private static Rectangle boundsOf(FormPageControl page, Field field) {
		return page.getLabel(field).getBounds().union(page.getValueField(field).getLayoutControl().getBounds());
	}

	/** What is drawn at a point of the display: a field, else a section, else the page; {@code null} outside. */
	Item at(Point point) {
		if (control == null || shownPage() == null) {
			return null;
		}
		FormPageControl page = control.getPageControls().get(control.getTabFolder().getSelectionIndex());
		for (FormSection section : page.getPage().sections()) {
			Composite body = page.getSectionControl(section);
			Rectangle bounds = body.getBounds();
			if (!bounds.contains(page.getControl().toControl(point))) {
				continue;
			}
			for (Field field : section.fields()) {
				Rectangle around = boundsOf(page, field);
				around = new Rectangle(around.x - MARGIN, around.y - MARGIN, around.width + 2 * MARGIN,
						around.height + 2 * MARGIN);
				if (around.contains(body.toControl(point)) && items.containsKey(field)) {
					return items.get(field);
				}
			}
			if (items.containsKey(section)) {
				return items.get(section);
			}
		}
		return shownPage();
	}

	/** Where something is on the display, or {@code null} if its page doesn't show. */
	Rectangle getBounds(Item item) {
		if (control == null || control.getTabFolder().getSelectionIndex() < 0) {
			return null;
		}
		FormPageControl page = control.getPageControls().get(control.getTabFolder().getSelectionIndex());
		for (FormSection section : page.getPage().sections()) {
			Composite body = page.getSectionControl(section);
			if (item.equals(items.get(section))) {
				return area.getDisplay().map(page.getControl(), null, body.getBounds());
			}
			for (Field field : section.fields()) {
				if (item.equals(items.get(field))) {
					return area.getDisplay().map(body, null, boundsOf(page, field));
				}
			}
		}
		return null;
	}

	/** Shows what is selected, on its page. */
	void select(Item item) {
		selected = item;
		if (control == null) {
			return;
		}
		List<FormPageControl> pages = control.getPageControls();
		for (int i = 0; item != null && i < pages.size(); i++) {
			FormPage page = pages.get(i).getPage();
			boolean here = item.equals(items.get(page))
					|| page.sections().stream().anyMatch(section -> item.equals(items.get(section)))
					|| page.fields().stream().anyMatch(field -> item.equals(items.get(field)));
			if (here && control.getTabFolder().getSelectionIndex() != i) {
				control.getTabFolder().setSelection(i);
			}
		}
		redraw();
	}

	private void redraw() {
		if (control != null) {
			control.getPageControls().forEach(page -> page.getControl().redraw(0, 0, page.getControl().getSize().x,
					page.getControl().getSize().y, true));
		}
	}

	void clear() {
		items.clear();
		aimed = null;
		tab = -1;
		if (nothing != null) {
			nothing.dispose();
			nothing = null;
		}
		if (control != null) {
			control.getControl().dispose();
			control = null;
			form.dispose();
			form = null;
		}
	}
}
