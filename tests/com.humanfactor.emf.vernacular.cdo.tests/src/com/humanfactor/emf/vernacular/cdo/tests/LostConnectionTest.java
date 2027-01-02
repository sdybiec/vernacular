/**
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.action.IAction;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentLocks.LockState;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine;
import com.humanfactor.emf.bindery.ui.EDocumentDisplayThread;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.BranchActions;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.DocumentBars;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

/** What a user of a shared model sees when the connection to its server is lost and comes back. */
@ExtendWith(NamedControls.class)
class LostConnectionTest {

	private static final TeamModel M = TeamModel.INSTANCE;
	private static final String LOST = "The connection to the server is lost. You can keep editing until it is back.";

	private final Display display = Display.getDefault();
	private CdoTestServer server;
	private EDocumentEngines mine;
	private EDocumentEngines theirs;
	private ModelDocument document;
	private DocumentActions actions;
	private SharedModels shared;
	private EDocument other;
	private Shell shell;
	private Text text;
	/** Two parts that show the model. */
	private DocumentBars bars;
	private DocumentBars second;
	private final List<String> heard = new ArrayList<>();

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() throws Exception {
		server = new CdoTestServer(true, false);
		mine = CdoTestServer.client();
		theirs = CdoTestServer.client();
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		document.setSharedEventExecutor(new EDocumentDisplayThread(display)); // as a workbench application does
		document.setEngines(mine);
		actions = new DocumentActions(document, () -> shell, List.of("team"), null);
		shared = SharedModels.install(document, actions);
		document.addListener(new DocumentListener() {
			@Override
			public void connectionChanged(ModelDocument changed) {
				assertSame(display, Display.getCurrent());
				heard.add(changed.isConnected() ? "back" : "lost");
			}

			@Override
			public void locksLost(ModelDocument changed, Collection<EObject> objects) {
				assertSame(display, Display.getCurrent());
				heard.add(objects.size() + " locks");
			}
		});
		URI uri = server.uri("repo/Crew.team");
		EObject team = M.newTeam("Crew");
		for (String name : List.of("Ann", "Ben", "Cleo", "Dana", "Eli")) {
			M.members(team).add(M.newPerson(name, "Lee", 30));
		}
		Diagnostic created = document.createNew(uri, team);
		assertTrue(created.getSeverity() < Diagnostic.ERROR, created.getMessage());
		other = theirs.open(uri, Map.of(), null);

		shell = new Shell(display);
		shell.setLayout(new FillLayout());
		bars = new DocumentBars(shell, null);
		bars.setDocument(document);
		text = new Text(bars.getBody(), SWT.MULTI);
		com.humanfactor.emf.vernacular.edit.ui.ControlNames.set(text, "Notes");
		second = new DocumentBars(shell, null);
		second.setDocument(document);
		shell.setSize(900, 300);
		shell.open();
		text.setFocus();
		settle(100);
	}

	@AfterEach
	void tearDown() throws Exception {
		shell.dispose();
		shared.dispose();
		actions.dispose();
		document.close();
		other.close(EDocument.UnsavedChanges.DISCARD, null, null);
		CdoTestServer.dispose(mine);
		CdoTestServer.dispose(theirs);
		server.close();
		settle(50);
	}

	private void settle(long millis) {
		long end = System.nanoTime() + millis * 1_000_000;
		while (System.nanoTime() < end) {
			if (!display.readAndDispatch()) {
				sleep();
			}
		}
	}

	private static void sleep() {
		try {
			Thread.sleep(5);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}

	private void await(BooleanSupplier condition, String what) {
		long end = System.nanoTime() + 40_000_000_000L;
		while (!condition.getAsBoolean()) {
			assertTrue(System.nanoTime() < end, what);
			if (!display.readAndDispatch()) {
				sleep();
			}
		}
		settle(50);
	}

	private void checkOnlyWhenAsked() {
		((CdoDocumentEngine) mine.findEngine("cdo").orElseThrow()).setCheckInterval(Duration.ZERO);
	}

	private List<EObject> crew() {
		return List.copyOf(M.members(document.getRoot()));
	}

	private void rename(EObject person, String name) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), person, M.personFirst, name));
	}

	private static Link link(Control in) {
		if (in instanceof Link link) {
			return link;
		}
		if (in instanceof Composite composite) {
			for (Control child : composite.getChildren()) {
				Link found = link(child);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private void follow(DocumentBars in, String label) {
		Link link = link(in.getBody().getParent());
		String at = link.getText();
		int end = at.indexOf("\">" + label + "</a>");
		assertTrue(end > 0, at);
		Event event = new Event();
		event.text = at.substring(at.lastIndexOf("\"", end - 1) + 1, end);
		link.notifyListeners(SWT.Selection, event);
	}

	private void lock(EObject... objects) {
		assertNull(shared.getLockAction().whyDisabled(List.of(objects)));
		shared.getLockAction().perform(document.getEditingDomain(), List.of(objects));
		for (EObject object : objects) {
			assertEquals(LockState.YOURS, document.getEDocument().getLocks().getLockState(object));
		}
	}

	@Test
	void aShortInterruptionShowsNothing() {
		server.disconnect();
		await(() -> heard.contains("lost"), "hears of it");
		server.reconnect();
		await(() -> heard.contains("back"), "Bindery connects again");
		assertNull(bars.getConnectionText());
		settle(DocumentBars.DELAY + 300);
		assertNull(bars.getConnectionText());
		assertEquals(List.of("lost", "back"), heard);
	}

	@Test
	void theBarShowsWhileTheUserGoesOnEditing() throws Exception {
		server.disconnect();
		await(() -> heard.contains("lost"), "hears of it");
		await(() -> bars.getConnectionText() != null, "the bar shows");

		assertEquals(LOST, bars.getConnectionText());
		assertEquals(LOST, second.getConnectionText());
		assertTrue(link(shell).getText().startsWith(LOST), link(shell).getText());
		assertTrue(link(shell).getSize().y > 0);
		if (shell == display.getActiveShell()) {
			assertSame(text, display.getFocusControl(), "the bar doesn't take the focus");
		}
		rename(crew().get(0), "Anna");
		assertTrue(shared.getCommitAction().isEnabled());
		assertTrue(shared.getRollbackAction().isEnabled());

		server.reconnect();
		await(() -> bars.getConnectionText() == null, "the bar goes");
		assertNull(second.getConnectionText());
		shared.getCommitAction().run();
		assertFalse(document.isDirty());
	}

	@Test
	void commandsThatNeedTheServerSayWhyTheyAreDisabled() {
		BranchActions branches = BranchActions.of(document);
		List<IAction> needy = List.of(shared.getHistoryAction(), branches.getSwitchBranchAction(),
				branches.getNewBranchAction(), branches.getMergeBranchAction());
		needy.forEach(action -> assertTrue(action.isEnabled(), action.getText()));
		List<EObject> ann = List.of(crew().get(0));

		server.disconnect();
		await(() -> heard.contains("lost"), "hears of it");

		String reason = "The connection to the server of Crew is lost.";
		for (IAction action : needy) {
			assertFalse(action.isEnabled(), action.getText());
			assertEquals(reason, action.getToolTipText(), action.getText());
		}
		assertEquals(reason, shared.getLockAction().whyDisabled(ann));
		assertEquals(reason, shared.getUnlockAction().whyDisabled(ann));

		server.reconnect();
		await(() -> heard.contains("back"), "connected again");
		needy.forEach(action -> assertTrue(action.isEnabled(), action.getText()));
		assertNull(shared.getLockAction().whyDisabled(ann));
	}

	@Test
	void connectNowTriesAtOnceWithoutHoldingUpTheWindow() {
		checkOnlyWhenAsked();
		server.disconnect();
		await(() -> bars.getConnectionText() != null, "the bar shows");

		follow(bars, "Connect Now");
		assertEquals("Connecting to the server...", bars.getConnectionText());
		await(() -> !"Connecting to the server...".equals(bars.getConnectionText()), "it gives up");
		assertEquals("The server couldn't be reached, or didn't accept the sign-in. You can keep editing until the "
				+ "connection is back.", bars.getConnectionText());
		assertEquals(List.of("lost"), heard);

		server.reconnect();
		settle(500);
		assertFalse(document.isConnected(), "nothing else connects it in this test");
		await(() -> {
			String shown = bars.getConnectionText();
			if (shown != null && !shown.equals("Connecting to the server...")) {
				// Bindery lets go of a connection on which it can't bring the model up to date. It would try again by itself
				// if this test let it.
				follow(bars, "Connect Now");
			}
			return bars.getConnectionText() == null;
		}, "connected");
		assertNull(second.getConnectionText());
		assertTrue(document.isConnected());
		assertTrue(server.sessions() <= 2, () -> "one for each user: " + server.sessions());
	}

	/** Drops the connection, lets the other user do something, and connects again. */
	private void meanwhile(Runnable theirs) {
		checkOnlyWhenAsked();
		server.disconnect();
		await(() -> heard.contains("lost"), "hears of it");
		server.reconnect();
		theirs.run();
		// Now Bindery may connect again by itself.
		((CdoDocumentEngine) mine.findEngine("cdo").orElseThrow()).setCheckInterval(CdoDocumentEngine.DEFAULT_CHECK_INTERVAL);
		await(() -> heard.contains("back"), "connected again");
	}

	private void theyRename(int... people) {
		for (int person : people) {
			other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(),
					M.members(other.getRoot()).get(person), M.personLast, "Kay"));
		}
		save();
	}

	private void theyDeleteTheFirst() {
		Command remove = RemoveCommand.create(other.getEditingDomain(), other.getRoot(), M.teamMembers,
				M.members(other.getRoot()).get(0));
		assertTrue(remove.canExecute());
		other.getCommandStack().execute(remove);
	}

	/** Again while the server hasn't released this user's locks yet, which it does just after their session ended. */
	private void save() {
		long end = System.nanoTime() + 20_000_000_000L;
		while (true) {
			try {
				other.save(null, null);
				return;
			} catch (EDocumentException e) {
				if (e.getError() != EDocumentError.LOCKED || System.nanoTime() > end) {
					throw new IllegalStateException(e);
				}
				sleep();
			}
		}
	}

	@Test
	void aLockNobodyElseWantedIsTakenAgain() {
		lock(crew().get(0));
		meanwhile(() -> {
		});
		settle(500);
		assertEquals(List.of("lost", "back"), heard);
		assertNull(bars.getLocksText());
		assertEquals(LockState.YOURS, document.getEDocument().getLocks().getLockState(crew().get(0)));
	}

	@Test
	void aLostLockStaysNamedUntilTheUserClosesTheBar() {
		List<EObject> crew = crew();
		lock(crew.get(0), crew.get(1));
		meanwhile(() -> theyRename(1));
		await(() -> bars.getLocksText() != null, "the bar shows");

		String ben = label(crew.get(1));
		assertEquals("You no longer have the lock on " + ben + ". Another user locked or changed it while the connection "
				+ "was lost.", bars.getLocksText());
		assertEquals(List.of(crew.get(1)), document.getLostLocks());
		settle(DocumentBars.DELAY + 300);
		assertEquals(bars.getLocksText(), second.getLocksText());
		assertNull(bars.getConnectionText());

		follow(second, "Close");
		assertNull(second.getLocksText());
		assertNull(bars.getLocksText(), "in every part");
		assertEquals(List.of(), document.getLostLocks());
	}

	@Test
	void theFirstThreeLostLocksAreNamedAndTheOthersCounted() {
		List<EObject> crew = crew();
		lock(crew.toArray(EObject[]::new));
		meanwhile(() -> {
			theyDeleteTheFirst();
			theyRename(0, 1, 2, 3);
		});
		await(() -> bars.getLocksText() != null, "the bar shows");

		assertEquals(5, document.getLostLocks().size());
		assertTrue(bars.getLocksText().startsWith("You no longer have the locks on " + label(crew.get(1)) + ", "
				+ label(crew.get(2)) + ", " + label(crew.get(3)) + " and 2 more. "), bars.getLocksText());
		document.close();
		assertNull(bars.getLocksText(), "with the model");
	}

	@Test
	void lostLocksOfDeletedObjectsAreToldWithoutNames() {
		lock(crew().get(0));
		meanwhile(() -> {
			theyDeleteTheFirst();
			save();
		});
		await(() -> bars.getLocksText() != null, "the bar shows");
		assertEquals("Other users deleted objects you had locked while the connection was lost.", bars.getLocksText());
		follow(bars, "Close");
		assertNull(bars.getLocksText());
	}

	private String label(EObject object) {
		var labels = new com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider(document.getLabelAdapterFactory());
		try {
			return labels.getText(object);
		} finally {
			labels.dispose();
		}
	}
}
