/**
 * Copyright (c) 2026 Vernacular contributors.
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 * 
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.catalog;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.eclipse.emf.common.util.Enumerator;

/**
 * <!-- begin-user-doc -->
 * A representation of the literals of the enumeration '<em><b>Medium</b></em>',
 * and utility methods for working with them.
 * <!-- end-user-doc -->
 * <!-- begin-model-doc -->
 * What a recording is on.
 * <!-- end-model-doc -->
 * @see com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage#getMedium()
 * @model
 * @generated
 */
public enum Medium implements Enumerator {
	/**
	 * The '<em><b>Disc</b></em>' literal object.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #DISC_VALUE
	 * @generated
	 * @ordered
	 */
	DISC(0, "Disc", "Disc"),

	/**
	 * The '<em><b>Tape</b></em>' literal object.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #TAPE_VALUE
	 * @generated
	 * @ordered
	 */
	TAPE(1, "Tape", "Tape"),

	/**
	 * The '<em><b>Vinyl</b></em>' literal object.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #VINYL_VALUE
	 * @generated
	 * @ordered
	 */
	VINYL(2, "Vinyl", "Vinyl"),

	/**
	 * The '<em><b>Download</b></em>' literal object.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #DOWNLOAD_VALUE
	 * @generated
	 * @ordered
	 */
	DOWNLOAD(3, "Download", "Download");

	/**
	 * The '<em><b>Disc</b></em>' literal value.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #DISC
	 * @model name="Disc"
	 * @generated
	 * @ordered
	 */
	public static final int DISC_VALUE = 0;

	/**
	 * The '<em><b>Tape</b></em>' literal value.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #TAPE
	 * @model name="Tape"
	 * @generated
	 * @ordered
	 */
	public static final int TAPE_VALUE = 1;

	/**
	 * The '<em><b>Vinyl</b></em>' literal value.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #VINYL
	 * @model name="Vinyl"
	 * @generated
	 * @ordered
	 */
	public static final int VINYL_VALUE = 2;

	/**
	 * The '<em><b>Download</b></em>' literal value.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #DOWNLOAD
	 * @model name="Download"
	 * @generated
	 * @ordered
	 */
	public static final int DOWNLOAD_VALUE = 3;

	/**
	 * An array of all the '<em><b>Medium</b></em>' enumerators.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static final Medium[] VALUES_ARRAY =
		new Medium[] {
			DISC,
			TAPE,
			VINYL,
			DOWNLOAD,
		};

	/**
	 * A public read-only list of all the '<em><b>Medium</b></em>' enumerators.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public static final List<Medium> VALUES = Collections.unmodifiableList(Arrays.asList(VALUES_ARRAY));

	/**
	 * Returns the '<em><b>Medium</b></em>' literal with the specified literal value.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param literal the literal.
	 * @return the matching enumerator or <code>null</code>.
	 * @generated
	 */
	public static Medium get(String literal) {
		for (int i = 0; i < VALUES_ARRAY.length; ++i) {
			Medium result = VALUES_ARRAY[i];
			if (result.toString().equals(literal)) {
				return result;
			}
		}
		return null;
	}

	/**
	 * Returns the '<em><b>Medium</b></em>' literal with the specified name.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param name the name.
	 * @return the matching enumerator or <code>null</code>.
	 * @generated
	 */
	public static Medium getByName(String name) {
		for (int i = 0; i < VALUES_ARRAY.length; ++i) {
			Medium result = VALUES_ARRAY[i];
			if (result.getName().equals(name)) {
				return result;
			}
		}
		return null;
	}

	/**
	 * Returns the '<em><b>Medium</b></em>' literal with the specified integer value.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the integer value.
	 * @return the matching enumerator or <code>null</code>.
	 * @generated
	 */
	public static Medium get(int value) {
		switch (value) {
			case DISC_VALUE: return DISC;
			case TAPE_VALUE: return TAPE;
			case VINYL_VALUE: return VINYL;
			case DOWNLOAD_VALUE: return DOWNLOAD;
		}
		return null;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private final int value;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private final String name;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private final String literal;

	/**
	 * Only this class can construct instances.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private Medium(int value, String name, String literal) {
		this.value = value;
		this.name = name;
		this.literal = literal;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public int getValue() {
	  return value;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getName() {
	  return name;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getLiteral() {
	  return literal;
	}

	/**
	 * Returns the literal value of the enumerator, which is its string representation.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String toString() {
		return literal;
	}
	
} //Medium
