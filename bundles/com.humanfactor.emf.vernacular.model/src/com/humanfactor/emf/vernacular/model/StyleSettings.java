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

import org.eclipse.emf.ecore.EObject;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Style Settings</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A change to a node's or an edge's style while a condition holds; what it leaves unset stays as it was.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getCondition <em>Condition</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getShape <em>Shape</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getForeground <em>Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getDarkForeground <em>Dark Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getBackground <em>Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getDarkBackground <em>Dark Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineStyle <em>Line Style</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineWidth <em>Line Width</em>}</li>
 * </ul>
 *
 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings()
 * @model
 * @generated
 */
public interface StyleSettings extends EObject {
	/**
	 * Returns the value of the '<em><b>Condition</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The condition, as decorators write it, such as lost or status = lent.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Condition</em>' attribute.
	 * @see #setCondition(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_Condition()
	 * @model required="true"
	 * @generated
	 */
	String getCondition();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getCondition <em>Condition</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Condition</em>' attribute.
	 * @see #getCondition()
	 * @generated
	 */
	void setCondition(String value);

	/**
	 * Returns the value of the '<em><b>Shape</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.NodeShape}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * A node's shape.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Shape</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.NodeShape
	 * @see #isSetShape()
	 * @see #unsetShape()
	 * @see #setShape(NodeShape)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_Shape()
	 * @model unsettable="true"
	 * @generated
	 */
	NodeShape getShape();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getShape <em>Shape</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Shape</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.NodeShape
	 * @see #isSetShape()
	 * @see #unsetShape()
	 * @see #getShape()
	 * @generated
	 */
	void setShape(NodeShape value);

	/**
	 * Unsets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getShape <em>Shape</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isSetShape()
	 * @see #getShape()
	 * @see #setShape(NodeShape)
	 * @generated
	 */
	void unsetShape();

	/**
	 * Returns whether the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getShape <em>Shape</em>}' attribute is set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return whether the value of the '<em>Shape</em>' attribute is set.
	 * @see #unsetShape()
	 * @see #getShape()
	 * @see #setShape(NodeShape)
	 * @generated
	 */
	boolean isSetShape();

	/**
	 * Returns the value of the '<em><b>Foreground</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The color of a node's text and outline, or an edge's line, as #rrggbb.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Foreground</em>' attribute.
	 * @see #setForeground(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_Foreground()
	 * @model
	 * @generated
	 */
	String getForeground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getForeground <em>Foreground</em>}' attribute.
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_DarkForeground()
	 * @model
	 * @generated
	 */
	String getDarkForeground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getDarkForeground <em>Dark Foreground</em>}' attribute.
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
	 * A node's fill color, as #rrggbb.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Background</em>' attribute.
	 * @see #setBackground(String)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_Background()
	 * @model
	 * @generated
	 */
	String getBackground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getBackground <em>Background</em>}' attribute.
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
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_DarkBackground()
	 * @model
	 * @generated
	 */
	String getDarkBackground();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getDarkBackground <em>Dark Background</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Dark Background</em>' attribute.
	 * @see #getDarkBackground()
	 * @generated
	 */
	void setDarkBackground(String value);

	/**
	 * Returns the value of the '<em><b>Line Style</b></em>' attribute.
	 * The literals are from the enumeration {@link com.humanfactor.emf.vernacular.model.LineStyle}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How an edge's line is drawn.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Line Style</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.LineStyle
	 * @see #isSetLineStyle()
	 * @see #unsetLineStyle()
	 * @see #setLineStyle(LineStyle)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_LineStyle()
	 * @model unsettable="true"
	 * @generated
	 */
	LineStyle getLineStyle();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineStyle <em>Line Style</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Line Style</em>' attribute.
	 * @see com.humanfactor.emf.vernacular.model.LineStyle
	 * @see #isSetLineStyle()
	 * @see #unsetLineStyle()
	 * @see #getLineStyle()
	 * @generated
	 */
	void setLineStyle(LineStyle value);

	/**
	 * Unsets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineStyle <em>Line Style</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isSetLineStyle()
	 * @see #getLineStyle()
	 * @see #setLineStyle(LineStyle)
	 * @generated
	 */
	void unsetLineStyle();

	/**
	 * Returns whether the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineStyle <em>Line Style</em>}' attribute is set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return whether the value of the '<em>Line Style</em>' attribute is set.
	 * @see #unsetLineStyle()
	 * @see #getLineStyle()
	 * @see #setLineStyle(LineStyle)
	 * @generated
	 */
	boolean isSetLineStyle();

	/**
	 * Returns the value of the '<em><b>Line Width</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * An edge's line width in pixels.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Line Width</em>' attribute.
	 * @see #setLineWidth(Integer)
	 * @see com.humanfactor.emf.vernacular.model.VernacularPackage#getStyleSettings_LineWidth()
	 * @model
	 * @generated
	 */
	Integer getLineWidth();

	/**
	 * Sets the value of the '{@link com.humanfactor.emf.vernacular.model.StyleSettings#getLineWidth <em>Line Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Line Width</em>' attribute.
	 * @see #getLineWidth()
	 * @generated
	 */
	void setLineWidth(Integer value);

} // StyleSettings
