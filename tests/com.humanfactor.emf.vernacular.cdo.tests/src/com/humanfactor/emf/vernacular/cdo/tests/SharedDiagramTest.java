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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.eclipse.draw2d.Label;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory.Overlay;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramCommands;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor;
import com.humanfactor.emf.vernacular.diagram.ui.NodeFigure;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

/** A diagram of a shared model: overlays, other users' locks and other users' commits. */
@ExtendWith(NamedControls.class)
class SharedDiagramTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private URI uri;
	private EDocumentEngines mine;
	private EDocumentEngines theirs;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;
	private DocumentActions actions;
	private SharedModels shared;
	private EDocument other;
	private IWorkbenchPage page;
	private DiagramDefinition diagram;

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() {
		server = new CdoTestServer("repo");
		uri = server.uri("repo/Crew.team");
		mine = CdoTestServer.client();
		theirs = CdoTestServer.client();
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(M.team, new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(M.person, "{first} {last}").label(M.team, "{name}")),
				DeletionRules.fromAnnotations());
		document.setEngines(mine);
		Display display = Display.getCurrent();
		document.setSharedEventExecutor(display::asyncExec);
		diagram = DiagramDefinition.on(M.team, "Buddies").node("members").edge(M.person, "buddy").build();
		document.setDiagrams(Diagrams.none().add(diagram));
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		shared = SharedModels.install(document, actions, display::asyncExec);
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	@AfterEach
	void tearDown() {
		page.closeAllEditors(false);
		settle();
		shared.dispose();
		actions.dispose();
		document.close();
		if (other != null && other.isOpen()) {
			try {
				other.close(EDocument.UnsavedChanges.DISCARD, null, null);
			} catch (Exception e) {
				// Closing on the way out
			}
		}
		CdoTestServer.dispose(mine);
		CdoTestServer.dispose(theirs);
		server.close();
	}

	private static final class Answers implements Interaction {
		@Override
		public URI chooseToOpen(Shell shell, List<String> extensions) {
			return null;
		}

		@Override
		public URI chooseToSave(Shell shell, List<String> extensions, URI current) {
			return null;
		}

		@Override
		public Answer askToSave(Shell shell, String name) {
			return Answer.DISCARD;
		}

		@Override
		public void showError(Shell shell, String title, Diagnostic diagnostic) {
			// Not asked here.
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			return Decision.CONTINUE;
		}

		@Override
		public URI chooseShared(Shell shell, List<EDocumentEngine> engines) {
			return null;
		}

		@Override
		public boolean confirmRollback(Shell shell, String question) {
			return false;
		}
	}

	private static void settle() {
		Display display = Display.getCurrent();
		for (int i = 0; i < 20; i++) {
			while (display.readAndDispatch()) {
				// run pending refreshes
			}
		}
	}

	/** Runs the display until a condition holds, as other users' commits and locks arrive. */
	private static void await(BooleanSupplier condition, String what) throws InterruptedException {
		long until = System.currentTimeMillis() + 10_000;
		while (!condition.getAsBoolean() && System.currentTimeMillis() < until) {
			settle();
			Thread.sleep(50);
		}
		settle();
		assertTrue(condition.getAsBoolean(), what);
	}

	/** Shares a crew of Ann and Bo, and opens its diagram. */
	private DiagramEditor shareAndOpen() throws Exception {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		M.members(team).add(M.newPerson("Bo", "Ray", 40));
		Diagnostic created = document.createNew(uri, team);
		assertTrue(created.getSeverity() < Diagnostic.ERROR, created.getMessage());
		DiagramEditor editor = DiagramEditor.open(page, document, document.getRoot(), diagram);
		settle();
		return editor;
	}

	private EObject member(int index) {
		return M.members(document.getRoot()).get(index);
	}

	@Test
	void otherUsersCommitsUpdateTheDiagram() throws Exception {
		DiagramEditor editor = shareAndOpen();
		assertEquals(2, editor.getContent().nodes().size());

		other = theirs.open(uri, Map.of(), null);
		EObject theirAnn = M.members(other.getRoot()).get(0);
		EObject theirBo = M.members(other.getRoot()).get(1);
		// Cy comes with a buddy: CDO 4.28 can't notify a changed single reference to a class of a dynamic
		// model (it throws in CDONotificationBuilder), so the test doesn't change an existing one.
		EObject cy = M.newPerson("Cy", "Moss", 25);
		cy.eSet(M.personBuddy, theirAnn);
		other.getCommandStack().execute(AddCommand.create(other.getEditingDomain(), other.getRoot(),
				M.teamMembers, cy));
		other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), theirBo, M.personFirst, "Bob"));
		other.save(null, null);

		await(() -> editor.getContent().nodes().size() == 3, "their new member is shown");
		await(() -> editor.getContent().edges().size() == 1, "their new buddy line is shown");
		await(() -> "Bob Ray".equals(editor.getFigure(member(1)).getLabel().getText()), "their rename is shown");
		assertNotNull(editor.getLocation(member(2)), "placed by the layout");
		assertFalse(document.isDirty(), "their commits don't make mine dirty");
	}

	@Test
	void aNodeAnotherUserLockedIsReadOnlyUntilTheyRelease() throws Exception {
		DiagramEditor editor = shareAndOpen();
		EObject ann = member(0);
		EObject bo = member(1);
		assertFalse(editor.getFigure(ann).isReadOnly());

		other = theirs.open(uri, Map.of(), null);
		EObject theirAnn = M.members(other.getRoot()).get(0);
		other.getLocks().lock(List.of(theirAnn), null);
		await(() -> com.humanfactor.emf.vernacular.edit.VernacularCommands.refusalFor(ann) != null, "their lock reaches my model");
		await(() -> editor.getFigure(ann).isReadOnly(), "their lock reaches the diagram");

		NodeFigure figure = editor.getFigure(ann);
		assertEquals(org.eclipse.draw2d.ColorConstants.gray, figure.getLabel().getForegroundColor(), "a gray name");
		String toolTip = ((Label) figure.getToolTip()).getText();
		assertTrue(toolTip.contains("Locked by"), toolTip);
		assertFalse(editor.getFigure(bo).isReadOnly());
		assertFalse(editor.directEdit(ann), "no renaming in place");
		assertFalse(DiagramCommands.rename(document.getEditingDomain(), ann, "Anne").canExecute());
		assertFalse(DiagramCommands.connect(document.getEditingDomain(), diagram.edges().get(0), ann, bo).canExecute(),
				"no lines from it");
		assertTrue(DiagramCommands.connect(document.getEditingDomain(), diagram.edges().get(0), bo, ann).canExecute(),
				"lines to it change only the other object");
		Point before = editor.getLocation(ann);
		editor.move(ann, before.getTranslated(30, 30));
		assertEquals(before.getTranslated(30, 30), editor.getLocation(ann), "moving is layout, not the model");

		other.getLocks().unlock(List.of(theirAnn));
		await(() -> !editor.getFigure(ann).isReadOnly(), "editable once released");
		assertNotEquals(org.eclipse.draw2d.ColorConstants.gray, editor.getFigure(ann).getLabel().getForegroundColor());
		assertTrue(DiagramCommands.rename(document.getEditingDomain(), ann, "Anne").canExecute());
	}

	@Test
	void nodesShowTheObjectsStateAndThePositionsStayOutOfTheServer() throws Exception {
		DiagramEditor editor = shareAndOpen();
		EObject ann = member(0);
		Image plain = editor.getFigure(ann).getLabel().getIcon();

		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), ann, M.personAge, 31));
		shared.refresh();
		settle();
		assertEquals(Set.of(Overlay.CHANGED), shared.getStateLayers().get(0).getOverlays(ann));
		assertNotSame(plain, editor.getFigure(ann).getLabel().getIcon(), "the changed overlay");

		editor.move(ann, new Point(300, 200));
		Path file = editor.getPositions().getFile();
		assertEquals("diagrams", file.getParent().getFileName().toString(),
				"a shared model's layout is kept in the state folder");
		assertTrue(file.getFileName().toString().endsWith(".layout"));
		assertNull(document.getRoot().eResource().getResourceSet().getResources().stream()
				.filter(resource -> resource.getURI().toString().endsWith(".layout")).findFirst().orElse(null),
				"nor on the server");
	}
}
