/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.init;

import java.util.List;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import com.humanfactor.emf.vernacular.edit.behavior.AssignCommand;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormSection;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * An existing object laid out as its layout says, independent of any user
 * interface: the same pages, sections and fields as a wizard's
 * {@link InitializationForm}, but each field changes the model at once,
 * through one command on the domain's stack, so Undo takes it back.
 * <ul>
 * <li>Fields read the object as it stands, so a value changed elsewhere, by
 * another view, Undo or a reaction, is what they show. Change listeners hear
 * of every change to the object and every command, and a field's problem with
 * its last text is forgotten when its value changes elsewhere.</li>
 * <li>Conditions are checked against the object as it stands, so pages,
 * sections and fields are shown, and fields enabled, as it changes. A field is
 * also disabled while the object's resource is read-only, or when its
 * presentation or behavior makes its feature read-only.</li>
 * <li>A value that can't be converted, breaks a facet, or that the domain
 * won't set changes nothing; the field's {@link Field#getError() error} says
 * why. Setting the value a feature already has adds nothing to the stack.</li>
 * </ul>
 * Listeners run on the thread that changed the model; a user interface moves
 * to its own thread before updating. {@link #dispose()} stops listening to the
 * object and the stack.
 */
public final class ObjectForm {

	/** The problem, if any, with one feature of an object, for the form to show beside its field. */
	@FunctionalInterface
	public interface Problems {

		/** No problems anywhere. */
		Problems NONE = (object, feature) -> null;

		/** The worst problem with the feature's value, or {@code null} if it has none. */
		String getProblem(EObject object, EStructuralFeature feature);
	}

	private final EObject object;
	private final EditingDomain domain;
	private final InitializationForm form;
	private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
	private final Adapter adapter;
	private final CommandStackListener stackListener;
	private Problems problems = Problems.NONE;
	private boolean disposed;

	/**
	 * @param object         the object, in the domain's resource set
	 * @param domain         whose commands change it
	 * @param pages          its layout
	 * @param adapterFactory for labels and categories; may be {@code null}
	 */
	public ObjectForm(EObject object, EditingDomain domain, List<Page> pages, AdapterFactory adapterFactory) {
		this.object = Objects.requireNonNull(object, "object");
		this.domain = Objects.requireNonNull(domain, "domain");
		form = new InitializationForm(object, object, pages, adapterFactory);
		form.setValueEditors(ValueEditors.of(domain));
		form.setKeyPolicies(VernacularCommands.keyPoliciesOf(domain));
		form.setSetter(this::set);
		form.setChangeable(feature -> object.eResource() == null || !domain.isReadOnly(object.eResource()));
		adapter = new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (notification.isTouch()) {
					return;
				}
				if (notification.getFeature() instanceof EStructuralFeature feature) {
					forget(feature);
				}
				changed();
			}
		};
		object.eAdapters().add(adapter);
		// Path fields and conditions can read other objects: any command may change what they show.
		stackListener = event -> changed();
		domain.getCommandStack().addCommandStackListener(stackListener);
	}

	/**
	 * A form for an object with its class's layout for existing objects
	 * ({@link Initialization#getFormPages}).
	 */
	public static ObjectForm of(EObject object, EditingDomain domain, Initialization initialization,
			AdapterFactory adapterFactory) {
		return new ObjectForm(object, domain, initialization.getFormPages(object, adapterFactory), adapterFactory);
	}

	public EObject getObject() {
		return object;
	}

	public EditingDomain getDomain() {
		return domain;
	}

	/** Every page of the layout, shown or not. */
	public List<FormPage> getPages() {
		return form.getPages();
	}

	/** The pages whose conditions hold of the object as it stands. */
	public List<FormPage> getShownPages() {
		return form.getShownPages();
	}

	public boolean isShown(FormPage page) {
		return form.isShown(page);
	}

	public boolean isShown(FormSection section) {
		return form.isShown(section);
	}

	/** Every field, page by page. */
	public List<Field> getFields() {
		return form.getPages().stream().flatMap(page -> page.fields().stream()).toList();
	}

	/** The field for a feature, or {@code null} if the layout has none. */
	public Field getField(EStructuralFeature feature) {
		return getFields().stream().filter(field -> field.getFeature() == feature).findFirst().orElse(null);
	}

	/** Returns how the form shows a value: an object's label, a literal, or text. */
	public String getText(Object value) {
		return form.getText(value);
	}

	public ValueEditors getValueEditors() {
		return form.getValueEditors();
	}

	/** Sets how fields are edited; by default as the {@linkplain ValueEditors#of domain's} editors choose. */
	public void setValueEditors(ValueEditors editors) {
		form.setValueEditors(editors);
	}

	/** Where the problems shown beside fields come from, such as the document's validation. */
	public void setProblems(Problems problems) {
		this.problems = Objects.requireNonNull(problems, "problems");
	}

	/**
	 * The problem to show beside a field: its last text's, if that couldn't be
	 * set; else, for a feature field that is shown, its feature's problem, or
	 * else that another object in a list with this one has the same key.
	 */
	public String getProblem(Field field) {
		if (field.getError() != null) {
			return field.getError();
		}
		if (field.getFeature() == null || !field.isShown()) {
			return null;
		}
		String problem = problems.getProblem(object, field.getFeature());
		for (EStructuralFeature list : problem == null ? field.getLists() : List.<EStructuralFeature>of()) {
			problem = problem == null ? problems.getProblem(object, list) : problem;
		}
		KeyProblem key = problem == null ? form.getKeyProblem(field) : null;
		return key == null ? problem : key.message();
	}

	/** Runs {@code listener} after every change to the object and every command on the domain's stack. */
	public void addChangeListener(Runnable listener) {
		listeners.add(Objects.requireNonNull(listener));
	}

	public void removeChangeListener(Runnable listener) {
		listeners.remove(listener);
	}

	/** Stops listening to the object and the stack; the form then changes nothing. */
	public void dispose() {
		if (disposed) {
			return;
		}
		disposed = true;
		object.eAdapters().remove(adapter);
		domain.getCommandStack().removeCommandStackListener(stackListener);
		listeners.clear();
	}

	public boolean isDisposed() {
		return disposed;
	}

	private void set(EStructuralFeature feature, Object value) {
		if (disposed) {
			throw new IllegalArgumentException("The form is closed.");
		}
		boolean unset = value == null;
		if (unset ? Behavior.storedIn(object, feature).stream().noneMatch(object::eIsSet)
				: object.eIsSet(feature) && Objects.equals(object.eGet(feature), value)) {
			return;
		}
		if (feature.isMany() && value instanceof Collection<?> values
				&& object.eGet(feature) instanceof List<?> current && current.equals(new ArrayList<>(values))) {
			return;
		}
		Command command = AssignCommand.create(domain, object, feature, unset ? SetCommand.UNSET_VALUE : value);
		if (!command.canExecute()) {
			command.dispose();
			throw new IllegalArgumentException(DisplayNames.name(feature) + " can't be changed.");
		}
		domain.getCommandStack().execute(command);
	}

	private void forget(EStructuralFeature feature) {
		for (Field field : getFields()) {
			if (field.getFeature() == feature) {
				field.clearError();
			}
		}
	}

	private void changed() {
		for (Runnable listener : listeners) {
			listener.run();
		}
	}
}
