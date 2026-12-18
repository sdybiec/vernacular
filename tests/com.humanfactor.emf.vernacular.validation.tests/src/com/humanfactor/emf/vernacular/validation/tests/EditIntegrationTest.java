/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.ComposedImage;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ItemProviderAdapter;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.validation.edit.ItemProviderLabels;
import com.humanfactor.emf.vernacular.validation.edit.ValidationDecoratorAdapterFactory;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

class EditIntegrationTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private VernacularValidator validator;
	private ValidationTracker tracker;
	private ValidationDecoratorAdapterFactory decorated;
	private EObject library;
	private EObject dune;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		validator = new VernacularValidator(new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rules.notBlank("title", m.bookTitle))));
		validator.setStructuralChecks(false);
		validator.setLabels(new ItemProviderLabels(itemProviders));
		tracker = new ValidationTracker(validator::validate);
		decorated = new ValidationDecoratorAdapterFactory(itemProviders, tracker);
		library = m.newLibrary("City");
		dune = m.newBook("Dune");
		m.books(library).add(dune);
		tracker.track(library);
	}

	private Object image(Object element) {
		return ((IItemLabelProvider) decorated.adapt(element, IItemLabelProvider.class)).getImage(element);
	}

	@Test
	void editorValidationFollowsTheWholeDomain() {
		AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(itemProviders,
				new org.eclipse.emf.common.command.BasicCommandStack());
		org.eclipse.emf.ecore.resource.Resource resource = domain.getResourceSet()
				.createResource(org.eclipse.emf.common.util.URI.createURI("memory:/city.xmi"));
		EObject city = m.newLibrary("City");
		EObject emma = m.newBook("");
		m.books(city).add(emma);
		resource.getContents().add(city);

		// The root's severity changes while tracking starts; its tree parent is the resource.
		EditorValidation validation = new EditorValidation(domain, new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rules.notBlank("title", m.bookTitle))));
		ValidationTracker editorTracker = validation.getAdapter(ValidationTracker.class);
		assertEquals(Diagnostic.ERROR, editorTracker.getSeverity(city));
		assertSame(validation, validation.getAdapter(EditorValidation.class));
		assertSame(validation.getValidator(), validation.getAdapter(VernacularValidator.class));
		assertNull(validation.getAdapter(String.class));
		IItemLabelProvider labels = (IItemLabelProvider) validation.getAdapterFactory().adapt(emma,
				IItemLabelProvider.class);
		assertTrue(labels.getImage(emma) instanceof ComposedImage, "overlay on the invalid book");

		emma.eSet(m.bookTitle, "Emma");
		assertEquals(Diagnostic.OK, editorTracker.getSeverity(city));

		validation.dispose();
		emma.eSet(m.bookTitle, "");
		assertEquals(Diagnostic.OK, editorTracker.getSeverity(city), "no longer tracking");
	}

	@Test
	void messagesUseItemProviderWords() {
		ItemProviderLabels labels = new ItemProviderLabels(itemProviders);
		String featureLabel = labels.featureLabel(dune, m.bookTitle);
		String objectLabel = labels.objectLabel(dune);
		IItemLabelProvider provider = (IItemLabelProvider) itemProviders.adapt(dune, IItemLabelProvider.class);
		assertEquals(provider.getText(dune), objectLabel);
		assertNotNull(featureLabel);

		dune.eSet(m.bookTitle, "");
		List<RuleDiagnostic> problems = RuleDiagnostic.collect(tracker.getDiagnostic(dune));
		assertEquals(featureLabel + " must not be blank.", problems.get(0).getMessage());
	}

	@Test
	void iconsGetAnOverlayOnlyWhenSomethingIsWrong() {
		Object plain = image(dune);
		assertTrue(!(plain instanceof ComposedImage) || plain.equals(itemProviderImage(dune)));

		dune.eSet(m.bookTitle, "");
		Object withOverlay = image(dune);
		ComposedImage composed = assertInstanceOf(ComposedImage.class, withOverlay);
		assertEquals(List.of(itemProviderImage(dune), decorated.getOverlay(Diagnostic.ERROR)), composed.getImages());

		ComposedImage libraryImage = assertInstanceOf(ComposedImage.class, image(library), "parents show it too");
		assertSame(decorated.getOverlay(Diagnostic.ERROR), libraryImage.getImages().get(1));
		assertNotNull(decorated.getOverlay(Diagnostic.ERROR), "overlay icon is packaged");
	}

	@Test
	void viewersAreToldToRefreshLabelsWhenSeverityChanges() {
		List<Object> refreshed = new ArrayList<>();
		decorated.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				refreshed.add(viewer.getElement());
			}
		});
		dune.eSet(m.bookTitle, "");
		assertTrue(refreshed.contains(dune), "the book");
		assertTrue(refreshed.contains(library), "and its library");
	}

	@Test
	void intermediariesShowTheWorstSeverityOfTheirChildren() {
		EObject blank = m.newBook("");
		m.books(library).add(blank);
		Group group = new Group(itemProviders, List.of(dune, blank));
		assertEquals(Diagnostic.ERROR, decorated.getSeverity(group));
		assertInstanceOf(ComposedImage.class, image(group));

		blank.eSet(m.bookTitle, "Emma");
		assertEquals(Diagnostic.OK, decorated.getSeverity(group));
	}

	@Test
	void disposingStopsListening() {
		decorated.dispose();
		List<Object> refreshed = new ArrayList<>();
		decorated.addListener(refreshed::add);
		dune.eSet(m.bookTitle, "");
		assertEquals(List.of(), refreshed);
	}

	private Object itemProviderImage(EObject object) {
		return ((IItemLabelProvider) itemProviders.adapt(object, IItemLabelProvider.class)).getImage(object);
	}

	/** A non-model grouping node, as generated for intermediaries. */
	static final class Group extends ItemProviderAdapter implements ITreeItemContentProvider, IItemLabelProvider {
		private final List<EObject> children;

		Group(AdapterFactory adapterFactory, List<EObject> children) {
			super(adapterFactory);
			this.children = children;
		}

		@Override
		public Collection<?> getChildren(Object object) {
			return children;
		}

		@Override
		public Object getImage(Object object) {
			return "group-icon";
		}

		@Override
		public String getText(Object object) {
			return "Books";
		}
	}
}
