# Building

You need Java 21 and Maven 3.9.9 or later. The UI tests need a display; on Linux without one,
use `xvfb-run`.

```bash
mvn verify
```

The document tests (`com.humanfactor.emf.vernacular.app.tests`, `com.humanfactor.emf.vernacular.app.ui.tests` and Librarian's)
run twice: once as they are, and once, as the `transactional` execution, with every document
in a transactional domain with workbench undo. Its reports are in
`target/surefire-reports-transactional`. Another test bundle joins it by setting
`vernacular.skipTransactional` to `false`.

After changing a JET template, rebuild its Java class, then review the generated-code snapshots:

```bash
mvn verify -Dvernacular.updateTemplates=true
```

```bash
mvn verify -Dvernacular.updateSnapshots=true
```

The Java code in `com.humanfactor.emf.vernacular.model` and `com.humanfactor.emf.vernacular.model.edit` is generated from
`bundles/com.humanfactor.emf.vernacular.model/model/vernacular.genmodel`, and the `design` packages of
`com.humanfactor.emf.vernacular.workbench` from its `model/workbench.genmodel`. That of the Athenaeum example is generated from its
`model/athenaeum.genmodel`. After changing an Ecore file,
reload its GenModel in Eclipse (Reload in its editor) and regenerate the code,
in Eclipse or with [ModelForge](https://github.com/sdybiec/ModelForge), which runs EMF's
generator in plain Maven:

```bash
releng/model-check/check.sh --update
```

Without `--update`, the script regenerates the bundles into copies under
`releng/model-check/target` and fails if anything differs from what is checked in; CI runs it
first. JMerge keeps methods marked `@generated NOT`, and EMF leaves the bundles' `MANIFEST.MF` and
`build.properties` alone. ModelForge doesn't reload the GenModel, so the script stops first if the
GenModel lacks a class, feature or literal of its Ecore file. It needs Maven and Python 3, not
Eclipse.

The build uses [Tycho](https://github.com/eclipse-tycho/tycho) against Eclipse 2025-09
(`releng/com.humanfactor.emf.vernacular.target`). Bundles require Java 21.

The application bundles build on [Bindery](https://github.com/sdybiec/Bindery), which is not
released yet, so the build takes it from a p2 repository built from Bindery's source. By default
that is a checkout of Bindery beside this one, built with `mvn package`. Tessera, for its XMI
engine, and Vellum, for its Vellum engine, come from Maven Central:

```bash
git clone https://github.com/sdybiec/Bindery ../bindery
(cd ../bindery && mvn -B package -DskipTests)
mvn verify
```

To use a repository elsewhere, pass `-Dbindery.repository=<URL>`. `.github/workflows/build.yml`
checks Bindery out at the commit it pins.

Tests of the user interface open windows, and `FormDesignerViewTest` drags with the display's own mouse, which
goes to the window on top. So leave the mouse alone while it runs, and don't build with `-T` on one display: test
bundles would run at once, and one's window could cover another's.

`verify` also builds a p2 repository named Vernacular in `releng/com.humanfactor.emf.vernacular.repository/target/repository`,
zipped beside it as `vernacular-repository-<version>.zip`. It holds the Vernacular and Vernacular
Tools features with their sources, and Bindery, Cambium and Tessera, which the Vernacular feature
requires. EMF and the rest come from the Eclipse 2025-09 release, which the repository references, as it
references Nebula's for the grid `ModelGrid` uses.
CI installs both features from it into a bare Eclipse platform. It also builds an application
against the repository: the generator test generates the model, edit and application plug-ins
from Librarian's own current model (`model/versions/2.0.0/library.ecore`, with EMF's default
GenModel), and the check builds them using
[docs/vernacular.target](https://github.com/sdybiec/vernacular/blob/main/docs/vernacular.target) as an application developer would, exports it as
a product and starts it in the light and the dark theme, with a second one for models on a CDO server (`releng/application-check`).
That one also stores a library on the development server and opens it again in a later run. To run that check locally:

```bash
xvfb-run -a mvn verify -Dvernacular.generatedApplication=$PWD/releng/application-check/generated
```

```bash
xvfb-run -a releng/application-check/check.sh
```

CI checks Librarian's browser application too (`releng/browser-check`). After ModelForge generates it,
`vernacular-generate` must write the same files from the same GenModel. The application then installs Vernacular's
and Bindery's browser packages from the tarballs staged for npm, type-checks and builds. In Chromium it must make
and save its document, keep a change, and open the document again on the next visit. To run it locally, after the
repository is built, with Bindery's browser packages staged in the Bindery checkout beside this one
([npm](npm.md)) and `npm ci` run in `web/`:

```bash
examples/modelforge-librarian/generate.sh
```

```bash
node web/scripts/stage-npm.mjs
```

```bash
releng/browser-check/check.sh
```

| Bundle | Contents |
|---|---|
| `bundles/com.humanfactor.emf.vernacular.expression` | Conditions, paths and the dependency engine. Depends only on EMF Ecore. |
| `bundles/com.humanfactor.emf.vernacular.validation` | Rules, validator and tracker. Depends only on EMF Ecore and the expression bundle. |
| `bundles/com.humanfactor.emf.vernacular.validation.edit` | Overlay icons and item-provider labels for EMF.Edit |
| `bundles/com.humanfactor.emf.vernacular.validation.ui` | Model Problems view and `ProblemsTable` |
| `bundles/com.humanfactor.emf.vernacular.validation.codegen` | Validation code generator (JET templates in `templates/`) |
| `bundles/com.humanfactor.emf.vernacular.validation.codegen.ui` | Generate Validation Code command |
| `bundles/com.humanfactor.emf.vernacular.edit` | Label templates, group and partition nodes, and safe deletion for EMF.Edit |
| `bundles/com.humanfactor.emf.vernacular.edit.ui` | Context menu, Safe Delete action, deletion dialog, initialization wizard |
| `bundles/com.humanfactor.emf.vernacular.app` | `ModelDocument` on Bindery, model versions, navigator tabs |
| `bundles/com.humanfactor.emf.vernacular.report` | Problem reports for any workbench application. Depends only on the Eclipse workbench. |
| `bundles/com.humanfactor.emf.vernacular.app.ui` | Application, workbench advisor, perspective, navigator, table and tree-table editors, document actions |
| `bundles/com.humanfactor.emf.vernacular.transaction` | Optional transactional editing domains on EMF Transaction, and their model access |
| `bundles/com.humanfactor.emf.vernacular.diagram.ui` | Optional: the diagram editor on GEF Classic, its layouts and layout files, and Open Diagram |
| `bundles/com.humanfactor.emf.vernacular.emfstore` | Optional: the offline actions' binding for Bindery's EMFStore engine |
| `bundles/com.humanfactor.emf.vernacular.cdo.ui` | Optional: shared models' state overlays, Commit, Rollback, Open Shared..., the conflict dialog, the History view and branches |
| `bundles/com.humanfactor.emf.vernacular.cdo.server` | For developers: a CDO server to develop and test with, started with one command |
| `bundles/com.humanfactor.emf.vernacular.app.codegen` | Application generators (JET templates in `templates/`; the browser application's plain templates in `src/.../browser/`) |
| `bundles/com.humanfactor.emf.vernacular.app.codegen.ui` | Generate Application and Generate Browser Application commands |
| `bundles/com.humanfactor.emf.vernacular.file.ui` | For the Eclipse IDE: problem markers on `.vernacular` files, and Move Presentation to Vernacular Model File |
| `bundles/com.humanfactor.emf.vernacular.icons` | Icons without a user interface: default designs, the SVG files made from designs, the check that they are current, generating palettes and finding what is hard to see in them, and libraries of SVG icons |
| `bundles/com.humanfactor.emf.vernacular.workbench` | The Vernacular Workbench without a user interface: an application as a domain, its behavior, and the model files that present it and `.vernacular` files |
| `bundles/com.humanfactor.emf.vernacular.workbench.ui` | The Vernacular Workbench in the Eclipse IDE: the `.vernacular` file editor, the Vernacular Navigator, the preview, the icon designer, the palette, the icon library and the perspective |
| `features/com.humanfactor.emf.vernacular.feature` | Runtime feature: validation, edit and application bundles with their UIs |
| `features/com.humanfactor.emf.vernacular.bindery.feature` | Bindery, Cambium and Tessera, required by the runtime feature |
| `features/com.humanfactor.emf.vernacular.transaction.feature` | Optional: the transaction bundle, which brings EMF Transaction, EMF Validation and EMF Workspace |
| `features/com.humanfactor.emf.vernacular.diagram.feature` | Optional: the diagram editor, which brings GEF Classic (Draw2d, GEF and Zest's layouts) |
| `features/com.humanfactor.emf.vernacular.cdo.feature` | Optional: Bindery's CDO engine and the shared models UI, which bring CDO and Net4j |
| `features/com.humanfactor.emf.vernacular.vellum.feature` | Optional: Bindery's Vellum engine, EMFStore-NG's client and the Vellum binding |
| `features/com.humanfactor.emf.vernacular.cdo.offline.feature` | Optional: Bindery's offline mode of the CDO engine, with CDO's workspaces, DB store and H2 |
| `features/com.humanfactor.emf.vernacular.cdo.server.feature` | For developers: the development server and Bindery's check for duplicate keys, with CDO's server and H2 |
| `features/com.humanfactor.emf.vernacular.emfstore.feature` | Optional: Bindery's EMFStore engine and its Cambium migrator, and the EMFStore binding; EMFStore's client comes from the site of the fork Bindery uses |
| `features/com.humanfactor.emf.vernacular.tools.feature` | Tools feature: the generators and their commands, the checks on model files and their editor, for the Eclipse IDE |
| `releng/figures` | Makes the icons bundle's letters and pictures from fonts and SVG files (`figures.py`) |
| `releng/com.humanfactor.emf.vernacular.repository` | p2 repository of the features and their source features |
| `releng/com.humanfactor.emf.vernacular.ide` | For the Eclipse IDE: its target platform, the Oomph setup and `eclipse.py` (Working in Eclipse) |
| `tests/com.humanfactor.emf.vernacular.validation.tests` | Runtime tests |
| `tests/com.humanfactor.emf.vernacular.validation.codegen.tests` | Generator tests: template sync, snapshots, generate-compile-run |
| `tests/com.humanfactor.emf.vernacular.validation.ui.tests` | Problems table in SWT, and the view with an editor in a workbench |
| `tests/com.humanfactor.emf.vernacular.edit.tests` | Label templates, grouping, partitioning, commands through group nodes, safe deletion, initialization forms, validation overlays on presentation |
| `tests/com.humanfactor.emf.vernacular.edit.ui.tests` | Context menu, Safe Delete, deletion dialog and initialization wizard in a workbench |
| `tests/com.humanfactor.emf.vernacular.icons.tests` | Icon designs, the SVG files made from them, the check that they are current, and icon libraries |
| `tests/com.humanfactor.emf.vernacular.app.tests` | Documents, saving, validation, upgrades and navigator tabs |
| `tests/com.humanfactor.emf.vernacular.app.ui.tests` | Navigator, table editors, document actions and problems in a workbench |
| `tests/com.humanfactor.emf.vernacular.transaction.tests` | Documents in transactional domains: editing, saving, partitioned models, reactions, jobs, workbench undo |
| `tests/com.humanfactor.emf.vernacular.diagram.ui.tests` | Layouts, layout files, and the diagram editor and Open Diagram in a workbench |
| `tests/com.humanfactor.emf.vernacular.emfstore.tests` | Offline documents against an EMFStore server in process: Commit, Update, Sync, out of date, conflicts, Share and Checkout |
| `tests/com.humanfactor.emf.vernacular.cdo.tests` | Shared documents against the development server: other users' commits, conflicts, deletions, overlays, Commit, Rollback, Open Shared..., the conflict dialog, Lock and Unlock, history, past commits, Compare and commit comments, the History view, and branches |
| `tests/com.humanfactor.emf.vernacular.app.codegen.tests` | Generator tests: template sync, snapshots, generate-compile-open |
| `tests/com.humanfactor.emf.vernacular.file.ui.tests` | Problem markers in a workspace, and Move Presentation |
| `tests/com.humanfactor.emf.vernacular.workbench.tests` | The application as a domain: what it shows, Customize, its icons and palette, and large models |
| `tests/com.humanfactor.emf.vernacular.workbench.ui.tests` | The model file editor on Librarian's file in a workspace: editing, saving, and files and models that change, move or can't be read; the preview, the icon designer, the palette and the icon library |
| `tests/com.humanfactor.emf.vernacular.translation.tests` | Librarian in a made-up language, which finds texts that aren't in a properties file, and the files of each language compared. `examples.library.tests` also runs its agreement test in German; leave that out with `-Dvernacular.skipGerman=true` when `-Dtest` names other tests |
| `tests/com.humanfactor.emf.vernacular.examples.library.tests` | Librarian, driven inside its own workbench |
| `tests/com.humanfactor.emf.vernacular.examples.athenaeum.tests` | The Athenaeum example's model, and the script that makes its data, which needs Python 3 |
| `tests/com.humanfactor.emf.vernacular.examples.athenaeum.ui.tests` | How long a library of 33,900 objects keeps its user waiting, as a file and on a CDO server 2 ms away. It fails above the ceilings in `SpeedTest`, and the log has every time on a line starting with `SPEED`. Run it with nothing else running. `npm run test:speed` in `web/` does the same in Chromium |
