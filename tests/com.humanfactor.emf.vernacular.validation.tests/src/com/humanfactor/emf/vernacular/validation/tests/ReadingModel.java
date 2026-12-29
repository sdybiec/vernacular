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

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.FeatureMap;
import org.eclipse.emf.ecore.util.FeatureMapUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;

/**
 * A shelf of works and a reading list that mixes them in one order, from
 * {@code reading.ecore}, which the browser's tests read too: its feature map
 * {@code items} keeps {@code books} (at least one), {@code recordings} and
 * {@code extras}, a book at most.
 */
public final class ReadingModel {

	public final EPackage ePackage;
	public final EClass shelf;
	public final EClass work;
	public final EClass readingList;
	public final EStructuralFeature items;
	public final EStructuralFeature books;
	public final EStructuralFeature recordings;
	public final EStructuralFeature extras;

	/** The shelf, with the books Emma, Persuasion and Ulysses, the recordings Aida and Tosca, and the list. */
	public final EObject root;
	public final EObject emma;
	public final EObject persuasion;
	public final EObject ulysses;
	public final EObject aida;
	public final EObject tosca;
	/** The list: Emma, Aida and Persuasion. */
	public final EObject list;

	public ReadingModel() {
		XMIResourceImpl resource = new XMIResourceImpl(URI.createURI("memory:/reading.ecore"));
		try (InputStream in = ReadingModel.class.getResourceAsStream("reading.ecore")) {
			resource.load(in, null);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		ePackage = (EPackage) resource.getContents().get(0);
		shelf = (EClass) ePackage.getEClassifier("Shelf");
		work = (EClass) ePackage.getEClassifier("Work");
		readingList = (EClass) ePackage.getEClassifier("ReadingList");
		items = readingList.getEStructuralFeature("items");
		books = readingList.getEStructuralFeature("books");
		recordings = readingList.getEStructuralFeature("recordings");
		extras = readingList.getEStructuralFeature("extras");
		root = EcoreUtil.create(shelf);
		emma = work("Book", "Emma");
		persuasion = work("Book", "Persuasion");
		ulysses = work("Book", "Ulysses");
		aida = work("Recording", "Aida");
		tosca = work("Recording", "Tosca");
		list = EcoreUtil.create(readingList);
		list.eSet(readingList.getEStructuralFeature("title"), "Summer");
		list(root, shelf.getEStructuralFeature("lists")).add(list);
		map().addAll(List.of(entry(books, emma), entry(recordings, aida), entry(books, persuasion)));
	}

	private EObject work(String eClass, String title) {
		EObject made = EcoreUtil.create((EClass) ePackage.getEClassifier(eClass));
		made.eSet(work.getEStructuralFeature("title"), title);
		list(root, shelf.getEStructuralFeature("works")).add(made);
		return made;
	}

	public FeatureMap map() {
		return (FeatureMap) list.eGet(items);
	}

	public static FeatureMap.Entry entry(EStructuralFeature feature, Object value) {
		return FeatureMapUtil.createEntry(feature, value);
	}

	@SuppressWarnings("unchecked")
	private static EList<EObject> list(EObject owner, EStructuralFeature feature) {
		return (EList<EObject>) owner.eGet(feature);
	}

	/** What the map holds, as in "books Emma". */
	public List<String> contents() {
		List<String> contents = new ArrayList<>();
		for (FeatureMap.Entry entry : map()) {
			contents.add(entry.getEStructuralFeature().getName() + " "
					+ ((EObject) entry.getValue()).eGet(work.getEStructuralFeature("title")));
		}
		return contents;
	}
}
