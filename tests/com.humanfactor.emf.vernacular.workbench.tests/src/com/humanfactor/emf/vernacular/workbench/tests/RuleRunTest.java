/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.RuleRun;
import com.humanfactor.emf.vernacular.workbench.RuleRun.Outcome;
import com.humanfactor.emf.vernacular.workbench.RulesDesign;
import com.humanfactor.emf.vernacular.workbench.RulesResource;
import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.KeyPolicy;
import com.humanfactor.emf.vernacular.workbench.rules.KeyScope;
import com.humanfactor.emf.vernacular.workbench.rules.OnDuplicate;
import com.humanfactor.emf.vernacular.workbench.rules.RangeRule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledFeature;
import com.humanfactor.emf.vernacular.workbench.rules.RulesFactory;
import com.humanfactor.emf.vernacular.workbench.rules.Severity;

/** Runs rules as they are being edited on what a preview shows. */
class RuleRunTest {

	private static final RulesFactory F = RulesFactory.eINSTANCE;

	private static final String SHOP = """
			<?xml version="1.0" encoding="UTF-8"?>
			<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
			    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shop" nsURI="http://example.org/shop/1.0" nsPrefix="shop">
			  <eClassifiers xsi:type="ecore:EClass" name="Shop">
			    <eStructuralFeatures xsi:type="ecore:EReference" name="items" upperBound="-1" eType="#//Item" containment="true">
			      <eAnnotations source="http://www.humanfactor.com/vernacular/validation">
			        <details key="uniqueBy" value="title"/>
			      </eAnnotations>
			    </eStructuralFeatures>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EClass" name="Item">
			    <eAnnotations source="http://www.humanfactor.com/vernacular/validation">
			      <details key="priced" value="price"/>
			      <details key="priced.message" value="Give {0} a price."/>
			      <details key="counted" value="sold"/>
			      <details key="counted.message" value="Sell {0}."/>
			    </eAnnotations>
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString">
			      <eAnnotations source="http://www.humanfactor.com/vernacular/validation">
			        <details key="notBlank" value="true"/>
			      </eAnnotations>
			    </eStructuralFeatures>
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="price" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"/>
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="sold" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt" changeable="false" volatile="true" transient="true" derived="true"/>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EClass" name="Book" eSuperTypes="#//Item"/>
			</ecore:EPackage>
			""";
	private static final String DOCUMENT = """
			<?xml version="1.0" encoding="UTF-8"?>
			<shop:Shop xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
			    xmlns:shop="http://example.org/shop/1.0">
			  <items title="Pen" price="2"/>
			  <items title="Pen"/>
			  <items xsi:type="shop:Book" price="9"/>
			</shop:Shop>
			""";

	@TempDir
	Path folder;
	private RulesResource resource;
	private ApplicationPreview preview;

	@BeforeAll
	static void install() {
		RulesDesign.addTo(Behavior.create());
	}

	@BeforeEach
	void setUp() throws IOException {
		Path file = folder.resolve("shop.ecore");
		Files.writeString(file, SHOP);
		resource = new RulesResource(URI.createFileURI(file.toString()));
		resource.load(null);
		// As in the workbench, where the preview reads the file by itself.
		EPackage model = resource.readModel();
		preview = new ApplicationPreview(model);
		Path document = folder.resolve("my.shop");
		Files.writeString(document, DOCUMENT);
		preview.showDocument(URI.createFileURI(document.toString()));
	}

	@AfterEach
	void tearDown() {
		preview.dispose();
	}

	private List<Outcome> run() {
		return RuleRun.run(resource.getRules(), preview);
	}

	private Outcome outcome(String name) {
		return run().stream().filter(each -> each.name().equals(name)).findFirst().orElseThrow(() -> new AssertionError(run()));
	}

	private EObject item(int index) {
		return preview.getRoot().eContents().get(index);
	}

	private static List<EObject> objects(Outcome outcome) {
		return outcome.problems().stream().map(RuleDiagnostic::getObject).toList();
	}

	private ConditionRule priced() {
		return (ConditionRule) resource.find("//Item").getRules().get(0);
	}

	@Test
	void saysWhatEachRuleFinds() {
		assertTrue(preview.shows(resource.getRules().getDescribed()));
		assertEquals(List.of("Shop.items unique by title", "Item.priced: price", "Item.counted: sold",
				"Item.title not blank"), run().stream().map(Outcome::name).toList());
		Outcome priced = outcome("Item.priced: price");
		assertSame(priced(), priced.rule());
		assertNull(priced.notRun());
		assertEquals(List.of(item(1)), objects(priced));
		assertEquals("Give Item Pen a price.", priced.problems().get(0).getMessage().replace("'", ""));
		assertEquals(List.of(item(2)), objects(outcome("Item.title not blank")), "a subclass has the rule too");
		assertEquals(1, outcome("Shop.items unique by title").objects());
	}

	@Test
	void runsRulesAsTheyAreNow() {
		priced().setCondition("not price");
		priced().setSeverity(Severity.WARNING);
		RangeRule range = F.createRangeRule();
		range.setMax("5");
		resource.find("//Item/price").getRules().add(range);
		Outcome priced = outcome("Item.priced: not price");
		assertEquals(List.of(item(0), item(2)), objects(priced));
		assertEquals(Diagnostic.WARNING, priced.problems().get(0).getSeverity());
		assertEquals(List.of(item(2)), objects(outcome("Item.price at most 5")));
		assertFalse(preview.getDescribed().getEClassifier("Item").getEAnnotations().get(0).getDetails().containsValue("not price"));
	}

	@Test
	void saysWhyARuleDoesntRun() {
		assertEquals("Code computes Item's sold, which it reads.", outcome("Item.counted: sold").notRun());
		priced().setCondition("prize");
		String mistake = outcome("Item.priced: prize").notRun();
		assertTrue(mistake.contains("prize") && !mistake.startsWith("Item"), mistake);
		resource.find("//Item/price").getRules().add(F.createRangeRule());
		assertEquals("The range rule needs a least or a greatest value.", outcome("Item.price from ... to ...").notRun());
		resource.find("//Item/title").getRules().add(F.createNotBlankRule());
		assertEquals(java.util.Arrays.asList(null, "There is already such a rule."), run().stream()
				.filter(each -> each.name().equals("Item.title not blank")).map(Outcome::notRun).toList());
	}

	/** As the preview's own checks would once the file is saved. */
	@Test
	void findsObjectsWithTheSameKey() {
		RuledFeature items = (RuledFeature) resource.find("//Shop/items");
		items.setKeyPolicy(RulesFactory.eINSTANCE.createKeyPolicy());
		KeyPolicy key = items.getKeyPolicy();
		assertEquals("The key policy needs an attribute.", outcome("Shop.items keyed by ...").notRun());
		key.setKey("title");
		Outcome found = outcome("Shop.items keyed by title");
		assertSame(key, found.rule());
		assertNull(found.notRun());
		assertEquals(List.of(preview.getRoot()), objects(found), "though the unique rule finds them too");
		assertTrue(found.problems().get(0).getMessage().contains("'Pen' is used 2 times"), found.problems().toString());
		assertEquals(Diagnostic.WARNING, found.problems().get(0).getSeverity());
		key.setOnDuplicate(OnDuplicate.CONFLICT);
		key.setScope(KeyScope.DOCUMENT);
		found = outcome("Shop.items keyed by title in the whole document");
		assertEquals(Diagnostic.ERROR, found.problems().get(0).getSeverity());
		assertEquals(1, outcome("Shop.items unique by title").objects(), "still");
		key.setScope(KeyScope.OWNER);
		key.setKey("title price");
		assertTrue(outcome("Shop.items keyed by title and price").problems().isEmpty());
		key.setKey("sold");
		assertEquals("Code computes Item's sold, which it reads.", outcome("Shop.items keyed by sold").notRun());
		key.setKey("titel");
		assertEquals("Item has no attribute \"titel\".", outcome("Shop.items keyed by titel").notRun());
		key.setKey(null);
		key.setEKeys("title");
		assertEquals(1, outcome("Shop.items keyed by title").objects(), "from its eKeys");
		key.setOnDuplicate(OnDuplicate.ALLOW);
		assertEquals("It allows several with the same key.", outcome("Shop.items keyed by title").notRun());
	}

	@Test
	void runsOnMadeUpObjects() {
		preview.showSample(preview.getRootClasses().get(0));
		assertTrue(outcome("Item.title not blank").problems().isEmpty());
		priced().setCondition("not price and price");
		assertEquals(preview.getRoot().eContents().size(), outcome("Item.priced: not price and price").objects());
	}

	@Test
	void saysWhatThePreviewedModelDoesntHave() {
		preview.dispose();
		EPackage other = org.eclipse.emf.ecore.util.EcoreUtil.copy(resource.getRules().getDescribed());
		other.getEClassifiers().remove(other.getEClassifier("Book"));
		((org.eclipse.emf.ecore.EClass) other.getEClassifier("Item")).getEStructuralFeatures().remove(0);
		preview = new ApplicationPreview(other);
		assertEquals("The previewed model has no Item.title.", outcome("Item.title not blank").notRun());
		other = org.eclipse.emf.ecore.util.EcoreUtil.copy(other);
		other.setNsURI("http://example.org/other");
		assertFalse(preview.shows(other));
	}
}
