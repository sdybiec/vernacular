/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.command.Command;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;

/**
 * Reads and changes a document's model in an Eclipse {@link Job} when its
 * {@link ModelAccess} is {@linkplain ModelAccess#isThreadSafe() thread-safe},
 * as a transactional one is, and on the calling thread otherwise. Either way
 * the result goes to a callback on the executor given, such as the display's
 * {@code asyncExec}, so code that shows it runs on the user interface thread.
 * <p>
 * The work runs in the access's transaction, so it never holds one on the
 * user interface thread while waiting for a job.
 */
public final class ModelJobs {

	private ModelJobs() {
	}

	/**
	 * Reads the model with {@code reader} and hands what it gives to
	 * {@code done}, run by {@code doneOn}. Returns the job, already scheduled,
	 * or {@code null} if the read ran on this thread.
	 */
	public static <T> Job read(ModelDocument document, String name, Supplier<T> reader, Executor doneOn,
			Consumer<? super T> done) {
		ModelAccess access = document.getModelAccess();
		Objects.requireNonNull(reader, "reader");
		if (!access.isThreadSafe()) {
			T result = access.read(reader);
			doneOn.execute(() -> done.accept(result));
			return null;
		}
		Job job = Job.create(name, monitor -> {
			T result = access.read(reader);
			doneOn.execute(() -> done.accept(result));
			return Status.OK_STATUS;
		});
		job.schedule();
		return job;
	}

	/**
	 * Executes the command {@code change} makes, which is undone with the
	 * others, and tells {@code done} whether it ran. Returns the job, already
	 * scheduled, or {@code null} if the change ran on this thread.
	 */
	public static Job execute(ModelDocument document, String name, Supplier<? extends Command> change,
			Executor doneOn, Consumer<Boolean> done) {
		ModelAccess access = document.getModelAccess();
		if (!access.isThreadSafe()) {
			boolean ran = access.execute(change.get());
			doneOn.execute(() -> done.accept(ran));
			return null;
		}
		Job job = Job.create(name, monitor -> {
			boolean ran = access.execute(change.get());
			doneOn.execute(() -> done.accept(ran));
			return ran ? Status.OK_STATUS : Status.CANCEL_STATUS;
		});
		job.schedule();
		return job;
	}
}
