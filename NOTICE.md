# Notices for Vernacular

Copyright (c) 2026 Vernacular contributors.

This program and the accompanying materials are made available under the terms of the
Eclipse Public License 2.0, which is available at https://www.eclipse.org/legal/epl-2.0/.

SPDX-License-Identifier: EPL-2.0

## Origins

Vernacular is a rewrite of frameworks first developed by Human Factor in the `emf-codegen` and
`EDocument` repositories. Code is brought over only where its origin is clear and compatible.
Code that those repositories copied from third parties (Castor's XML Schema type checkers, a
modified copy of EMF's `EObjectValidator`, Xtext helpers and Apache ORO) has not been carried
over. Vernacular uses EMF's own validator and `java.util.regex` instead.

## Third-party content

Vernacular's runtime bundles depend on, but do not include:

- Eclipse Modeling Framework (EPL-2.0)
- Eclipse Platform (EPL-2.0)

The tests also use JUnit 5 (EPL-2.0).

The overlay icons in `org.vernacular.validation.edit/icons` were drawn for this project.
