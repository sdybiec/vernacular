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

import org.eclipse.emf.cdo.net4j.CDONet4jSession;
import org.eclipse.emf.cdo.util.CDOUtil;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.net4j.signal.ISignalProtocol;
import org.eclipse.net4j.signal.SignalCounter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

/**
 * How often opening a shared model asks the server. A model document looks at
 * every object of its model, so asking for them one at a time would make a
 * large model slow to open, the more so the farther away the server is.
 */
class SharedLoadingTest {

	/** Enough that asking for each object would show. */
	private static final int MANY = 300;
	/** What opening a model may take, however many objects it has. */
	private static final int FEW = 30;

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private EDocumentEngines mine;
	private EDocumentEngines theirs;
	private ModelDocument document;
	private SignalCounter requests;

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() throws Exception {
		server = new CdoTestServer("repo");
		mine = CdoTestServer.client();
		theirs = CdoTestServer.client();
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		// A document that stays open, so that the session is there to count on.
		URI small = server.uri("repo/Small.team");
		theirs.create(small, M.newTeam("Small"), null, null);
		EDocument open = mine.open(small, null, null);
		CDONet4jSession session = (CDONet4jSession) CDOUtil.getCDOObject(open.getRoot()).cdoView().getSession();
		requests = new SignalCounter((ISignalProtocol<?>) session.options().getNet4jProtocol());
	}

	@AfterEach
	void tearDown() {
		document.close();
		CdoTestServer.dispose(mine);
		CdoTestServer.dispose(theirs);
		server.close();
	}

	@Test
	void aModelWithPlainEmfClassesIsFetchedInOneGo() throws Exception {
		VernacularModel model = VernacularFactory.eINSTANCE.createVernacularModel();
		Palette palette = VernacularFactory.eINSTANCE.createPalette();
		model.setPalette(palette);
		for (int i = 0; i < MANY; i++) {
			PaletteColor color = VernacularFactory.eINSTANCE.createPaletteColor();
			color.setName("Color " + i);
			palette.getColors().add(color);
		}
		document = new ModelDocument(VernacularPackage.Literals.VERNACULAR_MODEL, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());

		open(server.uri("repo/Large.model"), model);

		assertEquals(MANY, ((VernacularModel) document.getRoot()).getPalette().getColors().size());
	}

	@Test
	void aModelWithCdosOwnClassesIsFetchedInAFewGoes() throws Exception {
		EObject team = M.newTeam("Large");
		for (int i = 0; i < MANY; i++) {
			M.members(team).add(M.newPerson("Ann", "Lee " + i, 30));
		}

		open(server.uri("repo/Large.team"), team);

		assertEquals(MANY, M.members(document.getRoot()).size());
	}

	/** Another user stores the model, and the document opens it. */
	private void open(URI uri, EObject root) throws Exception {
		theirs.create(uri, root, null, null);
		document.setEngines(mine);
		requests.clearCounts();

		Diagnostic opened = document.open(uri);

		assertSame(Diagnostic.OK_INSTANCE, opened, opened.getMessage());
		int count = requests.getSignals().stream().distinct().mapToInt(requests::getCountFor).sum();
		assertTrue(count > 0 && count <= FEW, "opening asked the server " + count + " times");
	}
}
