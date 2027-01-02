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

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.cdo.server.CDOServerUtil;
import org.eclipse.emf.cdo.server.IRepository;
import org.eclipse.emf.cdo.server.mem.MEMStoreUtil;
import org.eclipse.emf.cdo.server.net4j.CDONet4jServerUtil;
import org.eclipse.emf.cdo.server.ocl.OCLQueryHandler;
import org.eclipse.emf.cdo.spi.server.InternalRepository;
import org.eclipse.emf.common.util.URI;
import org.eclipse.net4j.Net4jUtil;
import org.eclipse.net4j.jvm.JVMUtil;
import org.eclipse.net4j.util.container.ContainerUtil;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.lifecycle.LifecycleUtil;

import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine;
import com.humanfactor.emf.vernacular.cdo.server.DevelopmentServer;

/**
 * A CDO server of the test's own: the development server, or for a repository
 * that lacks something, one in memory, reached over Net4j's in-process
 * transport under a name of its own.
 */
final class CdoTestServer implements AutoCloseable {

	private static final AtomicInteger COUNT = new AtomicInteger();
	private static final Set<IManagedContainer> PREPARED = Collections.newSetFromMap(new WeakHashMap<>());

	/** Connects engines to the development server by its port, and to servers in this process by name. */
	private static final CdoDocumentEngine.Connector CONNECTOR = (container, server) -> {
		if (server.contains(":")) {
			return CdoDocumentEngine.TCP.connect(container, server);
		}
		synchronized (PREPARED) {
			if (PREPARED.add(container)) {
				JVMUtil.prepareContainer(container);
			}
		}
		return JVMUtil.getConnector(container, server);
	};

	private final String name;
	private final AutoCloseable server;
	/** Of a server in this process, or {@code null}. */
	private final IManagedContainer container;

	/** The development server, which offers everything. */
	CdoTestServer() {
		DevelopmentServer development;
		try {
			development = DevelopmentServer.startInMemory();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		name = development.getRepositoryURI().authority();
		server = development;
		container = null;
	}

	/**
	 * A server that can't be worked on offline.
	 *
	 * @param branches whether the repository keeps history and branches
	 *                 (ON-06)
	 * @param queries  whether the server runs OCL queries (Bindery's ON-05), with
	 *                 CDO's OCL query handler
	 */
	CdoTestServer(boolean branches, boolean queries) {
		name = "vernacular" + COUNT.incrementAndGet();
		container = ContainerUtil.createContainer();
		server = () -> LifecycleUtil.deactivate(container);
		Net4jUtil.prepareContainer(container);
		JVMUtil.prepareContainer(container);
		CDONet4jServerUtil.prepareContainer(container);
		if (queries) {
			OCLQueryHandler.prepareContainer(container);
		}
		LifecycleUtil.activate(container);
		Map<String, String> props = new HashMap<>(Map.of(IRepository.Props.SUPPORTING_AUDITS, String.valueOf(branches),
				IRepository.Props.SUPPORTING_BRANCHES, String.valueOf(branches)));
		IRepository repo = CDOServerUtil.createRepository(DevelopmentServer.DEFAULT_REPOSITORY, MEMStoreUtil.createMEMStore(), props);
		if (!queries) {
			// Under OSGi, CDO finds its OCL query handler through the extension
			// registry: offer none.
			((InternalRepository) repo).setQueryHandlerProvider(info -> null);
		}
		CDOServerUtil.addRepository(container, repo);
		JVMUtil.getAcceptor(container, name);
	}

	/** Drops every client's connection and accepts no new ones, keeping the repository; not on the development server. */
	void disconnect() {
		LifecycleUtil.deactivate(JVMUtil.getAcceptor(container, name));
		// It ends the clients' sessions on other threads, and releases their locks just after.
		long end = System.nanoTime() + 20_000_000_000L;
		while (sessions() > 0) {
			if (System.nanoTime() > end) {
				throw new IllegalStateException(sessions() + " sessions stay");
			}
			Thread.onSpinWait();
		}
	}

	/** Accepts connections again after {@link #disconnect()}. */
	void reconnect() {
		JVMUtil.getAcceptor(container, name);
	}

	/** How many clients have a session. */
	int sessions() {
		return CDOServerUtil.getRepository(container, DevelopmentServer.DEFAULT_REPOSITORY).getSessionManager()
				.getSessions().length;
	}

	/** @return a URI on this server */
	URI uri(String repositoryAndPath) {
		return URI.createURI("cdo://" + name + "/" + repositoryAndPath);
	}

	/** @return engines with a CDO engine of their own, as another client would have */
	static EDocumentEngines client() {
		EDocumentEngines engines = new EDocumentEngines();
		engines.register(new CdoDocumentEngine(() -> engines, CONNECTOR), "cdo");
		return engines;
	}

	/** @return engines with a CDO engine of their own that keeps local copies for offline work in {@code folder} */
	static EDocumentEngines client(File folder) {
		EDocumentEngines engines = new EDocumentEngines();
		CdoDocumentEngine engine = new CdoDocumentEngine(() -> engines, CONNECTOR);
		engine.setOfflineFolder(folder);
		engines.register(engine, "cdo");
		return engines;
	}

	/** Disconnects a client's CDO engine. */
	static void dispose(EDocumentEngines engines) {
		engines.findEngine("cdo").ifPresent(engine -> ((CdoDocumentEngine) engine).dispose());
	}

	@Override
	public void close() {
		try {
			server.close();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
