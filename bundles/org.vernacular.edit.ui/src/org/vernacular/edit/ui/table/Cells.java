/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui.table;

import java.text.Collator;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationStrategy;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.vernacular.edit.DisplayNames;
import org.vernacular.edit.PresentationAdapterFactory;
import org.vernacular.edit.access.ModelAccess;
import org.vernacular.edit.ui.ModelLabelProvider;
import org.vernacular.edit.ui.properties.ModelPropertySourceProvider.ModelPropertyDescriptor;
import org.vernacular.edit.ui.properties.PropertyEditors;
import org.vernacular.edit.ui.table.ModelTable.SortKey;

/**
 * What {@link ModelTable} and {@link ModelTreeTable} share: cells' text, icons,
 * order and editing.
 */
final class Cells {

	private final EditingDomain domain;
	private final AdapterFactory adapterFactory;
	private final AdapterFactoryLabelProvider labels;
	private final Supplier<PropertyEditors> editors;
	private final Collator collator = Collator.getInstance();

	Cells(EditingDomain domain, AdapterFactory adapterFactory, Supplier<PropertyEditors> editors) {
		this.domain = domain;
		this.adapterFactory = adapterFactory;
		this.labels = new AdapterFactoryLabelProvider(adapterFactory);
		this.editors = editors;
	}

	private ModelLabelProvider rowLabels;

	void dispose() {
		labels.dispose();
		if (rowLabels != null) {
			rowLabels.dispose();
		}
	}

	/**
	 * Gives the label column styled labels and every row tooltips, in the
	 * viewer's fonts and colors.
	 */
	void showIn(ColumnViewer viewer) {
		rowLabels = new ModelLabelProvider(adapterFactory, viewer);
		ColumnViewerToolTipSupport.enableFor(viewer);
	}

	/**
	 * The label column's styled text: the object's styled label, unless the
	 * table shows other text for it.
	 */
	StyledString getStyledText(Column column, Object row, String text) {
		if (column.isLabel() && rowLabels != null && row instanceof EObject) {
			StyledString styled = rowLabels.getStyledStringProvider().getStyledText(row);
			if (styled != null && styled.getString().equals(text)) {
				return styled;
			}
		}
		return new StyledString(text == null ? "" : text);
	}

	/** A row's tooltip, shown over its label column. */
	String getToolTipText(Column column, Object row) {
		return column.isLabel() && rowLabels != null && row instanceof EObject ? rowLabels.getToolTipText(row)
				: null;
	}

	/**
	 * The feature a column shows for a row: the column's own if the row has it,
	 * or else the row's feature of the same name, so that one column can show
	 * the {@code name} of objects of unrelated classes. {@code null} for the
	 * label column, objects that are not {@link EObject}s, and rows with no such
	 * feature.
	 */
	static EStructuralFeature featureFor(Column column, Object row) {
		if (column.isLabel() || !(row instanceof EObject object)) {
			return null;
		}
		EClass eClass = object.eClass();
		if (eClass.getEAllStructuralFeatures().contains(column.feature())) {
			return column.feature();
		}
		return eClass.getEStructuralFeature(column.id());
	}

	String getText(Column column, Object row) {
		if (column.isLabel()) {
			return labels.getText(row);
		}
		EStructuralFeature feature = featureFor(column, row);
		if (feature == null) {
			return "";
		}
		EObject object = (EObject) row;
		Object value = object.eGet(feature);
		if (value instanceof EObject eObject) {
			return labels.getText(eObject);
		}
		if (value instanceof Collection<?> values && feature instanceof EReference) {
			return String.join(", ", values.stream().map(labels::getText).toList());
		}
		if (feature.getEType() instanceof EEnum eEnum && !feature.isMany()) {
			String name = DisplayNames.explicitEnumerator(eEnum, value);
			if (name != null) {
				return name;
			}
		}
		IItemPropertyDescriptor descriptor = getDescriptor(object, feature);
		if (descriptor != null) {
			return descriptor.getLabelProvider(object).getText(value);
		}
		return value == null ? "" : value.toString();
	}

	Image getImage(Column column, Object row) {
		if (column.isLabel()) {
			return labels.getImage(row);
		}
		EStructuralFeature feature = featureFor(column, row);
		return feature != null && ((EObject) row).eGet(feature) instanceof EObject value ? labels.getImage(value)
				: null;
	}

	/**
	 * A label provider for one column, asking the owner for text and icons; the
	 * label column also shows styled labels and tooltips.
	 */
	CellLabelProvider labelProvider(CellText text, Column column) {
		if (!column.isLabel()) {
			return new ColumnLabelProvider() {
				@Override
				public String getText(Object element) {
					return text.getText(column, element);
				}

				@Override
				public Image getImage(Object element) {
					return text.getImage(column, element);
				}
			};
		}
		return new DelegatingStyledCellLabelProvider(new DelegatingStyledCellLabelProvider.IStyledLabelProvider() {
			@Override
			public StyledString getStyledText(Object element) {
				return Cells.this.getStyledText(column, element, text.getText(column, element));
			}

			@Override
			public Image getImage(Object element) {
				return text.getImage(column, element);
			}

			@Override
			public void addListener(ILabelProviderListener listener) {
				// Cells are refreshed by the table.
			}

			@Override
			public void removeListener(ILabelProviderListener listener) {
				// Cells are refreshed by the table.
			}

			@Override
			public boolean isLabelProperty(Object element, String property) {
				return false;
			}

			@Override
			public void dispose() {
				// The row labels are disposed of with the cells.
			}
		}) {
			@Override
			public String getToolTipText(Object element) {
				return Cells.this.getToolTipText(column, element);
			}
		};
	}

	/** Where a column's label provider gets its cells from. */
	interface CellText {
		String getText(Column column, Object row);

		Image getImage(Column column, Object row);
	}

	IItemPropertyDescriptor getDescriptor(EObject object, EStructuralFeature feature) {
		if (adapterFactory.adapt(object, IItemPropertySource.class) instanceof IItemPropertySource source) {
			List<IItemPropertyDescriptor> descriptors = source.getPropertyDescriptors(object);
			if (descriptors != null) {
				for (IItemPropertyDescriptor descriptor : descriptors) {
					if (descriptor.getFeature(object) == feature) {
						return descriptor;
					}
				}
			}
		}
		return null;
	}

	/**
	 * A feature's display name: from code or a Vernacular model file, else
	 * from a sample of a class that has it, else from {@link DisplayNames}.
	 */
	String getHeader(EStructuralFeature feature, EClass rowType) {
		String explicit = DisplayNames.explicitName(feature);
		if (explicit != null) {
			return explicit;
		}
		if (!rowType.isAbstract() && !rowType.isInterface()) {
			EObject sample = EcoreUtil.create(rowType);
			try {
				IItemPropertyDescriptor descriptor = getDescriptor(sample, feature);
				if (descriptor != null) {
					return descriptor.getDisplayName(sample);
				}
			} finally {
				sample.eAdapters().clear();
			}
		}
		return DisplayNames.name(feature);
	}

	/**
	 * Compares two rows by a column: values of the same comparable type by
	 * value, anything else by text. Empty values come first.
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	int compare(Column column, Object a, Object b, CellText text) {
		EStructuralFeature first = featureFor(column, a);
		EStructuralFeature second = featureFor(column, b);
		if (first != null && second != null) {
			Object x = ((EObject) a).eGet(first);
			Object y = ((EObject) b).eGet(second);
			if (x == null || y == null) {
				return x == y ? 0 : x == null ? -1 : 1;
			}
			if (x instanceof Comparable comparable && !(x instanceof String) && x.getClass() == y.getClass()) {
				return comparable.compareTo(y);
			}
		}
		return collator.compare(text.getText(column, a), text.getText(column, b));
	}

	/** Moves a column to the front of a sort order, or reverses it if it is already there. */
	static void sortBy(List<SortKey> sortOrder, Column column) {
		if (!sortOrder.isEmpty() && sortOrder.get(0).column().equals(column)) {
			sortOrder.set(0, new SortKey(column, !sortOrder.get(0).ascending()));
		} else {
			sortOrder.removeIf(key -> key.column().equals(column));
			sortOrder.add(0, new SortKey(column, true));
			while (sortOrder.size() > ModelTable.SORT_DEPTH) {
				sortOrder.remove(sortOrder.size() - 1);
			}
		}
	}

	/** Edits with Enter, F2, a double click, or by tabbing into a cell. */
	static ColumnViewerEditorActivationStrategy activation(ColumnViewer viewer) {
		return new ColumnViewerEditorActivationStrategy(viewer) {
			@Override
			protected boolean isEditorActivationEvent(ColumnViewerEditorActivationEvent event) {
				return switch (event.eventType) {
				case ColumnViewerEditorActivationEvent.TRAVERSAL, ColumnViewerEditorActivationEvent.PROGRAMMATIC,
						ColumnViewerEditorActivationEvent.MOUSE_DOUBLE_CLICK_SELECTION ->
					true;
				case ColumnViewerEditorActivationEvent.KEY_PRESSED ->
					event.keyCode == SWT.F2 || event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR;
				default -> false;
				};
			}
		};
	}

	/** The presentation among the item providers, found through any decorators over it. */
	PresentationAdapterFactory presentation() {
		AdapterFactory factory = adapterFactory;
		while (factory != null) {
			if (factory instanceof PresentationAdapterFactory presentation) {
				return presentation;
			}
			factory = factory instanceof DecoratorAdapterFactory decorator ? decorator.getDecoratedAdapterFactory()
					: null;
		}
		return null;
	}

	/** Edits one column's cells with the property sheet's editors, as undoable commands. */
	EditingSupport editing(ColumnViewer viewer, Column column) {
		return new EditingSupport(viewer) {

			private CellEditor editor;

			@Override
			protected boolean canEdit(Object element) {
				EStructuralFeature feature = featureFor(column, element);
				if (feature == null) {
					return false;
				}
				EObject object = (EObject) element;
				if (object.eResource() != null && domain.isReadOnly(object.eResource())) {
					return false;
				}
				IItemPropertyDescriptor descriptor = getDescriptor(object, feature);
				return descriptor != null && descriptor.canSetProperty(object);
			}

			@Override
			protected CellEditor getCellEditor(Object element) {
				if (editor != null) {
					editor.dispose();
				}
				EObject object = (EObject) element;
				editor = new ModelPropertyDescriptor(object, getDescriptor(object, featureFor(column, element)),
						editors.get()).createPropertyEditor((Composite) viewer.getControl());
				return editor;
			}

			@Override
			protected Object getValue(Object element) {
				return ((EObject) element).eGet(featureFor(column, element));
			}

			@Override
			protected void setValue(Object element, Object value) {
				EObject object = (EObject) element;
				EStructuralFeature feature = featureFor(column, element);
				if (!Objects.equals(object.eGet(feature), value)) {
					ModelAccess.of(domain).execute(SetCommand.create(domain, object, feature, value));
				}
			}
		};
	}
}
