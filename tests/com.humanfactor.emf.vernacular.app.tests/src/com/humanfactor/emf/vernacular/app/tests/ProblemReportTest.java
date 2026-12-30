/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.MultiStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.emf.common.command.AbstractCommand;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.report.DocumentActivity;
import com.humanfactor.emf.vernacular.app.report.PrivateValues;
import com.humanfactor.emf.vernacular.report.Problem;
import com.humanfactor.emf.vernacular.report.ProblemLog;
import com.humanfactor.emf.vernacular.report.ProblemReport;
import com.humanfactor.emf.vernacular.report.RecentActions;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class ProblemReportTest {

	private static final String SECRET = "Zebediah Quux";
	private static final ZonedDateTime NOON = ZonedDateTime.of(2026, 12, 30, 12, 0, 0, 0, ZoneOffset.UTC);

	private final LibraryModel m = LibraryModel.INSTANCE;

	/** Moves on a second each time it is asked. */
	private static final class Ticking extends Clock {
		private Instant now = NOON.toInstant();

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			now = now.plusSeconds(1);
			return now;
		}
	}

	private static IStatus error(String message, Throwable exception) {
		return new Status(IStatus.ERROR, "org.example", message, exception);
	}

	private static Exception failure(String message) {
		return new IllegalStateException(message);
	}

	private static Exception elsewhere(String message) {
		return new IllegalStateException(message);
	}

	@Test
	void theSameErrorHasOneFingerprintWhateverItSays() {
		String first = Problem.fingerprint(error("Saving", failure("one")));
		assertTrue(first.matches("[0-9a-f]{8}"), first);
		assertEquals(first, Problem.fingerprint(error("Opening", failure("two"))), "only messages and lines differ");
		assertNotEquals(first, Problem.fingerprint(error("Saving", elsewhere("one"))), "from another method");
		assertEquals(first, Problem.fingerprint(error("Wrapped", new RuntimeException(failure("three")))));
		assertEquals(first, Problem.fingerprint(error("In a status", new CoreException(error("Inner", failure("four"))))));
		assertEquals(first, Problem.fingerprint(new MultiStatus("org.example", 0,
				new IStatus[] { error("Child", failure("five")) }, "Several", null)));
	}

	@Test
	void anErrorWithoutAnExceptionGoesByItsMessageWithoutNames() {
		assertEquals(Problem.fingerprint(error("Can't read 'a.txt', line 5", null)),
				Problem.fingerprint(error("Can't read 'b.txt', line 17", null)));
		assertNotEquals(Problem.fingerprint(error("Can't read it", null)), Problem.fingerprint(error("Can't write it", null)));
	}

	private EObject library(String writer, String title, int pages) {
		EObject library = m.newLibrary("Main");
		EObject person = EcoreUtil.create(m.writer);
		person.eSet(m.writerName, writer);
		EObject book = EcoreUtil.create(m.book);
		book.eSet(m.bookTitle, title);
		book.eSet(m.bookPages, pages);
		add(library, m.libraryWriters, person);
		add(library, m.libraryBooks, book);
		return library;
	}

	@SuppressWarnings("unchecked")
	private static void add(EObject owner, EReference reference, EObject value) {
		((List<EObject>) owner.eGet(reference)).add(value);
	}

	@Test
	void privateValuesAreMaskedAsWholeWords() {
		Presentation presentation = Presentation.empty().markPrivate(m.writerName, true);
		PrivateValues values = PrivateValues.of(List.of(library("Ann Lee", "Emma", 212)), presentation);
		assertEquals("No [Writer.name], but Ann Leeson, Joann Lee and Ann", values.mask("No Ann Lee, but Ann Leeson, Joann Lee and Ann"));
		assertEquals("'[Writer.name]'\n[Writer.name].", values.mask("'Ann Lee'\nAnn Lee."));
		assertEquals("Emma has 212", values.mask("Emma has 212"), "neither is private");
		assertTrue(PrivateValues.of(List.of(library("Ann", "Emma", 1)), Presentation.empty()).isEmpty());
	}

	@Test
	void theLongestPrivateValueIsMasked() {
		EObject library = library("Ann", "Emma", 1);
		EObject other = EcoreUtil.create(m.writer);
		other.eSet(m.writerName, "Ann Lee");
		add(library, m.libraryWriters, other);
		Presentation presentation = Presentation.empty().markPrivate(m.writerName, true);
		assertEquals("[Writer.name] met [Writer.name]", PrivateValues.of(List.of(library), presentation).mask("Ann Lee met Ann"));
	}

	@Test
	void whatAPrivateReferenceHoldsIsPrivate() {
		Presentation presentation = Presentation.empty().markPrivate(m.libraryBooks, true);
		assertEquals("Ann wrote [Book.title], [Book.pages] pages",
				PrivateValues.of(List.of(library("Ann", "Emma", 1212)), presentation).mask("Ann wrote Emma, 1212 pages"));
		assertEquals("Line 212", PrivateValues.of(List.of(library("Ann", "Emma", 212)), presentation).mask("Line 212"),
				"short numbers are in too much");
	}

	@Test
	void stackTracesKeepTheirCode() {
		Presentation presentation = Presentation.empty().markPrivate(m.writerName, true);
		PrivateValues values = PrivateValues.of(List.of(library("Main", "Emma", 1)), presentation);
		String trace = "\tat org.example.Main.run(Main.java:5)";
		assertEquals("No [Writer.name]\n" + trace + "\nNo [Writer.name]", values.mask("No Main\n" + trace + "\nNo Main"));
		ProblemLog log = new ProblemLog();
		String fingerprint = log.add(error("No Main", failure("one"))).fingerprint();
		log.mask(values::mask);
		assertEquals(fingerprint, log.getProblems().get(0).fingerprint());
		assertTrue(log.getProblems().get(0).details().startsWith("No [Writer.name]"));
	}

	@Test
	void maskingALongLogInABigModelIsQuick() {
		EObject library = m.newLibrary("Main");
		for (int i = 0; i < 50_000; i++) {
			EObject writer = EcoreUtil.create(m.writer);
			writer.eSet(m.writerName, "Ann Number" + i);
			add(library, m.libraryWriters, writer);
		}
		Presentation presentation = Presentation.empty().markPrivate(m.writerName, true);
		String text = "It was Ann Number49999 again\n".repeat(2_000);
		org.junit.jupiter.api.Assertions.assertTimeout(java.time.Duration.ofSeconds(20), () -> assertEquals(
				"It was [Writer.name] again\n".repeat(2_000), PrivateValues.of(List.of(library), presentation).mask(text)));
	}

	@Test
	void causesThatGoInACircleEnd() {
		Exception one = new Exception("one");
		Exception two = new Exception("two", one);
		one.initCause(two);
		assertTrue(Problem.fingerprint(error("Round", one)).matches("[0-9a-f]{8}"));
	}

	@Test
	void errorsAreGroupedAndTheOldestGo() {
		ProblemLog log = new ProblemLog(new Ticking());
		assertNull(log.add(new Status(IStatus.WARNING, "org.example", "Only a warning")));
		log.add(error("Saving", failure("one")));
		log.add(error("Other", null));
		log.add(error("Saving", failure("two")));
		List<Problem> problems = log.getProblems();
		assertEquals(2, problems.size());
		Problem last = problems.get(1);
		assertEquals(2, last.count());
		assertTrue(last.first().isBefore(last.last()));
		assertTrue(last.details().contains("IllegalStateException: one"), last.details());
		for (int i = 0; i < ProblemLog.MOST; i++) {
			log.add(error("Another " + "x".repeat(i + 1), null));
		}
		assertEquals(ProblemLog.MOST, log.getProblems().size());
		assertTrue(log.getProblems().stream().noneMatch(problem -> problem.count() == 2));
	}

	@Test
	void aVeryLongTraceIsShortened() {
		StackOverflowError deep = new StackOverflowError();
		StackTraceElement[] frames = new StackTraceElement[1024];
		java.util.Arrays.fill(frames, new StackTraceElement("org.example.Deep", "down", "Deep.java", 7));
		deep.setStackTrace(frames);
		Problem problem = new ProblemLog().add(error("Deep", deep));
		assertEquals(201, problem.details().lines().count());
		assertTrue(problem.details().endsWith("more lines"), problem.details());
	}

	@Test
	void actionsSayWhatWasDoneButNoValues(@TempDir Path folder) {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		ModelDocument document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		RecentActions actions = new RecentActions(new Ticking());
		DocumentActivity activity = new DocumentActivity(actions::add);
		activity.watch(document);
		try {
			document.createNew(URI.createFileURI(folder.resolve(SECRET + ".library").toString()));
			EditingDomain domain = document.getEditingDomain();
			domain.getCommandStack().execute(SetCommand.create(domain, document.getRoot(), m.libraryName, SECRET));
			domain.getCommandStack().undo();
			CompoundCommand several = new CompoundCommand("Rename to " + SECRET);
			for (int i = 0; i < 5; i++) {
				several.append(new SetCommand(domain, document.getRoot(), m.libraryName, SECRET + i));
			}
			domain.getCommandStack().execute(several);
			document.save();
			List<String> done = actions.getActions().stream().map(RecentActions.Action::what).toList();
			assertEquals("Opened a model", done.get(0));
			assertTrue(done.contains("Set Library.name"), done.toString());
			assertTrue(done.contains("Undo Set Library.name"), done.toString());
			assertTrue(done.contains("CompoundCommand (Set Library.name, Set Library.name, Set Library.name, and 2 more)"),
					done.toString());
			assertEquals("Saved", done.get(done.size() - 1));
			assertTrue(done.stream().noneMatch(what -> what.contains("Zebediah")), done.toString());

			activity.unwatch(document);
			domain.getCommandStack().undo();
			assertEquals(done.size(), actions.getActions().size());
		} finally {
			document.close();
			itemProviders.dispose();
		}
	}

	@Test
	void aCommandThatFailsIsNotedWithoutItsMessage(@TempDir Path folder) {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		ModelDocument document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		RecentActions actions = new RecentActions();
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		DocumentActivity activity = new DocumentActivity(actions::add);
		activity.watch(document); // already open
		try {
			document.getEditingDomain().getCommandStack().execute(new AbstractCommand() {
				@Override
				protected boolean prepare() {
					return true;
				}

				@Override
				public void execute() {
					throw new IllegalArgumentException(SECRET);
				}

				@Override
				public void redo() {
					execute();
				}
			});
		} catch (RuntimeException e) {
			// The stack may pass it on.
		} finally {
			document.close();
			itemProviders.dispose();
		}
		List<String> done = actions.getActions().stream().map(RecentActions.Action::what).toList();
		assertTrue(done.stream().anyMatch(what -> what.endsWith("failed: java.lang.IllegalArgumentException")), done.toString());
		assertTrue(done.stream().noneMatch(what -> what.contains("Zebediah")), done.toString());
	}

	@Test
	void onlyTheLastActionsAreKept() {
		RecentActions actions = new RecentActions();
		for (int i = 0; i < RecentActions.MOST + 5; i++) {
			actions.add("Step " + i);
		}
		assertEquals(RecentActions.MOST, actions.getActions().size());
		assertEquals("Step 5", actions.getActions().get(0).what());
	}

	@Test
	void theTextHasTheHeadingAndTheIncludedParts() {
		ProblemReport report = new ProblemReport("Librarian 1.2.3", NOON);
		assertTrue(report.getReference().matches("P-261230-[2-9A-HJKMNP-Z]{8}"), report.getReference());
		report.put("one", "One", "first", true);
		report.put("two", "Two", "second", false);
		report.put("three", "Three", "  ", true);
		report.put("one", "One", "replaced", true);
		assertEquals("Problem report " + report.getReference() + "\nLibrarian 1.2.3\n2026-12-30 12:00:00 +00:00\n"
				+ "\n== One ==\nreplaced\n", report.toText());
		report.getPart("two").setIncluded(true);
		report.remove("one");
		assertTrue(report.toText().endsWith("\n== Two ==\nsecond\n"));
		Set<String> references = new HashSet<>();
		for (int i = 0; i < 1000; i++) {
			references.add(new ProblemReport("Librarian", NOON).getReference());
		}
		assertEquals(1000, references.size());
	}

	@Test
	void aContributorThatFailsLeavesTheRest() {
		ProblemReport report = new ProblemReport("Librarian", NOON);
		report.contribute(to -> to.put("good", "Good", "here", true));
		report.contribute(to -> {
			throw new IllegalStateException(SECRET);
		});
		String text = report.toText();
		assertTrue(text.contains("here"), text);
		assertTrue(text.contains("java.lang.IllegalStateException"), text);
		assertFalse(text.contains(SECRET), text);
	}

	@Test
	void theHomeFolderIsHidden() {
		String home = System.getProperty("user.home");
		try {
			System.setProperty("user.home", "/home/zebediah");
			assertEquals("at ~/a.txt, file:~/b, /home/zebediah2/c", text("at /home/zebediah/a.txt, file:/home/zebediah/b, /home/zebediah2/c"));
			System.setProperty("user.home", "C:\\Users\\Zeb Quux");
			assertEquals("~\\a, ~/b, file:/~/c, ~\\\\d",
					text("c:\\Users\\Zeb Quux\\a, C:/Users/Zeb Quux/b, file:/C:/Users/Zeb%20Quux/c, C:\\\\Users\\\\Zeb Quux\\\\d"));
			System.setProperty("user.home", "/");
			assertEquals("/a/b", text("/a/b"));
		} finally {
			System.setProperty("user.home", home);
		}
	}

	private static String text(String text) {
		return new ProblemReport("Librarian", NOON).put("id", "Title", text, true).getText();
	}
}
