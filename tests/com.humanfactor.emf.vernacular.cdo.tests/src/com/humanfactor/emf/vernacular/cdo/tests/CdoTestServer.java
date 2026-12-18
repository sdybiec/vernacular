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

/**
 * A CDO server in memory with one repository, reached over Net4j's in-process
 * transport under a name of its own, so tests don't share state; as Bindery's
 * CDO tests run one.
 */
final class CdoTestServer implements AutoCloseable {

	private static final AtomicInteger COUNT = new AtomicInteger();
	private static final Set<IManagedContainer> PREPARED = Collections.newSetFromMap(new WeakHashMap<>());

	/** Connects engines to in-memory servers by name. */
	private static final CdoDocumentEngine.Connector JVM = (container, server) -> {
		synchronized (PREPARED) {
			if (PREPARED.add(container)) {
				JVMUtil.prepareContainer(container);
			}
		}
		return JVMUtil.getConnector(container, server);
	};

	private final String name = "vernacular" + COUNT.incrementAndGet();
	private final IManagedContainer container = ContainerUtil.createContainer();

	CdoTestServer(String repository) {
		this(repository, true);
	}

	/**
	 * @param branches whether the repository keeps history and branches
	 *                 (ON-06); the store's default, without this, is that it
	 *                 does
	 */
	CdoTestServer(String repository, boolean branches) {
		this(repository, branches, true);
	}

	/**
	 * @param queries whether the server runs OCL queries (Bindery's ON-05), with
	 *                CDO's OCL query handler
	 */
	CdoTestServer(String repository, boolean branches, boolean queries) {
		this(repository, branches, queries, false);
	}

	/**
	 * @param workspaces whether clients may check the repository out into a
	 *                   local copy to work on offline (Bindery's CDO offline
	 *                   mode), which needs IDs made on the client, history and
	 *                   branches
	 */
	CdoTestServer(String repository, boolean branches, boolean queries, boolean workspaces) {
		Net4jUtil.prepareContainer(container);
		JVMUtil.prepareContainer(container);
		CDONet4jServerUtil.prepareContainer(container);
		if (queries) {
			OCLQueryHandler.prepareContainer(container);
		}
		LifecycleUtil.activate(container);
		Map<String, String> props = new HashMap<>(Map.of(IRepository.Props.OVERRIDE_UUID, repository,
				IRepository.Props.SUPPORTING_AUDITS, String.valueOf(branches || workspaces),
				IRepository.Props.SUPPORTING_BRANCHES, String.valueOf(branches || workspaces)));
		if (workspaces) {
			props.put(IRepository.Props.ID_GENERATION_LOCATION, "CLIENT");
		}
		IRepository repo = CDOServerUtil.createRepository(repository, MEMStoreUtil.createMEMStore(), props);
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
		engines.register(new CdoDocumentEngine(() -> engines, JVM), "cdo");
		return engines;
	}

	/** @return engines with a CDO engine of their own that keeps local copies for offline work in {@code folder} */
	static EDocumentEngines client(File folder) {
		EDocumentEngines engines = new EDocumentEngines();
		CdoDocumentEngine engine = new CdoDocumentEngine(() -> engines, JVM);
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
		LifecycleUtil.deactivate(container);
	}
}
