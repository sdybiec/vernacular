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
 * Dragging model objects between Vernacular's elements: the navigator and tables start drags, and the navigator takes
 * drops. What is dragged is kept here, by the page, since a drag's data can only be read when it is dropped.
 */

import type { EObject } from "@emf-sapwood/core";
import type { DropOperation } from "../policies.ts";
import type { VernacularDocument } from "../document.ts";

/** The data type Vernacular's drags carry, so other pages and fields can tell them from text. */
export const OBJECTS_TYPE = "application/x-vernacular-objects";

let dragged: { readonly model: VernacularDocument; readonly objects: readonly EObject[] } | null = null;

/** Starts dragging objects of a document: they can be moved, copied or linked. */
export function startDrag(event: DragEvent, model: VernacularDocument, objects: readonly EObject[]): void {
  if (event.dataTransfer === null || objects.length === 0) {
    return;
  }
  dragged = { model, objects: [...objects] };
  event.dataTransfer.effectAllowed = "all";
  event.dataTransfer.setData(OBJECTS_TYPE, String(objects.length));
  event.dataTransfer.setData("text/plain", objects.map((object) => model.presentation.labelText(object)).join("\n"));
}

/** Ends the drag, dropped or not. */
export function endDrag(): void {
  dragged = null;
}

/** The objects being dragged within a document, or null if none are, or they are another document's. */
export function draggedObjects(model: VernacularDocument | null): readonly EObject[] | null {
  return dragged !== null && dragged.model === model ? dragged.objects : null;
}

/**
 * The operation a drag asks for by its keys, as the desktop's: Ctrl (or Option on a Mac) copies, Ctrl and Shift link,
 * and otherwise it moves.
 */
export function operationOf(event: DragEvent): DropOperation {
  const control = event.ctrlKey || event.metaKey;
  if (control && event.shiftKey) {
    return "link";
  }
  return control || event.altKey ? "copy" : "move";
}

/** Where the pointer is in an element's row, from 0 (top) to 1 (bottom). */
export function locationIn(event: DragEvent, element: Element): number {
  const box = element.getBoundingClientRect();
  return box.height <= 0 ? 0.5 : Math.min(1, Math.max(0, (event.clientY - box.top) / box.height));
}
