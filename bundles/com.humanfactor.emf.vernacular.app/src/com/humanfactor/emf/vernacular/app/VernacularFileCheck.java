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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.validation.ModelCheck;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;

/**
 * Checks a Vernacular model file that is itself the open document, so an
 * application that edits one shows each mistake on the setting it is in:
 *
 * <pre>
 * ValidatorRegistry rules = ModelRules.registry(VernacularPackage.eINSTANCE)
 *         .registerModelCheck(new VernacularFileCheck(() -&gt; describedPackage));
 * document.enableValidation(new VernacularValidator(rules));
 * </pre>
 *
 * The problems are those {@link VernacularFiles#problems} finds.
 */
public final class VernacularFileCheck implements ModelCheck {

	/** The rule identifier of the problems. */
	public static final String RULE_ID = "vernacular.file";

	private final Function<? super VernacularModel, EPackage> described;

	/**
	 * @param described gives the package the open file describes, since a file
	 *                  doesn't say where its model is, or {@code null} while it
	 *                  isn't known, when nothing is checked. When its answer
	 *                  changes with a file open, call the tracker's
	 *                  {@code revalidateAll()}.
	 */
	public VernacularFileCheck(Supplier<EPackage> described) {
		this(file -> described.get());
	}

	/**
	 * For a document of several files, each describing a package of the model.
	 *
	 * @param described gives the package that a file describes, or {@code null}
	 */
	public VernacularFileCheck(Function<? super VernacularModel, EPackage> described) {
		this.described = Objects.requireNonNull(described, "described");
	}

	@Override
	public List<RuleDiagnostic> check(EObject root) {
		EPackage ePackage = root instanceof VernacularModel file ? described.apply(file) : null;
		if (ePackage == null) {
			return List.of();
		}
		List<RuleDiagnostic> problems = new ArrayList<>();
		for (FileProblem problem : VernacularFiles.problems(ePackage, List.of((VernacularModel) root))) {
			problems.add(new RuleDiagnostic(problem.isError() ? Diagnostic.ERROR : Diagnostic.WARNING, RULE_ID,
					sentence(problem.message()), problem.object() == null ? root : problem.object(), problem.feature()));
		}
		return problems;
	}

	private static String sentence(String message) {
		return message.isEmpty() ? message : Character.toUpperCase(message.charAt(0)) + message.substring(1);
	}
}
