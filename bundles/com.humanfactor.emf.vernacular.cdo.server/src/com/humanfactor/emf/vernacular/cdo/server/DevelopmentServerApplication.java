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
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;

import org.eclipse.equinox.app.IApplication;
import org.eclipse.equinox.app.IApplicationContext;

/** Runs a {@link DevelopmentServer} until the program is stopped. */
public final class DevelopmentServerApplication implements IApplication {

	private static final String USAGE = """
			Runs a CDO server for developing and testing an application.

			  -folder <folder>    where it keeps its data (cdo-server, in the current folder)
			  -port <port>        the port it listens on (2036), or 0 for any that is free
			  -repository <name>  the repository's name (repo)""";

	private final CountDownLatch stopped = new CountDownLatch(1);

	/** What the command line asks for. */
	record Arguments(Path folder, int port, String repository) {

		/** @throws IllegalArgumentException saying what is wrong with the command line */
		static Arguments parse(String... arguments) {
			String folder = "cdo-server";
			int port = DevelopmentServer.DEFAULT_PORT;
			String repository = DevelopmentServer.DEFAULT_REPOSITORY;
			for (int i = 0; i < arguments.length; i += 2) {
				String name = arguments[i];
				if (i + 1 == arguments.length) {
					throw new IllegalArgumentException(name + " has no value.");
				}
				String value = arguments[i + 1];
				switch (name) {
				case "-folder" -> folder = value;
				case "-port" -> port = port(value);
				case "-repository" -> {
					if (!value.matches("[A-Za-z0-9_-]+")) {
						throw new IllegalArgumentException(
								"A repository's name has only letters, digits, - and _, not " + value + ".");
					}
					repository = value;
				}
				default -> throw new IllegalArgumentException("There is no " + name + ".");
				}
			}
			try {
				return new Arguments(Path.of(folder).toAbsolutePath().normalize(), port, repository);
			} catch (InvalidPathException e) {
				throw new IllegalArgumentException(folder + " can't be a folder.", e);
			}
		}

		private static int port(String value) {
			try {
				int port = Integer.parseInt(value);
				if (port >= 0 && port < 65536) {
					return port;
				}
			} catch (NumberFormatException e) {
				// Said below
			}
			throw new IllegalArgumentException("A port is a number from 0 to 65535, not " + value + ".");
		}
	}

	@Override
	public Object start(IApplicationContext context) throws Exception {
		context.applicationRunning();
		Arguments arguments;
		DevelopmentServer server;
		try {
			arguments = Arguments.parse((String[]) context.getArguments().get(IApplicationContext.APPLICATION_ARGS));
			server = DevelopmentServer.start(arguments.folder(), arguments.port(), arguments.repository());
		} catch (IllegalArgumentException e) {
			return refuse(2, e.getMessage() + "\n\n" + USAGE);
		} catch (IOException e) {
			return refuse(1, "The server didn't start. " + e.getMessage());
		}
		Thread stop = new Thread(server::close, "Stop the CDO server");
		Runtime.getRuntime().addShutdownHook(stop);
		System.out.println("The CDO server is running at " + server.getRepositoryURI() + "\n"
				+ "It keeps its data in " + arguments.folder() + "\n"
				+ "It is for development: only this computer can reach it, and it asks for no sign-in.\n"
				+ "Stop it with Ctrl+C.");
		stopped.await();
		Runtime.getRuntime().removeShutdownHook(stop);
		server.close();
		return EXIT_OK;
	}

	private static Integer refuse(int code, String why) {
		System.err.println(why);
		// Or Eclipse's launcher says in a window that the program failed.
		System.setProperty("eclipse.exitdata", "");
		return code;
	}

	@Override
	public void stop() {
		stopped.countDown();
	}
}
