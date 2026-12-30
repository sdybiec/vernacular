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

import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

import com.humanfactor.emf.vernacular.model.ArrowStyle;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.LineStyle;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Edge Settings</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getSource <em>Source</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getSourceTarget <em>Source Target</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getReference <em>Reference</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getReferenceTarget <em>Reference Target</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getTool <em>Tool</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getLineStyle <em>Line Style</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getLineWidth <em>Line Width</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getArrow <em>Arrow</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getForeground <em>Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getDarkForeground <em>Dark Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getStyles <em>Styles</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getToolLabel <em>Tool Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getToolImage <em>Tool Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.EdgeSettingsImpl#getToolIcon <em>Tool Icon</em>}</li>
 * </ul>
 *
 * @generated
 */
public class EdgeSettingsImpl extends MinimalEObjectImpl.Container implements EdgeSettings {
	/**
	 * The default value of the '{@link #getSource() <em>Source</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSource()
	 * @generated
	 * @ordered
	 */
	protected static final String SOURCE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getSource() <em>Source</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSource()
	 * @generated
	 * @ordered
	 */
	protected String source = SOURCE_EDEFAULT;

	/**
	 * The cached setting delegate for the '{@link #getSourceTarget() <em>Source Target</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSourceTarget()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate SOURCE_TARGET__ESETTING_DELEGATE = ((EStructuralFeature.Internal)VernacularPackage.Literals.EDGE_SETTINGS__SOURCE_TARGET).getSettingDelegate();

	/**
	 * The default value of the '{@link #getReference() <em>Reference</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReference()
	 * @generated
	 * @ordered
	 */
	protected static final String REFERENCE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getReference() <em>Reference</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReference()
	 * @generated
	 * @ordered
	 */
	protected String reference = REFERENCE_EDEFAULT;

	/**
	 * The cached setting delegate for the '{@link #getReferenceTarget() <em>Reference Target</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getReferenceTarget()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate REFERENCE_TARGET__ESETTING_DELEGATE = ((EStructuralFeature.Internal)VernacularPackage.Literals.EDGE_SETTINGS__REFERENCE_TARGET).getSettingDelegate();

	/**
	 * The default value of the '{@link #getTool() <em>Tool</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTool()
	 * @generated
	 * @ordered
	 */
	protected static final Boolean TOOL_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getTool() <em>Tool</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTool()
	 * @generated
	 * @ordered
	 */
	protected Boolean tool = TOOL_EDEFAULT;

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
	 * The default value of the '{@link #getArrow() <em>Arrow</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getArrow()
	 * @generated
	 * @ordered
	 */
	protected static final ArrowStyle ARROW_EDEFAULT = ArrowStyle.OPEN;

	/**
	 * The cached value of the '{@link #getArrow() <em>Arrow</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getArrow()
	 * @generated
	 * @ordered
	 */
	protected ArrowStyle arrow = ARROW_EDEFAULT;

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
	 * The cached value of the '{@link #getStyles() <em>Styles</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStyles()
	 * @generated
	 * @ordered
	 */
	protected EList<StyleSettings> styles;

	/**
	 * The default value of the '{@link #getToolLabel() <em>Tool Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getToolLabel()
	 * @generated
	 * @ordered
	 */
	protected static final String TOOL_LABEL_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getToolLabel() <em>Tool Label</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getToolLabel()
	 * @generated
	 * @ordered
	 */
	protected String toolLabel = TOOL_LABEL_EDEFAULT;

	/**
	 * The default value of the '{@link #getToolImage() <em>Tool Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getToolImage()
	 * @generated
	 * @ordered
	 */
	protected static final String TOOL_IMAGE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getToolImage() <em>Tool Image</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getToolImage()
	 * @generated
	 * @ordered
	 */
	protected String toolImage = TOOL_IMAGE_EDEFAULT;

	/**
	 * The cached value of the '{@link #getToolIcon() <em>Tool Icon</em>}' containment reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getToolIcon()
	 * @generated
	 * @ordered
	 */
	protected IconDesign toolIcon;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected EdgeSettingsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.EDGE_SETTINGS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getSource() {
		return source;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setSource(String newSource) {
		String oldSource = source;
		source = newSource;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__SOURCE, oldSource, source));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getSourceTarget() {
		return (EClass)SOURCE_TARGET__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setSourceTarget(EClass newSourceTarget) {
		SOURCE_TARGET__ESETTING_DELEGATE.dynamicSet(this, null, 0, newSourceTarget);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getReference() {
		return reference;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setReference(String newReference) {
		String oldReference = reference;
		reference = newReference;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__REFERENCE, oldReference, reference));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getReferenceTarget() {
		return (EReference)REFERENCE_TARGET__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setReferenceTarget(EReference newReferenceTarget) {
		REFERENCE_TARGET__ESETTING_DELEGATE.dynamicSet(this, null, 0, newReferenceTarget);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Boolean getTool() {
		return tool;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setTool(Boolean newTool) {
		Boolean oldTool = tool;
		tool = newTool;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__TOOL, oldTool, tool));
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
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__LINE_STYLE, oldLineStyle, lineStyle));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__LINE_WIDTH, oldLineWidth, lineWidth));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public ArrowStyle getArrow() {
		return arrow;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setArrow(ArrowStyle newArrow) {
		ArrowStyle oldArrow = arrow;
		arrow = newArrow == null ? ARROW_EDEFAULT : newArrow;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__ARROW, oldArrow, arrow));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__FOREGROUND, oldForeground, foreground));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__DARK_FOREGROUND, oldDarkForeground, darkForeground));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<StyleSettings> getStyles() {
		if (styles == null) {
			styles = new EObjectContainmentEList<StyleSettings>(StyleSettings.class, this, VernacularPackage.EDGE_SETTINGS__STYLES);
		}
		return styles;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getToolLabel() {
		return toolLabel;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setToolLabel(String newToolLabel) {
		String oldToolLabel = toolLabel;
		toolLabel = newToolLabel;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__TOOL_LABEL, oldToolLabel, toolLabel));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getToolImage() {
		return toolImage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setToolImage(String newToolImage) {
		String oldToolImage = toolImage;
		toolImage = newToolImage;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__TOOL_IMAGE, oldToolImage, toolImage));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public IconDesign getToolIcon() {
		return toolIcon;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public NotificationChain basicSetToolIcon(IconDesign newToolIcon, NotificationChain msgs) {
		IconDesign oldToolIcon = toolIcon;
		toolIcon = newToolIcon;
		if (eNotificationRequired()) {
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__TOOL_ICON, oldToolIcon, newToolIcon);
			if (msgs == null) msgs = notification; else msgs.add(notification);
		}
		return msgs;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setToolIcon(IconDesign newToolIcon) {
		if (newToolIcon != toolIcon) {
			NotificationChain msgs = null;
			if (toolIcon != null)
				msgs = ((InternalEObject)toolIcon).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.EDGE_SETTINGS__TOOL_ICON, null, msgs);
			if (newToolIcon != null)
				msgs = ((InternalEObject)newToolIcon).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.EDGE_SETTINGS__TOOL_ICON, null, msgs);
			msgs = basicSetToolIcon(newToolIcon, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.EDGE_SETTINGS__TOOL_ICON, newToolIcon, newToolIcon));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case VernacularPackage.EDGE_SETTINGS__STYLES:
				return ((InternalEList<?>)getStyles()).basicRemove(otherEnd, msgs);
			case VernacularPackage.EDGE_SETTINGS__TOOL_ICON:
				return basicSetToolIcon(null, msgs);
		}
		return super.eInverseRemove(otherEnd, featureID, msgs);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case VernacularPackage.EDGE_SETTINGS__SOURCE:
				return getSource();
			case VernacularPackage.EDGE_SETTINGS__SOURCE_TARGET:
				return getSourceTarget();
			case VernacularPackage.EDGE_SETTINGS__REFERENCE:
				return getReference();
			case VernacularPackage.EDGE_SETTINGS__REFERENCE_TARGET:
				return getReferenceTarget();
			case VernacularPackage.EDGE_SETTINGS__TOOL:
				return getTool();
			case VernacularPackage.EDGE_SETTINGS__LINE_STYLE:
				return getLineStyle();
			case VernacularPackage.EDGE_SETTINGS__LINE_WIDTH:
				return getLineWidth();
			case VernacularPackage.EDGE_SETTINGS__ARROW:
				return getArrow();
			case VernacularPackage.EDGE_SETTINGS__FOREGROUND:
				return getForeground();
			case VernacularPackage.EDGE_SETTINGS__DARK_FOREGROUND:
				return getDarkForeground();
			case VernacularPackage.EDGE_SETTINGS__STYLES:
				return getStyles();
			case VernacularPackage.EDGE_SETTINGS__TOOL_LABEL:
				return getToolLabel();
			case VernacularPackage.EDGE_SETTINGS__TOOL_IMAGE:
				return getToolImage();
			case VernacularPackage.EDGE_SETTINGS__TOOL_ICON:
				return getToolIcon();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case VernacularPackage.EDGE_SETTINGS__SOURCE:
				setSource((String)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__SOURCE_TARGET:
				setSourceTarget((EClass)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__REFERENCE:
				setReference((String)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__REFERENCE_TARGET:
				setReferenceTarget((EReference)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL:
				setTool((Boolean)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__LINE_STYLE:
				setLineStyle((LineStyle)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__LINE_WIDTH:
				setLineWidth((Integer)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__ARROW:
				setArrow((ArrowStyle)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__FOREGROUND:
				setForeground((String)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__DARK_FOREGROUND:
				setDarkForeground((String)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__STYLES:
				getStyles().clear();
				getStyles().addAll((Collection<? extends StyleSettings>)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL_LABEL:
				setToolLabel((String)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL_IMAGE:
				setToolImage((String)newValue);
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL_ICON:
				setToolIcon((IconDesign)newValue);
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
			case VernacularPackage.EDGE_SETTINGS__SOURCE:
				setSource(SOURCE_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__SOURCE_TARGET:
				setSourceTarget((EClass)null);
				return;
			case VernacularPackage.EDGE_SETTINGS__REFERENCE:
				setReference(REFERENCE_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__REFERENCE_TARGET:
				setReferenceTarget((EReference)null);
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL:
				setTool(TOOL_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__LINE_STYLE:
				setLineStyle(LINE_STYLE_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__LINE_WIDTH:
				setLineWidth(LINE_WIDTH_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__ARROW:
				setArrow(ARROW_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__FOREGROUND:
				setForeground(FOREGROUND_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__DARK_FOREGROUND:
				setDarkForeground(DARK_FOREGROUND_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__STYLES:
				getStyles().clear();
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL_LABEL:
				setToolLabel(TOOL_LABEL_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL_IMAGE:
				setToolImage(TOOL_IMAGE_EDEFAULT);
				return;
			case VernacularPackage.EDGE_SETTINGS__TOOL_ICON:
				setToolIcon((IconDesign)null);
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
			case VernacularPackage.EDGE_SETTINGS__SOURCE:
				return SOURCE_EDEFAULT == null ? source != null : !SOURCE_EDEFAULT.equals(source);
			case VernacularPackage.EDGE_SETTINGS__SOURCE_TARGET:
				return SOURCE_TARGET__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case VernacularPackage.EDGE_SETTINGS__REFERENCE:
				return REFERENCE_EDEFAULT == null ? reference != null : !REFERENCE_EDEFAULT.equals(reference);
			case VernacularPackage.EDGE_SETTINGS__REFERENCE_TARGET:
				return REFERENCE_TARGET__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case VernacularPackage.EDGE_SETTINGS__TOOL:
				return TOOL_EDEFAULT == null ? tool != null : !TOOL_EDEFAULT.equals(tool);
			case VernacularPackage.EDGE_SETTINGS__LINE_STYLE:
				return lineStyle != LINE_STYLE_EDEFAULT;
			case VernacularPackage.EDGE_SETTINGS__LINE_WIDTH:
				return LINE_WIDTH_EDEFAULT == null ? lineWidth != null : !LINE_WIDTH_EDEFAULT.equals(lineWidth);
			case VernacularPackage.EDGE_SETTINGS__ARROW:
				return arrow != ARROW_EDEFAULT;
			case VernacularPackage.EDGE_SETTINGS__FOREGROUND:
				return FOREGROUND_EDEFAULT == null ? foreground != null : !FOREGROUND_EDEFAULT.equals(foreground);
			case VernacularPackage.EDGE_SETTINGS__DARK_FOREGROUND:
				return DARK_FOREGROUND_EDEFAULT == null ? darkForeground != null : !DARK_FOREGROUND_EDEFAULT.equals(darkForeground);
			case VernacularPackage.EDGE_SETTINGS__STYLES:
				return styles != null && !styles.isEmpty();
			case VernacularPackage.EDGE_SETTINGS__TOOL_LABEL:
				return TOOL_LABEL_EDEFAULT == null ? toolLabel != null : !TOOL_LABEL_EDEFAULT.equals(toolLabel);
			case VernacularPackage.EDGE_SETTINGS__TOOL_IMAGE:
				return TOOL_IMAGE_EDEFAULT == null ? toolImage != null : !TOOL_IMAGE_EDEFAULT.equals(toolImage);
			case VernacularPackage.EDGE_SETTINGS__TOOL_ICON:
				return toolIcon != null;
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
		result.append(" (source: ");
		result.append(source);
		result.append(", reference: ");
		result.append(reference);
		result.append(", tool: ");
		result.append(tool);
		result.append(", lineStyle: ");
		result.append(lineStyle);
		result.append(", lineWidth: ");
		result.append(lineWidth);
		result.append(", arrow: ");
		result.append(arrow);
		result.append(", foreground: ");
		result.append(foreground);
		result.append(", darkForeground: ");
		result.append(darkForeground);
		result.append(", toolLabel: ");
		result.append(toolLabel);
		result.append(", toolImage: ");
		result.append(toolImage);
		result.append(')');
		return result.toString();
	}

} //EdgeSettingsImpl
