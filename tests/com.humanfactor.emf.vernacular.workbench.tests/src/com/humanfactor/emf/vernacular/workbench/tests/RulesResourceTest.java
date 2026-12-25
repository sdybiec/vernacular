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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.impl.ExtensibleURIConverterImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.workbench.RulesDesign;
import com.humanfactor.emf.vernacular.workbench.RulesItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.RulesResource;
import com.humanfactor.emf.vernacular.workbench.rules.ConditionRule;
import com.humanfactor.emf.vernacular.workbench.rules.PatternRule;
import com.humanfactor.emf.vernacular.workbench.rules.RangeRule;
import com.humanfactor.emf.vernacular.workbench.rules.RuledClass;
import com.humanfactor.emf.vernacular.workbench.rules.RuledElement;
import com.humanfactor.emf.vernacular.workbench.rules.RulesFactory;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;
import com.humanfactor.emf.vernacular.workbench.rules.Severity;
import com.humanfactor.emf.vernacular.workbench.rules.UniqueRule;

/** An {@code .ecore}'s validation rules as objects, read and written back. */
class RulesResourceTest {

	private static final RulesPackage R = RulesPackage.eINSTANCE;
	private static final RulesFactory F = RulesFactory.eINSTANCE;

	private static final String SHOP = """
			<?xml version="1.0" encoding="UTF-8"?>
			<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
			    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shop" nsURI="http://example.org/shop/1.0" nsPrefix="shop">
			  <eClassifiers xsi:type="ecore:EClass" name="Item">
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString">
			      <eAnnotations source="http://www.humanfactor.com/vernacular/validation">
			        <details key="notBlank"
			            value="true"/>
			        <details key="pattern" value="[A-Z].*"/>
			        <details key="message" value="Fix the title."/>
			        <details key="pattern.severity" value="warning"/>
			        <details key="patern" value="x"/>
			      </eAnnotations>
			    </eStructuralFeatures>
			    <eStructuralFeatures xsi:type="ecore:EAttribute" name="price" lowerBound="0" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"/>
			  </eClassifiers>
			  <eClassifiers xsi:type="ecore:EClass" name="Book" eSuperTypes="#//Item">
			    <eAnnotations source="http://www.humanfactor.com/vernacular/validation">
			      <details key="priced" value="price"/>
			      <details key="priced.message" value="Give {0} a price."/>
			    </eAnnotations>
			    <eStructuralFeatures xsi:type="ecore:EReference" name="related" upperBound="-1" eType="#//Book"/>
			  </eClassifiers>
			</ecore:EPackage>
			""";

	@TempDir
	Path folder;
	private Path file;
	private RulesResource resource;

	@BeforeAll
	static void install() {
		RulesDesign.addTo(Behavior.create());
	}

	@BeforeEach
	void setUp() throws IOException {
		file = folder.resolve("shop.ecore");
		open(SHOP);
	}

	private void open(String text) throws IOException {
		Files.writeString(file, text);
		resource = new RulesResource(URI.createFileURI(file.toString()));
		resource.load(null);
	}

	private RuledElement at(String place) {
		return resource.find("//" + place);
	}

	private String saved() throws IOException {
		resource.save(null);
		return Files.readString(file);
	}

	/** The lines that differ, those that went first. */
	private static List<String> changes(String before, String after) {
		List<String> gone = new ArrayList<>(before.lines().toList());
		List<String> come = new ArrayList<>(after.lines().toList());
		before.lines().forEach(come::remove);
		after.lines().forEach(gone::remove);
		List<String> all = new ArrayList<>();
		gone.forEach(line -> all.add("-" + line.strip()));
		come.forEach(line -> all.add("+" + line.strip()));
		return all;
	}

	private List<String> problems() {
		return RulesDesign.check().check(resource.getRules()).stream()
				.map(problem -> name(problem.getObject()) + "| " + problem.getMessage()).toList();
	}

	private static String name(EObject object) {
		return labels(object);
	}

	private static String labels(EObject object) {
		PresentationAdapterFactory factory = new PresentationAdapterFactory(
				new ComposedAdapterFactory(List.of(new RulesItemProviderAdapterFactory())), Presentation.fromAnnotations());
		return ((IItemLabelProvider) factory.adapt(object, IItemLabelProvider.class)).getText(object);
	}

	@Test
	void readsRulesAsObjects() {
		RuledElement title = at("Item/title");
		assertEquals(List.of("not blank", "matches [A-Z].*"), title.getRules().stream().map(RulesResourceTest::labels).toList());
		assertEquals(List.of(Severity.ERROR, Severity.WARNING), title.getRules().stream().map(rule -> rule.getSeverity()).toList());
		assertEquals(List.of("Fix the title.", "Fix the title."), title.getRules().stream().map(rule -> rule.getMessage()).toList());
		assertEquals(List.of("patern = x  not a rule"), title.getOthers().stream().map(RulesResourceTest::labels).toList());
		ConditionRule priced = (ConditionRule) at("Book").getRules().get(0);
		assertEquals("priced: price", labels(priced));
		assertEquals(List.of("Item.title not blank", "Item.title matches [A-Z].*"), ((RuledClass) at("Book")).getInherited());
	}

	@Test
	void changesOnlyTheRuleThatChanged() throws IOException {
		((ConditionRule) at("Book").getRules().get(0)).setCondition("price and title");
		assertEquals(List.of("-<details key=\"priced\" value=\"price\"/>", "+<details key=\"priced\" value=\"price and title\"/>"),
				changes(SHOP, saved()));
	}

	/** EMF writes some characters as references that others write as themselves. */
	@Test
	void keepsTagsWhoseValuesAreWrittenAnotherWay() throws IOException {
		String other = "<eAnnotations source=\"http://example.org/other\">\n<details key='a' value='It&apos;s > \"b\" &#x41;&#66; é'/>\n"
				+ "<details key='line' value='one&#10;two'/></eAnnotations>\n";
		open(SHOP.replace("<eStructuralFeatures xsi:type=\"ecore:EReference\"", other + "<eStructuralFeatures xsi:type=\"ecore:EReference\""));
		((ConditionRule) at("Book").getRules().get(0)).setCondition("title");
		String text = saved();
		assertTrue(text.contains("title\"/>"), text);
		assertTrue(text.contains("<details key='line' value='one&#10;two'/>"), text);
		assertTrue(text.contains("<details key='a' value='It&apos;s > \"b\" &#x41;&#66; é'/>"), text);
	}

	@Test
	void writesNothingWhenNothingChanged() throws IOException {
		open(SHOP.replace("  <eClassifiers xsi:type=\"ecore:EClass\" name=\"Book\"", "  <!-- Books -->\n  <eClassifiers xsi:type=\"ecore:EClass\" name=\"Book\""));
		String before = Files.readString(file);
		ConditionRule priced = (ConditionRule) at("Book").getRules().get(0);
		priced.setCondition("price and title");
		priced.setCondition("price");
		assertEquals(before, saved());
	}

	@Test
	void givesARuleItsOwnMessageWhenItStopsSharingOne() throws IOException {
		at("Item/title").getRules().get(1).setMessage("Start with a capital.");
		assertEquals(List.of("-<details key=\"message\" value=\"Fix the title.\"/>",
				"+<details key=\"notBlank.message\" value=\"Fix the title.\"/>",
				"+<details key=\"pattern.message\" value=\"Start with a capital.\"/>"), changes(SHOP, saved()));
		open(Files.readString(file));
		assertEquals(List.of("Fix the title.", "Start with a capital."),
				at("Item/title").getRules().stream().map(rule -> rule.getMessage()).toList());
	}

	@Test
	void addsAndRemovesAnnotations() throws IOException {
		RangeRule range = F.createRangeRule();
		range.setMin("0");
		range.setSeverity(Severity.INFO);
		at("Item/price").getRules().add(range);
		at("Book").getRules().clear();
		String text = saved();
		assertTrue(text.contains("<details key=\"min\" value=\"0\"/>"), text);
		assertTrue(text.contains("<details key=\"severity\" value=\"info\"/>"), text);
		assertFalse(text.contains("priced"), text);
		assertEquals(2, text.split("source=", -1).length - 1, "Book's annotation is gone");
		// A range whose first bound goes keeps its message.
		range.setMax("9");
		range.setMessage("Odd price");
		saved();
		range.setMin(null);
		saved();
		RangeRule again = (RangeRule) reread().find("//Item/price").getRules().get(0);
		assertEquals("at most 9, Odd price, info", labels(again) + ", " + again.getMessage() + ", " + again.getSeverity());
		assertEquals(List.of(), at("Item/price").getOthers());
	}

	private RulesResource reread() throws IOException {
		open(Files.readString(file));
		return resource;
	}

	/** Every way of having rules on a feature reads back as it was written. */
	@Test
	void readsBackWhatItWrites() throws IOException {
		List<Consumer<RuledElement>> edits = List.of(e -> e.getRules().remove(0), e -> e.getRules().remove(1),
				e -> e.getRules().move(0, 1), e -> e.getRules().get(0).setMessage(null),
				e -> e.getRules().forEach(rule -> rule.setMessage(null)),
				e -> e.getRules().forEach(rule -> rule.setMessage("Other")),
				e -> e.getRules().get(0).setSeverity(Severity.INFO), e -> e.getRules().get(1).setSeverity(Severity.ERROR),
				e -> e.getRules().forEach(rule -> rule.setSeverity(Severity.INFO)), e -> e.getOthers().clear(),
				e -> ((PatternRule) e.getRules().get(1)).setPattern("a|\"b\"<c>&d"));
		for (int i = 0; i < edits.size(); i++) {
			for (Consumer<RuledElement> second : edits) {
				open(SHOP);
				edits.get(i).accept(at("Item/title"));
				if (at("Item/title").getRules().size() == 2) {
					try {
						second.accept(at("Item/title"));
					} catch (ClassCastException e) {
						continue; // the rules are the other way round
					}
				}
				var expected = EcoreUtil.copyAll(at("Item/title").getRules());
				var others = EcoreUtil.copyAll(at("Item/title").getOthers());
				saved();
				RuledElement again = reread().find("//Item/title");
				assertTrue(new EcoreUtil.EqualityHelper().equals(List.<EObject>copyOf(expected), List.<EObject>copyOf(again.getRules())),
						i + ": " + expected + " but " + again.getRules());
				assertTrue(new EcoreUtil.EqualityHelper().equals(List.<EObject>copyOf(others), List.<EObject>copyOf(again.getOthers())), "" + i);
			}
		}
	}

	@Test
	void keepsWhatAnotherEditorChanged() throws IOException {
		((ConditionRule) at("Book").getRules().get(0)).setCondition("price and title");
		Files.writeString(file, SHOP.replace("name=\"price\"", "name=\"cost\"").replace("Fix the title.", "Look at the title."));
		String text = saved();
		assertTrue(text.contains("name=\"cost\"") && text.contains("Look at the title.") && text.contains("price and title"), text);
		assertTrue(resource.isMerged());
		// Again, before the file has been read again.
		((ConditionRule) at("Book").getRules().get(0)).setCondition("title");
		assertTrue(saved().contains("Look at the title."));
	}

	@Test
	void savesWhatCouldNotBeWrittenBefore() throws IOException {
		boolean[] full = { true };
		ResourceSetImpl resources = new ResourceSetImpl();
		resources.setURIConverter(new ExtensibleURIConverterImpl() {
			@Override
			public OutputStream createOutputStream(URI uri, Map<?, ?> options) throws IOException {
				if (full[0]) {
					throw new IOException("No space left");
				}
				return super.createOutputStream(uri, options);
			}
		});
		resources.getResources().add(resource);
		((ConditionRule) at("Book").getRules().get(0)).setCondition("title");
		assertThrows(IOException.class, () -> resource.save(null));
		full[0] = false;
		assertTrue(saved().contains("value=\"title\""));
	}

	@Test
	void refusesToLoseRulesOfWhatIsGone() throws IOException {
		((ConditionRule) at("Book").getRules().get(0)).setCondition("price and title");
		String other = SHOP.replace("Book", "Novel");
		Files.writeString(file, other);
		IOException refused = assertThrows(IOException.class, () -> resource.save(null));
		assertEquals("shop.ecore no longer has Book, whose rules were changed here.", refused.getMessage());
		assertEquals(other, Files.readString(file), "and leaves the file as it is");
	}

	@Test
	void showsEachMistakeOnItsRule() throws IOException {
		assertEquals(1, problems().size(), problems().toString());
		assertTrue(problems().get(0).startsWith("patern = x  not a rule| Unknown validation key 'patern'."), problems().toString());
		at("Item/title").getOthers().clear();
		assertEquals(List.of(), problems());
		ConditionRule rule = F.createConditionRule();
		rule.setName("priced");
		rule.setCondition("prize");
		at("Book").getRules().add(rule);
		assertEquals(List.of("priced: prize| There is already a rule 'priced'."), problems());
		rule.setName("prized");
		assertEquals(1, problems().size());
		assertTrue(problems().get(0).contains("prize"), problems().toString());
		rule.setCondition("price");
		assertEquals(List.of("prized: price| Needs prized.message, to say what to do about it."), problems());
		UniqueRule unique = F.createUniqueRule();
		at("Book/related").getRules().add(unique);
		assertEquals(List.of("Book.related: the unique rule needs an attribute."), RulesDesign.incomplete(resource.getRules()));
	}

	/** So that a form shows it beside that field. */
	@Test
	void namesTheSettingAMistakeIsIn() {
		at("Item/title").getOthers().clear();
		ConditionRule rule = F.createConditionRule();
		rule.setName("prized");
		rule.setCondition("prize");
		at("Book").getRules().add(rule);
		assertSame(R.getConditionRule_Condition(), setting(), "a message is needed too, but this comes first");
		rule.setCondition("price");
		assertSame(R.getRule_Message(), setting());
		rule.setMessage("Price {the} book.");
		assertSame(R.getRule_Message(), setting());
		rule.setMessage("Price {0}.");
		rule.setFeature("prize");
		assertSame(R.getConditionRule_Feature(), setting());
		rule.setFeature(null);
		rule.setName("two words");
		assertSame(R.getConditionRule_Name(), setting());
		rule.setName("priced");
		assertSame(R.getConditionRule_Name(), setting(), "taken");
		rule.setName(null);
		assertSame(R.getConditionRule_Name(), setting());
		at("Book").getRules().remove(rule);

		var range = F.createRangeRule();
		at("Item/price").getRules().removeIf(range.eClass()::isInstance);
		at("Item/price").getRules().add(range);
		assertSame(R.getRangeRule_Min(), setting());
		range.setMin("1");
		range.setMax("ten");
		assertSame(R.getRangeRule_Max(), setting());
		range.setMin("one");
		range.setMax("10");
		assertSame(R.getRangeRule_Min(), setting());
	}

	/** The setting that the only mistake is in. */
	private org.eclipse.emf.ecore.EStructuralFeature setting() {
		var found = RulesDesign.check().check(resource.getRules());
		assertEquals(1, found.size(), problems().toString());
		return found.get(0).getFeature();
	}

	@Test
	void offersTheRulesAFeatureCanHave() {
		assertEquals(List.of(), RulesDesign.newKinds(at("Item/title")));
		assertEquals(List.of(R.getRangeRule()), RulesDesign.newKinds(at("Item/price")));
		assertEquals(List.of(R.getUniqueRule()), RulesDesign.newKinds(at("Book/related")));
		assertEquals(List.of(R.getConditionRule()), RulesDesign.newKinds(at("Book")));
		var domain = new VernacularEditingDomain(new ComposedAdapterFactory(List.of(new RulesItemProviderAdapterFactory())),
				new org.eclipse.emf.common.command.BasicCommandStack(), DeletionRules.fromAnnotations());
		assertEquals(List.of(R.getRangeRule()), domain.getNewChildDescriptors(at("Item/price"), null).stream()
				.map(each -> ((CommandParameter) each).getEValue().eClass()).toList());
	}

	@Test
	void completesNamesFromTheModel() {
		ValueEditors editors = RulesDesign.editors();
		EObject priced = at("Book").getRules().get(0);
		assertEquals(List.of("price"), editors.edit(priced, R.getConditionRule_Feature()).propose("p", 1).stream()
				.map(each -> each.text()).toList());
		assertTrue(editors.edit(priced, R.getConditionRule_Condition()).propose("pr", 2).stream()
				.anyMatch(each -> each.text().startsWith("price")));
	}

	@Test
	void readsEveryModelOfTheRepositoryAsItIs() throws IOException {
		for (String name : List.of("vernacular", "rules", "workbench")) {
			String bundle = name.equals("vernacular") ? "com.humanfactor.emf.vernacular.model" : "com.humanfactor.emf.vernacular.workbench";
			try (var in = org.eclipse.emf.ecore.resource.URIConverter.INSTANCE.createInputStream(
					URI.createPlatformPluginURI(bundle + "/model/" + name + ".ecore", true))) {
				String before = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
				open(before);
				RuledClass type = resource.getRules().getTypes().get(0);
				ConditionRule rule = F.createConditionRule();
				rule.setName("known");
				rule.setCondition("known");
				type.getRules().add(rule);
				List<String> changes = changes(before, saved());
				assertTrue(changes.stream().noneMatch(line -> line.startsWith("-")), name + changes);
				assertEquals(1, changes.stream().filter(line -> line.contains("<details")).count(), name + changes);
			}
		}
	}
}
