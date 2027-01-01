/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Proxy;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.emf.cdo.net4j.CDONet4jUtil;
import org.eclipse.emf.cdo.server.IRepository;
import org.eclipse.emf.cdo.spi.server.RepositoryConfigurator;
import org.eclipse.emf.cdo.transaction.CDOTransaction;
import org.eclipse.emf.cdo.util.CDOUtil;
import org.eclipse.emf.cdo.util.CommitException;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.equinox.app.IApplicationContext;
import org.eclipse.net4j.TransportConfigurator;
import org.eclipse.net4j.util.container.ContainerUtil;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.lifecycle.LifecycleUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentCredentialProvider;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocument;
import com.humanfactor.emf.bindery.engine.cdo.CdoRepository;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.vernacular.cdo.server.DevelopmentServer;
import com.humanfactor.emf.vernacular.cdo.server.DevelopmentServerApplication;

/** The development server, its command line, and the operators' guide's settings for a production server. */
class DevelopmentServerTest {

	/** A shelf of books whose ISBNs differ, or the server refuses the commit. */
	private static final EPackage PACKAGE = EcoreFactory.eINSTANCE.createEPackage();
	private static final EClass SHELF = EcoreFactory.eINSTANCE.createEClass();
	private static final EClass BOOK = EcoreFactory.eINSTANCE.createEClass();
	private static final EReference BOOKS = EcoreFactory.eINSTANCE.createEReference();
	private static final EAttribute ISBN = EcoreFactory.eINSTANCE.createEAttribute();

	@TempDir
	Path folder;

	private EDocumentEngines engines;

	@BeforeAll
	static void registerModel() {
		if (PACKAGE.getNsURI() != null) {
			return;
		}
		PACKAGE.setName("shelf");
		PACKAGE.setNsPrefix("shelf");
		PACKAGE.setNsURI("http://vernacular.test/cdo/shelf");
		SHELF.setName("Shelf");
		BOOK.setName("Book");
		ISBN.setName("isbn");
		ISBN.setEType(EcorePackage.Literals.ESTRING);
		BOOK.getEStructuralFeatures().add(ISBN);
		BOOKS.setName("books");
		BOOKS.setEType(BOOK);
		BOOKS.setContainment(true);
		BOOKS.setUpperBound(-1);
		BOOKS.getEKeys().add(ISBN);
		EcoreUtil.setAnnotation(BOOKS, EDocumentKeyPolicies.ANNOTATION, "key.onDuplicate", "reject");
		SHELF.getEStructuralFeatures().add(BOOKS);
		PACKAGE.getEClassifiers().addAll(List.of(SHELF, BOOK));
		CDOUtil.prepareDynamicEPackage(PACKAGE);
		EPackage.Registry.INSTANCE.put(PACKAGE.getNsURI(), PACKAGE);
	}

	@BeforeEach
	void setUp() {
		engines = CdoTestServer.client();
	}

	@AfterEach
	void tearDown() {
		CdoTestServer.dispose(engines);
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> books(EObject shelf) {
		return (List<EObject>) shelf.eGet(BOOKS);
	}

	private static EObject book(String isbn) {
		EObject book = EcoreUtil.create(BOOK);
		book.eSet(ISBN, isbn);
		return book;
	}

	private static EObject shelf(String... isbns) {
		EObject shelf = EcoreUtil.create(SHELF);
		for (String isbn : isbns) {
			books(shelf).add(book(isbn));
		}
		return shelf;
	}

	private static void offersEverything(EDocument document) {
		CdoDocument shared = (CdoDocument) document;
		for (CdoRepository.Offer offer : CdoRepository.Offer.values()) {
			assertTrue(shared.getRepository().offers(offer), offer.name());
		}
		assertNotNull(shared.getHistory());
		assertNotNull(shared.getBranches());
	}

	/** Commits as a client that doesn't check keys would. */
	private static void refusesADuplicateKey(EDocument document) {
		CDOTransaction transaction = (CDOTransaction) CDOUtil.getCDOObject(document.getRoot()).cdoView();
		books(document.getRoot()).add(book("1"));
		CommitException refused = assertThrows(CommitException.class, transaction::commit);
		assertTrue(refused.toString().contains("EDOC-708"), refused::toString);
		transaction.rollback();
	}

	@Test
	void offersEverythingVernacularDoes() throws Exception {
		try (DevelopmentServer server = DevelopmentServer.startInMemory()) {
			EDocument document = engines.create(server.getDocumentURI("branches/Main.shelf"), shelf("1", "2"), null, null);
			offersEverything(document);
			refusesADuplicateKey(document);
			assertEquals(1, document.getQueries().query("Book.allInstances()->select(isbn = '2')", document.getRoot(), Map.of(), null)
					.size());
		}
	}

	@Test
	void goesOnWithWhatIsInItsFolder() throws Exception {
		int port;
		try (DevelopmentServer server = DevelopmentServer.start(folder.resolve("new/data"), 0, "library")) {
			port = server.getPort();
			assertEquals(URI.createURI("cdo://localhost:" + port + "/library"), server.getRepositoryURI());
			engines.create(server.getDocumentURI("Main.shelf"), shelf("1"), null, null);
			CdoTestServer.dispose(engines);
		}
		engines = CdoTestServer.client();
		try (DevelopmentServer server = DevelopmentServer.start(folder.resolve("new/data"), port, "library")) {
			EDocument document = engines.open(server.getDocumentURI("Main.shelf"), null, null);
			assertEquals(1, books(document.getRoot()).size());
			assertEquals(1, document.getHistory().getCommits(null).size());
		}
	}

	@Test
	void saysWhatIsInUse() throws Exception {
		try (DevelopmentServer server = DevelopmentServer.start(folder, 0, "repo")) {
			IOException port = assertThrows(IOException.class,
					() -> DevelopmentServer.start(folder.resolve("other"), server.getPort(), "repo"));
			assertEquals("Port " + server.getPort() + " is in use, perhaps by another server.", port.getMessage());
			IOException data = assertThrows(IOException.class, () -> {
				Files.createDirectories(folder.resolve("bad/repo.mv.db")); // a folder, which H2 can't open as its file
				DevelopmentServer.start(folder.resolve("bad"), 0, "repo").close();
			});
			assertTrue(data.getMessage().startsWith("The server's database can't be opened. Is another server using the folder?"),
					data::getMessage);
		}
	}

	@Test
	void onlyThisComputerReachesIt() throws Exception {
		try (DevelopmentServer server = DevelopmentServer.startInMemory()) {
			new Socket(InetAddress.getLoopbackAddress(), server.getPort()).close();
			for (NetworkInterface each : Collections.list(NetworkInterface.getNetworkInterfaces())) {
				for (InetAddress address : Collections.list(each.getInetAddresses())) {
					if (!address.isLoopbackAddress() && !address.isLinkLocalAddress()) {
						assertThrows(ConnectException.class, () -> new Socket(address, server.getPort()).close(),
								address::toString);
					}
				}
			}
		}
	}

	// --- The command ---

	private static IApplicationContext context(String... arguments) {
		return (IApplicationContext) Proxy.newProxyInstance(DevelopmentServerTest.class.getClassLoader(),
				new Class<?>[] { IApplicationContext.class }, (proxy, method, args) -> method.getName().equals("getArguments")
						? Map.of(IApplicationContext.APPLICATION_ARGS, arguments)
						: null);
	}

	@Test
	void runsFromTheCommandLineUntilItIsStopped() throws Exception {
		ByteArrayOutputStream said = new ByteArrayOutputStream();
		PrintStream out = System.out;
		System.setOut(new PrintStream(said, true, StandardCharsets.UTF_8));
		DevelopmentServerApplication application = new DevelopmentServerApplication();
		try {
			CompletableFuture<Object> running = CompletableFuture.supplyAsync(() -> {
				try {
					return application.start(context("-port", "0", "-repository", "library", "-folder", folder.toString()));
				} catch (Exception e) {
					throw new IllegalStateException(e);
				}
			});
			Matcher at = null;
			long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
			while (at == null && System.nanoTime() < until) {
				Thread.sleep(20);
				Matcher line = Pattern.compile("running at (cdo://localhost:\\d+/library)\\R").matcher(said.toString(StandardCharsets.UTF_8));
				at = line.find() ? line : null;
			}
			assertNotNull(at, () -> said.toString(StandardCharsets.UTF_8));
			engines.create(URI.createURI(at.group(1) + "/Main.shelf"), shelf("1"), null, null);
			CdoTestServer.dispose(engines);
			application.stop();
			assertEquals(0, running.get(20, TimeUnit.SECONDS));
		} finally {
			application.stop();
			System.setOut(out);
		}
		assertTrue(Files.exists(folder.resolve("library.mv.db")));
	}

	@Test
	void explainsAWrongCommand() throws Exception {
		assertEquals("There is no -database.", refused(2, "-database", "x"));
		assertEquals("-port has no value.", refused(2, "-port"));
		assertEquals("A port is a number from 0 to 65535, not high.", refused(2, "-port", "high"));
		assertEquals("A repository's name has only letters, digits, - and _, not a/b.", refused(2, "-repository", "a/b"));
		try (ServerSocket used = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
			assertEquals("The server didn't start. Port " + used.getLocalPort() + " is in use, perhaps by another server.",
					refused(1, "-folder", folder.toString(), "-port", String.valueOf(used.getLocalPort())));
		}
	}

	/** @return the first line of what it says */
	private static String refused(int code, String... arguments) throws Exception {
		ByteArrayOutputStream said = new ByteArrayOutputStream();
		PrintStream err = System.err;
		System.setErr(new PrintStream(said, true, StandardCharsets.UTF_8));
		try {
			assertEquals(code, new DevelopmentServerApplication().start(context(arguments)));
		} finally {
			System.setErr(err);
		}
		return said.toString(StandardCharsets.UTF_8).lines().findFirst().orElse("");
	}

	// --- The operators' guide ---

	@Test
	void theProductionSettingsInTheGuideWork() throws Exception {
		Matcher block = Pattern.compile("```xml\\R(<\\?xml.*?</cdoServer>)\\R```", Pattern.DOTALL)
				.matcher(Files.readString(Path.of("../../docs/operators/cdo.md")));
		assertTrue(block.find(), "the guide has a cdo-server.xml");
		int port;
		try (ServerSocket free = new ServerSocket(0)) {
			port = free.getLocalPort();
		}
		Path users = Files.writeString(folder.resolve("users.properties"), "sam=secret\n");
		String settings = replace(block.group(1), "port=\"2036\"", "port=\"" + port + "\"");
		settings = replace(settings, "@config/users.properties", users.toString());
		settings = replace(settings, "/var/lib/cdo/library", folder.resolve("library").toString());
		Path file = Files.writeString(folder.resolve("cdo-server.xml"), settings);

		IManagedContainer container = ContainerUtil.createPluginContainer();
		CDONet4jUtil.prepareContainer(container);
		LifecycleUtil.activate(container);
		try {
			IRepository[] repositories = new RepositoryConfigurator(container).configure(file.toFile());
			new TransportConfigurator(container).configure(file.toFile());
			assertEquals(1, repositories.length);
			DevelopmentServer.getSettings().forEach((name, value) -> assertEquals(value,
					repositories[0].getProperties().get(name), name + ", as on the development server"));

			URI uri = URI.createURI("cdo://localhost:" + port + "/library/Main.shelf");
			EDocumentException nobody = assertThrows(EDocumentException.class, () -> engines.create(uri, shelf("1"), null, null));
			assertEquals(EDocumentError.SIGN_IN_NEEDED, nobody.getError());
			EDocument document = engines.create(uri, shelf("1"), Map.of(EDocument.OPTION_CREDENTIAL_PROVIDER,
					(EDocumentCredentialProvider) request -> new EDocumentCredentialProvider.Credentials(
							"sam", "secret".toCharArray())), null);
			offersEverything(document);
			refusesADuplicateKey(document);
		} finally {
			CdoTestServer.dispose(engines);
			LifecycleUtil.deactivate(container);
		}
	}

	private static String replace(String text, String old, String by) {
		assertTrue(text.contains(old), old);
		return text.replace(old, by);
	}
}
