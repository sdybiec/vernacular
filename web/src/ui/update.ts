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
 * Redrawing in place. A field's `change` event comes while focus, or a click, is on its way to another control, so
 * replacing the controls then would leave the user typing into nothing. These functions make shown elements look like
 * newly made ones and keep each control that still edits the same thing.
 */

/** What a control edits: a newly made control takes the place of a shown one only if this differs. */
const subjects = new WeakMap<Node, unknown>();
/** The text a text field was last given or committed, by which text still being typed is told apart. */
const shownText = new WeakMap<HTMLInputElement, string>();
/** What each of a list's options stands for. */
const choices = new WeakMap<HTMLSelectElement, readonly unknown[]>();

/** Notes what a control edits. */
export function edits<E extends HTMLElement>(control: E, subject: unknown): E {
  subjects.set(control, subject);
  return control;
}

/** Notes that a text field's text is what the model has, or was given to it. */
export function settled(input: HTMLInputElement): void {
  shownText.set(input, input.value);
}

/** The text a text field was last {@link settled} with. */
export function settledText(input: HTMLInputElement): string {
  return shownText.get(input) ?? "";
}

/** Gives a list the values its options stand for. */
export function setChoices(select: HTMLSelectElement, values: readonly unknown[]): void {
  choices.set(select, values);
}

/** The value of the option the user chose. */
export function chosen(select: HTMLSelectElement): unknown {
  return choices.get(select)?.[Number(select.value)];
}

/** Makes `shown`, children of `parent`, look like `wanted`, which are new; `before` is what follows them. */
export function updateNodes(parent: Node, shown: readonly ChildNode[], wanted: readonly ChildNode[], before: ChildNode | null): void {
  const left = [...shown];
  const pairs = wanted.map((next) => {
    const i = left.findIndex((old) => keyOf(old) === keyOf(next) && subjects.get(old) === subjects.get(next));
    // What comes before a match is gone: matches keep their order, so none ever moves, which would take its focus.
    return i < 0 ? null : left.splice(0, i + 1)[i];
  });
  const kept = new Set(pairs);
  for (const old of shown) {
    if (!kept.has(old)) {
      old.remove();
    }
  }
  let at: ChildNode | null = before;
  for (let i = wanted.length - 1; i >= 0; i--) {
    const old = pairs[i];
    if (old === null) {
      parent.insertBefore(wanted[i], at);
      at = wanted[i];
    } else {
      updateNode(old, wanted[i]);
      at = old;
    }
  }
}

function keyOf(node: Node): string {
  if (!(node instanceof HTMLElement)) {
    return node.nodeName;
  }
  // A row is known by the control its label is for, and a section by its title.
  const name = node.id !== "" ? node.id
    : node.querySelector<HTMLLabelElement>(":scope > label")?.htmlFor ?? node.querySelector(":scope > legend")?.textContent ?? "";
  return `${node.nodeName} ${node instanceof HTMLInputElement ? node.type : ""} ${name}`;
}

function updateNode(old: ChildNode, next: ChildNode): void {
  if (!(old instanceof HTMLElement) || !(next instanceof HTMLElement)) {
    if (old.nodeValue !== next.nodeValue) {
      old.nodeValue = next.nodeValue;
    }
    return;
  }
  if (old.popover !== null) {
    return; // a list that a field opens is the field's own
  }
  // Whether that list is open, and where the user is in it, is no matter of what the field edits.
  const own = old.role === "combobox" ? ["aria-expanded", "aria-activedescendant"] : [];
  for (const { name } of [...old.attributes]) {
    if (!next.hasAttribute(name) && !own.includes(name)) {
      old.removeAttribute(name);
    }
  }
  for (const { name, value } of next.attributes) {
    if (old.getAttribute(name) !== value && !own.includes(name)) {
      old.setAttribute(name, value);
    }
  }
  if (old instanceof HTMLSelectElement && next instanceof HTMLSelectElement) {
    const index = next.selectedIndex;
    const texts = (select: HTMLSelectElement) => JSON.stringify([...select.options].map((option) => option.text));
    if (texts(old) !== texts(next)) {
      old.replaceChildren(...next.childNodes);
    }
    old.selectedIndex = index;
    setChoices(old, choices.get(next) ?? []);
    return;
  }
  if (old instanceof HTMLInputElement && next instanceof HTMLInputElement) {
    if (old.type === "checkbox") {
      old.checked = next.checked;
    } else if (!isTyping(old) && old.value !== next.value) {
      old.value = next.value;
      settled(old);
    }
    return;
  }
  updateNodes(old, [...old.childNodes], [...next.childNodes], null);
}

/** Whether the user has typed into a field and not left it yet. */
function isTyping(input: HTMLInputElement): boolean {
  return (input.getRootNode() as Document | ShadowRoot).activeElement === input && input.value !== shownText.get(input);
}
