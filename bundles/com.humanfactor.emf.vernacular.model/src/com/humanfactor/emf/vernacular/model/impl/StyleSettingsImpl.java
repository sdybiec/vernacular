/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.model.impl;

import org.eclipse.emf.common.notify.Notification;

import org.eclipse.emf.ecore.EClass;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import com.humanfactor.emf.vernacular.model.LineStyle;
import com.humanfactor.emf.vernacular.model.NodeShape;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Style Settings</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getCondition <em>Condition</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getShape <em>Shape</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getForeground <em>Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getDarkForeground <em>Dark Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getBackground <em>Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getDarkBackground <em>Dark Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getLineStyle <em>Line Style</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.StyleSettingsImpl#getLineWidth <em>Line Width</em>}</li>
 * </ul>
 *
 * @generated
 */
public class StyleSettingsImpl extends MinimalEObjectImpl.Container implements StyleSettings {
	/**
	 * The default value of the '{@link #getCondition() <em>Condition</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCondition()
	 * @generated
	 * @ordered
	 */
	protected static final String CONDITION_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getCondition() <em>Condition</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCondition()
	 * @generated
	 * @ordered
	 */
	protected String condition = CONDITION_EDEFAULT;

	/**
	 * The default value of the '{@link #getShape() <em>Shape</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getShape()
	 * @generated
	 * @ordered
	 */
	protected static final NodeShape SHAPE_EDEFAULT = NodeShape.RECTANGLE;

	/**
	 * The cached value of the '{@link #getShape() <em>Shape</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getShape()
	 * @generated
	 * @ordered
	 */
	protected NodeShape shape = SHAPE_EDEFAULT;

	/**
	 * This is true if the Shape attribute has been set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	protected boolean shapeESet;

	/**
	 * The default value of the '{@link #getForeground() <em>Foreground</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getForeground()
	 * @generated
	 * @ordered
	 */
	protected static final String FOREGROUND_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getForeground() <em>Foreground</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getForeground()
	 * @generated
	 * @ordered
	 */
	protected String foreground = FOREGROUND_EDEFAULT;

	/**
	 * The default value of the '{@link #getDarkForeground() <em>Dark Foreground</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDarkForeground()
	 * @generated
	 * @ordered
	 */
	protected static final String DARK_FOREGROUND_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getDarkForeground() <em>Dark Foreground</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDarkForeground()
	 * @generated
	 * @ordered
	 */
	protected String darkForeground = DARK_FOREGROUND_EDEFAULT;

	/**
	 * The default value of the '{@link #getBackground() <em>Background</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBackground()
	 * @generated
	 * @ordered
	 */
	protected static final String BACKGROUND_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getBackground() <em>Background</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getBackground()
	 * @generated
	 * @ordered
	 */
	protected String background = BACKGROUND_EDEFAULT;

	/**
	 * The default value of the '{@link #getDarkBackground() <em>Dark Background</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDarkBackground()
	 * @generated
	 * @ordered
	 */
	protected static final String DARK_BACKGROUND_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getDarkBackground() <em>Dark Background</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDarkBackground()
	 * @generated
	 * @ordered
	 */
	protected String darkBackground = DARK_BACKGROUND_EDEFAULT;

	/**
	 * The default value of the '{@link #getLineStyle() <em>Line Style</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLineStyle()
	 * @generated
	 * @ordered
	 */
	protected static final LineStyle LINE_STYLE_EDEFAULT = LineStyle.SOLID;

	/**
	 * The cached value of the '{@link #getLineStyle() <em>Line Style</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLineStyle()
	 * @generated
	 * @ordered
	 */
	protected LineStyle lineStyle = LINE_STYLE_EDEFAULT;

	/**
	 * This is true if the Line Style attribute has been set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	protected boolean lineStyleESet;

	/**
	 * The default value of the '{@link #getLineWidth() <em>Line Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLineWidth()
	 * @generated
	 * @ordered
	 */
	protected static final Integer LINE_WIDTH_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getLineWidth() <em>Line Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getLineWidth()
	 * @generated
	 * @ordered
	 */
	protected Integer lineWidth = LINE_WIDTH_EDEFAULT;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected StyleSettingsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.STYLE_SETTINGS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getCondition() {
		return condition;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setCondition(String newCondition) {
		String oldCondition = condition;
		condition = newCondition;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__CONDITION, oldCondition, condition));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NodeShape getShape() {
		return shape;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setShape(NodeShape newShape) {
		NodeShape oldShape = shape;
		shape = newShape == null ? SHAPE_EDEFAULT : newShape;
		boolean oldShapeESet = shapeESet;
		shapeESet = true;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__SHAPE, oldShape, shape, !oldShapeESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void unsetShape() {
		NodeShape oldShape = shape;
		boolean oldShapeESet = shapeESet;
		shape = SHAPE_EDEFAULT;
		shapeESet = false;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.UNSET, VernacularPackage.STYLE_SETTINGS__SHAPE, oldShape, SHAPE_EDEFAULT, oldShapeESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isSetShape() {
		return shapeESet;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getForeground() {
		return foreground;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setForeground(String newForeground) {
		String oldForeground = foreground;
		foreground = newForeground;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__FOREGROUND, oldForeground, foreground));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getDarkForeground() {
		return darkForeground;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDarkForeground(String newDarkForeground) {
		String oldDarkForeground = darkForeground;
		darkForeground = newDarkForeground;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__DARK_FOREGROUND, oldDarkForeground, darkForeground));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getBackground() {
		return background;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setBackground(String newBackground) {
		String oldBackground = background;
		background = newBackground;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__BACKGROUND, oldBackground, background));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getDarkBackground() {
		return darkBackground;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDarkBackground(String newDarkBackground) {
		String oldDarkBackground = darkBackground;
		darkBackground = newDarkBackground;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__DARK_BACKGROUND, oldDarkBackground, darkBackground));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public LineStyle getLineStyle() {
		return lineStyle;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setLineStyle(LineStyle newLineStyle) {
		LineStyle oldLineStyle = lineStyle;
		lineStyle = newLineStyle == null ? LINE_STYLE_EDEFAULT : newLineStyle;
		boolean oldLineStyleESet = lineStyleESet;
		lineStyleESet = true;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__LINE_STYLE, oldLineStyle, lineStyle, !oldLineStyleESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void unsetLineStyle() {
		LineStyle oldLineStyle = lineStyle;
		boolean oldLineStyleESet = lineStyleESet;
		lineStyle = LINE_STYLE_EDEFAULT;
		lineStyleESet = false;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.UNSET, VernacularPackage.STYLE_SETTINGS__LINE_STYLE, oldLineStyle, LINE_STYLE_EDEFAULT, oldLineStyleESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isSetLineStyle() {
		return lineStyleESet;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Integer getLineWidth() {
		return lineWidth;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setLineWidth(Integer newLineWidth) {
		Integer oldLineWidth = lineWidth;
		lineWidth = newLineWidth;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.STYLE_SETTINGS__LINE_WIDTH, oldLineWidth, lineWidth));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case VernacularPackage.STYLE_SETTINGS__CONDITION:
				return getCondition();
			case VernacularPackage.STYLE_SETTINGS__SHAPE:
				return getShape();
			case VernacularPackage.STYLE_SETTINGS__FOREGROUND:
				return getForeground();
			case VernacularPackage.STYLE_SETTINGS__DARK_FOREGROUND:
				return getDarkForeground();
			case VernacularPackage.STYLE_SETTINGS__BACKGROUND:
				return getBackground();
			case VernacularPackage.STYLE_SETTINGS__DARK_BACKGROUND:
				return getDarkBackground();
			case VernacularPackage.STYLE_SETTINGS__LINE_STYLE:
				return getLineStyle();
			case VernacularPackage.STYLE_SETTINGS__LINE_WIDTH:
				return getLineWidth();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case VernacularPackage.STYLE_SETTINGS__CONDITION:
				setCondition((String)newValue);
				return;
			case VernacularPackage.STYLE_SETTINGS__SHAPE:
				setShape((NodeShape)newValue);
				return;
			case VernacularPackage.STYLE_SETTINGS__FOREGROUND:
				setForeground((String)newValue);
				return;
			case VernacularPackage.STYLE_SETTINGS__DARK_FOREGROUND:
				setDarkForeground((String)newValue);
				return;
			case VernacularPackage.STYLE_SETTINGS__BACKGROUND:
				setBackground((String)newValue);
				return;
			case VernacularPackage.STYLE_SETTINGS__DARK_BACKGROUND:
				setDarkBackground((String)newValue);
				return;
			case VernacularPackage.STYLE_SETTINGS__LINE_STYLE:
				setLineStyle((LineStyle)newValue);
				return;
			case VernacularPackage.STYLE_SETTINGS__LINE_WIDTH:
				setLineWidth((Integer)newValue);
				return;
		}
		super.eSet(featureID, newValue);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eUnset(int featureID) {
		switch (featureID) {
			case VernacularPackage.STYLE_SETTINGS__CONDITION:
				setCondition(CONDITION_EDEFAULT);
				return;
			case VernacularPackage.STYLE_SETTINGS__SHAPE:
				unsetShape();
				return;
			case VernacularPackage.STYLE_SETTINGS__FOREGROUND:
				setForeground(FOREGROUND_EDEFAULT);
				return;
			case VernacularPackage.STYLE_SETTINGS__DARK_FOREGROUND:
				setDarkForeground(DARK_FOREGROUND_EDEFAULT);
				return;
			case VernacularPackage.STYLE_SETTINGS__BACKGROUND:
				setBackground(BACKGROUND_EDEFAULT);
				return;
			case VernacularPackage.STYLE_SETTINGS__DARK_BACKGROUND:
				setDarkBackground(DARK_BACKGROUND_EDEFAULT);
				return;
			case VernacularPackage.STYLE_SETTINGS__LINE_STYLE:
				unsetLineStyle();
				return;
			case VernacularPackage.STYLE_SETTINGS__LINE_WIDTH:
				setLineWidth(LINE_WIDTH_EDEFAULT);
				return;
		}
		super.eUnset(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean eIsSet(int featureID) {
		switch (featureID) {
			case VernacularPackage.STYLE_SETTINGS__CONDITION:
				return CONDITION_EDEFAULT == null ? condition != null : !CONDITION_EDEFAULT.equals(condition);
			case VernacularPackage.STYLE_SETTINGS__SHAPE:
				return isSetShape();
			case VernacularPackage.STYLE_SETTINGS__FOREGROUND:
				return FOREGROUND_EDEFAULT == null ? foreground != null : !FOREGROUND_EDEFAULT.equals(foreground);
			case VernacularPackage.STYLE_SETTINGS__DARK_FOREGROUND:
				return DARK_FOREGROUND_EDEFAULT == null ? darkForeground != null : !DARK_FOREGROUND_EDEFAULT.equals(darkForeground);
			case VernacularPackage.STYLE_SETTINGS__BACKGROUND:
				return BACKGROUND_EDEFAULT == null ? background != null : !BACKGROUND_EDEFAULT.equals(background);
			case VernacularPackage.STYLE_SETTINGS__DARK_BACKGROUND:
				return DARK_BACKGROUND_EDEFAULT == null ? darkBackground != null : !DARK_BACKGROUND_EDEFAULT.equals(darkBackground);
			case VernacularPackage.STYLE_SETTINGS__LINE_STYLE:
				return isSetLineStyle();
			case VernacularPackage.STYLE_SETTINGS__LINE_WIDTH:
				return LINE_WIDTH_EDEFAULT == null ? lineWidth != null : !LINE_WIDTH_EDEFAULT.equals(lineWidth);
		}
		return super.eIsSet(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String toString() {
		if (eIsProxy()) return super.toString();

		StringBuilder result = new StringBuilder(super.toString());
		result.append(" (condition: ");
		result.append(condition);
		result.append(", shape: ");
		if (shapeESet) result.append(shape); else result.append("<unset>");
		result.append(", foreground: ");
		result.append(foreground);
		result.append(", darkForeground: ");
		result.append(darkForeground);
		result.append(", background: ");
		result.append(background);
		result.append(", darkBackground: ");
		result.append(darkBackground);
		result.append(", lineStyle: ");
		if (lineStyleESet) result.append(lineStyle); else result.append("<unset>");
		result.append(", lineWidth: ");
		result.append(lineWidth);
		result.append(')');
		return result.toString();
	}

} //StyleSettingsImpl
