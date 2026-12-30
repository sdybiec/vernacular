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

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Node Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * Objects shown as boxes: those a path reaches, optionally only those of one class, with their style.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getPath <em>Path</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getType <em>Type</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getTypeTarget <em>Type Target</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getTool <em>Tool</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getShape <em>Shape</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getWidth <em>Width</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getHeight <em>Height</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getForeground <em>Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getDarkForeground <em>Dark Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getBackground <em>Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getDarkBackground <em>Dark Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getStyles <em>Styles</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getNodes <em>Nodes</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolLabel <em>Tool Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolImage <em>Tool Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolIcon <em>Tool Icon</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings()
 * @model
 * @generated
 */
public interface NodeSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Path</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The path to the objects, from the diagram's root object or, for a nested node, from the node around it, such as books.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Path</em>' attribute.
	 * @see #setPath(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Path()
	 * @model required="true"
	 * @generated
	 */
	String getPath();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getPath <em>Path</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Path</em>' attribute.
	 * @see #getPath()
	 * @generated
	 */
	void setPath(String value);

	/**
	 * Returns the value of the '<em><b>Type</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Only objects of this class, or a subclass, are shown, such as Novel; all that the path reaches if not given.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Type</em>' attribute.
	 * @see #setType(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Type()
	 * @model
	 * @generated
	 */
	String getType();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getType <em>Type</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Type</em>' attribute.
	 * @see #getType()
	 * @generated
	 */
	void setType(String value);

	/**
	 * Returns the value of the '<em><b>Type Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The class the node's type names, found by the name and set by writing it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Type Target</em>' reference.
	 * @see #setTypeTarget(EClass)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_TypeTarget()
	 * @model resolveProxies="false" transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EClass getTypeTarget();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getTypeTarget <em>Type Target</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Type Target</em>' reference.
	 * @see #getTypeTarget()
	 * @generated
	 */
	void setTypeTarget(EClass value);

	/**
	 * Returns the value of the '<em><b>Tool</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the palette has a tool for creating these objects; it does when not given and the path is one containment reference.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tool</em>' attribute.
	 * @see #setTool(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Tool()
	 * @model
	 * @generated
	 */
	Boolean getTool();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getTool <em>Tool</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tool</em>' attribute.
	 * @see #getTool()
	 * @generated
	 */
	void setTool(Boolean value);

	/**
	 * Returns the value of the '<em><b>Shape</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.NodeShape}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The shape of the box.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Shape</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.NodeShape
	 * @see #setShape(NodeShape)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Shape()
	 * @model
	 * @generated
	 */
	NodeShape getShape();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getShape <em>Shape</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Shape</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.NodeShape
	 * @see #getShape()
	 * @generated
	 */
	void setShape(NodeShape value);

	/**
	 * Returns the value of the '<em><b>Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The box's width in pixels; fitted to the label if not given.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Width</em>' attribute.
	 * @see #setWidth(Integer)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Width()
	 * @model
	 * @generated
	 */
	Integer getWidth();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getWidth <em>Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Width</em>' attribute.
	 * @see #getWidth()
	 * @generated
	 */
	void setWidth(Integer value);

	/**
	 * Returns the value of the '<em><b>Height</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The box's height in pixels; fitted to the label if not given.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Height</em>' attribute.
	 * @see #setHeight(Integer)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Height()
	 * @model
	 * @generated
	 */
	Integer getHeight();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getHeight <em>Height</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Height</em>' attribute.
	 * @see #getHeight()
	 * @generated
	 */
	void setHeight(Integer value);

	/**
	 * Returns the value of the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The color of the text and outline, as #rrggbb.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Foreground</em>' attribute.
	 * @see #setForeground(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Foreground()
	 * @model
	 * @generated
	 */
	String getForeground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getForeground <em>Foreground</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Foreground</em>' attribute.
	 * @see #getForeground()
	 * @generated
	 */
	void setForeground(String value);

	/**
	 * Returns the value of the '<em><b>Dark Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The foreground in the dark theme, as #rrggbb; a diagram with a color that has none keeps its light canvas there.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Dark Foreground</em>' attribute.
	 * @see #setDarkForeground(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_DarkForeground()
	 * @model
	 * @generated
	 */
	String getDarkForeground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getDarkForeground <em>Dark Foreground</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Dark Foreground</em>' attribute.
	 * @see #getDarkForeground()
	 * @generated
	 */
	void setDarkForeground(String value);

	/**
	 * Returns the value of the '<em><b>Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The fill color, as #rrggbb.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Background</em>' attribute.
	 * @see #setBackground(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Background()
	 * @model
	 * @generated
	 */
	String getBackground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getBackground <em>Background</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Background</em>' attribute.
	 * @see #getBackground()
	 * @generated
	 */
	void setBackground(String value);

	/**
	 * Returns the value of the '<em><b>Dark Background</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The background in the dark theme, as #rrggbb; a diagram with a color that has none keeps its light canvas there.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Dark Background</em>' attribute.
	 * @see #setDarkBackground(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_DarkBackground()
	 * @model
	 * @generated
	 */
	String getDarkBackground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getDarkBackground <em>Dark Background</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Dark Background</em>' attribute.
	 * @see #getDarkBackground()
	 * @generated
	 */
	void setDarkBackground(String value);

	/**
	 * Returns the value of the '<em><b>Styles</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.StyleSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Changes to the style while a condition holds; later ones win.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Styles</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Styles()
	 * @model containment="true"
	 * @generated
	 */
	EList<StyleSettings> getStyles();

	/**
	 * Returns the value of the '<em><b>Nodes</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.NodeSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Nodes nested inside this one, in a compartment, with paths from its object.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Nodes</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_Nodes()
	 * @model containment="true"
	 * @generated
	 */
	EList<NodeSettings> getNodes();

	/**
	 * Returns the value of the '<em><b>Tool Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The name of the palette's tool for creating these objects; their class's name if not given.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tool Label</em>' attribute.
	 * @see #setToolLabel(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_ToolLabel()
	 * @model
	 * @generated
	 */
	String getToolLabel();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolLabel <em>Tool Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tool Label</em>' attribute.
	 * @see #getToolLabel()
	 * @generated
	 */
	void setToolLabel(String value);

	/**
	 * Returns the value of the '<em><b>Tool Image</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The icon of the palette's tool for creating these objects, as a path relative to the Vernacular model file or a URI; their class's icon if not given.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tool Image</em>' attribute.
	 * @see #setToolImage(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_ToolImage()
	 * @model
	 * @generated
	 */
	String getToolImage();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolImage <em>Tool Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tool Image</em>' attribute.
	 * @see #getToolImage()
	 * @generated
	 */
	void setToolImage(String value);

	/**
	 * Returns the value of the '<em><b>Tool Icon</b></em>' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The design that the tool's image is made from. An image without one was made elsewhere.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tool Icon</em>' containment reference.
	 * @see #setToolIcon(IconDesign)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getNodeSettings_ToolIcon()
	 * @model containment="true"
	 * @generated
	 */
	IconDesign getToolIcon();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.NodeSettings#getToolIcon <em>Tool Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tool Icon</em>' containment reference.
	 * @see #getToolIcon()
	 * @generated
	 */
	void setToolIcon(IconDesign value);

} // NodeSettings
