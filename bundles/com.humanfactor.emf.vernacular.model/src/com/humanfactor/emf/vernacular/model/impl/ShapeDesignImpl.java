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

import com.humanfactor.emf.vernacular.model.IconShape;
import com.humanfactor.emf.vernacular.model.ShapeDesign;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

import org.eclipse.emf.common.notify.Notification;

import org.eclipse.emf.ecore.EClass;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Shape Design</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl#getKind <em>Kind</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl#getFill <em>Fill</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl#getTint <em>Tint</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl#getGradient <em>Gradient</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl#getStroke <em>Stroke</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl#getStrokeWidth <em>Stroke Width</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.ShapeDesignImpl#getCornerRadius <em>Corner Radius</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ShapeDesignImpl extends MinimalEObjectImpl.Container implements ShapeDesign {
	/**
	 * The default value of the '{@link #getKind() <em>Kind</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getKind()
	 * @generated
	 * @ordered
	 */
	protected static final IconShape KIND_EDEFAULT = IconShape.CIRCLE;

	/**
	 * The cached value of the '{@link #getKind() <em>Kind</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getKind()
	 * @generated
	 * @ordered
	 */
	protected IconShape kind = KIND_EDEFAULT;

	/**
	 * The default value of the '{@link #getFill() <em>Fill</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFill()
	 * @generated
	 * @ordered
	 */
	protected static final String FILL_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getFill() <em>Fill</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFill()
	 * @generated
	 * @ordered
	 */
	protected String fill = FILL_EDEFAULT;

	/**
	 * The default value of the '{@link #getTint() <em>Tint</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTint()
	 * @generated
	 * @ordered
	 */
	protected static final double TINT_EDEFAULT = 0.0;

	/**
	 * The cached value of the '{@link #getTint() <em>Tint</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTint()
	 * @generated
	 * @ordered
	 */
	protected double tint = TINT_EDEFAULT;

	/**
	 * The default value of the '{@link #getGradient() <em>Gradient</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getGradient()
	 * @generated
	 * @ordered
	 */
	protected static final double GRADIENT_EDEFAULT = 0.2;

	/**
	 * The cached value of the '{@link #getGradient() <em>Gradient</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getGradient()
	 * @generated
	 * @ordered
	 */
	protected double gradient = GRADIENT_EDEFAULT;

	/**
	 * The default value of the '{@link #getStroke() <em>Stroke</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStroke()
	 * @generated
	 * @ordered
	 */
	protected static final String STROKE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getStroke() <em>Stroke</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStroke()
	 * @generated
	 * @ordered
	 */
	protected String stroke = STROKE_EDEFAULT;

	/**
	 * The default value of the '{@link #getStrokeWidth() <em>Stroke Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStrokeWidth()
	 * @generated
	 * @ordered
	 */
	protected static final double STROKE_WIDTH_EDEFAULT = 5.0;

	/**
	 * The cached value of the '{@link #getStrokeWidth() <em>Stroke Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStrokeWidth()
	 * @generated
	 * @ordered
	 */
	protected double strokeWidth = STROKE_WIDTH_EDEFAULT;

	/**
	 * The default value of the '{@link #getCornerRadius() <em>Corner Radius</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCornerRadius()
	 * @generated
	 * @ordered
	 */
	protected static final double CORNER_RADIUS_EDEFAULT = 5.0;

	/**
	 * The cached value of the '{@link #getCornerRadius() <em>Corner Radius</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getCornerRadius()
	 * @generated
	 * @ordered
	 */
	protected double cornerRadius = CORNER_RADIUS_EDEFAULT;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ShapeDesignImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.SHAPE_DESIGN;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public IconShape getKind() {
		return kind;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setKind(IconShape newKind) {
		IconShape oldKind = kind;
		kind = newKind == null ? KIND_EDEFAULT : newKind;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.SHAPE_DESIGN__KIND, oldKind, kind));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getFill() {
		return fill;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setFill(String newFill) {
		String oldFill = fill;
		fill = newFill;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.SHAPE_DESIGN__FILL, oldFill, fill));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public double getTint() {
		return tint;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setTint(double newTint) {
		double oldTint = tint;
		tint = newTint;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.SHAPE_DESIGN__TINT, oldTint, tint));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public double getGradient() {
		return gradient;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setGradient(double newGradient) {
		double oldGradient = gradient;
		gradient = newGradient;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.SHAPE_DESIGN__GRADIENT, oldGradient, gradient));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getStroke() {
		return stroke;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStroke(String newStroke) {
		String oldStroke = stroke;
		stroke = newStroke;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.SHAPE_DESIGN__STROKE, oldStroke, stroke));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public double getStrokeWidth() {
		return strokeWidth;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStrokeWidth(double newStrokeWidth) {
		double oldStrokeWidth = strokeWidth;
		strokeWidth = newStrokeWidth;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.SHAPE_DESIGN__STROKE_WIDTH, oldStrokeWidth, strokeWidth));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public double getCornerRadius() {
		return cornerRadius;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setCornerRadius(double newCornerRadius) {
		double oldCornerRadius = cornerRadius;
		cornerRadius = newCornerRadius;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.SHAPE_DESIGN__CORNER_RADIUS, oldCornerRadius, cornerRadius));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case VernacularPackage.SHAPE_DESIGN__KIND:
				return getKind();
			case VernacularPackage.SHAPE_DESIGN__FILL:
				return getFill();
			case VernacularPackage.SHAPE_DESIGN__TINT:
				return getTint();
			case VernacularPackage.SHAPE_DESIGN__GRADIENT:
				return getGradient();
			case VernacularPackage.SHAPE_DESIGN__STROKE:
				return getStroke();
			case VernacularPackage.SHAPE_DESIGN__STROKE_WIDTH:
				return getStrokeWidth();
			case VernacularPackage.SHAPE_DESIGN__CORNER_RADIUS:
				return getCornerRadius();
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
			case VernacularPackage.SHAPE_DESIGN__KIND:
				setKind((IconShape)newValue);
				return;
			case VernacularPackage.SHAPE_DESIGN__FILL:
				setFill((String)newValue);
				return;
			case VernacularPackage.SHAPE_DESIGN__TINT:
				setTint((Double)newValue);
				return;
			case VernacularPackage.SHAPE_DESIGN__GRADIENT:
				setGradient((Double)newValue);
				return;
			case VernacularPackage.SHAPE_DESIGN__STROKE:
				setStroke((String)newValue);
				return;
			case VernacularPackage.SHAPE_DESIGN__STROKE_WIDTH:
				setStrokeWidth((Double)newValue);
				return;
			case VernacularPackage.SHAPE_DESIGN__CORNER_RADIUS:
				setCornerRadius((Double)newValue);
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
			case VernacularPackage.SHAPE_DESIGN__KIND:
				setKind(KIND_EDEFAULT);
				return;
			case VernacularPackage.SHAPE_DESIGN__FILL:
				setFill(FILL_EDEFAULT);
				return;
			case VernacularPackage.SHAPE_DESIGN__TINT:
				setTint(TINT_EDEFAULT);
				return;
			case VernacularPackage.SHAPE_DESIGN__GRADIENT:
				setGradient(GRADIENT_EDEFAULT);
				return;
			case VernacularPackage.SHAPE_DESIGN__STROKE:
				setStroke(STROKE_EDEFAULT);
				return;
			case VernacularPackage.SHAPE_DESIGN__STROKE_WIDTH:
				setStrokeWidth(STROKE_WIDTH_EDEFAULT);
				return;
			case VernacularPackage.SHAPE_DESIGN__CORNER_RADIUS:
				setCornerRadius(CORNER_RADIUS_EDEFAULT);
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
			case VernacularPackage.SHAPE_DESIGN__KIND:
				return kind != KIND_EDEFAULT;
			case VernacularPackage.SHAPE_DESIGN__FILL:
				return FILL_EDEFAULT == null ? fill != null : !FILL_EDEFAULT.equals(fill);
			case VernacularPackage.SHAPE_DESIGN__TINT:
				return tint != TINT_EDEFAULT;
			case VernacularPackage.SHAPE_DESIGN__GRADIENT:
				return gradient != GRADIENT_EDEFAULT;
			case VernacularPackage.SHAPE_DESIGN__STROKE:
				return STROKE_EDEFAULT == null ? stroke != null : !STROKE_EDEFAULT.equals(stroke);
			case VernacularPackage.SHAPE_DESIGN__STROKE_WIDTH:
				return strokeWidth != STROKE_WIDTH_EDEFAULT;
			case VernacularPackage.SHAPE_DESIGN__CORNER_RADIUS:
				return cornerRadius != CORNER_RADIUS_EDEFAULT;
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
		result.append(" (kind: ");
		result.append(kind);
		result.append(", fill: ");
		result.append(fill);
		result.append(", tint: ");
		result.append(tint);
		result.append(", gradient: ");
		result.append(gradient);
		result.append(", stroke: ");
		result.append(stroke);
		result.append(", strokeWidth: ");
		result.append(strokeWidth);
		result.append(", cornerRadius: ");
		result.append(cornerRadius);
		result.append(')');
		return result.toString();
	}

} //ShapeDesignImpl
