// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The system clipboard, as the page's documents share it. A page can write it, and can read it when the user presses
// Ctrl+V, or when the browser lets it (which may ask the user first). Where it can't, copies still go from one document
// to another within the page, through the text remembered here.

/** The text of the page's latest copy, or null if it had none. */
let latest: string | null = null;
/** Whether the system clipboard doesn't hold the latest copy, which then stands in for it. */
let unwritten = false;
/** Whether something other than the latest copy may be on the system clipboard: the user has been elsewhere. */
let elsewhere = true;

if (typeof window !== "undefined") {
  window.addEventListener("blur", () => {
    elsewhere = true;
    unwritten = false;
  });
}

function readable(): boolean {
  return typeof navigator.clipboard?.readText === "function";
}

/** Puts a copy's text on the system clipboard, or remembers it for this page if the browser refuses. */
export function putOnClipboard(text: string | null): void {
  latest = text;
  unwritten = true;
  elsewhere = false;
  if (text === null) {
    return;
  }
  const written = (done: boolean) => {
    if (done && latest === text) {
      unwritten = false;
    }
  };
  if (typeof navigator.clipboard?.writeText === "function") {
    navigator.clipboard.writeText(text).then(() => written(true), () => written(latest === text && copyCommand(text)));
  } else {
    written(copyCommand(text));
  }
}

/**
 * Copies with the browser's own Copy command, which needs no permission and also works in a page that isn't served
 * over HTTPS, where `navigator.clipboard` is missing. Returns whether it did.
 */
function copyCommand(text: string): boolean {
  let done = false;
  const copy = (event: ClipboardEvent) => {
    if (event.clipboardData !== null) {
      event.clipboardData.setData("text/plain", text);
      done = true;
    }
    event.preventDefault();
    event.stopImmediatePropagation();
  };
  window.addEventListener("copy", copy, { capture: true });
  try {
    return document.execCommand("copy") && done;
  } catch {
    return false;
  } finally {
    window.removeEventListener("copy", copy, { capture: true });
  }
}

/**
 * Whether there may be other objects to paste than a document's own copies, whose text is `own`: another document of the
 * page copied some, or another tab may have, which only reading the system clipboard can tell.
 */
export function mayHoldOthers(own: string | null): boolean {
  return (latest !== null && latest !== own) || (elsewhere && readable());
}

/** Text that may hold objects, or else the page's latest copy: a word copied since doesn't replace it. */
function orLatest(text: string | null): string | null {
  return text !== null && text.trimStart().startsWith("<") ? text : latest;
}

/** What a paste event brought, unless the page's latest copy couldn't be put on the system clipboard. */
export function pastedText(event: ClipboardEvent): string | null {
  return unwritten ? latest : orLatest(event.clipboardData?.getData("text/plain") ?? null);
}

/** The system clipboard's text and whether the browser refused it, in which case it is the page's latest copy. */
export async function readClipboard(): Promise<{ readonly text: string | null; readonly refused: boolean }> {
  if (unwritten || !readable()) {
    return { text: latest, refused: !unwritten };
  }
  try {
    return { text: orLatest(await navigator.clipboard.readText()), refused: false };
  } catch {
    return { text: latest, refused: true };
  }
}
