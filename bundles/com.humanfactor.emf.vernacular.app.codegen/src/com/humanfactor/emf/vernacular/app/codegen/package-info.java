/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * Generates a Vernacular application from an EMF GenModel.
 * <p>
 * The generator writes a plug-in with a {@code <Prefix>Model} class holding
 * the application's document, and an application, perspective and navigator
 * for it, registered in {@code plugin.xml}. The Java classes merge on
 * regeneration, keeping methods marked {@code @generated NOT}; the manifest,
 * {@code plugin.xml} and {@code build.properties} are written only once.
 *
 * @see ApplicationGenerator
 * @see ApplicationNames
 */
package com.humanfactor.emf.vernacular.app.codegen;
