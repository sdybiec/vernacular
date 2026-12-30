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

import com.humanfactor.emf.vernacular.model.IconDesign;
import java.util.Collection;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.NodeShape;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Node Settings</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getPath <em>Path</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getType <em>Type</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getTypeTarget <em>Type Target</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getTool <em>Tool</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getShape <em>Shape</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getWidth <em>Width</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getHeight <em>Height</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getForeground <em>Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getDarkForeground <em>Dark Foreground</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getBackground <em>Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getDarkBackground <em>Dark Background</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getStyles <em>Styles</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getNodes <em>Nodes</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getToolLabel <em>Tool Label</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getToolImage <em>Tool Image</em>}</li>
 *   <li>{@link com.humanfactor.emf.vernacular.model.impl.NodeSettingsImpl#getToolIcon <em>Tool Icon</em>}</li>
 * </ul>
 *
 * @generated
 */
public class NodeSettingsImpl extends MinimalEObjectImpl.Container implements NodeSettings {
	/**
	 * The default value of the '{@link #getPath() <em>Path</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPath()
	 * @generated
	 * @ordered
	 */
	protected static final String PATH_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getPath() <em>Path</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPath()
	 * @generated
	 * @ordered
	 */
	protected String path = PATH_EDEFAULT;

	/**
	 * The default value of the '{@link #getType() <em>Type</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getType()
	 * @generated
	 * @ordered
	 */
	protected static final String TYPE_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getType() <em>Type</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getType()
	 * @generated
	 * @ordered
	 */
	protected String type = TYPE_EDEFAULT;

	/**
	 * The cached setting delegate for the '{@link #getTypeTarget() <em>Type Target</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getTypeTarget()
	 * @generated
	 * @ordered
	 */
	protected EStructuralFeature.Internal.SettingDelegate TYPE_TARGET__ESETTING_DELEGATE = ((EStructuralFeature.Internal)VernacularPackage.Literals.NODE_SETTINGS__TYPE_TARGET).getSettingDelegate();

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
	 * The default value of the '{@link #getWidth() <em>Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWidth()
	 * @generated
	 * @ordered
	 */
	protected static final Integer WIDTH_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getWidth() <em>Width</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getWidth()
	 * @generated
	 * @ordered
	 */
	protected Integer width = WIDTH_EDEFAULT;

	/**
	 * The default value of the '{@link #getHeight() <em>Height</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHeight()
	 * @generated
	 * @ordered
	 */
	protected static final Integer HEIGHT_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getHeight() <em>Height</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getHeight()
	 * @generated
	 * @ordered
	 */
	protected Integer height = HEIGHT_EDEFAULT;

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
	 * The cached value of the '{@link #getStyles() <em>Styles</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStyles()
	 * @generated
	 * @ordered
	 */
	protected EList<StyleSettings> styles;

	/**
	 * The cached value of the '{@link #getNodes() <em>Nodes</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getNodes()
	 * @generated
	 * @ordered
	 */
	protected EList<NodeSettings> nodes;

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
	protected NodeSettingsImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return VernacularPackage.Literals.NODE_SETTINGS;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getPath() {
		return path;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setPath(String newPath) {
		String oldPath = path;
		path = newPath;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__PATH, oldPath, path));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getType() {
		return type;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setType(String newType) {
		String oldType = type;
		type = newType;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__TYPE, oldType, type));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getTypeTarget() {
		return (EClass)TYPE_TARGET__ESETTING_DELEGATE.dynamicGet(this, null, 0, true, false);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setTypeTarget(EClass newTypeTarget) {
		TYPE_TARGET__ESETTING_DELEGATE.dynamicSet(this, null, 0, newTypeTarget);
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__TOOL, oldTool, tool));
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
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__SHAPE, oldShape, shape));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Integer getWidth() {
		return width;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setWidth(Integer newWidth) {
		Integer oldWidth = width;
		width = newWidth;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__WIDTH, oldWidth, width));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Integer getHeight() {
		return height;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setHeight(Integer newHeight) {
		Integer oldHeight = height;
		height = newHeight;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__HEIGHT, oldHeight, height));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__FOREGROUND, oldForeground, foreground));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__DARK_FOREGROUND, oldDarkForeground, darkForeground));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__BACKGROUND, oldBackground, background));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__DARK_BACKGROUND, oldDarkBackground, darkBackground));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<StyleSettings> getStyles() {
		if (styles == null) {
			styles = new EObjectContainmentEList<StyleSettings>(StyleSettings.class, this, VernacularPackage.NODE_SETTINGS__STYLES);
		}
		return styles;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<NodeSettings> getNodes() {
		if (nodes == null) {
			nodes = new EObjectContainmentEList<NodeSettings>(NodeSettings.class, this, VernacularPackage.NODE_SETTINGS__NODES);
		}
		return nodes;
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__TOOL_LABEL, oldToolLabel, toolLabel));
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
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__TOOL_IMAGE, oldToolImage, toolImage));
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
			ENotificationImpl notification = new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__TOOL_ICON, oldToolIcon, newToolIcon);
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
				msgs = ((InternalEObject)toolIcon).eInverseRemove(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.NODE_SETTINGS__TOOL_ICON, null, msgs);
			if (newToolIcon != null)
				msgs = ((InternalEObject)newToolIcon).eInverseAdd(this, EOPPOSITE_FEATURE_BASE - VernacularPackage.NODE_SETTINGS__TOOL_ICON, null, msgs);
			msgs = basicSetToolIcon(newToolIcon, msgs);
			if (msgs != null) msgs.dispatch();
		}
		else if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, VernacularPackage.NODE_SETTINGS__TOOL_ICON, newToolIcon, newToolIcon));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case VernacularPackage.NODE_SETTINGS__STYLES:
				return ((InternalEList<?>)getStyles()).basicRemove(otherEnd, msgs);
			case VernacularPackage.NODE_SETTINGS__NODES:
				return ((InternalEList<?>)getNodes()).basicRemove(otherEnd, msgs);
			case VernacularPackage.NODE_SETTINGS__TOOL_ICON:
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
			case VernacularPackage.NODE_SETTINGS__PATH:
				return getPath();
			case VernacularPackage.NODE_SETTINGS__TYPE:
				return getType();
			case VernacularPackage.NODE_SETTINGS__TYPE_TARGET:
				return getTypeTarget();
			case VernacularPackage.NODE_SETTINGS__TOOL:
				return getTool();
			case VernacularPackage.NODE_SETTINGS__SHAPE:
				return getShape();
			case VernacularPackage.NODE_SETTINGS__WIDTH:
				return getWidth();
			case VernacularPackage.NODE_SETTINGS__HEIGHT:
				return getHeight();
			case VernacularPackage.NODE_SETTINGS__FOREGROUND:
				return getForeground();
			case VernacularPackage.NODE_SETTINGS__DARK_FOREGROUND:
				return getDarkForeground();
			case VernacularPackage.NODE_SETTINGS__BACKGROUND:
				return getBackground();
			case VernacularPackage.NODE_SETTINGS__DARK_BACKGROUND:
				return getDarkBackground();
			case VernacularPackage.NODE_SETTINGS__STYLES:
				return getStyles();
			case VernacularPackage.NODE_SETTINGS__NODES:
				return getNodes();
			case VernacularPackage.NODE_SETTINGS__TOOL_LABEL:
				return getToolLabel();
			case VernacularPackage.NODE_SETTINGS__TOOL_IMAGE:
				return getToolImage();
			case VernacularPackage.NODE_SETTINGS__TOOL_ICON:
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
			case VernacularPackage.NODE_SETTINGS__PATH:
				setPath((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__TYPE:
				setType((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__TYPE_TARGET:
				setTypeTarget((EClass)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL:
				setTool((Boolean)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__SHAPE:
				setShape((NodeShape)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__WIDTH:
				setWidth((Integer)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__HEIGHT:
				setHeight((Integer)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__FOREGROUND:
				setForeground((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__DARK_FOREGROUND:
				setDarkForeground((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__BACKGROUND:
				setBackground((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__DARK_BACKGROUND:
				setDarkBackground((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__STYLES:
				getStyles().clear();
				getStyles().addAll((Collection<? extends StyleSettings>)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__NODES:
				getNodes().clear();
				getNodes().addAll((Collection<? extends NodeSettings>)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL_LABEL:
				setToolLabel((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL_IMAGE:
				setToolImage((String)newValue);
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL_ICON:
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
			case VernacularPackage.NODE_SETTINGS__PATH:
				setPath(PATH_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__TYPE:
				setType(TYPE_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__TYPE_TARGET:
				setTypeTarget((EClass)null);
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL:
				setTool(TOOL_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__SHAPE:
				setShape(SHAPE_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__WIDTH:
				setWidth(WIDTH_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__HEIGHT:
				setHeight(HEIGHT_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__FOREGROUND:
				setForeground(FOREGROUND_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__DARK_FOREGROUND:
				setDarkForeground(DARK_FOREGROUND_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__BACKGROUND:
				setBackground(BACKGROUND_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__DARK_BACKGROUND:
				setDarkBackground(DARK_BACKGROUND_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__STYLES:
				getStyles().clear();
				return;
			case VernacularPackage.NODE_SETTINGS__NODES:
				getNodes().clear();
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL_LABEL:
				setToolLabel(TOOL_LABEL_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL_IMAGE:
				setToolImage(TOOL_IMAGE_EDEFAULT);
				return;
			case VernacularPackage.NODE_SETTINGS__TOOL_ICON:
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
			case VernacularPackage.NODE_SETTINGS__PATH:
				return PATH_EDEFAULT == null ? path != null : !PATH_EDEFAULT.equals(path);
			case VernacularPackage.NODE_SETTINGS__TYPE:
				return TYPE_EDEFAULT == null ? type != null : !TYPE_EDEFAULT.equals(type);
			case VernacularPackage.NODE_SETTINGS__TYPE_TARGET:
				return TYPE_TARGET__ESETTING_DELEGATE.dynamicIsSet(this, null, 0);
			case VernacularPackage.NODE_SETTINGS__TOOL:
				return TOOL_EDEFAULT == null ? tool != null : !TOOL_EDEFAULT.equals(tool);
			case VernacularPackage.NODE_SETTINGS__SHAPE:
				return shape != SHAPE_EDEFAULT;
			case VernacularPackage.NODE_SETTINGS__WIDTH:
				return WIDTH_EDEFAULT == null ? width != null : !WIDTH_EDEFAULT.equals(width);
			case VernacularPackage.NODE_SETTINGS__HEIGHT:
				return HEIGHT_EDEFAULT == null ? height != null : !HEIGHT_EDEFAULT.equals(height);
			case VernacularPackage.NODE_SETTINGS__FOREGROUND:
				return FOREGROUND_EDEFAULT == null ? foreground != null : !FOREGROUND_EDEFAULT.equals(foreground);
			case VernacularPackage.NODE_SETTINGS__DARK_FOREGROUND:
				return DARK_FOREGROUND_EDEFAULT == null ? darkForeground != null : !DARK_FOREGROUND_EDEFAULT.equals(darkForeground);
			case VernacularPackage.NODE_SETTINGS__BACKGROUND:
				return BACKGROUND_EDEFAULT == null ? background != null : !BACKGROUND_EDEFAULT.equals(background);
			case VernacularPackage.NODE_SETTINGS__DARK_BACKGROUND:
				return DARK_BACKGROUND_EDEFAULT == null ? darkBackground != null : !DARK_BACKGROUND_EDEFAULT.equals(darkBackground);
			case VernacularPackage.NODE_SETTINGS__STYLES:
				return styles != null && !styles.isEmpty();
			case VernacularPackage.NODE_SETTINGS__NODES:
				return nodes != null && !nodes.isEmpty();
			case VernacularPackage.NODE_SETTINGS__TOOL_LABEL:
				return TOOL_LABEL_EDEFAULT == null ? toolLabel != null : !TOOL_LABEL_EDEFAULT.equals(toolLabel);
			case VernacularPackage.NODE_SETTINGS__TOOL_IMAGE:
				return TOOL_IMAGE_EDEFAULT == null ? toolImage != null : !TOOL_IMAGE_EDEFAULT.equals(toolImage);
			case VernacularPackage.NODE_SETTINGS__TOOL_ICON:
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
		result.append(" (path: ");
		result.append(path);
		result.append(", type: ");
		result.append(type);
		result.append(", tool: ");
		result.append(tool);
		result.append(", shape: ");
		result.append(shape);
		result.append(", width: ");
		result.append(width);
		result.append(", height: ");
		result.append(height);
		result.append(", foreground: ");
		result.append(foreground);
		result.append(", darkForeground: ");
		result.append(darkForeground);
		result.append(", background: ");
		result.append(background);
		result.append(", darkBackground: ");
		result.append(darkBackground);
		result.append(", toolLabel: ");
		result.append(toolLabel);
		result.append(", toolImage: ");
		result.append(toolImage);
		result.append(')');
		return result.toString();
	}

} //NodeSettingsImpl
