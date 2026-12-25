/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.design.impl;

import com.humanfactor.emf.vernacular.model.VernacularPackage;

import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignFactory;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainClass;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainEnum;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainType;

import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;
import com.humanfactor.emf.vernacular.workbench.rules.impl.RulesPackageImpl;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

import org.eclipse.emf.ecore.impl.EPackageImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class DesignPackageImpl extends EPackageImpl implements DesignPackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass domainPackageEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass applicationEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass domainElementEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass domainTypeEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass domainClassEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass domainFeatureEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass domainEnumEClass = null;

	/**
	 * Creates an instance of the model <b>Package</b>, registered with
	 * {@link org.eclipse.emf.ecore.EPackage.Registry EPackage.Registry} by the package
	 * package URI value.
	 * <p>Note: the correct way to create the package is via the static
	 * factory method {@link #init init()}, which also performs
	 * initialization of the package, or returns the registered package,
	 * if one already exists.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see org.eclipse.emf.ecore.EPackage.Registry
	 * @see com.humanfactor.emf.vernacular.workbench.design.DesignPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private DesignPackageImpl() {
		super(eNS_URI, DesignFactory.eINSTANCE);
	}
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static boolean isInited = false;

	/**
	 * Creates, registers, and initializes the <b>Package</b> for this model, and for any others upon which it depends.
	 *
	 * <p>This method is used to initialize {@link DesignPackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static DesignPackage init() {
		if (isInited) return (DesignPackage)EPackage.Registry.INSTANCE.getEPackage(DesignPackage.eNS_URI);

		// Obtain or create and register package
		Object registeredDesignPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		DesignPackageImpl theDesignPackage = registeredDesignPackage instanceof DesignPackageImpl ? (DesignPackageImpl)registeredDesignPackage : new DesignPackageImpl();

		isInited = true;

		// Initialize simple dependencies
		VernacularPackage.eINSTANCE.eClass();

		// Obtain or create and register interdependencies
		Object registeredPackage = EPackage.Registry.INSTANCE.getEPackage(RulesPackage.eNS_URI);
		RulesPackageImpl theRulesPackage = (RulesPackageImpl)(registeredPackage instanceof RulesPackageImpl ? registeredPackage : RulesPackage.eINSTANCE);

		// Create package meta-data objects
		theDesignPackage.createPackageContents();
		theRulesPackage.createPackageContents();

		// Initialize created meta-data
		theDesignPackage.initializePackageContents();
		theRulesPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theDesignPackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(DesignPackage.eNS_URI, theDesignPackage);
		return theDesignPackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDomainPackage() {
		return domainPackageEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainPackage_Name() {
		return (EAttribute)domainPackageEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainPackage_Described() {
		return (EReference)domainPackageEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainPackage_File() {
		return (EReference)domainPackageEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainPackage_FileName() {
		return (EAttribute)domainPackageEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainPackage_Types() {
		return (EReference)domainPackageEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainPackage_Preferences() {
		return (EReference)domainPackageEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainPackage_Unresolved() {
		return (EReference)domainPackageEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainPackage_Index() {
		return (EAttribute)domainPackageEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainPackage_Inheritable() {
		return (EAttribute)domainPackageEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getApplication() {
		return applicationEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getApplication_Packages() {
		return (EReference)applicationEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDomainElement() {
		return domainElementEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainElement_Element() {
		return (EReference)domainElementEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainElement_Name() {
		return (EAttribute)domainElementEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainElement_Customized() {
		return (EAttribute)domainElementEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainElement_Contexts() {
		return (EAttribute)domainElementEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainElement_Entries() {
		return (EReference)domainElementEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EOperation getDomainElement__ResetToDefault() {
		return domainElementEClass.getEOperations().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDomainType() {
		return domainTypeEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDomainClass() {
		return domainClassEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getDomainClass_Features() {
		return (EReference)domainClassEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainClass_SuperTypes() {
		return (EAttribute)domainClassEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainClass_Inherited() {
		return (EAttribute)domainClassEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDomainFeature() {
		return domainFeatureEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainFeature_Type() {
		return (EAttribute)domainFeatureEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDomainEnum() {
		return domainEnumEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDomainEnum_Values() {
		return (EAttribute)domainEnumEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public DesignFactory getDesignFactory() {
		return (DesignFactory)getEFactoryInstance();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isCreated = false;

	/**
	 * Creates the meta-model objects for the package.  This method is
	 * guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void createPackageContents() {
		if (isCreated) return;
		isCreated = true;

		// Create classes and their features
		domainPackageEClass = createEClass(DOMAIN_PACKAGE);
		createEAttribute(domainPackageEClass, DOMAIN_PACKAGE__NAME);
		createEReference(domainPackageEClass, DOMAIN_PACKAGE__DESCRIBED);
		createEReference(domainPackageEClass, DOMAIN_PACKAGE__FILE);
		createEAttribute(domainPackageEClass, DOMAIN_PACKAGE__FILE_NAME);
		createEReference(domainPackageEClass, DOMAIN_PACKAGE__TYPES);
		createEReference(domainPackageEClass, DOMAIN_PACKAGE__PREFERENCES);
		createEReference(domainPackageEClass, DOMAIN_PACKAGE__UNRESOLVED);
		createEAttribute(domainPackageEClass, DOMAIN_PACKAGE__INDEX);
		createEAttribute(domainPackageEClass, DOMAIN_PACKAGE__INHERITABLE);

		applicationEClass = createEClass(APPLICATION);
		createEReference(applicationEClass, APPLICATION__PACKAGES);

		domainElementEClass = createEClass(DOMAIN_ELEMENT);
		createEReference(domainElementEClass, DOMAIN_ELEMENT__ELEMENT);
		createEAttribute(domainElementEClass, DOMAIN_ELEMENT__NAME);
		createEAttribute(domainElementEClass, DOMAIN_ELEMENT__CUSTOMIZED);
		createEAttribute(domainElementEClass, DOMAIN_ELEMENT__CONTEXTS);
		createEReference(domainElementEClass, DOMAIN_ELEMENT__ENTRIES);
		createEOperation(domainElementEClass, DOMAIN_ELEMENT___RESET_TO_DEFAULT);

		domainTypeEClass = createEClass(DOMAIN_TYPE);

		domainClassEClass = createEClass(DOMAIN_CLASS);
		createEReference(domainClassEClass, DOMAIN_CLASS__FEATURES);
		createEAttribute(domainClassEClass, DOMAIN_CLASS__SUPER_TYPES);
		createEAttribute(domainClassEClass, DOMAIN_CLASS__INHERITED);

		domainFeatureEClass = createEClass(DOMAIN_FEATURE);
		createEAttribute(domainFeatureEClass, DOMAIN_FEATURE__TYPE);

		domainEnumEClass = createEClass(DOMAIN_ENUM);
		createEAttribute(domainEnumEClass, DOMAIN_ENUM__VALUES);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isInitialized = false;

	/**
	 * Complete the initialization of the package and its meta-model.  This
	 * method is guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void initializePackageContents() {
		if (isInitialized) return;
		isInitialized = true;

		// Initialize package
		setName(eNAME);
		setNsPrefix(eNS_PREFIX);
		setNsURI(eNS_URI);

		// Obtain other dependent packages
		VernacularPackage theVernacularPackage = (VernacularPackage)EPackage.Registry.INSTANCE.getEPackage(VernacularPackage.eNS_URI);

		// Create type parameters

		// Set bounds for type parameters

		// Add supertypes to classes
		applicationEClass.getESuperTypes().add(this.getDomainPackage());
		domainTypeEClass.getESuperTypes().add(this.getDomainElement());
		domainClassEClass.getESuperTypes().add(this.getDomainType());
		domainFeatureEClass.getESuperTypes().add(this.getDomainElement());
		domainEnumEClass.getESuperTypes().add(this.getDomainType());

		// Initialize classes, features, and operations; add parameters
		initEClass(domainPackageEClass, DomainPackage.class, "DomainPackage", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getDomainPackage_Name(), ecorePackage.getEString(), "name", null, 0, 1, DomainPackage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEReference(getDomainPackage_Described(), ecorePackage.getEPackage(), null, "described", null, 0, 1, DomainPackage.class, IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getDomainPackage_File(), theVernacularPackage.getVernacularModel(), null, "file", null, 0, 1, DomainPackage.class, IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainPackage_FileName(), ecorePackage.getEString(), "fileName", null, 0, 1, DomainPackage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEReference(getDomainPackage_Types(), this.getDomainType(), null, "types", null, 0, -1, DomainPackage.class, !IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getDomainPackage_Preferences(), theVernacularPackage.getPreferenceSettings(), null, "preferences", null, 0, -1, DomainPackage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEReference(getDomainPackage_Unresolved(), ecorePackage.getEObject(), null, "unresolved", null, 0, -1, DomainPackage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainPackage_Index(), ecorePackage.getEJavaObject(), "index", null, 0, 1, DomainPackage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainPackage_Inheritable(), ecorePackage.getEJavaObject(), "inheritable", null, 0, 1, DomainPackage.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(applicationEClass, Application.class, "Application", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getApplication_Packages(), this.getDomainPackage(), null, "packages", null, 0, -1, Application.class, !IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(domainElementEClass, DomainElement.class, "DomainElement", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getDomainElement_Element(), ecorePackage.getENamedElement(), null, "element", null, 0, 1, DomainElement.class, IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainElement_Name(), ecorePackage.getEString(), "name", null, 0, 1, DomainElement.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainElement_Customized(), ecorePackage.getEBoolean(), "customized", null, 0, 1, DomainElement.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainElement_Contexts(), ecorePackage.getEString(), "contexts", null, 0, 1, DomainElement.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEReference(getDomainElement_Entries(), ecorePackage.getEObject(), null, "entries", null, 0, -1, DomainElement.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEOperation(getDomainElement__ResetToDefault(), null, "resetToDefault", 0, 1, IS_UNIQUE, IS_ORDERED);

		initEClass(domainTypeEClass, DomainType.class, "DomainType", IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);

		initEClass(domainClassEClass, DomainClass.class, "DomainClass", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getDomainClass_Features(), this.getDomainFeature(), null, "features", null, 0, -1, DomainClass.class, !IS_TRANSIENT, !IS_VOLATILE, !IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainClass_SuperTypes(), ecorePackage.getEString(), "superTypes", null, 0, 1, DomainClass.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);
		initEAttribute(getDomainClass_Inherited(), ecorePackage.getEString(), "inherited", null, 0, -1, DomainClass.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(domainFeatureEClass, DomainFeature.class, "DomainFeature", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getDomainFeature_Type(), ecorePackage.getEString(), "type", null, 0, 1, DomainFeature.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		initEClass(domainEnumEClass, DomainEnum.class, "DomainEnum", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getDomainEnum_Values(), ecorePackage.getEString(), "values", null, 0, 1, DomainEnum.class, IS_TRANSIENT, IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, IS_DERIVED, IS_ORDERED);

		// Create resource
		createResource(eNS_URI);

		// Create annotations
		// http://www.eclipse.org/emf/2002/Ecore
		createEcoreAnnotations();
		// http://www.eclipse.org/emf/2002/GenModel
		createGenModelAnnotations();
		// http://www.humanfactor.com/vernacular/behavior
		createBehaviorAnnotations();
	}

	/**
	 * Initializes the annotations for <b>http://www.eclipse.org/emf/2002/Ecore</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createEcoreAnnotations() {
		String source = "http://www.eclipse.org/emf/2002/Ecore";
		addAnnotation
		  (this,
		   source,
		   new String[] {
			   "settingDelegates", "http://www.humanfactor.com/vernacular/behavior",
			   "invocationDelegates", "http://www.humanfactor.com/vernacular/behavior"
		   });
	}

	/**
	 * Initializes the annotations for <b>http://www.eclipse.org/emf/2002/GenModel</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createGenModelAnnotations() {
		String source = "http://www.eclipse.org/emf/2002/GenModel";
		addAnnotation
		  (this,
		   source,
		   new String[] {
			   "documentation", "The Vernacular Workbench\'s view of an application being designed: every part of its model, with what the Vernacular model file says about it."
		   });
		addAnnotation
		  (domainPackageEClass,
		   source,
		   new String[] {
			   "documentation", "A package of an application\'s model, and the Vernacular model file that describes it. These design-time objects are computed from the two and never saved."
		   });
		addAnnotation
		  (getDomainPackage_Name(),
		   source,
		   new String[] {
			   "documentation", "Its name in the model."
		   });
		addAnnotation
		  (getDomainPackage_Described(),
		   source,
		   new String[] {
			   "documentation", "The package."
		   });
		addAnnotation
		  (getDomainPackage_File(),
		   source,
		   new String[] {
			   "documentation", "The Vernacular model file that describes the package, or none: then nothing in it is customized."
		   });
		addAnnotation
		  (getDomainPackage_FileName(),
		   source,
		   new String[] {
			   "documentation", "The name of its Vernacular model file."
		   });
		addAnnotation
		  (getDomainPackage_Types(),
		   source,
		   new String[] {
			   "documentation", "The classes and enumerations of the package, in its order, customized or not."
		   });
		addAnnotation
		  (getDomainPackage_Preferences(),
		   source,
		   new String[] {
			   "documentation", "The preferences its file declares."
		   });
		addAnnotation
		  (getDomainPackage_Unresolved(),
		   source,
		   new String[] {
			   "documentation", "The entries for classes and enumerations that the package doesn\'t have, such as after one is renamed."
		   });
		addAnnotation
		  (getDomainPackage_Index(),
		   source,
		   new String[] {
			   "documentation", "The entries by the class, feature or enumeration they name, which the design-time objects look theirs up in. For the behavior only."
		   });
		addAnnotation
		  (getDomainPackage_Inheritable(),
		   source,
		   new String[] {
			   "documentation", "The settings that subclasses take over, by class. For the behavior only."
		   });
		addAnnotation
		  (applicationEClass,
		   source,
		   new String[] {
			   "documentation", "An application being designed: the package its Vernacular model file describes, and the other packages of its model, each with a file of its own."
		   });
		addAnnotation
		  (getApplication_Packages(),
		   source,
		   new String[] {
			   "documentation", "The model\'s other packages: those nested in the same Ecore file, and those its classes refer to or extend in others."
		   });
		addAnnotation
		  (domainElementEClass,
		   source,
		   new String[] {
			   "documentation", "A part of the application\'s model and what the file says about it."
		   });
		addAnnotation
		  (getDomainElement__ResetToDefault(),
		   source,
		   new String[] {
			   "documentation", "Removes everything the file says about this part of the model, including a class\'s features, so it is presented as by default."
		   });
		addAnnotation
		  (getDomainElement_Element(),
		   source,
		   new String[] {
			   "documentation", "The part of the model this stands for."
		   });
		addAnnotation
		  (getDomainElement_Name(),
		   source,
		   new String[] {
			   "documentation", "Its name in the model."
		   });
		addAnnotation
		  (getDomainElement_Customized(),
		   source,
		   new String[] {
			   "documentation", "Whether the file says anything about it."
		   });
		addAnnotation
		  (getDomainElement_Contexts(),
		   source,
		   new String[] {
			   "documentation", "The contexts that customize it, such as Language, Forms."
		   });
		addAnnotation
		  (getDomainElement_Entries(),
		   source,
		   new String[] {
			   "documentation", "Its entries in the file, one for each context that customizes it."
		   });
		addAnnotation
		  (domainTypeEClass,
		   source,
		   new String[] {
			   "documentation", "A class or an enumeration."
		   });
		addAnnotation
		  (domainClassEClass,
		   source,
		   new String[] {
			   "documentation", "A class of the application\'s model."
		   });
		addAnnotation
		  (getDomainClass_Features(),
		   source,
		   new String[] {
			   "documentation", "The features the class declares, customized or not."
		   });
		addAnnotation
		  (getDomainClass_SuperTypes(),
		   source,
		   new String[] {
			   "documentation", "The classes it extends."
		   });
		addAnnotation
		  (getDomainClass_Inherited(),
		   source,
		   new String[] {
			   "documentation", "What the file sets for the classes it extends that applies to it too, because it has no setting of its own or adds to theirs."
		   });
		addAnnotation
		  (domainFeatureEClass,
		   source,
		   new String[] {
			   "documentation", "A feature that a class of the application\'s model declares."
		   });
		addAnnotation
		  (getDomainFeature_Type(),
		   source,
		   new String[] {
			   "documentation", "The type of its values, such as Writer, or Book [*] for many."
		   });
		addAnnotation
		  (domainEnumEClass,
		   source,
		   new String[] {
			   "documentation", "An enumeration of the application\'s model."
		   });
		addAnnotation
		  (getDomainEnum_Values(),
		   source,
		   new String[] {
			   "documentation", "The enumeration\'s values."
		   });
	}

	/**
	 * Initializes the annotations for <b>http://www.humanfactor.com/vernacular/behavior</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createBehaviorAnnotations() {
		String source = "http://www.humanfactor.com/vernacular/behavior";
		addAnnotation
		  (getDomainPackage_Name(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainPackage_FileName(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainPackage_Preferences(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainPackage_Unresolved(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainPackage_Index(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainPackage_Inheritable(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainElement__ResetToDefault(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainElement_Name(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainElement_Customized(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainElement_Contexts(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainElement_Entries(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainClass_SuperTypes(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainClass_Inherited(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainFeature_Type(),
		   source,
		   new String[] {
		   });
		addAnnotation
		  (getDomainEnum_Values(),
		   source,
		   new String[] {
		   });
	}

} //DesignPackageImpl
