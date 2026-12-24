/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import org.eclipse.emf.common.command.AbstractCommand;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IChangeNotifier;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.INotifyChangedListener;
import org.eclipse.emf.edit.provider.IViewerNotification;

import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;

/**
 * Finds labels, icons and decorators that change without being refreshed, for
 * an application's tests. A template's or condition's paths come from its text,
 * but code has to declare the paths it reads, and one that is forgotten shows
 * only as a label that is sometimes out of date.
 * <p>
 * Each check notes what every object of a sample model shows, makes a change,
 * and works everything out again. An object that shows something else now, and
 * for which the adapter factory sent no label update, is reported:
 *
 * <pre>
 * assertEquals(List.of(), new RefreshCheck(factory, editingDomain).checkEveryChange());
 * </pre>
 */
public final class RefreshCheck {

	private record Shown(String text, Object image) {
	}

	private final AdapterFactory factory;
	private final ResourceSet resourceSet;
	private final Consumer<Runnable> runner;

	/**
	 * @param factory     the adapter factory viewers would use, which must be an
	 *                    {@link IChangeNotifier}
	 * @param resourceSet the sample model
	 */
	public RefreshCheck(AdapterFactory factory, ResourceSet resourceSet) {
		this(factory, resourceSet, ChangeBatches.of(resourceSet)::run);
	}

	/**
	 * Makes each change as a command, as a model shared through transactions
	 * requires.
	 *
	 * @param factory the adapter factory viewers would use, which must be an
	 *                {@link IChangeNotifier}
	 * @param domain  the sample model's editing domain
	 */
	public RefreshCheck(AdapterFactory factory, EditingDomain domain) {
		this(factory, domain.getResourceSet(), change -> execute(domain, change));
	}

	private RefreshCheck(AdapterFactory factory, ResourceSet resourceSet, Consumer<Runnable> runner) {
		if (!(factory instanceof IChangeNotifier)) {
			throw new IllegalArgumentException("The adapter factory doesn't notify of changes: " + factory);
		}
		this.factory = factory;
		this.resourceSet = resourceSet;
		this.runner = runner;
	}

	private static void execute(EditingDomain domain, Runnable change) {
		// A command stack logs what a command throws, so it is thrown again here.
		boolean[] ran = new boolean[1];
		RuntimeException[] failure = new RuntimeException[1];
		domain.getCommandStack().execute(new AbstractCommand("Refresh check") {
			@Override
			protected boolean prepare() {
				return true;
			}

			@Override
			public void execute() {
				ran[0] = true;
				try {
					change.run();
				} catch (RuntimeException e) {
					failure[0] = e;
				}
			}

			@Override
			public boolean canUndo() {
				return false;
			}

			@Override
			public void redo() {
				execute();
			}
		});
		if (failure[0] != null) {
			throw failure[0];
		}
		if (!ran[0]) {
			throw new IllegalStateException("The command stack didn't run the change");
		}
	}

	/**
	 * Makes one change and returns a message for each object whose label or icon
	 * changed without a refresh. Objects that the change adds or removes aren't
	 * reported, since a viewer asks for their labels anew.
	 *
	 * @param description what the change does, for the messages
	 */
	public List<String> check(String description, Runnable change) {
		Map<EObject, Shown> before = new IdentityHashMap<>();
		List<EObject> objects = objects();
		objects.forEach(object -> before.put(object, shown(object)));
		Set<Object> updated = Collections.newSetFromMap(new IdentityHashMap<>());
		boolean[] all = new boolean[1];
		INotifyChangedListener listener = notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				if (viewer.getElement() == null) {
					all[0] = true;
				} else {
					updated.add(viewer.getElement());
				}
			}
		};
		((IChangeNotifier) factory).addListener(listener);
		try {
			runner.accept(change);
		} finally {
			((IChangeNotifier) factory).removeListener(listener);
		}
		List<String> missed = new ArrayList<>();
		for (EObject object : objects()) {
			Shown old = before.get(object);
			if (old == null || all[0] || updated.contains(object)) {
				continue;
			}
			Shown now = shown(object);
			if (!Objects.equals(old.text, now.text)) {
				missed.add(description + ": the label of " + object.eClass().getName() + " \"" + old.text
						+ "\" is now \"" + now.text + "\", but wasn't refreshed");
			}
			if (!Objects.equals(old.image, now.image)) {
				missed.add(description + ": the icon of " + object.eClass().getName() + " \"" + now.text
						+ "\" changed, but wasn't refreshed");
			}
		}
		return missed;
	}

	/**
	 * Checks a change to every feature of every object, and changes each back:
	 * takes each contained and referenced object out and puts it back, and gives
	 * each single-valued attribute of a common type another value. Values of
	 * other types, and features whose setters refuse, are left out. The order of
	 * references with opposites may differ afterwards, so give it a sample.
	 */
	public List<String> checkEveryChange() {
		Set<String> missed = new LinkedHashSet<>();
		for (EObject object : objects()) {
			for (EStructuralFeature feature : object.eClass().getEAllStructuralFeatures()) {
				if (!feature.isChangeable() || feature.isDerived()
						|| feature instanceof EReference reference && reference.isContainer()) {
					continue;
				}
				String name = object.eClass().getName() + "." + feature.getName();
				if (feature instanceof EReference && feature.isMany()) {
					@SuppressWarnings("unchecked")
					List<Object> values = (List<Object>) object.eGet(feature);
					for (int i = 0; i < values.size(); i++) {
						int index = i;
						Object value = values.get(i);
						attempt(missed, "Removing from " + name, () -> values.remove(value));
						if (!values.contains(value)) {
							attempt(missed, "Adding to " + name, () -> values.add(Math.min(index, values.size()), value));
						}
					}
				} else if (!feature.isMany()) {
					Object old = object.eGet(feature);
					Object other = feature instanceof EAttribute attribute ? otherValue(attribute, old) : null;
					if (other == null && !(feature instanceof EReference && old != null)) {
						continue;
					}
					boolean set = object.eIsSet(feature);
					attempt(missed, "Changing " + name, () -> object.eSet(feature, other));
					attempt(missed, "Changing back " + name, () -> {
						if (set) {
							object.eSet(feature, old);
						} else {
							object.eUnset(feature);
						}
					});
				}
			}
		}
		return List.copyOf(missed);
	}

	/** Checks a change, or leaves it out if the model refuses it. */
	private void attempt(Set<String> missed, String description, Runnable change) {
		missed.addAll(check(description, () -> {
			try {
				change.run();
			} catch (UnsupportedOperationException | IllegalArgumentException e) {
				// The model doesn't allow it, so there is nothing to refresh.
			}
		}));
	}

	private static Object otherValue(EAttribute attribute, Object value) {
		if (attribute.getEAttributeType() instanceof EEnum eEnum) {
			for (EEnumLiteral literal : eEnum.getELiterals()) {
				Object other = eEnum.getEPackage().getEFactoryInstance().createFromString(eEnum, literal.getLiteral());
				if (!other.equals(value)) {
					return other;
				}
			}
			return null;
		}
		Class<?> type = attribute.getEAttributeType().getInstanceClass();
		if (type == String.class) {
			return value == null ? "x" : value + "x";
		} else if (type == boolean.class || type == Boolean.class) {
			return !Boolean.TRUE.equals(value);
		} else if (type == int.class || type == Integer.class) {
			return value == null ? 1 : (Integer) value + 1;
		} else if (type == long.class || type == Long.class) {
			return value == null ? 1L : (Long) value + 1;
		} else if (type == double.class || type == Double.class) {
			return value == null ? 1d : (Double) value + 1;
		} else if (type == float.class || type == Float.class) {
			return value == null ? 1f : (Float) value + 1;
		} else if (type == Date.class) {
			return new Date(value == null ? 0 : ((Date) value).getTime() + 366L * 24 * 60 * 60 * 1000);
		}
		return null;
	}

	private List<EObject> objects() {
		List<EObject> objects = new ArrayList<>();
		for (TreeIterator<?> contents = resourceSet.getAllContents(); contents.hasNext();) {
			if (contents.next() instanceof EObject object) {
				objects.add(object);
			}
		}
		return objects;
	}

	private Shown shown(EObject object) {
		if (!(factory.adapt(object, IItemLabelProvider.class) instanceof IItemLabelProvider labels)) {
			return new Shown(null, null);
		}
		Object image = labels.getImage(object);
		return new Shown(labels.getText(object), image instanceof URL url ? url.toExternalForm() : image);
	}
}
