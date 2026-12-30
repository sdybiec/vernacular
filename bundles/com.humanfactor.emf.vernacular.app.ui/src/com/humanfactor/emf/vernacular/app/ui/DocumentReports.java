/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.List;
import java.util.function.UnaryOperator;

import org.eclipse.core.runtime.ILog;
import org.eclipse.emf.common.util.URI;

import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.report.DocumentActivity;
import com.humanfactor.emf.vernacular.app.report.PrivateValues;
import com.humanfactor.emf.vernacular.report.ProblemReport;
import com.humanfactor.emf.vernacular.report.ProblemReports;
import com.humanfactor.emf.vernacular.report.ReportContributor;

/** Has problem reports say what is done to a document and how it stands, and masks its private values in them. */
final class DocumentReports implements DocumentListener {

	private final ProblemReports reports;
	private final ModelDocument document;
	private final DocumentActivity activity;
	private final ReportContributor state = this::state;
	private final UnaryOperator<String> mask = text -> privateValues().mask(text);

	DocumentReports(ProblemReports reports, ModelDocument document) {
		this.reports = reports;
		this.document = document;
		this.activity = new DocumentActivity(reports.getRecentActions()::add);
	}

	void start() {
		activity.watch(document);
		document.addListener(this);
		reports.addContributor(state);
		reports.addFilter(mask);
	}

	void stop() {
		activity.unwatch(document);
		document.removeListener(this);
		reports.removeContributor(state);
		reports.removeFilter(mask);
	}

	/** Once the model is closed, nothing says what was private in it. */
	@Override
	public void closing(ModelDocument closed) {
		if (!reports.getProblems().isEmpty()) {
			try {
				PrivateValues values = privateValues();
				reports.maskErrors(values::mask);
			} catch (RuntimeException e) {
				ILog.of(DocumentReports.class).warn("Private values couldn't be masked", e);
			}
		}
	}

	/** The open model's private values. */
	private PrivateValues privateValues() {
		if (!document.isOpen()) {
			return PrivateValues.NONE;
		}
		return PrivateValues.of(List.of(document.getRoot()), document.getPresentation());
	}

	private void state(ProblemReport report) {
		StringBuilder text = new StringBuilder("Open model: ");
		if (document.isOpen()) {
			URI uri = document.getURI();
			text.append(document.getRootClass().getName())
					.append(uri == null || uri.fileExtension() == null ? "" : " (." + uri.fileExtension() + ")")
					.append(document.isShared() ? ", shared" : "").append(document.isReadOnly() ? ", read-only" : "")
					.append(document.isDirty() ? ", unsaved changes" : "")
					.append(document.hasConflicts() ? ", conflicts" : "");
		} else {
			text.append("none");
		}
		ProblemReport.Part part = report.getPart(ProblemReport.STATE);
		if (part == null) {
			report.put(ProblemReport.STATE, "State", text.toString(), true);
		} else {
			part.setText(text + "\n" + part.getText());
		}
	}
}
