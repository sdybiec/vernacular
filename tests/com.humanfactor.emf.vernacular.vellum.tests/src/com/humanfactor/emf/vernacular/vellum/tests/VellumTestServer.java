/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.vellum.tests;

import java.net.http.HttpClient;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.util.URI;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentCredentialProvider;
import com.humanfactor.emf.repository.api.LockToken;
import com.humanfactor.emf.repository.security.Role;
import com.humanfactor.emf.repository.launch.ServerLauncher;
import com.humanfactor.emf.repository.transport.http.client.RepositoryHttpClient;

/** EMFStore-NG's server, started in process with version events, signed in to as admin. Lee is another user. */
final class VellumTestServer {

	private VellumTestServer() {
	}

	/** Starts a server with version events, which an open document watches to know it is out of date. */
	static ServerLauncher.Node launch() throws Exception {
		ServerLauncher.Config.Tuning none = ServerLauncher.Config.Tuning.none();
		ServerLauncher.Config.Tuning withEvents = new ServerLauncher.Config.Tuning(none.rateLimitMax(),
				none.rateLimitWindowMillis(), none.admissionMaxConcurrent(), none.logLevel(), none.tracingSampleRate(),
				none.httpProvider(), none.requestTimeoutMillis(), true, none.presenceEnabled(), none.presenceRelay(),
				none.speculationEnabled(), none.allowedOrigins(), none.uiDir(), none.blobDir(), none.region(),
				none.tenantRegions(), none.projectTenants(), none.operations());
		return ServerLauncher.launch(new ServerLauncher.Config(0, 0, -1, null, null, null,
				Map.of("admin", "admin", "lee", "lee"), Set.of("admin"), ServerLauncher.Config.Auth.memory(), null, null, 5, 4, null, null, null, null, null,
				null, 10, withEvents));
	}

	/** Holds a model's project as another user who is syncing does, until closed. */
	static AutoCloseable hold(ServerLauncher.Node server, URI uri) {
		String project = uri.segment(0);
		signIn(server, "admin").grantRole(project, "lee", Role.WRITER);
		RepositoryHttpClient other = signIn(server, "lee");
		LockToken lock = other.acquireLock(project, "lee");
		return () -> other.releaseLock(project, lock);
	}

	private static RepositoryHttpClient signIn(ServerLauncher.Node server, String account) {
		RepositoryHttpClient client = new RepositoryHttpClient(
				java.net.URI.create("http://localhost:" + server.repositoryPort()), HttpClient.newHttpClient());
		client.login(account, account);
		return client;
	}

	static EDocumentCredentialProvider admin() {
		return user("admin");
	}

	/** Signs in as a user, whose password is the name. */
	static EDocumentCredentialProvider user(String name) {
		return request -> new EDocumentCredentialProvider.Credentials(name, name.toCharArray());
	}

	static Map<String, Object> signedIn() {
		return Map.of(EDocument.OPTION_CREDENTIAL_PROVIDER, admin());
	}
}
