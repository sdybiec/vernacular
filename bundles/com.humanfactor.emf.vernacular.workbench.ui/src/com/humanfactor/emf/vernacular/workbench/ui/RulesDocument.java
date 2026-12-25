/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.jface.window.IShellProvider;
import org.eclipse.swt.widgets.Display;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.SaveCheck;
import com.humanfactor.emf.vernacular.app.SaveParticipant;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.file.ui.MovePresentationHandler;
import com.humanfactor.emf.vernacular.file.ui.WorkspaceModels;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.workbench.RulesDesign;
import com.humanfactor.emf.vernacular.workbench.RulesItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.RulesResource;
import com.humanfactor.emf.vernacular.workbench.rules.RuledPackage;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;

/**
 * The validation rules of an {@code .ecore} open in the IDE. Saving changes
 * only their annotations, in the file as it is then, so other editors can have
 * the same file open. One outside the workspace is only read.
 */
final class RulesDocument extends WorkspaceDocument {

	private static final Pattern MODELS = Pattern.compile("<foreignModel>([^<]+)</foreignModel>|ecorePackage=\"([^\"#]+)#");
	private static Behavior behavior;

	private String generated;

	/** The open rules of a file, or new ones that have read it. */
	static RulesDocument open(IFile file, IShellProvider shell) {
		return open(file, RulesDocument.class, () -> new RulesDocument(file, null, shell));
	}

	/** The rules of a file outside the workspace, which can't be changed. */
	static RulesDocument open(URI uri, IShellProvider shell) {
		return open(uri, RulesDocument.class, () -> new RulesDocument(null, uri, shell));
	}

	private RulesDocument(IFile file, URI elsewhere, IShellProvider shell) {
		super(file, elsewhere, shell);
		RulesPackage r = RulesPackage.eINSTANCE;
		if (behavior == null) {
			behavior = RulesDesign.addTo(Behavior.create());
		}
		PresentationAdapterFactory adapterFactory = new PresentationAdapterFactory(
				new ComposedAdapterFactory(List.of(new RulesItemProviderAdapterFactory())), Presentation.fromAnnotations());
		ModelDocument document = new ModelDocument(r.getRuledPackage(), adapterFactory, DeletionRules.fromAnnotations());
		document.setDomains(RulesDesign.domains());
		document.enableValidation(
				new VernacularValidator(ModelRules.registry(r).registerModelCheck(RulesDesign.check())));
		document.setValueEditors(ExpressionDialog.addToRules(RulesDesign.editors()));
		document.setInteraction(Interaction.fromAnnotations());
		document.setBehavior(behavior);
		document.addSaveParticipant(new SaveParticipant() {
			@Override
			public SaveCheck check(ModelDocument saved) {
				List<String> incomplete = RulesDesign.incomplete(getRules());
				return incomplete.isEmpty() ? SaveCheck.OK
						: SaveCheck.refuse("A rule isn't complete, so it can't be saved. " + String.join("\n", incomplete));
			}
		});
		setDocument(document, adapterFactory);
	}

	/** The rules, or {@code null} if the file couldn't be read. */
	RuledPackage getRules() {
		return getDocument().isOpen() ? (RuledPackage) getDocument().getRoot() : null;
	}

	/** The file as rules, or {@code null} if it couldn't be read. */
	RulesResource getResource() {
		return getRules() == null ? null : (RulesResource) getRules().eResource();
	}

	@Override
	void read() {
		generated = getFile() == null ? null : genModels(getFile());
	}

	@Override
	void written() {
		if (getResource().isMerged()) {
			// Later: saving is still going on.
			Display.getCurrent().asyncExec(() -> {
				if (getDocument().isOpen() && !getDocument().isDirty() && getResource().isMerged()) {
					reload();
				}
			});
		}
	}

	@Override
	boolean isSameKind(IFile moved) {
		return "ecore".equals(moved.getFileExtension());
	}

	@Override
	String getNotice() {
		String notice = super.getNotice();
		if (notice != null || !getDocument().isOpen()) {
			return notice;
		}
		if (getFile() == null) {
			return getName() + " isn't in the workspace, so its rules can't be changed here.";
		}
		String newer = MovePresentationHandler.newerVersion(getFile());
		if (newer != null) {
			return "This isn't the model's current version: " + newer + " is newer.";
		}
		return generated == null ? null
				: "Code is generated from this model with " + generated
						+ ". Generate the model code again for applications to have changed rules.";
	}

	/** The names of the workspace's GenModels that generate code from a model, or {@code null}. */
	private static String genModels(IFile ecore) {
		try {
			String names = WorkspaceModels.files("genmodel").stream().filter(genModel -> isFor(genModel, ecore))
					.map(IFile::getName).distinct().sorted().collect(Collectors.joining(" and "));
			return names.isEmpty() ? null : names;
		} catch (CoreException e) {
			ILog.of(RulesDocument.class).log(e.getStatus());
			return null;
		}
	}

	private static boolean isFor(IFile genModel, IFile ecore) {
		try (InputStream in = genModel.getContents(true)) {
			Matcher models = MODELS.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			while (models.find()) {
				URI model = URI.createURI(models.group(1) != null ? models.group(1).strip() : models.group(2));
				if (model.resolve(WorkspaceModels.uri(genModel)).equals(WorkspaceModels.uri(ecore))) {
					return true;
				}
			}
			return false;
		} catch (IOException | CoreException | IllegalArgumentException e) {
			return false;
		}
	}
}
