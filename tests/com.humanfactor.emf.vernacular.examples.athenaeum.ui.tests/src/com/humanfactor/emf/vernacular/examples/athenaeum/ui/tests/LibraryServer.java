/*******************************************************************************
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package com.humanfactor.emf.vernacular.examples.athenaeum.ui.tests;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.cdo.net4j.CDONet4jUtil;
import org.eclipse.emf.cdo.server.CDOServerUtil;
import org.eclipse.emf.cdo.server.IRepository;
import org.eclipse.emf.cdo.server.db.CDODBUtil;
import org.eclipse.emf.cdo.server.net4j.CDONet4jServerUtil;
import org.eclipse.emf.cdo.server.ocl.OCLQueryHandler;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import org.eclipse.net4j.Net4jUtil;
import org.eclipse.net4j.db.DBUtil;
import org.eclipse.net4j.db.h2.H2Adapter;
import org.eclipse.net4j.tcp.TCPUtil;
import org.eclipse.net4j.util.container.ContainerUtil;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.lifecycle.LifecycleUtil;
import org.h2.jdbcx.JdbcDataSource;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine;

/**
 * A CDO server as a team would have one: a repository with history and branches, in a database on disk, reached over
 * TCP. Its clients connect through a relay that can add a network's delay.
 */
final class LibraryServer implements AutoCloseable {

	private final IManagedContainer container = ContainerUtil.createContainer();
	private final ServerSocket relay = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
	private final List<CdoDocumentEngine> clients = new ArrayList<>();
	private volatile long delayNanos;

	LibraryServer(Path database) throws IOException {
		Net4jUtil.prepareContainer(container);
		TCPUtil.prepareContainer(container);
		CDONet4jUtil.prepareContainer(container);
		CDONet4jServerUtil.prepareContainer(container);
		OCLQueryHandler.prepareContainer(container);
		LifecycleUtil.activate(container);
		JdbcDataSource source = new JdbcDataSource();
		source.setURL("jdbc:h2:" + database.toAbsolutePath());
		CDOServerUtil.addRepository(container, CDOServerUtil.createRepository("repo",
				CDODBUtil.createStore(CDODBUtil.createHorizontalMappingStrategy(true, true), new H2Adapter(),
						DBUtil.createConnectionProvider(source)),
				new HashMap<>(Map.of(IRepository.Props.OVERRIDE_UUID, "repo", IRepository.Props.SUPPORTING_AUDITS, "true",
						IRepository.Props.SUPPORTING_BRANCHES, "true"))));
		int port;
		try (ServerSocket free = new ServerSocket(0)) {
			port = free.getLocalPort();
		}
		TCPUtil.getAcceptor(container, "127.0.0.1:" + port);
		start(() -> {
			while (true) {
				Socket client = relay.accept();
				Socket server = new Socket(InetAddress.getLoopbackAddress(), port);
				client.setTcpNoDelay(true);
				server.setTcpNoDelay(true);
				pass(client, server);
				pass(server, client);
			}
		});
	}

	/** @return the address of the library on the server */
	URI getLibrary() {
		return URI.createURI("cdo://127.0.0.1:" + relay.getLocalPort() + "/repo/Large.athenaeum");
	}

	/** Sets how long a request and its answer spend on the way. */
	void setRoundTrip(Duration time) {
		delayNanos = time.toNanos() / 2;
	}

	/** Puts a copy of a file's library on the server. */
	void store(URI file) throws Exception {
		ResourceSetImpl files = new ResourceSetImpl();
		files.getResourceFactoryRegistry().getExtensionToFactoryMap().put("*", new XMIResourceFactoryImpl());
		EObject library = EcoreUtil.copy(files.getResource(file, true).getContents().get(0));
		newClient().create(getLibrary(), library, Map.of(), null).close(EDocument.UnsavedChanges.DISCARD, null, null);
	}

	/** @return the engines of another user's application */
	EDocumentEngines newClient() {
		EDocumentEngines engines = new EDocumentEngines();
		CdoDocumentEngine engine = new CdoDocumentEngine(() -> engines, CdoDocumentEngine.TCP);
		engines.register(engine, "cdo");
		clients.add(engine);
		return engines;
	}

	@Override
	public void close() throws IOException {
		clients.forEach(CdoDocumentEngine::dispose);
		relay.close();
		LifecycleUtil.deactivate(container);
	}

	private record Chunk(long due, byte[] bytes) {
	}

	/** Passes on what comes in one direction, each piece after the delay, without holding up the ones behind it. */
	private void pass(Socket from, Socket to) {
		BlockingQueue<Chunk> onTheWay = new LinkedBlockingQueue<>();
		start(() -> {
			try (from) {
				InputStream in = from.getInputStream();
				byte[] buffer = new byte[1 << 16];
				for (int n; (n = in.read(buffer)) >= 0;) {
					onTheWay.add(new Chunk(System.nanoTime() + delayNanos, Arrays.copyOf(buffer, n)));
				}
			} finally {
				onTheWay.add(new Chunk(0, null));
			}
		});
		start(() -> {
			try (to) {
				OutputStream out = to.getOutputStream();
				for (Chunk chunk; (chunk = onTheWay.take()).bytes != null;) {
					TimeUnit.NANOSECONDS.sleep(chunk.due - System.nanoTime());
					out.write(chunk.bytes);
					out.flush();
				}
			}
		});
	}

	private interface Work {
		void run() throws Exception;
	}

	private static void start(Work work) {
		Thread thread = new Thread(() -> {
			try {
				work.run();
			} catch (IOException e) {
				// A connection was closed, which ends its work.
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		}, "Library server relay");
		thread.setDaemon(true);
		thread.start();
	}
}
