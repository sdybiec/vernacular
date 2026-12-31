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
 * Delete for the views, as the desktop's SafeDeleteAction does it: the document plans the deletion, a dialog says
 * why it can't be done or asks before it changes other objects, and the deletion runs as one undoable command.
 */

import type { EObject } from "@emf-sapwood/core";

import type { DeletionPlan } from "../deletion.ts";
import type { VernacularDocument } from "../document.ts";
import type { TreeNode } from "../navigator.ts";
import { el } from "./base.ts";
import { putOnClipboard } from "./system-clipboard.ts";
import { msg } from "../texts.ts";

/** When Delete asks first: always, only when other objects change too (the default), or never. */
export type DeleteConfirmation = "always" | "when-others-change" | "never";

/**
 * Deletes what is selected, after the dialog the plan calls for; resolves true if anything was deleted. `host` is the
 * shadow root (or element) the dialog is shown in. Nothing happens for an empty selection.
 */
export async function deleteSelection(host: ParentNode, model: VernacularDocument,
  selection: readonly (EObject | TreeNode)[], confirmation: DeleteConfirmation = "when-others-change"): Promise<boolean> {
  return remove(host, model, selection, confirmation, "Delete");
}

/**
 * Cuts what is selected: copies go on the document's clipboard and the objects are deleted, after the same dialogs
 * Delete shows; resolves true if anything was cut.
 */
export async function cutSelection(host: ParentNode, model: VernacularDocument,
  selection: readonly (EObject | TreeNode)[], confirmation: DeleteConfirmation = "when-others-change"): Promise<boolean> {
  return remove(host, model, selection, confirmation, "Cut");
}

async function remove(host: ParentNode, model: VernacularDocument, selection: readonly (EObject | TreeNode)[],
  confirmation: DeleteConfirmation, verb: "Delete" | "Cut"): Promise<boolean> {
  if (selection.length === 0) {
    return false;
  }
  const cannot = verb === "Cut" ? msg("delete.cannotCut") : msg("delete.cannotDelete");
  const does = verb === "Cut" ? msg("delete.cut") : msg("delete.delete");
  let plan: DeletionPlan;
  try {
    plan = model.planDeletion(selection);
  } catch (e) {
    await showDeletion(host, cannot, e instanceof Error ? e.message : String(e), [], false, does);
    return false;
  }
  if (plan.selected.length === 0) {
    return false;
  }
  const label = (object: EObject) => model.presentation.labelText(object);
  const name = (reference: Parameters<typeof model.presentation.nameOf>[0]) => model.presentation.nameOf(reference);
  if (!plan.isAllowed) {
    await showDeletion(host, cannot, plan.message(label), plan.describeRefusals(label, name), false, does);
    return false;
  }
  const ask = confirmation === "always" || (confirmation === "when-others-change" && plan.changesOthers);
  if (ask && !await showDeletion(host, does, plan.message(label), plan.changesOthers ? plan.describe(label, name) : [], true, does)) {
    return false;
  }
  if (verb === "Cut") {
    model.cut(plan);
    putOnClipboard(model.clipboard.text);
  } else {
    model.delete(plan);
  }
  return true;
}

/**
 * Shows a deletion dialog: a message and the plan's lines, with Delete and Cancel when `asking`, or OK otherwise.
 * Resolves true only for Delete.
 */
function showDeletion(host: ParentNode, title: string, message: string, lines: readonly string[],
  asking: boolean, verb: string): Promise<boolean> {
  return new Promise((resolve) => {
    const heading = el("h2", { id: "vn-delete-title" }, title);
    const text = el("p", { id: "vn-delete-message" }, message);
    const list = el("ul", { class: "deletion" }, ...lines.map((line) => el("li", {}, line)));
    const yes = el("button", { type: "button" }, asking ? verb : msg("delete.ok"));
    const no = asking ? el("button", { type: "button" }, msg("delete.cancel")) : null;
    const dialog = el("dialog", { role: asking ? "dialog" : "alertdialog", "aria-labelledby": "vn-delete-title",
      "aria-describedby": "vn-delete-message" }, heading, text, list, el("div", { class: "buttons" }, yes, ...(no === null ? [] : [no])));
    const finish = (deleted: boolean) => {
      dialog.close();
      dialog.remove();
      resolve(deleted);
    };
    yes.addEventListener("click", () => finish(asking));
    no?.addEventListener("click", () => finish(false));
    dialog.addEventListener("cancel", (event) => {
      event.preventDefault();
      finish(false);
    });
    host.append(dialog);
    dialog.showModal();
    // Cancel is the safe choice when asking.
    (no ?? yes).focus();
  });
}
