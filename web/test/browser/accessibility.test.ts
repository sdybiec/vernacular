// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// What a tool can tell about accessibility (docs/customization.md, Stage 39): axe-core, for WCAG 2.2 level AA, over
// every view, menu and dialog, in both themes: the tour in tour.ts. keyboard.test.ts does Librarian's tasks without a pointer.
import { after, test } from "node:test";
import { check } from "./axe.ts";
import { ENGLISH_SAY } from "../made-up.ts";
import { closeBrowser, librarianPage } from "./page.ts";
import { takeTour } from "./tour.ts";

after(closeBrowser);

takeTour({ step: test, open: librarianPage, look: check, say: ENGLISH_SAY });
