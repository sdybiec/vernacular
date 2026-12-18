/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.provider.ComposedImage;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Partition;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.validation.edit.ItemProviderLabels;
import com.humanfactor.emf.vernacular.validation.edit.ValidationDecoratorAdapterFactory;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Validation overlays on top of a presentation, as an editor sets them up. */
class PresentationValidationTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ComposedAdapterFactory itemProviders;
	private PresentationAdapterFactory presentation;
	private EditorValidation validation;
	private EObject library;
	private EObject dune;
	private EObject untitled;

	@BeforeEach
	void setUp() {
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		presentation = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.book, "{title}").partition(m.libraryBooks, 1));
		VernacularEditingDomain domain = new VernacularEditingDomain(presentation, new BasicCommandStack(),
				DeletionRules.clearAll());
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/city.xmi"));
		library = m.newLibrary("City");
		dune = m.newBook("Dune");
		untitled = m.newBook("");
		m.books(library).addAll(List.of(dune, untitled));
		resource.getContents().add(library);
		validation = new EditorValidation(domain, new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rules.notBlank("title", m.bookTitle))));
	}

	@AfterEach
	void tearDown() {
		validation.dispose();
		presentation.dispose();
		itemProviders.dispose();
	}

	private List<Object> children(Object object) {
		ITreeItemContentProvider tree = (ITreeItemContentProvider) validation.getAdapterFactory().adapt(object,
				ITreeItemContentProvider.class);
		return new ArrayList<>(tree.getChildren(object));
	}

	private IItemLabelProvider labels(Object object) {
		return (IItemLabelProvider) validation.getAdapterFactory().adapt(object, IItemLabelProvider.class);
	}

	private boolean hasOverlay(Object object) {
		return labels(object).getImage(object) instanceof ComposedImage;
	}

	@Test
	void groupsAndPartitionsShowTheWorstProblemBelowThem() {
		List<Object> nodes = children(library);
		FeatureGroup writers = assertInstanceOf(FeatureGroup.class, nodes.get(0));
		FeatureGroup books = assertInstanceOf(FeatureGroup.class, nodes.get(1));
		assertEquals("Books", labels(books).getText(books), "labels pass through both decorators");
		List<Object> partitions = children(books);
		assertInstanceOf(Partition.class, partitions.get(1));

		assertTrue(hasOverlay(library));
		assertTrue(hasOverlay(books));
		assertFalse(hasOverlay(writers));
		assertFalse(hasOverlay(partitions.get(0)), "only Dune: nothing wrong");
		assertTrue(hasOverlay(partitions.get(1)));
		assertTrue(hasOverlay(untitled));
		assertEquals(Diagnostic.ERROR, validation.getTracker().getSeverity(library));
	}

	@Test
	void severityChangesUpdateTheNodesAboveTheObject() {
		List<Object> partitions = children(children(library).get(1));
		List<Object> updated = new ArrayList<>();
		((org.eclipse.emf.edit.provider.IChangeNotifier) validation.getAdapterFactory()).addListener(n -> {
			if (n instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
		dune.eSet(m.bookTitle, " ");
		assertTrue(updated.contains(dune), String.valueOf(updated));
		assertTrue(updated.contains(partitions.get(0)), String.valueOf(updated));
		assertTrue(updated.contains(children(library).get(1)), String.valueOf(updated));
		assertTrue(hasOverlay(partitions.get(0)));
	}

	@Test
	void problemsUseThePresentationsLabels() {
		ItemProviderLabels labels = new ItemProviderLabels(presentation);
		assertEquals("Dune", labels.objectLabel(dune));
	}

	@Test
	void theProblemOverlayAndDeclaredDecoratorsShareCornersByPriority() {
		presentation.getPresentation().decorate(m.book, "title", "titled", Corner.TOP_RIGHT, 0).decorate(m.book,
				book -> true, "flag", Corner.BOTTOM_LEFT, 500);
		ValidationDecoratorAdapterFactory overlays = (ValidationDecoratorAdapterFactory) validation.getAdapterFactory();
		Object error = overlays.getOverlay(Diagnostic.ERROR);

		DecoratedImage untitledImage = assertInstanceOf(DecoratedImage.class, labels(untitled).getImage(untitled));
		assertEquals(Map.of(Corner.BOTTOM_LEFT, new Decoration("flag", Corner.BOTTOM_LEFT, 500)),
				untitledImage.getDecorations(), "the flag outranks the overlay in its corner");
		assertEquals(Corner.BOTTOM_LEFT, overlays.getOverlayCorner());

		overlays.setOverlayCorner(Corner.TOP_LEFT, 100);
		untitledImage = assertInstanceOf(DecoratedImage.class, labels(untitled).getImage(untitled));
		assertEquals(Map.of(Corner.BOTTOM_LEFT, new Decoration("flag", Corner.BOTTOM_LEFT, 500), Corner.TOP_LEFT,
				new Decoration(error, Corner.TOP_LEFT, 100)), untitledImage.getDecorations());
		DecoratedImage duneImage = assertInstanceOf(DecoratedImage.class, labels(dune).getImage(dune));
		assertEquals(Map.of(Corner.BOTTOM_LEFT, new Decoration("flag", Corner.BOTTOM_LEFT, 500), Corner.TOP_RIGHT,
				new Decoration("titled", Corner.TOP_RIGHT, 0)), duneImage.getDecorations(), "nothing wrong with Dune");
	}
}
