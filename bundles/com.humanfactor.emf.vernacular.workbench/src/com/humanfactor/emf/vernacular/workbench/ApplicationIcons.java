/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.ChangeCommand;
import org.eclipse.emf.edit.command.SetCommand;

import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.icons.IconProblem;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.icons.LibraryEntry;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;
import com.humanfactor.emf.vernacular.validation.ModelCheck;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;

/**
 * The icons of an application being designed: its designs, as they are in the
 * open files, saved or not.
 */
public final class ApplicationIcons {

	/** The rule identifier of problems with icon designs. */
	public static final String RULE_ID = "vernacular.icons";

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private ApplicationIcons() {
	}

	/** The icons of an application's packages and open files, which have to be in resources. */
	public static IconSet of(Application application) {
		List<EPackage> packages = new ArrayList<>();
		List<VernacularModel> files = new ArrayList<>();
		for (DomainPackage each : ApplicationDesign.packagesOf(application)) {
			if (each.getFile() != null) {
				packages.add(each.getDescribed());
				files.add(each.getFile());
			}
		}
		return new IconSet(packages, files);
	}

	/**
	 * A command that gives every class, group and partition without an icon a
	 * generated design, and makes the generated designs again for the model and
	 * palette as they are now. Without anything to change it can't be executed.
	 */
	public static Command generate(Application application) {
		return change(application, "Generate Icons", (IconDesign) null);
	}

	/** Whether generating the icons would make a design again if it hadn't been changed. */
	public static boolean canReset(IconDesign design) {
		return !design.isGenerated()
				&& (design.eContainer() instanceof ClassIcons || design.eContainer() instanceof FeatureIcons);
	}

	/** A command that gives up the changes to a design: it is generated again, with the others that are. */
	public static Command reset(Application application, IconDesign design) {
		return canReset(design) ? change(application, "Reset Icon", design) : UnexecutableCommand.INSTANCE;
	}

	/**
	 * Copies an icon from a library into the folder of the application's icons,
	 * and returns a command that gives it to something. Undoing the command leaves
	 * the copy.
	 *
	 * @throws IOException if the icon can't be read or copied
	 */
	public static Command use(Application application, IconTarget target, LibraryEntry icon) throws IOException {
		String svg = icon.getSvg();
		if (svg == null) {
			throw new IOException(icon.getPath() + " can't be read, or isn't an SVG drawing");
		}
		String image = of(application).addImage(target.file(), icon.getPath().substring(icon.getPath().lastIndexOf('/') + 1,
				icon.getPath().length() - ".svg".length()), svg);
		return change(application, "Use Library Icon", () -> of(application).use(target, icon.toLibraryIcon(), image));
	}

	private static Command change(Application application, String text, IconDesign reset) {
		if (reset == null && !of(application).needsDesigns()) {
			return UnexecutableCommand.INSTANCE;
		}
		return change(application, text, () -> {
			if (reset != null) {
				of(application).reset(reset);
			}
			of(application).addDesigns();
		});
	}

	/** A command that does something to the application's files. */
	static Command change(Application application, String text, Runnable change) {
		List<Notifier> files = new ArrayList<>(filesOf(application));
		return files.isEmpty() ? UnexecutableCommand.INSTANCE : new ChangeCommand(files) {
			{
				setLabel(text);
			}

			@Override
			protected void doExecute() {
				change.run();
			}
		};
	}

	/** The application's files, that of its described package first. */
	static List<VernacularModel> filesOf(Application application) {
		return ApplicationDesign.packagesOf(application).stream().map(DomainPackage::getFile).filter(file -> file != null)
				.toList();
	}

	/**
	 * Checks the icon designs of an open model file, and all else in it with
	 * another check. An image that isn't there yet is no problem when saving will
	 * make it from its design, nor when the design can't be drawn or its library
	 * icon is missing, which is reported itself.
	 *
	 * @param settings the check of model files, which knows nothing of designs
	 */
	public static ModelCheck check(ModelCheck settings) {
		return root -> {
			List<RuleDiagnostic> problems = new ArrayList<>(settings.check(root));
			Application application = root instanceof VernacularModel file ? ApplicationDesign.of(file) : null;
			if (application == null) {
				return problems;
			}
			IconSet icons = of(application);
			var images = icons.images();
			problems.removeIf(problem -> {
				IconHolder holder = holder(icons, problem.getObject(), problem.getFeature());
				URI image = holder == null ? null : icons.imageOf(holder);
				return image != null
						&& (images.containsKey(image) || holder.getDesign().getLibrary() != null || !icons.problems(holder.getDesign()).isEmpty());
			});
			List<IconProblem> found = new ArrayList<>(icons.findProblems());
			found.addAll(icons.findLookalikes());
			found.addAll(icons.findUnlicensed());
			for (IconProblem problem : found) {
				if (EcoreUtil.getRootContainer(problem.object()) == root) {
					problems.add(new RuleDiagnostic(Diagnostic.WARNING, RULE_ID, problem.message(), problem.object(), null));
				}
			}
			return problems;
		};
	}

	/** What a problem with an image is about, if its image is made from a design. */
	private static IconHolder holder(IconSet icons, EObject settings, EStructuralFeature image) {
		return image == null ? null
				: icons.designed().stream().filter(each -> each.settings() == settings && each.image() == image).findFirst()
						.orElse(null);
	}

	/** Gives a setting that gets a design an image to go with it, in the same command. */
	static void addTo(Behavior behavior) {
		for (EStructuralFeature design : List.of(P.getClassIcons_Icon(), P.getDecoratorSettings_Icon(),
				P.getFeatureIcons_Icon(), P.getFeatureIcons_PartitionIcon(), P.getActionSettings_Icon(),
				P.getNodeSettings_ToolIcon(), P.getEdgeSettings_ToolIcon())) {
			behavior.react(design, (domain, object, change) -> {
				Application application = object.eGet(design) instanceof IconDesign
						&& EcoreUtil.getRootContainer(object) instanceof VernacularModel file ? ApplicationDesign.of(file)
								: null;
				IconHolder holder = application == null ? null : IconHolder.of((IconDesign) object.eGet(design));
				return holder == null || holder.getImage() != null && !holder.getImage().isBlank() ? null
						: SetCommand.create(domain, object, holder.image(), of(application).newImage(holder));
			});
		}
	}
}
