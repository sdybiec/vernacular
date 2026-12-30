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
import org.eclipse.emf.ecore.EReference;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Edge Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A reference shown as lines from each node of a class to the nodes it refers to.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getSource <em>Source</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getSourceTarget <em>Source Target</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getReference <em>Reference</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getReferenceTarget <em>Reference Target</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getTool <em>Tool</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getLineStyle <em>Line Style</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getLineWidth <em>Line Width</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getArrow <em>Arrow</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getForeground <em>Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getDarkForeground <em>Dark Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getStyles <em>Styles</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolLabel <em>Tool Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolImage <em>Tool Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolIcon <em>Tool Icon</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings()
 * @model
 * @generated
 */
public interface EdgeSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Source</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The class whose objects the lines start from, such as Book.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Source</em>' attribute.
	 * @see #setSource(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_Source()
	 * @model required="true"
	 * @generated
	 */
	String getSource();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getSource <em>Source</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Source</em>' attribute.
	 * @see #getSource()
	 * @generated
	 */
	void setSource(String value);

	/**
	 * Returns the value of the '<em><b>Source Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The class the edge's source names, found by the name and set by writing it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Source Target</em>' reference.
	 * @see #setSourceTarget(EClass)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_SourceTarget()
	 * @model resolveProxies="false" transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EClass getSourceTarget();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getSourceTarget <em>Source Target</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Source Target</em>' reference.
	 * @see #getSourceTarget()
	 * @generated
	 */
	void setSourceTarget(EClass value);

	/**
	 * Returns the value of the '<em><b>Reference</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The reference of that class the lines show, such as author.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Reference</em>' attribute.
	 * @see #setReference(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_Reference()
	 * @model required="true"
	 * @generated
	 */
	String getReference();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getReference <em>Reference</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Reference</em>' attribute.
	 * @see #getReference()
	 * @generated
	 */
	void setReference(String value);

	/**
	 * Returns the value of the '<em><b>Reference Target</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The reference the edge names, found by the name and set by writing it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Reference Target</em>' reference.
	 * @see #setReferenceTarget(EReference)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_ReferenceTarget()
	 * @model resolveProxies="false" transient="true" volatile="true" derived="true"
	 *        annotation="http://www.humanfactor.com/vernacular/behavior"
	 * @generated
	 */
	EReference getReferenceTarget();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getReferenceTarget <em>Reference Target</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Reference Target</em>' reference.
	 * @see #getReferenceTarget()
	 * @generated
	 */
	void setReferenceTarget(EReference value);

	/**
	 * Returns the value of the '<em><b>Tool</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the palette has a tool for connecting nodes with this reference; it does when not given and the reference can be changed.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tool</em>' attribute.
	 * @see #setTool(Boolean)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_Tool()
	 * @model
	 * @generated
	 */
	Boolean getTool();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getTool <em>Tool</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tool</em>' attribute.
	 * @see #getTool()
	 * @generated
	 */
	void setTool(Boolean value);

	/**
	 * Returns the value of the '<em><b>Line Style</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.LineStyle}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the line is drawn.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Line Style</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.LineStyle
	 * @see #setLineStyle(LineStyle)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_LineStyle()
	 * @model
	 * @generated
	 */
	LineStyle getLineStyle();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getLineStyle <em>Line Style</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Line Style</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.LineStyle
	 * @see #getLineStyle()
	 * @generated
	 */
	void setLineStyle(LineStyle value);

	/**
	 * Returns the value of the '<em><b>Line Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The line's width in pixels; 1 if not given.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Line Width</em>' attribute.
	 * @see #setLineWidth(Integer)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_LineWidth()
	 * @model
	 * @generated
	 */
	Integer getLineWidth();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getLineWidth <em>Line Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Line Width</em>' attribute.
	 * @see #getLineWidth()
	 * @generated
	 */
	void setLineWidth(Integer value);

	/**
	 * Returns the value of the '<em><b>Arrow</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.ArrowStyle}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The arrowhead at the end the reference points to.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Arrow</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.ArrowStyle
	 * @see #setArrow(ArrowStyle)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_Arrow()
	 * @model
	 * @generated
	 */
	ArrowStyle getArrow();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getArrow <em>Arrow</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Arrow</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.ArrowStyle
	 * @see #getArrow()
	 * @generated
	 */
	void setArrow(ArrowStyle value);

	/**
	 * Returns the value of the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The line's color, as #rrggbb.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Foreground</em>' attribute.
	 * @see #setForeground(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_Foreground()
	 * @model
	 * @generated
	 */
	String getForeground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getForeground <em>Foreground</em>}' attribute.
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_DarkForeground()
	 * @model
	 * @generated
	 */
	String getDarkForeground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getDarkForeground <em>Dark Foreground</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Dark Foreground</em>' attribute.
	 * @see #getDarkForeground()
	 * @generated
	 */
	void setDarkForeground(String value);

	/**
	 * Returns the value of the '<em><b>Styles</b></em>' containment reference list.
	 * The list contents are of type {@link com.humanfactor.emf.vernacular.model.StyleSettings}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Changes to the style while a condition, read on the source object, holds; later ones win.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Styles</em>' containment reference list.
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_Styles()
	 * @model containment="true"
	 * @generated
	 */
	EList<StyleSettings> getStyles();

	/**
	 * Returns the value of the '<em><b>Tool Label</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The name of the palette's tool for connecting nodes with this reference; the reference's name if not given.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tool Label</em>' attribute.
	 * @see #setToolLabel(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_ToolLabel()
	 * @model
	 * @generated
	 */
	String getToolLabel();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolLabel <em>Tool Label</em>}' attribute.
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
	 * The icon of the palette's tool for connecting nodes with this reference, as a path relative to the Vernacular model file or a URI.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Tool Image</em>' attribute.
	 * @see #setToolImage(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_ToolImage()
	 * @model
	 * @generated
	 */
	String getToolImage();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolImage <em>Tool Image</em>}' attribute.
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getEdgeSettings_ToolIcon()
	 * @model containment="true"
	 * @generated
	 */
	IconDesign getToolIcon();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.EdgeSettings#getToolIcon <em>Tool Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Tool Icon</em>' containment reference.
	 * @see #getToolIcon()
	 * @generated
	 */
	void setToolIcon(IconDesign value);

} // EdgeSettings
