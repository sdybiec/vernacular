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

### Included in the p2 repository

`com.humanfactor.emf.vernacular.bindery.feature` ships these bundles, unmodified, at the versions Vernacular is
built and tested with:

| Bundles | Project | Provider | License |
|---|---|---|---|
| `com.humanfactor.emf.bindery.core`, `com.humanfactor.emf.bindery.keys`, `com.humanfactor.emf.bindery.engine.xmi`, `com.humanfactor.emf.bindery.ui` | Bindery 0.1.0 | Bindery contributors | EPL-2.0 |
| `com.humanfactor.emf.emodel`, `com.humanfactor.emf.emodel.partitioning`, `com.humanfactor.emf.emodel.evolutionbuilder` | Cambium 2.3.2 | Human Factor | EPL-2.0 |
| `com.humanfactor.emf.partitioning` | Tessera 2.6.0 | Human Factor | EPL-2.0 |

`com.humanfactor.emf.vernacular.cdo.feature`, which only applications with shared models install, ships one more:

| Bundles | Project | Provider | License |
|---|---|---|---|
| `com.humanfactor.emf.bindery.engine.cdo` | Bindery 0.1.0 | Bindery contributors | EPL-2.0 |

`com.humanfactor.emf.vernacular.cdo.offline.feature`, for working offline against a CDO server, ships one more:

| Bundles | Project | Provider | License |
|---|---|---|---|
| `com.humanfactor.emf.bindery.engine.cdo.offline` | Bindery 0.1.0 | Bindery contributors | EPL-2.0 |

`com.humanfactor.emf.vernacular.cdo.server.feature`, a CDO server for developers, ships one more, and
`com.humanfactor.emf.bindery.keys` again:

| Bundles | Project | Provider | License |
|---|---|---|---|
| `com.humanfactor.emf.bindery.engine.cdo.server` | Bindery 0.1.0 | Bindery contributors | EPL-2.0 |

`com.humanfactor.emf.vernacular.vellum.feature`, which only applications working offline on a Vellum server install,
ships these:

| Bundles | Project | Provider | License |
|---|---|---|---|
| `com.humanfactor.emf.bindery.engine.vellum`, `com.humanfactor.emf.bindery.engine.vellum.ui` | Bindery 0.1.0 | Bindery contributors | EPL-2.0 |
| `com.humanfactor.emf.repository-core`, `com.humanfactor.emf.repository-client`, `com.humanfactor.emf.repository-clientkit`, `com.humanfactor.emf.repository-clientkit-emf`, `com.vellum.ui.host` | Vellum 1.12.0 (EMFStore-NG) | Human Factor | EPL-2.0 |

`com.humanfactor.emf.vernacular.emfstore.feature`, which only applications working offline on an EMFStore server install,
ships these. EMFStore's client and its Cambium migrator aren't shipped: they install from the site of the EMFStore fork Bindery uses
(`https://sdybiec.github.io/org.eclipse.emf.emfstore.core/releases/2.13.2/`), which the repository references, under their
own licenses.

| Bundles | Project | Provider | License |
|---|---|---|---|
| `com.humanfactor.emf.bindery.engine.emfstore` | Bindery 0.1.0 | Bindery contributors | EPL-2.0 |

`com.humanfactor.emf.vernacular.icons`, in the tools feature, holds shapes from these projects, as SVG paths in
`figures/*.figures` that `releng/figures/figures.py` makes, and palettes. The icons generated from them, which
become part of an application, hold the shapes they use:

| Files | Project | Provider | License |
|---|---|---|---|
| `jost.figures`: letters and digits | Jost* 3.7 | The Jost Project Authors | SIL OFL 1.1 |
| `inter.figures`: letters and digits | Inter | The Inter Project Authors | SIL OFL 1.1 |
| `fontawesome.figures`: pictures, without the brand icons | Font Awesome 4.6 | Dave Gandy | SIL OFL 1.1 |
| The palettes Dark2 (the default), Set1, Set2 and Paired | ColorBrewer 2.0 | Cynthia Brewer, Mark Harrower and The Pennsylvania State University | Apache-2.0 |

The license is in the bundle, in `about_files/OFL.txt`. This product includes color specifications and designs
developed by Cynthia Brewer (http://colorbrewer.org/).

### Included in the npm package

`@humanfactor/vernacular-web` holds a copy of one file of EMF, unmodified except that its references to Ecore's
types name Ecore's namespace URI in place of a relative path, so `vernacular-generate` can read GenModels:

| File | Project | Provider | License |
|---|---|---|---|
| `GenModel.ecore`, in `web/src/generate/genmodel-ecore.ts` | Eclipse Modeling Framework 2.43.0 (`org.eclipse.emf.codegen.ecore`) | Eclipse Foundation | EPL-2.0 |

### Required, but not included

Vernacular's features also require these. Installing takes them from the Eclipse 2025-09
release, which the p2 repository references, or from the Eclipse installation itself:

| Content | Needed by | License |
|---|---|---|
| Eclipse Modeling Framework: Common, Ecore, XMI, Edit, Edit UI, Common UI | Vernacular, Bindery, Cambium, Tessera | EPL-2.0 |
| Eclipse Modeling Framework: Codegen, Codegen Ecore | Vernacular Tools | EPL-2.0 |
| Eclipse Platform: Equinox, Core Runtime, Resources, Expressions, JFace, SWT, Workbench, Views | All features | EPL-2.0 |
| Eclipse JDT Core, Debug and Launching | Vernacular Tools | EPL-2.0 |
| Nebula CDateTime and CWT | EMF Edit UI | EPL-2.0 |
| SLF4J API 2.0 | Cambium | MIT |
| Eclipse CDO Model Repository: CDO and Net4j, with Net4j's TCP transport | Vernacular Shared Models (Bindery's CDO engine) | EPL-2.0 |

### Included in the browser build

Librarian's browser build (`web/examples/librarian/dist/`, also served as the documentation site's demo) bundles
these npm packages into its scripts, and ships elkjs's worker script unmodified as `elk-worker.js`:

| Package | Project | Provider | License |
|---|---|---|---|
| `elkjs` 0.12.2 | Eclipse Layout Kernel for JavaScript | Eclipse Layout Kernel contributors | EPL-2.0 OR GPL-3.0-or-later; used under EPL-2.0 |
| `@emf-sapwood/core`, `edit`, `change`, `xmi`, `validation`, `storage` 0.5.2 | Sapwood | Human Factor | EPL-2.0 |
| `@humanfactor/bindery-web` 0.1.0 | Bindery | Bindery contributors | EPL-2.0 |

### Tests

The tests also use JUnit 5 and the JUnit Platform (EPL-2.0), with opentest4j and apiguardian
(Apache-2.0), and a CDO server in memory with Net4j's in-process transport (EPL-2.0). None of
them are shipped.

### Icons

The icons in `com.humanfactor.emf.vernacular.validation.edit/icons`, `com.humanfactor.emf.vernacular.validation.ui/icons` and
`com.humanfactor.emf.vernacular.edit/icons` were drawn for this project. The icons in
`com.humanfactor.emf.vernacular.model.edit/icons` were made by EMF's code generator (EPL-2.0), with the rest of
that bundle's generated code.
