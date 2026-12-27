/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/** The icons shown where neither the model's files nor code give one, as the desktop shows its own. */

function svg(content: string): string {
  return `data:image/svg+xml,${encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16">${content}</svg>`)}`;
}

/** A group's: a folder. */
export const GROUP_ICON = svg('<path d="M1.5 12.5v-9h4.6l1.5 2h6.9v7z" fill="#f5c65c" stroke="#b07d1e" stroke-linejoin="round"/>');

/** A partition's: a stack of rows. */
export const PARTITION_ICON = svg('<path d="M2 3.5h12v2.6H2zm0 3.6h10v2.6H2zm0 3.6h8v2.6H2z" fill="#a9c1e4" stroke="#5274a8" stroke-width=".8"/>');
