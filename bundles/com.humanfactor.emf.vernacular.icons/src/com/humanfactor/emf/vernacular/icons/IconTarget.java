/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import org.eclipse.emf.ecore.EClass;

import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * Something of an application that can be given an icon.
 *
 * @param what   what it is called, such as {@code Book's icon}
 * @param file   the model file that has its icon, or is to have it
 * @param holder its setting, or {@code null} for a class without one yet
 * @param eClass the class it is the icon of, or {@code null} for anything else
 */
public record IconTarget(String what, VernacularModel file, IconHolder holder, EClass eClass) {
}
