/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui;

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.ReplaceCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.AdapterFactoryItemDelegator;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import com.humanfactor.emf.vernacular.diagram.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.EdgeDefinition;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;

/**
 * The model commands a diagram's editing makes: connecting two nodes with a
 * reference, moving either end of a line, removing a line, and renaming a node.
 * They run on the document's command stack, so Undo and Redo are the
 * document's, shared with every other part showing it.
 */
public final class DiagramCommands {

	private DiagramCommands() {
	}

	/**
	 * Connects a source to a target with an edge's reference: sets a reference
	 * that holds one object, or adds to one that holds many. Unexecutable when the
	 * objects aren't of the edge's classes, or the line is already there.
	 */
	public static Command connect(EditingDomain domain, EdgeDefinition edge, EObject source, EObject target) {
		EReference reference = edge.reference();
		if (!edge.canConnect() || !edge.source().isInstance(source) || !edge.target().isInstance(target)) {
			return UnexecutableCommand.INSTANCE;
		}
		if (reference.isMany()) {
			return values(source, reference).contains(target) ? UnexecutableCommand.INSTANCE
					: AddCommand.create(domain, source, reference, target);
		}
		return source.eGet(reference) == target ? UnexecutableCommand.INSTANCE
				: SetCommand.create(domain, source, reference, target);
	}

	/** Removes a line: unsets a reference that holds one object, or removes the target from one that holds many. */
	public static Command disconnect(EditingDomain domain, DiagramContent.Edge edge) {
		EReference reference = edge.definition().reference();
		if (!edge.definition().canConnect()) {
			return UnexecutableCommand.INSTANCE;
		}
		return reference.isMany() ? RemoveCommand.create(domain, edge.source(), reference, edge.target())
				: SetCommand.create(domain, edge.source(), reference, SetCommand.UNSET_VALUE);
	}

	/** Moves a line's start to another object: disconnects the old source and connects the new one. */
	public static Command reconnectSource(EditingDomain domain, DiagramContent.Edge edge, EObject newSource) {
		if (newSource == edge.source()) {
			return UnexecutableCommand.INSTANCE;
		}
		Command connect = connect(domain, edge.definition(), newSource, edge.target());
		if (!connect.canExecute()) {
			return UnexecutableCommand.INSTANCE;
		}
		CompoundCommand compound = new CompoundCommand(CompoundCommand.MERGE_COMMAND_ALL,
				Messages.DiagramCommands_reconnect);
		compound.append(disconnect(domain, edge));
		compound.append(connect);
		return compound;
	}

	/** Moves a line's end to another object, keeping its place among the source's values. */
	public static Command reconnectTarget(EditingDomain domain, DiagramContent.Edge edge, EObject newTarget) {
		EdgeDefinition definition = edge.definition();
		EReference reference = definition.reference();
		if (newTarget == edge.target() || !definition.canConnect() || !definition.target().isInstance(newTarget)) {
			return UnexecutableCommand.INSTANCE;
		}
		if (reference.isMany()) {
			return values(edge.source(), reference).contains(newTarget) ? UnexecutableCommand.INSTANCE
					: ReplaceCommand.create(domain, edge.source(), reference, edge.target(), List.of(newTarget));
		}
		return SetCommand.create(domain, edge.source(), reference, newTarget);
	}

	/**
	 * The attribute a node's name is edited in: the first feature of its class's
	 * label template that is a single, changeable attribute the property sheet
	 * offers, or {@code null} when there is none.
	 */
	public static EAttribute nameAttribute(EditingDomain domain, EObject object) {
		LabelTemplate template = template(domain, object.eClass());
		if (template == null) {
			return null;
		}
		for (EStructuralFeature feature : template.getFeatures()) {
			if (feature instanceof EAttribute attribute && !attribute.isMany() && attribute.isChangeable()
					&& !attribute.isDerived() && object.eClass().getEAllStructuralFeatures().contains(attribute)
					&& editable(domain, object, attribute)) {
				return attribute;
			}
		}
		return null;
	}

	/** Renames a node: sets its {@linkplain #nameAttribute name attribute} from text. */
	public static Command rename(EditingDomain domain, EObject object, String text) {
		EAttribute attribute = nameAttribute(domain, object);
		if (attribute == null || text == null) {
			return UnexecutableCommand.INSTANCE;
		}
		Object value;
		try {
			value = text.isEmpty() && KnownValues.canBeUnknown(attribute) ? SetCommand.UNSET_VALUE
					: text.isEmpty() && !attribute.getEAttributeType().getInstanceClass().isPrimitive() ? null
					: EcoreUtil.createFromString(attribute.getEAttributeType(), text);
		} catch (RuntimeException e) {
			return UnexecutableCommand.INSTANCE;
		}
		Object current = KnownValues.isUnknown(object, attribute) ? SetCommand.UNSET_VALUE : object.eGet(attribute);
		return java.util.Objects.equals(value, current) ? UnexecutableCommand.INSTANCE
				: SetCommand.create(domain, object, attribute, value);
	}

	/** The text a node's name attribute is edited as. */
	public static String nameText(EditingDomain domain, EObject object) {
		EAttribute attribute = nameAttribute(domain, object);
		Object value = attribute == null ? null : KnownValues.get(object, attribute);
		return value == null ? "" : EcoreUtil.convertToString(attribute.getEAttributeType(), value);
	}

	private static boolean editable(EditingDomain domain, EObject object, EAttribute attribute) {
		if (!(domain instanceof org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain factoryDomain)) {
			return true;
		}
		IItemPropertyDescriptor descriptor = new AdapterFactoryItemDelegator(factoryDomain.getAdapterFactory())
				.getPropertyDescriptor(object, attribute.getName());
		return descriptor == null || descriptor.canSetProperty(object);
	}

	private static LabelTemplate template(EditingDomain domain, EClass eClass) {
		if (!(domain instanceof org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain factoryDomain)) {
			return null;
		}
		org.eclipse.emf.common.notify.AdapterFactory factory = factoryDomain.getAdapterFactory();
		while (!(factory instanceof PresentationAdapterFactory)
				&& factory instanceof org.eclipse.emf.edit.provider.DecoratorAdapterFactory decorator) {
			factory = decorator.getDecoratedAdapterFactory();
		}
		Presentation presentation = factory instanceof PresentationAdapterFactory presentationFactory
				? presentationFactory.getPresentation()
				: null;
		return presentation == null ? null : presentation.getLabelTemplate(eClass);
	}

	private static Collection<?> values(EObject source, EReference reference) {
		return (Collection<?>) source.eGet(reference);
	}
}
