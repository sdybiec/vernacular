/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.eclipse.core.runtime.ILog;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.application.ActionBarAdvisor;
import org.eclipse.ui.application.IActionBarConfigurer;
import org.eclipse.ui.application.IWorkbenchConfigurer;
import org.eclipse.ui.application.IWorkbenchWindowConfigurer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelActionBarAdvisor;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.ClassPrivacy;
import com.humanfactor.emf.vernacular.model.FeaturePrivacy;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.report.ProblemReport;
import com.humanfactor.emf.vernacular.report.ProblemReports;
import com.humanfactor.emf.vernacular.report.ReportAttachment;
import com.humanfactor.emf.vernacular.report.ReportOutbox;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.sun.net.httpserver.HttpServer;

@ExtendWith(NamedControls.class)
class ProblemReportsTest {

	private static final String SECRET = "Zebediah";

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;
	private ModelWorkbenchAdvisor advisor;

	@TempDir
	Path folder;

	private static IWorkbenchConfigurer configurer() {
		return (IWorkbenchConfigurer) Proxy.newProxyInstance(ProblemReportsTest.class.getClassLoader(),
				new Class<?>[] { IWorkbenchConfigurer.class },
				(proxy, method, args) -> method.getName().equals("getWorkbench") ? PlatformUI.getWorkbench() : null);
	}

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		advisor = new ModelWorkbenchAdvisor(document, "Librarian", TestPerspective.class.getName(), List.of("library"));
		advisor.initialize(configurer());
	}

	@AfterEach
	void tearDown() {
		Shell open = reportShell();
		if (open != null) {
			open.close();
		}
		advisor.postShutdown();
		document.close();
		itemProviders.dispose();
	}

	private static void waitFor(BooleanSupplier done) {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 10_000;
		while (!done.getAsBoolean()) {
			assertTrue(System.currentTimeMillis() < end, "timed out");
			if (!display.readAndDispatch()) {
				display.timerExec(20, () -> {
				});
				display.sleep();
			}
		}
	}

	private static Shell reportShell() {
		return Arrays.stream(Display.getCurrent().getShells()).filter(shell -> shell.getText().equals("Report a Problem"))
				.findFirst().orElse(null);
	}

	private static <T extends Control> List<T> all(Composite parent, Class<T> type) {
		List<T> found = new ArrayList<>();
		for (Control child : parent.getChildren()) {
			if (type.isInstance(child)) {
				found.add(type.cast(child));
			}
			if (child instanceof Composite composite) {
				found.addAll(all(composite, type));
			}
		}
		return found;
	}

	private static void logError(String message) {
		ILog.of(ProblemReportsTest.class).error(message, new IllegalStateException("Expected by the test"));
	}

	@Test
	void anErrorOnAnotherThreadLeavesANoticeUntilAReportIsLookedAt() throws Exception {
		ProblemReports reports = advisor.getProblemReports();
		ILog.of(getClass()).warn("Only a warning, expected by the test");
		assertNull(reports.getNotice());
		Thread thread = new Thread(() -> logError("In the background"));
		thread.start();
		thread.join();
		assertEquals(ProblemReports.NOTICE, reports.getNotice());
		assertEquals(1, reports.getProblems().size());
		reports.open(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell());
		assertNull(reports.getNotice());
		assertNotNull(reportShell());
		assertTrue((reportShell().getStyle() & (SWT.APPLICATION_MODAL | SWT.PRIMARY_MODAL | SWT.SYSTEM_MODAL)) == 0,
				"the other windows can still be used");
	}

	@Test
	void anErrorInTheEventLoopIsNoticed() {
		advisor.eventLoopException(new IllegalStateException("Expected by the test"));
		waitFor(() -> advisor.getProblemReports().getNotice() != null);
	}

	@Test
	void theReportHasNoValuesFromTheModel() {
		document.createNew(URI.createFileURI(folder.resolve(SECRET + ".library").toString()));
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, document.getRoot(), m.libraryName, SECRET));
		logError("Something");
		ProblemReport report = advisor.getProblemReports().createReport();
		assertEquals(List.of(ProblemReport.WHAT_HAPPENED, ProblemReport.ERRORS, ProblemReport.ACTIONS, ProblemReport.STATE,
				ProblemReport.SYSTEM, ProblemReport.BUNDLES), report.getParts().stream().map(ProblemReport.Part::getId)
						.filter(id -> !id.equals(ProblemReport.LOG)).toList());
		String text = report.toText();
		assertTrue(text.contains("Set Library.name"), text);
		assertTrue(text.contains("Open model: Library (.library), unsaved changes"), text);
		assertTrue(text.contains("Expected by the test"), text);
		assertTrue(text.contains("com.humanfactor.emf.vernacular.app.ui 0."), text);
		assertFalse(text.contains(SECRET), text);
		ProblemReport.Part log = report.getPart(ProblemReport.LOG);
		assertTrue(log == null || !log.isIncluded(), "the log can hold names");
	}

	@Test
	void privateValuesAreMaskedEvenOnceTheModelIsClosed() {
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		file.setPackageURI(m.ePackage.getNsURI());
		ClassPrivacy entry = VernacularFactory.eINSTANCE.createClassPrivacy();
		entry.setName("Library");
		FeaturePrivacy name = VernacularFactory.eINSTANCE.createFeaturePrivacy();
		name.setName("name");
		entry.getFeatures().add(name);
		file.getPrivacy().add(entry);
		VernacularFiles.register(m.ePackage, file);
		try {
			document.createNew(URI.createFileURI(folder.resolve("a.library").toString()));
			EditingDomain domain = document.getEditingDomain();
			domain.getCommandStack().execute(SetCommand.create(domain, document.getRoot(), m.libraryName, SECRET));
			ProblemReports reports = advisor.getProblemReports();
			reports.addContributor(report -> report.put("loans", "Loans", SECRET + " has three", true));
			logError("Can't open " + SECRET);
			ProblemReport report = reports.createReport();
			assertTrue(report.toText().contains("Can't open [Library.name]"), report.toText());
			assertEquals("[Library.name] has three", report.getPart("loans").getText());
			ProblemReport.Part log = report.getPart(ProblemReport.LOG);
			assertTrue(log == null || !log.getText().contains(SECRET));

			document.close();
			assertTrue(reports.createReport().getPart(ProblemReport.ERRORS).getText().contains("Can't open [Library.name]"));
		} finally {
			VernacularFiles.unregister(m.ePackage);
		}
	}

	@Test
	void theNoticeWaitsWhileItIsHeldBack() {
		ProblemReports reports = advisor.getProblemReports();
		reports.setHeldBack(true);
		logError("While timing");
		assertNull(reports.getNotice());
		assertEquals(1, reports.getProblems().size());
		reports.setHeldBack(false);
		assertEquals(ProblemReports.NOTICE, reports.getNotice());
	}

	@Test
	void anApplicationsFilterCoversTheErrorLogToo() {
		ProblemReports reports = new ProblemReports("Timer");
		reports.start(Display.getCurrent());
		try {
			reports.addFilter(text -> text.replace("hunter2", "[removed]"));
			logError("Signing in with hunter2 failed");
			ProblemReport report = reports.createReport();
			assertTrue(report.getPart(ProblemReport.ERRORS).getText().contains("with [removed] failed"));
			ProblemReport.Part log = report.getPart(ProblemReport.LOG);
			assertTrue(log != null && log.getText().contains("with [removed] failed") && !log.getText().contains("hunter2"));
			assertFalse(log.isIncluded());

			reports.addFilter(text -> {
				throw new IllegalStateException("Expected by the test");
			});
			assertFalse(reports.createReport().getPart(ProblemReport.ERRORS).isIncluded(), "left out when a filter fails");
		} finally {
			reports.stop();
		}
	}

	@Test
	void whatIsShownIsWhatIsCopied() {
		advisor.getProblemReports().addContributor(report -> report.put("loans", "Loans", SECRET + " has three", true));
		advisor.getProblemReports().open(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell());
		Shell shell = reportShell();
		Table parts = all(shell, Table.class).get(0);
		List<String> titles = Arrays.stream(parts.getItems()).map(TableItem::getText).toList();
		assertEquals("Errors", titles.get(0));
		List<Text> texts = all(shell, Text.class).stream().filter(text -> (text.getStyle() & SWT.READ_ONLY) == 0).toList();
		Text words = texts.get(0);
		Text preview = texts.get(1);
		words.setText("I pressed Save and nothing happened");

		// Change one part's text, and leave another out.
		int loans = titles.indexOf("Loans");
		select(parts, loans);
		assertEquals(SECRET + " has three", preview.getText());
		preview.setText("Someone has three");
		int bundles = titles.indexOf("Installed bundles");
		parts.getItem(bundles).setChecked(false);
		Event check = new Event();
		check.item = parts.getItem(bundles);
		check.detail = SWT.CHECK;
		parts.notifyListeners(SWT.Selection, check);

		all(shell, Button.class).stream().filter(button -> button.getText().equals("&Copy")).findFirst().orElseThrow()
				.notifyListeners(SWT.Selection, new Event());
		Clipboard clipboard = new Clipboard(shell.getDisplay());
		try {
			String copied = (String) clipboard.getContents(TextTransfer.getInstance());
			assertTrue(copied.contains("== What happened ==") && copied.contains("nothing happened"), copied);
			assertTrue(copied.contains("Someone has three"), copied);
			assertFalse(copied.contains(SECRET), copied);
			assertFalse(copied.contains("Installed bundles"), copied);
		} finally {
			clipboard.dispose();
		}
	}

	private static Button button(Shell shell, String text) {
		return all(shell, Button.class).stream().filter(b -> b.getText().replace("&", "").equals(text)).findFirst().orElse(null);
	}

	@Test
	void aReportIsSentOnlyToANamedServerAndByTheUser(@TempDir Path folder) throws Exception {
		ProblemReports reports = advisor.getProblemReports();
		Shell window = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
		reports.open(window);
		assertNull(button(reportShell(), "Send"));
		assertFalse(reports.canSend());
		reportShell().close();

		List<String> asked = Collections.synchronizedList(new ArrayList<>());
		HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/", exchange -> {
			asked.add(exchange.getRequestMethod() + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			exchange.sendResponseHeaders(201, -1);
			exchange.close();
		});
		server.start();
		try {
			reports.setOutbox(new ReportOutbox(folder, java.net.URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"),
					Clock.systemUTC()));
			assertTrue(reports.canSend());
			reports.open(window);
			Shell shell = reportShell();
			assertNull(button(shell, "Reports Sent..."), "there are none");
			all(shell, Text.class).get(0).setText("I lent a book");
			assertEquals(List.of(), asked);
			Button send = button(shell, "Send");
			send.notifyListeners(SWT.Selection, new Event());
			assertFalse(send.getEnabled());
			waitFor(() -> all(shell, Control.class).stream().anyMatch(control -> says(control).contains("Sent. Thank you.")));
			assertEquals(1, asked.size());
			assertTrue(asked.get(0).startsWith("PUT{") && asked.get(0).contains("I lent a book"), asked.get(0));
			shell.close();
			reports.open(window);
			assertTrue(button(reportShell(), "Send").getEnabled(), "another report");
			assertTrue(button(reportShell(), "Reports Sent...").getEnabled());
		} finally {
			server.stop(0);
		}
	}

	@Test
	void theLastSessionIsInTheReportIfItDidNotEndNormally(@TempDir Path folder) throws Exception {
		Path crashed = Files.createDirectory(folder.resolve("session-1"));
		Files.writeString(crashed.resolve("lock"), "");
		Files.writeString(crashed.resolve("started"), "2026-12-30T12:00:00Z\n1\n");
		Files.writeString(crashed.resolve("actions"), "2026-12-30T12:05:00Z\tCommand lend");
		Files.writeString(crashed.resolve("errors"),
				"error 0a1b2c3d 2 2026-12-30T12:04:00Z 2026-12-30T12:05:00Z\ntype java.lang.Error\nmethod org.example.Desk.lend\n");
		ProblemReports reports = advisor.getProblemReports();
		assertNull(reports.createReport().getPart(ProblemReport.LAST_SESSION));
		reports.setHeldBack(true);
		reports.watchSession(folder, Duration.ofSeconds(1));
		waitFor(() -> !Files.exists(crashed));
		waitFor(() -> reports.createReport().getPart(ProblemReport.LAST_SESSION) != null);
		assertNull(reports.getNotice());
		reports.setHeldBack(false);
		assertEquals(ProblemReports.LAST_NOTICE, reports.getNotice());
		ProblemReport report = reports.createReport();
		String text = report.getPart(ProblemReport.LAST_SESSION).getText();
		assertTrue(text.contains("[0a1b2c3d]") && text.contains("org.example.Desk.lend") && text.contains("Command lend"), text);

		// A freeze of these windows
		waitFor(() -> pings(1_500));
		Thread.sleep(2_500);
		waitFor(() -> !reports.getProblems().isEmpty());
		assertEquals(ProblemReports.NOTICE, reports.getNotice());
		report = reports.createReport();
		assertTrue(report.getPart("freeze").getText().contains("theLastSessionIsInTheReportIfItDidNotEndNormally"));
		assertTrue(report.getPart(ProblemReport.ERRORS).getText().contains("The windows didn't answer for"));

		reports.open(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell());
		assertNull(reports.getNotice(), "both were looked at");
	}

	private long since;

	/** Lets the display thread answer for a while. */
	private boolean pings(long millis) {
		since = since == 0 ? System.currentTimeMillis() : since;
		return System.currentTimeMillis() - since > millis;
	}

	private static String says(Control control) {
		return control instanceof Text text ? text.getText() : control instanceof Label label ? label.getText() : "";
	}

	@Test
	void aFileGoesAlongOnlyWhenTheUserTicksIt() throws Exception {
		List<Boolean> written = new ArrayList<>();
		advisor.getProblemReports().addContributor(report -> report.attach("copy", new ReportAttachment() {
			@Override
			public String getTitle() {
				return "Copy of the library";
			}

			@Override
			public String getFileName() {
				return "copy.library";
			}

			@Override
			public String describe(boolean invented) {
				return invented ? "Nobody's name" : "Everybody's name";
			}

			@Override
			public byte[] write(boolean invented) {
				written.add(invented);
				return new byte[] { 1, 2, 3 };
			}
		}));
		ProblemReport report = advisor.getProblemReports().createReport();
		assertFalse(report.hasAttachments());
		advisor.getProblemReports().open(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell());
		Shell shell = reportShell();
		Table parts = all(shell, Table.class).get(0);
		TableItem item = parts.getItem(parts.getItemCount() - 1);
		assertEquals("Copy of the library", item.getText());
		assertFalse(item.getChecked());
		Button invented = all(shell, Button.class).stream().filter(b -> b.getText().contains("invented")).findFirst()
				.orElseThrow();
		assertFalse(invented.getVisible(), "it is for the file only");
		item.setChecked(true);
		Event check = new Event();
		check.item = item;
		check.detail = SWT.CHECK;
		parts.notifyListeners(SWT.Selection, check);
		assertTrue(invented.getVisible() && invented.getSelection());
		Text preview = all(shell, Text.class).stream().filter(text -> text.getText().equals("Nobody's name")).findFirst()
				.orElseThrow();
		assertFalse(preview.getEditable());
		invented.setSelection(false);
		invented.notifyListeners(SWT.Selection, new Event());
		assertEquals("Everybody's name", preview.getText());
		select(parts, 0);
		assertFalse(invented.getVisible());
		assertTrue(preview.getEditable());

		report.getAttachments().get(0).setIncluded(true);
		Map<String, String> files = new LinkedHashMap<>();
		try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(report.toZip()))) {
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				files.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
			}
		}
		assertEquals(List.of("copy.library", report.getReference() + ".txt"), List.copyOf(files.keySet()));
		assertTrue(files.get(report.getReference() + ".txt").contains("copy.library: Copy of the library, with invented"));
		assertEquals(List.of(true), written);
	}

	private static void select(Table table, int index) {
		table.setSelection(index);
		Event event = new Event();
		event.item = table.getItem(index);
		table.notifyListeners(SWT.Selection, event);
	}

	@Test
	void helpHasTheCommandUnlessTheApplicationSaysNo() {
		assertEquals(1, reportItems());
		advisor.postShutdown();
		advisor = new ModelWorkbenchAdvisor(document, "Librarian", TestPerspective.class.getName(), List.of("library")) {
			@Override
			protected boolean reportsProblems() {
				return false;
			}
		};
		advisor.initialize(configurer());
		assertNull(advisor.getProblemReports());
		assertEquals(0, reportItems());
	}

	private int reportItems() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		MenuManager menuBar = new MenuManager();
		IWorkbenchWindowConfigurer windowConfigurer = (IWorkbenchWindowConfigurer) Proxy.newProxyInstance(
				getClass().getClassLoader(), new Class<?>[] { IWorkbenchWindowConfigurer.class },
				(proxy, method, args) -> method.getName().equals("getWindow") ? window : null);
		IActionBarConfigurer actionBarConfigurer = (IActionBarConfigurer) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { IActionBarConfigurer.class }, (proxy, method, args) -> switch (method.getName()) {
				case "getWindowConfigurer" -> windowConfigurer;
				case "getMenuManager" -> menuBar;
				default -> null;
				});
		ModelActionBarAdvisor actionBars = new ModelActionBarAdvisor(actionBarConfigurer, advisor.getDocumentActions());
		actionBars.fillActionBars(ActionBarAdvisor.FILL_MENU_BAR);
		try {
			MenuManager help = (MenuManager) menuBar.find(IWorkbenchActionConstants.M_HELP);
			return help.find(ProblemReports.ACTION_ID) == null ? 0 : 1;
		} finally {
			actionBars.dispose();
		}
	}
}
