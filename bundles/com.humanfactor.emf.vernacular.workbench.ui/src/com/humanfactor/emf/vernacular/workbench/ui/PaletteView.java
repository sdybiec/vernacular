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

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuCreator;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IActionBars;

import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.icons.ColorNames;
import com.humanfactor.emf.vernacular.icons.Hsl;
import com.humanfactor.emf.vernacular.icons.KnownPalette;
import com.humanfactor.emf.vernacular.icons.PaletteAdvice;
import com.humanfactor.emf.vernacular.icons.PaletteGenerator;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationPalette;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/**
 * The colors of the application whose model file was edited last, which its
 * icon designs name: each with how many icons use it, how people with color
 * blindness see them, and what to know about them. It generates palettes around
 * the colors that are checked, and changes a color by its hue, saturation and
 * lightness. Each change is one command in the editor, and the icons follow.
 */
public class PaletteView extends ModelFileView {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.palette";

	/** Shown while no model file has been opened. */
	public static final String NO_FILE = "Open a Vernacular model file to choose its application's colors.";

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	/** The styles that palettes can be generated in, by name. */
	private enum Style {
		BALANCED("Balanced", PaletteGenerator.BALANCED), VIBRANT("Vibrant", PaletteGenerator.VIBRANT),
		SUBTLE("Subtle", PaletteGenerator.SUBTLE), SPECTRUM("Spectrum", PaletteGenerator.SPECTRUM);

		private final String label;
		private final PaletteGenerator generator;

		Style(String label, PaletteGenerator generator) {
			this.label = label;
			this.generator = generator;
		}
	}

	private Table table;
	private Combo style;
	private Spinner count;
	private ObjectFormPane form;
	private HslSliders sliders;
	private VisionChart chart;
	private Text advice;
	private Action generate;
	private Action use;
	private Action add;
	private Action remove;

	/** Colors that generating is to leave as they are, while the view is open. */
	private final Set<PaletteColor> kept = new HashSet<>();
	private List<PaletteColor> colors = List.of();
	private PaletteColor shown;

	@Override
	Control createContent(Composite parent, IActionBars bars) {
		SashForm content = new SashForm(parent, SWT.HORIZONTAL);
		createTable(content);
		createEditor(content);
		Composite right = new Composite(content, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(right);
		chart = new VisionChart(right);
		GridDataFactory.fillDefaults().grab(true, false).hint(200, SWT.DEFAULT).applyTo(chart.getControl());
		advice = new Text(right, SWT.MULTI | SWT.READ_ONLY | SWT.WRAP | SWT.V_SCROLL);
		ControlNames.set(advice, "Advice");
		GridDataFactory.fillDefaults().grab(true, true).hint(200, 60).applyTo(advice);
		content.setWeights(3, 3, 3);
		createActions(bars);
		return content;
	}

	private void createTable(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		Composite settings = new Composite(area, SWT.NONE);
		GridLayoutFactory.swtDefaults().margins(5, 3).numColumns(4).applyTo(settings);
		new Label(settings, SWT.NONE).setText("Style:");
		style = new Combo(settings, SWT.READ_ONLY | SWT.DROP_DOWN);
		style.setItems(Arrays.stream(Style.values()).map(each -> each.label).toArray(String[]::new));
		style.select(0);
		style.setToolTipText("How different the colors that Generate Palette makes can be");
		new Label(settings, SWT.NONE).setText("Colors:");
		count = new Spinner(settings, SWT.BORDER);
		count.setValues(8, 1, PaletteGenerator.MOST, 0, 1, 5);
		count.setToolTipText("How many colors Generate Palette makes, with those it keeps");
		table = new Table(area, SWT.CHECK | SWT.FULL_SELECTION | SWT.BORDER | SWT.SINGLE);
		table.setHeaderVisible(true);
		ControlNames.set(table, "Colors");
		table.setToolTipText("Checked colors are kept when a palette is generated");
		GridDataFactory.fillDefaults().grab(true, true).applyTo(table);
		int[] widths = { 130, 80, 60 };
		String[] titles = { "Keep", "Value", "Icons" };
		for (int i = 0; i < titles.length; i++) {
			TableColumn column = new TableColumn(table, i == 2 ? SWT.RIGHT : SWT.LEFT);
			column.setText(titles[i]);
			column.setWidth(widths[i]);
		}
		table.addListener(SWT.Selection, this::tableChanged);
	}

	private void tableChanged(Event e) {
		PaletteColor color = (PaletteColor) e.item.getData();
		if (e.detail != SWT.CHECK) {
			show(color, true);
		} else if (((TableItem) e.item).getChecked()) {
			kept.add(color);
		} else {
			kept.remove(color);
		}
	}

	private void createEditor(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(area);
		sliders = new HslSliders(area, value -> {
			if (shown != null) {
				execute(SetCommand.create(domain(), shown, P.getPaletteColor_Value(), value));
			}
		});
		GridDataFactory.fillDefaults().grab(true, false).applyTo(sliders.getControl());
		form = new ObjectFormPane(area) {
			@Override
			protected String getNothingShown() {
				return "";
			}
		};
		GridDataFactory.fillDefaults().grab(true, true).applyTo(form.getControl());
	}

	private void createActions(IActionBars bars) {
		generate = action("Generate Palette", "Make up new colors in place of those that aren't checked",
				() -> execute(ApplicationPalette.generate(getApplication(), Style.values()[style.getSelectionIndex()].generator,
						kept, count.getSelection(), RandomGenerator.getDefault())));
		use = new KnownPalettes();
		add = action("Add Color", "Add a color to the palette", this::add);
		remove = action("Remove Color", "Remove the selected color from the palette",
				() -> execute(RemoveCommand.create(domain(), shown.eContainer(), P.getPalette_Colors(), shown)));
		for (IAction action : List.of(generate, use, add, remove)) {
			bars.getToolBarManager().add(action);
			bars.getMenuManager().add(action);
		}
	}

	private EditingDomain domain() {
		return getFile().getDocument().getEditingDomain();
	}

	private void add() {
		Palette palette = ApplicationPalette.of(getApplication());
		if (palette == null) {
			// The first color of a palette that has to be made as well.
			execute(ApplicationPalette.generate(getApplication(), PaletteGenerator.SPECTRUM, Set.of(), 1,
					RandomGenerator.getDefault()));
			return;
		}
		List<String> now = palette.getColors().stream().map(PaletteColor::getValue)
				.filter(value -> value != null && value.matches("#[0-9a-fA-F]{6}")).toList();
		Set<Integer> all = new HashSet<>();
		for (int i = 0; i < now.size(); i++) {
			all.add(i);
		}
		String value = PaletteGenerator.BALANCED.generate(now, all, now.size() + 1, RandomGenerator.getDefault()).getLast();
		PaletteColor color = VernacularFactory.eINSTANCE.createPaletteColor();
		color.setValue(value);
		color.setName(ColorNames.name(value, colors.stream().map(PaletteColor::getName).toList()));
		shown = color;
		execute(AddCommand.create(domain(), palette, P.getPalette_Colors(), color));
	}

	/** A button with a menu of the palettes that others made. */
	private final class KnownPalettes extends Action implements IMenuCreator {

		private final MenuManager palettes = new MenuManager();

		KnownPalettes() {
			super("Use Palette", IAction.AS_DROP_DOWN_MENU);
			setToolTipText("Use one of ColorBrewer's palettes, but for the colors that are checked");
			for (KnownPalette palette : KnownPalette.values()) {
				palettes.add(action(palette.getLabel() + " (" + palette.getColors().size() + " colors)", null,
						() -> execute(ApplicationPalette.use(getApplication(), palette, kept))));
			}
			setMenuCreator(this);
		}

		@Override
		public void runWithEvent(Event event) {
			Menu menu = getMenu(table);
			menu.setVisible(true);
		}

		@Override
		public Menu getMenu(Control parent) {
			return palettes.createContextMenu(parent);
		}

		@Override
		public Menu getMenu(Menu parent) {
			Menu menu = new Menu(parent);
			for (var item : palettes.getItems()) {
				item.fill(menu, -1);
			}
			return menu;
		}

		@Override
		public void dispose() {
			palettes.dispose();
		}
	}

	// --- what is shown

	@Override
	void show(Application application) {
		List<PaletteColor> before = colors;
		colors = application == null ? List.of() : ApplicationPalette.colors(application);
		kept.retainAll(colors);
		if (colors.size() != before.size() && !colors.isEmpty()) {
			count.setSelection(ApplicationPalette.of(application).getColors().size());
		}
		while (table.getItemCount() > colors.size()) {
			table.getItem(table.getItemCount() - 1).dispose();
		}
		for (int i = 0; i < colors.size(); i++) {
			TableItem item = i < table.getItemCount() ? table.getItem(i) : new TableItem(table, SWT.NONE);
			PaletteColor color = colors.get(i);
			String name = Objects.requireNonNullElse(color.getName(), "");
			int uses = ApplicationPalette.uses(application, name).size();
			item.setData(color);
			item.setText(new String[] { name, Objects.requireNonNullElse(color.getValue(), ""),
					uses == 0 ? "" : String.valueOf(uses) });
			RGB rgb = Swatches.rgb(color.getValue());
			item.setBackground(1, rgb == null ? null : new Color(rgb));
			item.setForeground(1, rgb == null ? null : new Color(Swatches.over(rgb)));
			item.setChecked(kept.contains(color));
		}
		chart.show(colors.stream().map(PaletteColor::getValue).filter(value -> Swatches.rgb(value) != null).toList());
		advice.setText(String.join("\n", PaletteAdvice.of(colors).stream().map(each -> "• " + each.message()).toList()));
		for (IAction action : List.of(generate, use, add)) {
			action.setEnabled(application != null);
		}
		show(index(colors, shown) >= 0 ? shown : same(before), false);
	}

	/** The color in the place of the one shown before, or the last one if there are fewer now. */
	private PaletteColor same(List<PaletteColor> before) {
		return colors.isEmpty() ? null : colors.get(Math.max(0, Math.min(index(before, shown), colors.size() - 1)));
	}

	/** Where a color is, or -1 if it isn't there or is {@code null}. */
	private static int index(List<PaletteColor> colors, PaletteColor color) {
		return color == null ? -1 : colors.indexOf(color);
	}

	private void show(PaletteColor color, boolean tell) {
		shown = color;
		table.setSelection(index(colors, color));
		form.show(color == null ? null : getFile().getDocument(), color);
		sliders.show(color == null || Swatches.rgb(color.getValue()) == null ? null : color.getValue(), color);
		remove.setEnabled(color != null);
		select(color, tell);
	}

	@Override
	String getNoFileNote() {
		return NO_FILE;
	}

	@Override
	String describe(Application application) {
		if (colors.isEmpty()) {
			return "The application has no palette yet. Generate Palette makes one, and so does generating its icons.";
		}
		return colors.size() + (colors.size() == 1 ? " color" : " colors")
				+ ". Icon designs name them, so the icons change with them. Checked colors are kept when a palette is generated.";
	}

	@Override
	void selectedElsewhere(EObject object) {
		if (object instanceof PaletteColor color && color != shown && colors.contains(color)) {
			show(color, false);
		}
	}

	// --- for tests and other parts

	/** The palette's colors, in the order shown. */
	public List<PaletteColor> getColors() {
		return colors;
	}

	/** The color selected, or {@code null}. */
	public PaletteColor getColor() {
		return shown;
	}

	/** Selects a color. */
	public void setColor(PaletteColor color) {
		if (index(colors, color) >= 0) {
			show(color, true);
		}
	}

	/** What the view says there is to know about the colors. */
	public String getAdvice() {
		return advice.getText();
	}

	@Override
	public void dispose() {
		super.dispose();
		if (form != null) {
			form.dispose();
			use.setMenuCreator(null);
		}
	}
}
