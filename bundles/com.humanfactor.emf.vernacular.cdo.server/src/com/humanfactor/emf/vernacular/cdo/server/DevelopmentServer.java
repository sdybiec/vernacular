/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.server;

import java.io.IOException;
import java.net.BindException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.eclipse.emf.cdo.server.CDOServerUtil;
import org.eclipse.emf.cdo.server.IRepository;
import org.eclipse.emf.cdo.server.db.CDODBUtil;
import org.eclipse.emf.cdo.server.net4j.CDONet4jServerUtil;
import org.eclipse.emf.cdo.server.ocl.OCLQueryHandler;
import org.eclipse.emf.common.util.URI;
import org.eclipse.net4j.Net4jUtil;
import org.eclipse.net4j.db.DBUtil;
import org.eclipse.net4j.db.h2.H2Adapter;
import org.eclipse.net4j.tcp.TCPUtil;
import org.eclipse.net4j.util.container.ContainerUtil;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.lifecycle.LifecycleUtil;
import org.h2.jdbcx.JdbcDataSource;

import com.humanfactor.emf.bindery.engine.cdo.server.CdoKeyCheck;

/**
 * A CDO server for developing and testing an application, with one repository set up so that everything Vernacular
 * offers for shared models works: history, branches, offline work, Find on the server, and the check for duplicate
 * keys.
 * <p>
 * Only this computer can reach it, and it asks for no sign-in. It is not for production: the operators' guide has
 * the settings for that.
 */
public final class DevelopmentServer implements AutoCloseable {

	/** CDO's own port, which an address needn't name. */
	public static final int DEFAULT_PORT = 2036;

	/** The repository's name, unless {@link #start} gets another. */
	public static final String DEFAULT_REPOSITORY = "repo";

	private final int port;
	private final String repository;
	private final IManagedContainer container = ContainerUtil.createContainer();
	/** Keeps a database in memory for as long as the server runs; null for one in a folder. */
	private Connection memory;

	private DevelopmentServer(String url, int port, String repository, boolean inMemory) throws IOException {
		this.repository = repository;
		this.port = free(port);
		JdbcDataSource database = new JdbcDataSource();
		database.setURL(url);
		try {
			Connection connection = database.getConnection();
			if (inMemory) {
				memory = connection;
			} else {
				connection.close();
			}
		} catch (SQLException e) {
			throw new IOException("The server's database can't be opened. Is another server using the folder? " + e.getMessage(),
					e);
		}
		Net4jUtil.prepareContainer(container);
		TCPUtil.prepareContainer(container);
		CDONet4jServerUtil.prepareContainer(container);
		OCLQueryHandler.prepareContainer(container);
		LifecycleUtil.activate(container);
		try {
			IRepository created = CDOServerUtil.createRepository(repository,
					CDODBUtil.createStore(CDODBUtil.createHorizontalMappingStrategy(true, true), new H2Adapter(),
							DBUtil.createConnectionProvider(database)),
					new HashMap<>(getSettings()));
			CdoKeyCheck.install(created);
			CDOServerUtil.addRepository(container, created);
			TCPUtil.getAcceptor(container, "127.0.0.1:" + this.port);
		} catch (RuntimeException e) {
			close();
			throw e;
		}
	}

	/**
	 * Starts a server that keeps its repository in a folder, and goes on with what is there.
	 *
	 * @param folder     where to keep the database; created if it isn't there
	 * @param port       the port to listen on, or 0 for any that is free
	 * @param repository the repository's name
	 * @throws IOException if the port or the folder is in use, or the folder can't be written
	 */
	public static DevelopmentServer start(Path folder, int port, String repository) throws IOException {
		Path database = Files.createDirectories(folder).toRealPath().resolve(repository);
		return new DevelopmentServer("jdbc:h2:file:" + database + ";DB_CLOSE_ON_EXIT=FALSE", port, repository, false);
	}

	/** Starts a server for a test: on a free port, with an empty repository in memory that goes when it is closed. */
	public static DevelopmentServer startInMemory() throws IOException {
		return new DevelopmentServer("jdbc:h2:mem:" + UUID.randomUUID(), 0, DEFAULT_REPOSITORY, true);
	}

	/** @return the repository's settings, by the names of the properties in {@code cdo-server.xml} */
	public static Map<String, String> getSettings() {
		return Map.of(IRepository.Props.SUPPORTING_AUDITS, "true", // history
				IRepository.Props.SUPPORTING_BRANCHES, "true", //
				IRepository.Props.ID_GENERATION_LOCATION, "CLIENT", // offline work, with the two above
				IRepository.Props.SERIALIZE_COMMITS, "true"); // the check for duplicate keys
	}

	private static int free(int port) throws IOException {
		try (ServerSocket socket = new ServerSocket(port, 1, InetAddress.getByName("127.0.0.1"))) {
			return socket.getLocalPort();
		} catch (BindException e) {
			throw new IOException("Port " + port + " is in use, perhaps by another server.", e);
		}
	}

	/** @return the port the server listens on */
	public int getPort() {
		return port;
	}

	/** @return the repository's address, such as {@code cdo://localhost:2036/repo} */
	public URI getRepositoryURI() {
		return URI.createURI("cdo://localhost:" + port + "/" + repository);
	}

	/**
	 * @param path a document's path in the repository, such as {@code branches/main.library}
	 * @return the document's address
	 */
	public URI getDocumentURI(String path) {
		return getRepositoryURI().appendSegments(path.split("/"));
	}

	/** Stops the server. What was committed stays in its folder. */
	@Override
	public void close() {
		LifecycleUtil.deactivate(container);
		if (memory != null) {
			try {
				memory.close();
			} catch (SQLException e) {
				// The database goes with the program.
			}
			memory = null;
		}
	}
}
