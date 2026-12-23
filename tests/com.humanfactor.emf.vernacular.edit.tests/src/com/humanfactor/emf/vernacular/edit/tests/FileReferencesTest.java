/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.behavior.AssignCommand;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;
import com.humanfactor.emf.vernacular.edit.file.FileReferences;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.FeatureLanguage;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.WizardPage;

/** The classes and features a model file's names stand for: read, picked, and set by writing the name. */
class FileReferencesTest {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private static final String ECORE = """
			<?xml version="1.0" encoding="UTF-8"?>
			<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
			    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shop" nsURI="http://example.org/shop-refs" nsPrefix="shop">
			  <eClassifiers xsi:type="ecore:EClass" name="Shop">
			    <eStructuralFeatures xsi:type="ecore:EReference" name="items" upperBound="-1" eType="#//Item" containment="true"/>
			    <eStructuralFeatures xsi:type="ecore:EReference" name="makers" upperBound="-1" eType="#//Maker" containment="true"/>
			    <eStructuralFeatures xsi:type="ecore:EReference" name="featured" eType="#//Item"/>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EClass" name="Item">
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="tags" upperBound="-1" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
			    <eStructuralFeatures xsi:type="ecore:EReference" name="maker" eType="#//Maker"/>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EClass" name="Toy" eSuperTypes="#//Item">
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="age" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"/>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EClass" name="Maker">
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="country" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EEnum" name="Size">
			    <eLiterals name="small"/>
			    <eLiterals name="large" value="1"/>
			  </eClassifiers>
			</ecore:EPackage>
			""";
	private static final String FILE = """
			<?xml version="1.0" encoding="UTF-8"?>
			<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
			    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0" packageURI="http://example.org/shop-refs">
			  <language name="Item"><features name="name" displayName="Title"/></language>
			  <language name="Itme"/>
			  <enums name="Size"><literals name="small" displayName="S"/></enums>
			  <navigation name="Shop"><tabs title="All"><references>items</references><references>makres</references></tabs></navigation>
			  <forms name="Item"><wizard title="New"><features>name</features></wizard><form title="Item"><features>name</features></form></forms>
			  <tables name="Shop">
			    <columns xsi:type="vernacular:FeatureColumn" feature="featured"/>
			    <columns xsi:type="vernacular:FeatureColumn" feature="featured.name"/>
			    <treeColumns xsi:type="vernacular:FeatureColumn" feature="country"/>
			  </tables>
			  <diagrams name="Shop"><diagrams name="Map">
			    <nodes path="items" type="Toy"/>
			    <nodes path="makers"/>
			    <edges source="Item" reference="maker"/>
			  </diagrams></diagrams>
			</vernacular:VernacularModel>
			""";

	private EPackage shop;
	private VernacularModel file;
	private Behavior behavior;
	private BasicCommandStack stack;
	private VernacularEditingDomain domain;
	private PresentationAdapterFactory factory;

	@BeforeEach
	void setUp() throws Exception {
		shop = (EPackage) load(VernacularFiles.newResourceSet().createResource(URI.createURI("memory:/shop.vernacular")), ECORE);
		behavior = FileReferences.addTo(Behavior.create(), setting -> shop);
		assertEquals(List.of(), behavior.install(P), "the metamodel declares the delegate for each reference");
		factory = new PresentationAdapterFactory(new ReflectiveItemProviderAdapterFactory(),
				Presentation.empty());
		stack = new BasicCommandStack();
		domain = new VernacularEditingDomain(factory, stack, VernacularFiles.newResourceSet(), DeletionRules.clearAll());
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/shop.vernacular"));
		file = (VernacularModel) load(resource, FILE);
	}

	@AfterEach
	void tearDown() {
		Behavior.uninstall(P);
		factory.dispose();
	}

	private static EObject load(Resource resource, String text) throws Exception {
		resource.load(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), Map.of());
		return resource.getContents().get(0);
	}

	private EClass eClass(String name) {
		return (EClass) shop.getEClassifier(name);
	}

	private List<String> offered(EObject setting, EStructuralFeature reference) {
		List<String> names = new ArrayList<>();
		for (Object each : behavior.getChoices(setting, reference, List.of())) {
			names.add(each == null ? null : ((ENamedElement) each).getName());
		}
		return names;
	}

	private void set(EObject owner, EStructuralFeature feature, Object value) {
		Command command = AssignCommand.create(domain, owner, feature, value);
		assertInstanceOf(AssignCommand.class, command);
		assertTrue(command.canExecute());
		stack.execute(command);
	}

	@Test
	void namesStandForTheModelsElements() {
		ClassLanguage item = file.getLanguage().get(0);
		assertSame(eClass("Item"), item.getTarget());
		assertSame(eClass("Item").getEStructuralFeature("name"), item.getFeatures().get(0).getTarget());
		assertNull(file.getLanguage().get(1).getTarget(), "there is no Itme");
		assertSame(shop.getEClassifier("Size"), file.getEnums().get(0).getTarget());
		assertEquals("small", file.getEnums().get(0).getLiterals().get(0).getTarget().getName());
		assertEquals(List.of(eClass("Shop").getEStructuralFeature("items")),
				file.getNavigation().get(0).getTabs().get(0).getTargets(), "makres is left out");
		ClassTables tables = file.getTables().get(0);
		assertEquals("featured", ((FeatureColumn) tables.getColumns().get(0)).getTarget().getName());
		assertNull(((FeatureColumn) tables.getColumns().get(1)).getTarget(), "a path stands for no one feature");
		assertSame(eClass("Maker").getEStructuralFeature("country"),
				((FeatureColumn) tables.getTreeColumns().get(0)).getTarget(), "a feature of something below the class");
		NodeSettings node = file.getDiagrams().get(0).getDiagrams().get(0).getNodes().get(0);
		assertSame(eClass("Toy"), node.getTypeTarget());
		EdgeSettings edge = file.getDiagrams().get(0).getDiagrams().get(0).getEdges().get(0);
		assertSame(eClass("Item"), edge.getSourceTarget());
		assertEquals("maker", edge.getReferenceTarget().getName());
	}

	@Test
	void offersOnlyWhatFits() {
		ClassLanguage item = file.getLanguage().get(0);
		assertEquals(List.of("Shop", "Item", "Toy", "Maker"), offered(item, P.getClassEntry_Target()),
				"its own class, and those without an entry");
		assertEquals(List.of("Shop", "Toy", "Maker"), offered(file.getLanguage().get(1), P.getClassEntry_Target()),
				"Item has an entry");
		FeatureLanguage second = VernacularFactory.eINSTANCE.createFeatureLanguage();
		item.getFeatures().add(second);
		assertEquals(List.of("tags", "maker"), offered(second, P.getFeatureEntry_Target()));
		NavigatorTab tab = file.getNavigation().get(0).getTabs().get(0);
		assertEquals(List.of("items", "makers"), offered(tab, P.getNavigatorTab_Targets()));
		ClassForms forms = file.getForms().get(0);
		assertEquals(List.of("name", "maker"), offered(forms.getWizard().get(0), P.getWizardPage_Targets()),
				"a wizard can't fill in many values");
		assertEquals(List.of("name", "tags", "maker"), offered(forms.getForm().get(0), P.getWizardPage_Targets()));
		NodeSettings node = file.getDiagrams().get(0).getDiagrams().get(0).getNodes().get(0);
		assertEquals(Arrays.asList(null, "Item", "Toy"), offered(node, P.getNodeSettings_TypeTarget()),
				"what the path reaches, or no limit");
		EdgeSettings edge = file.getDiagrams().get(0).getDiagrams().get(0).getEdges().get(0);
		assertEquals(List.of("maker"), offered(edge, P.getEdgeSettings_ReferenceTarget()));
	}

	@Test
	void offersWhatFitsWhereANewSettingWillBe() {
		FeatureLanguage created = VernacularFactory.eINSTANCE.createFeatureLanguage();
		assertEquals(List.of(), offered(created, P.getFeatureEntry_Target()), "nowhere yet");
		behavior.initialize(created, file.getLanguage().get(0));
		assertSame(file.getLanguage().get(0), Behavior.parentOf(created));
		assertEquals(List.of("tags", "maker"), offered(created, P.getFeatureEntry_Target()));
		created.setTarget(eClass("Item").getEStructuralFeature("tags"));
		assertEquals("tags", created.getName(), "set as a new object's wizard does, without a command");
		assertSame(eClass("Item").getEStructuralFeature("tags"), created.getTarget());
	}

	@Test
	void settingAReferenceWritesTheNameAndUndoPutsBackAMisspeltOne() {
		ClassLanguage wrong = file.getLanguage().get(1);
		set(wrong, P.getClassEntry_Target(), eClass("Toy"));
		assertEquals("Toy", wrong.getName());
		assertSame(eClass("Toy"), wrong.getTarget());
		stack.undo();
		assertEquals("Itme", wrong.getName());
		stack.redo();
		assertEquals("Toy", wrong.getName());
		assertFalse(SetCommand.create(domain, wrong, P.getClassEntry_Target(), shop.getEClassifier("Size")).canExecute(),
				"an enumeration is no class");
	}

	@Test
	void settingAListKeepsNamesThatArentFound() {
		NavigatorTab tab = file.getNavigation().get(0).getTabs().get(0);
		set(tab, P.getNavigatorTab_Targets(), List.of(eClass("Shop").getEStructuralFeature("makers"),
				eClass("Shop").getEStructuralFeature("items")));
		assertEquals(List.of("makers", "items", "makres"), tab.getReferences());
		stack.undo();
		assertEquals(List.of("items", "makres"), tab.getReferences());

		WizardPage page = file.getForms().get(0).getForm().get(0);
		page.eSet(P.getWizardPage_Targets(), List.of(eClass("Item").getEStructuralFeature("tags")));
		assertEquals(List.of("tags"), page.getFeatures(), "EMF's generated eSet does the same");
		page.eUnset(P.getWizardPage_Targets());
		assertEquals(List.of(), page.getFeatures());
	}

	@Test
	void changesToANameNotifyItsReference() {
		ClassLanguage item = file.getLanguage().get(0);
		FeatureLanguage name = item.getFeatures().get(0);
		List<Object> changed = new ArrayList<>();
		name.eAdapters().add(new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				changed.add(notification.getFeature());
			}
		});
		DerivedFeatures.empty().including(behavior).attach(file.eResource());
		item.setName("Maker");
		assertTrue(changed.contains(P.getFeatureEntry_Target()), changed.toString());
		assertNull(name.getTarget(), "a maker has no name");
	}

	@Test
	void referencesAreNeverSavedOrCopied() throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		file.eResource().save(out, Map.of());
		assertFalse(out.toString(StandardCharsets.UTF_8).contains("arget"), out.toString(StandardCharsets.UTF_8));
		assertTrue(EcoreUtil.equals(file, EcoreUtil.copy(file)));
	}

	@Test
	void aFileIsCheckedWithoutTheBehavior() {
		Behavior.uninstall(P);
		assertEquals(2, VernacularFiles.problems(shop, List.of(file)).size(), "Itme and makres");
	}

	@Test
	void aFormFieldForAReferenceIsRequiredAsItsNameIs() {
		ClassLanguage item = file.getLanguage().get(0);
		Initialization pages = Initialization.empty().form(P.getClassLanguage(), "Class: target");
		ObjectForm form = ObjectForm.of(item, domain, pages, factory);
		Field field = form.getField(P.getClassEntry_Target());
		assertTrue(field.isRequired());
		assertTrue(field.isEditable());
		assertEquals(List.of(eClass("Shop"), eClass("Item"), eClass("Toy"), eClass("Maker")), field.getChoices());
		field.setValue(eClass("Shop"));
		assertEquals("Shop", item.getName());
		assertNull(field.getError());
		item.setName("Itmes");
		assertTrue(field.isMissing(), "no class to show");
		form.dispose();

		NavigatorTab tab = file.getNavigation().get(0).getTabs().get(0);
		ObjectForm tabs = ObjectForm.of(tab, domain, Initialization.empty().form(P.getNavigatorTab(), "Tab: targets"),
				factory);
		Field targets = tabs.getField(P.getNavigatorTab_Targets());
		targets.setValues(List.of(eClass("Shop").getEStructuralFeature("makers")));
		assertNull(targets.getError());
		assertEquals(List.of("makers", "makres"), tab.getReferences());
		tabs.dispose();

		NodeSettings node = file.getDiagrams().get(0).getDiagrams().get(0).getNodes().get(0);
		node.setType("Toyy");
		ObjectForm nodes = ObjectForm.of(node, domain,
				Initialization.empty().form(P.getNodeSettings(), "Node: typeTarget"), factory);
		nodes.getField(P.getNodeSettings_TypeTarget()).setValue(null);
		assertNull(node.getType(), "a type that isn't found can be cleared");
		nodes.dispose();
	}

	@Test
	void aDerivedValueWithoutAFunctionToSetItIsOnlyShown() {
		Behavior.create().derived(P.getClassEntry_Target(), entry -> null, "name").install(P);
		ClassLanguage item = file.getLanguage().get(0);
		assertFalse(Behavior.canAssign(item, P.getClassEntry_Target()));
		assertThrows(UnsupportedOperationException.class, () -> item.setTarget(eClass("Shop")));
		assertThrows(IllegalArgumentException.class, () -> Behavior.create().derived(P.getClassEntry_Name(),
				entry -> null, null, (entry, value) -> { }), "a stored value isn't derived");
	}
}
