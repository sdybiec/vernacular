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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.provider.ComposedImage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.file.FileReferences;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer.Part;
import com.humanfactor.emf.vernacular.workbench.ExpressionComposer.Sample;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;

/**
 * Composes texts for a shop: Shop {name, items: Item[*]}, Item {name, kind: Kind,
 * onSale: boolean, stock computed in code, next: Item}, and Book, an Item.
 */
class ExpressionComposerTest {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private static final VernacularFactory F = VernacularFactory.eINSTANCE;

	private final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
	private final EReference items = EcoreFactory.eINSTANCE.createEReference();
	private final VernacularModel file = F.createVernacularModel();
	private Application application;
	private ExpressionComposer composer;

	@BeforeEach
	void setUp() {
		shop.setName("shop");
		shop.setNsPrefix("shop");
		shop.setNsURI("test:composed");
		EClass store = eClass("Shop");
		EClass item = eClass("Item");
		eClass("Book").getESuperTypes().add(item);
		EEnum kind = EcoreFactory.eINSTANCE.createEEnum();
		kind.setName("Kind");
		for (String name : List.of("New", "Used")) {
			EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
			literal.setName(name);
			literal.setValue(kind.getELiterals().size());
			kind.getELiterals().add(literal);
		}
		shop.getEClassifiers().add(kind);
		attribute(store, "name", EcorePackage.Literals.ESTRING);
		items.setName("items");
		items.setEType(item);
		items.setUpperBound(-1);
		items.setContainment(true);
		store.getEStructuralFeatures().add(items);
		attribute(item, "name", EcorePackage.Literals.ESTRING);
		attribute(item, "kind", kind);
		attribute(item, "onSale", EcorePackage.Literals.EBOOLEAN);
		EAttribute stock = attribute(item, "stock", EcorePackage.Literals.EINT);
		stock.setDerived(true);
		stock.setTransient(true);
		stock.setChangeable(false);
		EReference next = EcoreFactory.eINSTANCE.createEReference();
		next.setName("next");
		next.setEType(item);
		item.getEStructuralFeatures().add(next);

		ApplicationDesign.addTo(FileReferences.addTo(Behavior.create(), settings -> shop)).install(P);
		Resource resource = new ResourceImpl(URI.createURI("memory:/shop.vernacular"));
		new ResourceSetImpl().getResources().add(resource);
		file.setPackageURI(shop.getNsURI());
		resource.getContents().add(file);
		application = ApplicationDesign.open(file, shop);
	}

	@AfterEach
	void tearDown() {
		if (composer != null) {
			composer.dispose();
		}
		Behavior.uninstall(DesignPackage.eINSTANCE);
		Behavior.uninstall(P);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, EClassifier type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private ExpressionComposer language(String className, EStructuralFeature setting) {
		ClassLanguage language = F.createClassLanguage();
		language.setName(className);
		file.getLanguage().add(language);
		return composer = ExpressionComposer.of(language, setting);
	}

	private DecoratorSettings decorator(String className) {
		ClassIcons icons = F.createClassIcons();
		icons.setName(className);
		file.getIcons().add(icons);
		DecoratorSettings decorator = F.createDecoratorSettings();
		decorator.setImage("platform:/plugin/com.humanfactor.emf.vernacular.edit/icons/obj16/group.png");
		icons.getDecorators().add(decorator);
		return decorator;
	}

	private void preference(String name) {
		PreferenceSettings preference = F.createPreferenceSettings();
		preference.setName(name);
		file.getPreferences().add(preference);
	}

	private List<String> rendered(String text) {
		return composer.getSamples().stream().map(sample -> composer.render(text, sample).getString()).toList();
	}

	private Part part(Part below, String path) {
		return composer.getParts(below).stream().filter(each -> each.path().equals(path)).findFirst()
				.orElseThrow(() -> new AssertionError(composer.getParts(below).toString()));
	}

	private String inserted(String path, String text, int start, int end) {
		Proposal made = composer.insert(part(null, path), text, start, end);
		return made.text().substring(0, made.caret()) + "|" + made.text().substring(made.caret());
	}

	@Test
	void labelsAreShownForObjectsOfEachClassAndOneWithoutValues() {
		language("Item", P.getClassLanguage_Label());
		assertTrue(composer.isTemplate());
		assertTrue(composer.isStyled());
		assertEquals(List.of("Item 1", "Book 1", "Item 2", "Book 2", "Item 3", "Empty Item"),
				composer.getSamples().stream().map(Sample::name).toList());
		assertEquals(List.of("Item 1 (New)", "Book 1 (New)", "Item 2 (Used)", "Book 2 (Used)", "Item 3 (New)", " (New)"),
				rendered("{name} ({kind})"));
		List<String> places = rendered("{^.name}");
		assertEquals("Shop 1", places.get(5), "the empty one is in a shop too");
	}

	@Test
	void mistakesAreNamedAndNothingIsNoMistake() {
		language("Item", P.getClassLanguage_Tooltip());
		assertFalse(composer.isStyled());
		assertNull(composer.check(""));
		assertNull(composer.check("{name}[, {next}]"));
		assertTrue(composer.check("{nmae}").contains("nmae"), composer.check("{nmae}"));
		assertNotNull(composer.check("{name"));
		assertEquals("Item 1", composer.render("<bold>{name}</bold>", composer.getSamples().get(0)).getString());
	}

	@Test
	void whatRefersToAnObjectIsListedAndCounted() {
		language("Item", P.getClassLanguage_Label());
		Part followers = composer.getParts(null).stream().filter(each -> each.path().equals("~next")).findFirst().orElseThrow();
		assertEquals("{~next#}", composer.insert(followers, "", 0, 0).text());
		assertNotNull(composer.check("{~next.name}"), "a step before the last reaches one object");
		assertEquals("0", composer.render("{~next#}", composer.getSamples().get(5)).getString());
	}

	@Test
	void whatCodeComputesIsSaidToBeMadeUp() {
		language("Item", P.getClassLanguage_Label());
		assertEquals(List.of(), composer.getPlaceholders("{name}"));
		assertEquals(List.of("stock"), composer.getPlaceholders("{name}: {next.stock}"));
		assertEquals(List.of(), composer.getPlaceholders(" "));
	}

	@Test
	void groupLabelsNeedNoSettingsYet() {
		composer = ExpressionComposer.ofGroupLabel(application, items);
		assertEquals("Shop", composer.getClassName());
		assertEquals(List.of("Goods [all]", "Goods [all]"), rendered("Goods [all]"), "just a name");
		assertEquals("Items (6)", rendered("Items ({items#})").get(0).replace("(5)", "(6)"));
		assertEquals("Items (0)", rendered("Items ({items#})").get(1));
		assertTrue(composer.getShown(composer.getSamples().get(0)) instanceof FeatureGroup);
		assertEquals(0, file.getNavigation().size(), "nothing in the file changes");
	}

	@Test
	void conditionsSayWhichObjectsMeetThemAndDecoratorsShowOnTheirIcons() {
		DecoratorSettings decorator = decorator("Item");
		composer = ExpressionComposer.of(decorator, P.getDecoratorSettings_Condition());
		assertFalse(composer.isTemplate());
		assertNull(composer.check("onSale"));
		assertNotNull(composer.check("onSail"));
		List<Boolean> met = composer.getSamples().stream().map(each -> composer.isMet("onSale", each)).toList();
		assertEquals(List.of(false, false, true, true, false, false), met);
		composer.apply("onSale");
		assertEquals(met, composer.getSamples().stream().map(this::isDecorated).toList());
		composer.apply("not onSale");
		assertTrue(isDecorated(composer.getSamples().get(0)));
		assertFalse(isDecorated(composer.getSamples().get(2)));
		composer.apply("");
		assertFalse(isDecorated(composer.getSamples().get(0)));
		assertNull(decorator.getCondition(), "nothing in the file changes");
	}

	private boolean isDecorated(Sample sample) {
		return composer.getAdapterFactory().getImage(composer.getShown(sample)) instanceof ComposedImage;
	}

	@Test
	void valuesAreInsertedAndSurrounded() {
		preference("currency");
		language("Item", P.getClassLanguage_Label());
		assertEquals(List.of("name", "kind", "onSale", "stock", "next", "^", "~next", "$currency"),
				composer.getParts(null).stream().map(Part::path).toList());
		assertFalse(part(null, "name").hasParts());
		assertTrue(part(null, "next").hasParts());
		assertEquals("next.name", composer.getParts(part(null, "next")).get(0).path());
		assertEquals("^.items", part(part(null, "^"), "^.items").path());
		assertFalse(part(part(null, "^"), "^.items").hasParts(), "there are many");
		assertEquals("{^.items#}", composer.insert(part(part(null, "^"), "^.items"), "", 0, 0).text());
		assertEquals("a {name}| c", inserted("name", "a b c", 2, 3));
		assertEquals("{$currency}|", inserted("$currency", "", 0, 0));
		assertEquals("{name}[ ({kind})]", composer.surround(ExpressionComposer.IF_PRESENT, "{name} ({kind})", 6, 15).text());
		Proposal bold = composer.surround("bold", "", 0, 0);
		assertEquals("<bold></bold>", bold.text());
		assertEquals(6, bold.caret(), "inside, to type in");
	}

	@Test
	void conditionsAreJoined() {
		composer = ExpressionComposer.of(decorator("Item"), P.getDecoratorSettings_Condition());
		assertEquals("onSale|", inserted("onSale", "", 0, 0));
		assertEquals("kind = New|", inserted("kind", "", 0, 0));
		assertEquals("onSale and next|", inserted("next", "onSale", 6, 6));
		assertEquals("onSale or next|", inserted("next", "onSale or ", 10, 10));
		assertEquals("not onSale|", inserted("onSale", "not ", 4, 4));
		assertEquals("onSale| and next", inserted("onSale", "next", 0, 0));
	}

	@Test
	void aSettingAboutNoClassYetIsNotComposed() {
		assertNull(ExpressionComposer.of(F.createDecoratorSettings(), P.getDecoratorSettings_Condition()));
		assertNull(language("Nothing", P.getClassLanguage_Label()));
	}

	/** Closing the dialog once took the preferences from the preview beside it. */
	@Test
	void anotherPreviewKeepsItsPreferences() {
		preference("currency");
		ApplicationPreview other = new ApplicationPreview(shop);
		other.apply(application);
		language("Item", P.getClassLanguage_Label());
		composer.dispose();
		composer = null;
		assertNotNull(Preferences.getDefault().getPreference("currency"));
		other.dispose();
		assertNull(Preferences.getDefault().getPreference("currency"));
	}
}
