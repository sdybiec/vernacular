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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.ui.EDocumentDisplayThread;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider;
import com.humanfactor.emf.vernacular.edit.ui.ModelTreeViewer;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable;
import com.humanfactor.emf.vernacular.edit.ui.table.TableColumns;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

/**
 * Another user commits without a pause while a tree, a table and a form show
 * the same model and the window commits too. The changes come in on the
 * display's thread, between the views' own work.
 */
class SharedUnderLoadTest {

	/** How long each test goes on, in milliseconds. */
	private static final long MILLIS = 8_000;
	/** Between the other user's commits, or the window never gets to the end of what arrives. */
	private static final int PAUSE = 30;
	private static final int MANY = 100;

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private EDocumentEngines mine;
	private EDocumentEngines theirs;
	private ModelDocument document;
	private Shell shell;
	private ObjectFormPane form;
	/** The longest commit from the window, in milliseconds. */
	private long longest;

	/** What went wrong, on any thread. */
	private final ConcurrentLinkedQueue<String> problems = new ConcurrentLinkedQueue<>();
	private final ILogListener log = (status, plugin) -> {
		if (status.getSeverity() == IStatus.ERROR) {
			problems.add(status.getMessage() + "\n" + stack(status.getException()));
		}
	};

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() {
		server = new CdoTestServer();
		mine = CdoTestServer.client();
		theirs = CdoTestServer.client();
		Platform.addLogListener(log);
	}

	@AfterEach
	void tearDown() {
		Platform.removeLogListener(log);
		if (shell != null) {
			if (form != null) {
				form.dispose();
			}
			shell.dispose();
		}
		if (document != null) {
			document.close();
		}
		CdoTestServer.dispose(mine);
		CdoTestServer.dispose(theirs);
		server.close();
	}

	@Test
	void aModelWithPlainEmfClasses() throws Exception {
		VernacularModel model = VernacularFactory.eINSTANCE.createVernacularModel();
		Palette palette = VernacularFactory.eINSTANCE.createPalette();
		model.setPalette(palette);
		for (int i = 0; i < MANY; i++) {
			palette.getColors().add(color("Color " + i));
		}
		goOn(model, VernacularPackage.Literals.PALETTE__COLORS, VernacularPackage.Literals.PALETTE_COLOR__NAME);
	}

	@Test
	void aModelWithCdosOwnClasses() throws Exception {
		EObject team = M.newTeam("Large");
		for (int i = 0; i < MANY; i++) {
			M.members(team).add(M.newPerson("Ann", "Lee " + i, 30));
		}
		goOn(team, M.teamMembers, M.personLast);
	}

	private static PaletteColor color(String name) {
		PaletteColor color = VernacularFactory.eINSTANCE.createPaletteColor();
		color.setName(name);
		return color;
	}

	/** The object that has the list: the root, or the only child of it. */
	private static EObject owner(EObject root, EReference list) {
		return list.getEContainingClass().isInstance(root) ? root : root.eContents().get(0);
	}

	@SuppressWarnings("unchecked")
	private static EList<EObject> list(EObject root, EReference list) {
		return (EList<EObject>) owner(root, list).eGet(list);
	}

	private void goOn(EObject root, EReference list, EAttribute name) throws Exception {
		URI uri = server.uri("repo/Load.model");
		EDocument other = theirs.create(uri, root, null, null);
		Display display = Display.getDefault();
		document = new ModelDocument(root.eClass(), new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		document.setEngines(mine);
		document.setSharedEventExecutor(new EDocumentDisplayThread(display)); // as an application's window does
		Diagnostic opened = document.open(uri);
		assertSame(Diagnostic.OK_INSTANCE, opened, opened.getMessage());

		shell = new Shell(display);
		shell.setLayout(new FillLayout());
		TreeViewer tree = new ModelTreeViewer(shell, SWT.MULTI | SWT.V_SCROLL);
		tree.setContentProvider(new AdapterFactoryContentProvider(document.getEditingDomain().getAdapterFactory()));
		ModelLabelProvider.install(tree, document.getLabelAdapterFactory());
		tree.setInput(document.getRoot().eResource());
		ModelTable table = new ModelTable(shell, document.getEditingDomain(), document.getLabelAdapterFactory(),
				TableColumns.fromAnnotations().getColumns(list.getEReferenceType()));
		table.setInput(owner(document.getRoot(), list), list);
		form = new ObjectFormPane(shell);
		shell.setSize(1200, 800);
		shell.open();

		long until = System.currentTimeMillis() + MILLIS;
		AtomicInteger commits = new AtomicInteger();
		FutureTask<Void> changing = new FutureTask<>(() -> {
			for (Random random = new Random(1); System.currentTimeMillis() < until;) {
				change(other, list, name, random, commits.incrementAndGet());
				other.save(null, null);
				Thread.sleep(PAUSE);
			}
			return null;
		});
		new Thread(changing, "Other user").start();

		int rounds = 0;
		for (; !changing.isDone(); rounds++) {
			int round = rounds;
			read(() -> tree.expandAll());
			read(() -> {
				List<EObject> rows = list(document.getRoot(), list);
				if (!rows.isEmpty()) {
					form.show(document, rows.get(round % rows.size()));
				}
			});
			read(() -> tree.refresh());
			read(() -> table.getViewer().refresh());
			read(() -> document.getRoot().eAllContents().forEachRemaining(each -> each.eGet(each.eClass().getEStructuralFeature(0))));
			read(SharedUnderLoadTest::settle);
			if (round % 10 == 9) {
				long start = System.nanoTime();
				read(() -> {
					EObject one = list(document.getRoot(), list).get(0); // which the other user leaves alone
					document.getEditingDomain().getCommandStack()
							.execute(SetCommand.create(document.getEditingDomain(), one, name, "Mine " + round));
					Diagnostic saved = document.save();
					assertTrue(saved.getSeverity() < Diagnostic.ERROR, saved::getMessage);
				});
				longest = Math.max(longest, (System.nanoTime() - start) / 1_000_000);
			}
		}
		changing.get();
		long limit = System.currentTimeMillis() + 10_000;
		while (!names(other.getRoot(), list, name).equals(names(document.getRoot(), list, name))
				&& System.currentTimeMillis() < limit) {
			read(SharedUnderLoadTest::settle);
			Thread.sleep(20);
		}
		List<Object> last = names(other.getRoot(), list, name);
		read(SharedUnderLoadTest::settle);
		System.out.println("LOAD " + root.eClass().getName() + ": " + commits + " commits by the other user, " + rounds
				+ " rounds, longest commit here " + longest + " ms");
		assertEquals(List.of(), List.copyOf(problems));
		assertTrue(rounds > 3 && commits.get() > 10, "both were busy");
		assertTrue(longest < 5_000, () -> "a commit took " + longest + " ms");
		assertEquals(last, names(document.getRoot(), list, name));
		assertEquals(last.size(), rows(tree, owner(document.getRoot(), list)), "the tree");
		assertEquals(last.size(), table.getViewer().getTable().getItemCount(), "the table");
	}

	private static void settle() {
		for (int i = 0; i < 200 && Display.getCurrent().readAndDispatch(); i++) {
			// Keep going, but not for as long as changes arrive.
		}
	}

	/** A view's work, whose exceptions the workbench would log. */
	private void read(Runnable work) {
		try {
			work.run();
		} catch (RuntimeException e) {
			problems.add("In a view\n" + stack(e));
		}
	}

	private static String stack(Throwable thrown) {
		if (thrown == null) {
			return "";
		}
		StringWriter text = new StringWriter();
		thrown.printStackTrace(new PrintWriter(text));
		return text.toString();
	}

	private static List<Object> names(EObject root, EReference list, EAttribute name) {
		return list(root, list).stream().map(each -> each.eGet(name)).toList();
	}

	private static int rows(TreeViewer tree, EObject owner) {
		List<TreeItem> items = new ArrayList<>(List.of(tree.getTree().getItems()));
		for (int i = 0; i < items.size(); i++) {
			if (items.get(i).getData() == owner) {
				return (int) Stream.of(items.get(i).getItems()).filter(item -> item.getData() != null).count();
			}
			items.addAll(List.of(items.get(i).getItems()));
		}
		return -1;
	}

	private static void change(EDocument document, EReference list, EAttribute name, Random random, int number) {
		EditingDomain domain = document.getEditingDomain();
		EObject owner = owner(document.getRoot(), list);
		EList<EObject> all = list(document.getRoot(), list);
		for (int i = 0; i < 5; i++) {
			EObject one = all.get(other(random, all));
			domain.getCommandStack().execute(switch (random.nextInt(4)) {
			case 0 -> {
				EObject added = EcoreUtil.create(list.getEReferenceType());
				added.eSet(name, "New " + number + "." + i);
				yield AddCommand.create(domain, owner, list, added, other(random, all));
			}
			case 1 -> all.size() > MANY / 2 ? RemoveCommand.create(domain, owner, list, one)
					: SetCommand.create(domain, one, name, "Kept " + number);
			case 2 -> MoveCommand.create(domain, owner, list, one, other(random, all));
			default -> SetCommand.create(domain, one, name, "Changed " + number);
			});
		}
	}

	/** A place in the list after the first, whose object the window changes. */
	private static int other(Random random, List<?> all) {
		return 1 + random.nextInt(all.size() - 1);
	}
}
