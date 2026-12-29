/*******************************************************************************
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package com.humanfactor.emf.vernacular.examples.athenaeum.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.Library;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.ReadingList;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Writer;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Branch;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationFactory;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Copy;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.Loan;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.Borrower;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;

/** Athenaeum's model, and the script that makes its data. The script needs Python 3, as the build does. */
class AthenaeumDataTest {
	private static final Path DATA = Path
			.of("../../examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/data").toAbsolutePath().normalize();

	@TempDir
	Path folder;

	/** Runs the script, and returns the file it wrote. */
	private Path run(String name, String... options) throws IOException, InterruptedException {
		Path file = folder.resolve(name);
		List<String> command = new ArrayList<>(List.of(
				System.getProperty("os.name").startsWith("Windows") ? "python" : "python3", "-I",
				DATA.resolve("athenaeum.py").toString()));
		command.addAll(List.of(options));
		command.add(file.toString());
		Path log = folder.resolve("log.txt");
		Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
		assertTrue(process.waitFor(2, TimeUnit.MINUTES), "the script takes too long");
		assertEquals(0, process.exitValue(), () -> read(log));
		return file;
	}

	private static String read(Path file) {
		try {
			return Files.readString(file);
		} catch (IOException e) {
			return e.toString();
		}
	}

	private static Library load(Path file) {
		ResourceSet resourceSet = new ResourceSetImpl();
		resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put("*", new XMIResourceFactoryImpl());
		resourceSet.getPackageRegistry().put(AthenaeumPackage.eNS_URI, AthenaeumPackage.eINSTANCE);
		Resource resource = resourceSet.getResource(URI.createFileURI(file.toString()), true);
		assertEquals(List.of(), resource.getErrors());
		assertEquals(Map.of(), EcoreUtil.UnresolvedProxyCrossReferencer.find(resource));
		return (Library) resource.getContents().get(0);
	}

	private static int count(EObject root) {
		int count = 1;
		for (TreeIterator<EObject> all = root.eAllContents(); all.hasNext(); all.next()) {
			count++;
		}
		return count;
	}

	private static List<RuleDiagnostic> problems(Library library) {
		VernacularValidator validator = new VernacularValidator(ModelRules.registry(AthenaeumPackage.eINSTANCE,
				CatalogPackage.eINSTANCE, PeoplePackage.eINSTANCE, CirculationPackage.eINSTANCE));
		Diagnostic diagnostic = validator.validateTree(library);
		List<RuleDiagnostic> problems = new ArrayList<>(RuleDiagnostic.collect(diagnostic));
		if (problems.isEmpty()) {
			assertEquals(Diagnostic.OK, diagnostic.getSeverity(), diagnostic::toString);
		}
		problems.addAll(validator.checkModel(library));
		return problems;
	}

	/** Nobody lends a copy that is out, and only one loan of a copy can be. */
	private static void assertLoansMakeSense(Library library) {
		for (Branch branch : library.getBranches()) {
			for (Copy copy : branch.getCopies()) {
				List<Loan> loans = copy.getLoans().stream().sorted(Comparator.comparing(Loan::getBorrowed)).toList();
				for (int i = 1; i < loans.size(); i++) {
					LocalDate returned = loans.get(i - 1).getReturned();
					assertTrue(returned != null && !returned.isAfter(loans.get(i).getBorrowed()), copy::getBarcode);
				}
				assertEquals(!loans.isEmpty() && loans.getLast().getReturned() == null, copy.isOnLoan());
			}
		}
	}

	@Test
	void theSmallLibraryIsWhatTheScriptWrites() throws Exception {
		Path made = run("small.athenaeum", "--books", "300", "--writers", "96", "--borrowers", "40", "--recordings", "20",
				"--employees", "12", "--branches", "3", "--copies", "90", "--loans", "60", "--lists", "5");
		assertEquals(-1, Files.mismatch(DATA.resolve("small.athenaeum"), made),
				"small.athenaeum is out of date: make it again with these options");
	}

	@Test
	void theSmallLibraryIsValidAndSavedAsItWas() throws IOException {
		Library library = load(DATA.resolve("small.athenaeum"));
		assertEquals(List.of(), problems(library));
		assertLoansMakeSense(library);
		assertSavedAsItWas(DATA.resolve("small.athenaeum"), library);
	}

	private static void assertSavedAsItWas(Path file, Library library) throws IOException {
		ByteArrayOutputStream saved = new ByteArrayOutputStream();
		library.eResource().save(saved, Map.of("ENCODING", "UTF-8"));
		assertEquals(Files.readString(file), saved.toString(StandardCharsets.UTF_8));
	}

	@Test
	void derivedValuesAndRulesGoAcrossPackages() {
		Library library = load(DATA.resolve("small.athenaeum"));
		Writer various = library.getWriters().get(0);
		assertEquals("Various", various.getLastName());
		assertNull(various.getFirstName());
		assertEquals(various.getWorks().size(), various.getWorkCount());

		ReadingList list = library.getReadingLists().get(0);
		assertEquals(list.getItems().size(), list.getBooks().size() + list.getRecordings().size());
		assertEquals(CatalogPackage.Literals.READING_LIST__RECORDINGS, list.getItems().getEStructuralFeature(0));
		assertEquals(CatalogPackage.Literals.READING_LIST__BOOKS, list.getItems().getEStructuralFeature(1), "one order for both");

		Branch branch = library.getBranches().get(0);
		Copy copy = branch.getCopies().stream().filter(each -> !each.isOnLoan()).findFirst().orElseThrow();
		Borrower borrower = library.getBorrowers().get(0);
		Loan loan = CirculationFactory.eINSTANCE.createLoan();
		loan.setCopy(copy);
		loan.setBorrower(borrower);
		loan.setBorrowed(LocalDate.now().minusDays(30));
		loan.setDue(LocalDate.now());
		branch.getLoans().add(loan);
		assertTrue(copy.isOnLoan());
		assertFalse(loan.isOverdue(), "due today");
		loan.setDue(LocalDate.now().minusDays(1));
		assertTrue(loan.isOverdue());

		copy.getWork().setReferenceOnly(true);
		borrower.setBlocked(true);
		Set<String> rules = problems(library).stream().map(RuleDiagnostic::getRuleId).collect(Collectors.toSet());
		assertEquals(Set.of("circulation.Loan.mayBeLent", "circulation.Loan.borrowerMayBorrow"), rules);
		copy.getWork().setReferenceOnly(false);
		loan.setReturned(LocalDate.now());
		assertFalse(loan.isOverdue());
		assertFalse(copy.isOnLoan());

		library.getBorrowers().get(1).setCardNumber(borrower.getCardNumber());
		assertEquals(Set.of("athenaeum.Library.borrowers.key"),
				problems(library).stream().map(RuleDiagnostic::getRuleId).collect(Collectors.toSet()));
	}

	@Test
	void theFullLibraryIsAsLargeAndUnevenAsTheRealCatalog() throws Exception {
		Path made = run("full.athenaeum");
		assertEquals(-1, Files.mismatch(made, run("again.athenaeum")), "the same seed gives the same file");
		assertNotEquals(-1, Files.mismatch(made, run("other.athenaeum", "--seed", "2")));

		Library library = load(made);
		assertEquals(22565, library.getBooks().size());
		assertEquals(7204, library.getWriters().size());
		assertEquals(522, library.getBorrowers().size());
		assertEquals(33900, count(library));
		assertLoansMakeSense(library);

		long underT = library.getBooks().stream().filter(book -> book.getTitle().startsWith("T")).count();
		assertTrue(underT > 22565 / 3, () -> underT + " titles begin with T");
		Set<String> titles = new HashSet<>();
		long repeated = library.getBooks().stream().filter(book -> !titles.add(book.getTitle())).count();
		assertTrue(repeated > 500, () -> repeated + " titles repeat an earlier one");
		List<Integer> counts = library.getWriters().stream().map(Writer::getWorkCount).sorted(Comparator.reverseOrder()).toList();
		assertTrue(counts.get(0) > 1600 && counts.get(1) > 200, () -> counts.subList(0, 5).toString());
		assertEquals(1, counts.get(counts.size() / 2), "most writers have one book");
	}

	@Test
	void aCopyOfTheCatalogIsConverted() throws Exception {
		Path source = folder.resolve("gutenberg.library");
		Files.writeString(source, """
				<?xml version="1.0" encoding="UTF-8"?>
				<library:Library xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:library="http://www.humanfactor.com/Library/2.4.0" name="Books">
				  <writers firstName="Jane" lastName="Austen" books="//@books.0 //@books.1" birthYear="1775" deathYear="1817"/>
				  <writers firstName="" lastName="Homer" books="//@books.2" birthYear="-1" deathYear="-1"/>
				  <books title="&quot;Emma&quot; &amp; &lt;Others&gt;" pages="474" category="Biography" author="//@writers.0"/>
				  <books title="Pride and Prejudice&#xD;&#xA;A Novel" author="//@writers.0"/>
				  <books title="L'IliÃ¢de" author="//@writers.1"/>
				  <patrons lastName="Closet" firstName="Joaquin" profession="Wardrobe Assistant" memberId="518"/>
				</library:Library>
				""");
		Path converted = run("converted.athenaeum", "--from", source.toString(), "--copies", "5", "--loans", "3");
		Library library = load(converted);
		assertSavedAsItWas(converted, library);
		assertEquals(List.of("\"Emma\" & <Others>", "Pride and Prejudice A Novel", "L'Iliâde"),
				library.getBooks().stream().map(Book::getTitle).toList());
		Book emma = library.getBooks().get(0);
		assertEquals("Austen", emma.getWriter().getLastName());
		assertEquals(474, emma.getPages());
		assertEquals(1817, emma.getWriter().getDied());
		Writer homer = library.getWriters().get(1);
		assertNull(homer.getFirstName());
		assertFalse(homer.isSetBorn(), "nobody knows");
		assertFalse(library.getBooks().get(1).isSetPages());
		assertEquals("Wardrobe Assistant", library.getBorrowers().get(0).getProfession());
		assertEquals(List.of(), problems(library));
	}
}
