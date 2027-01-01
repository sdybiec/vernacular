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
import org.eclipse.net4j.connector.IConnector;
import org.eclipse.net4j.jvm.JVMUtil;
import org.eclipse.net4j.tcp.TCPUtil;
import org.eclipse.net4j.util.container.ContainerUtil;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.lifecycle.ILifecycle;
import org.eclipse.net4j.util.lifecycle.LifecycleException;
import org.eclipse.net4j.util.lifecycle.LifecycleState;
import org.eclipse.net4j.util.lifecycle.LifecycleUtil;
import org.eclipse.spi.net4j.ConnectorFactory;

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
			return connect(container, server);
		}
		synchronized (PREPARED) {
			if (PREPARED.add(container)) {
				JVMUtil.prepareContainer(container);
			}
		}
		return JVMUtil.getConnector(container, server);
	};

	/**
	 * Connects as {@link CdoDocumentEngine#TCP} does, but waits only for as long as it takes. Net4j waits 10 seconds
	 * for a server that refuses, and sometimes for one that has answered: it starts to listen for the answer after it
	 * looked whether there is one.
	 */
	private static IConnector connect(IManagedContainer container, String server) {
		IConnector connector = (IConnector) container.getElement(ConnectorFactory.PRODUCT_GROUP, TCPUtil.FACTORY_TYPE,
				server, false);
		ILifecycle lifecycle = (ILifecycle) connector;
		lifecycle.activate();
		long until = System.currentTimeMillis() + 10_000;
		while (lifecycle.getLifecycleState() == LifecycleState.ACTIVATING && System.currentTimeMillis() < until) {
			try {
				Thread.sleep(2);
			} catch (InterruptedException e) {
				throw new IllegalStateException(e);
			}
		}
		if (!lifecycle.isActive()) {
			throw new LifecycleException("Could not connect to " + server);
		}
		return connector;
	}

	private final String name;
	private final AutoCloseable server;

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
		IManagedContainer container = ContainerUtil.createContainer();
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
