/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Diagram Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A diagram that any object of the class, or of a subclass, can be opened as: which objects are its nodes, which references its edges, and how it is laid out.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getName <em>Name</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getLayout <em>Layout</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getNodes <em>Nodes</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getEdges <em>Edges</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDiagramSettings()
 * @model
 * @generated
 */
public interface DiagramSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The diagram name shown to users, such as Writers and books; unique among the class's diagrams. A name starting with % is a key looked up in the properties file beside the Vernacular model file.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDiagramSettings_Name()
	 * @model required="true"
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Layout</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.DiagramLayout}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How nodes are placed: by a Zest layout algorithm, or by hand. Positions moved by hand are kept either way.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Layout</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.DiagramLayout
	 * @see #setLayout(DiagramLayout)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDiagramSettings_Layout()
	 * @model
	 * @generated
	 */
	DiagramLayout getLayout();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.DiagramSettings#getLayout <em>Layout</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Layout</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.DiagramLayout
	 * @see #getLayout()
	 * @generated
	 */
	void setLayout(DiagramLayout value);

	/**
	 * Returns the value of the '<em><b>Nodes</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.NodeSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The nodes shown, each from a path starting at the diagram's root object.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Nodes</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDiagramSettings_Nodes()
	 * @model containment="true"
	 * @generated
	 */
	EList<NodeSettings> getNodes();

	/**
	 * Returns the value of the '<em><b>Edges</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.EdgeSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The references shown as lines between nodes.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Edges</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getDiagramSettings_Edges()
	 * @model containment="true"
	 * @generated
	 */
	EList<EdgeSettings> getEdges();

} // DiagramSettings
