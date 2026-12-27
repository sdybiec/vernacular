/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.diagram;

import java.util.List;
import java.util.Objects;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcorePackage;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.ContainerStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.FeatureStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.IncomingStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.Step;

/**
 * Objects a diagram shows as boxes: those a path reaches, from the diagram's
 * root or from the node around them, and only those of one class if it says.
 *
 * @param path        the path to the objects
 * @param objectClass the class of the objects shown: the type asked for, or
 *                    what the path reaches
 * @param tool        whether the palette has a tool for creating them, or
 *                    {@code null} for when it can
 * @param toolLabel   the tool's name, or {@code null} for the class's
 * @param toolImage   the tool's icon, or {@code null} for the class's
 * @param style       their style, over {@link Style#NODE}
 * @param styles      changes to the style while conditions hold, later ones
 *                    winning
 * @param nodes       the nodes nested inside each of these, in a compartment
 */
public record NodeDefinition(ModelPath path, EClass objectClass, Boolean tool, String toolLabel, Object toolImage, Style style,
		List<ConditionalStyle> styles, List<NodeDefinition> nodes) {

	public NodeDefinition {
		Objects.requireNonNull(path, "path");
		Objects.requireNonNull(objectClass, "objectClass");
		style = style == null ? Style.NONE : style;
		styles = List.copyOf(styles);
		nodes = List.copyOf(nodes);
	}

	/**
	 * The class of the objects a path reaches.
	 *
	 * @throws IllegalArgumentException if it reaches values rather than objects
	 */
	public static EClass reached(ModelPath path) {
		Step last = path.last();
		if (last instanceof FeatureStep step && step.feature() instanceof EReference reference) {
			return reference.getEReferenceType();
		}
		if (last instanceof IncomingStep step) {
			return step.reached();
		}
		if (last instanceof ContainerStep step) {
			return step.type() == null ? EcorePackage.Literals.EOBJECT : step.type();
		}
		throw new IllegalArgumentException("'" + path + "' reaches values, not objects to show as nodes");
	}

	/** Whether an object the path reaches is shown by this node. */
	public boolean shows(Object object) {
		return object instanceof EObject eObject && objectClass.isInstance(eObject);
	}

	/**
	 * The containment reference a new object of this node is added to, from the
	 * object the path starts at, or {@code null} if the palette has no tool for
	 * creating one: the path is more than one containment reference, the
	 * reference can't be changed, or the tool is turned off.
	 */
	public EReference creationReference() {
		if (Boolean.FALSE.equals(tool) || path.steps().size() != 1
				|| !(path.steps().get(0) instanceof FeatureStep step) || step.repeated()
				|| !(step.feature() instanceof EReference reference) || !reference.isContainment()
				|| !reference.isChangeable() || FeatureMaps.isComputed(reference) || objectClass.isAbstract()
				|| objectClass.isInterface()) {
			return null;
		}
		return reference;
	}

	/** This node's style for an object: its conditional styles that hold, over its style, over the defaults. */
	public Style styleOf(EObject object) {
		Style result = style.over(Style.NODE);
		for (ConditionalStyle conditional : styles) {
			if (conditional.condition().test(object)) {
				result = conditional.style().over(result);
			}
		}
		return result;
	}
}
