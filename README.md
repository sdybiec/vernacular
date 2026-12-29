# Vernacular

**Model-driven applications that speak the user's language.**

Vernacular builds desktop and browser applications from an [EMF](https://eclipse.dev/modeling/emf/) domain
model, following the [naked objects](https://en.wikipedia.org/wiki/Naked_objects) pattern. The model is split
into bounded contexts, each shown as a tree in the words its users already use. Data stays close to the user:
they see and edit the model itself, not screens layered on top of it. Developers spend their time on the model
and its rules, not on controller and view code.

> **Status:** early. The [roadmap](docs/roadmap.md) says what is built: validation, presentation and the
> application framework, shared models, diagrams, working offline, Vernacular in the browser, and a workbench
> in Eclipse for designing applications. APIs may change before 1.0.

## Documentation

**[https://sdybiec.github.io/vernacular/](https://sdybiec.github.io/vernacular/)**, built from [`docs/`](docs/) with MkDocs:

- **Developers:** [Get started](https://sdybiec.github.io/vernacular/developers/get-started/), the
  [Librarian example](https://sdybiec.github.io/vernacular/developers/librarian/), and guides to validation, presentation, behavior,
  the application, generating, shared models, working offline and the browser.
- **Operators:** [installing](https://sdybiec.github.io/vernacular/operators/installing/), [CDO](https://sdybiec.github.io/vernacular/operators/cdo/),
  [EMFStore](https://sdybiec.github.io/vernacular/operators/emfstore/) and [Vellum](https://sdybiec.github.io/vernacular/operators/vellum/) servers,
  [browser applications](https://sdybiec.github.io/vernacular/operators/browser/), [upgrading models](https://sdybiec.github.io/vernacular/operators/upgrading/) and
  [troubleshooting](https://sdybiec.github.io/vernacular/operators/troubleshooting/).
- **Contributors:** [building](https://sdybiec.github.io/vernacular/contributing/building/), [working in Eclipse](https://sdybiec.github.io/vernacular/contributing/eclipse/),
  the [roadmap](docs/roadmap.md) and the [design note](docs/customization.md).

To preview the site while editing it:

```bash
pip install -r docs/requirements.txt
```

```bash
mkdocs serve
```

`mkdocs serve` shows the pages only. `releng/site/build.sh` builds the whole site into `site/`, with the Java
and TypeScript APIs and the examples running in the browser, after Bindery is built beside this repository and
`npm ci` has run in `web/`.

## Where each customization goes

Vernacular reads an application's customizations from four places. Each kind belongs in one of
them; code wins over the Vernacular model file, and the file over annotations.

| Place | What goes there | Examples |
|---|---|---|
| **Domain annotations** in the `.ecore` (`http://www.humanfactor.com/vernacular/model`) | What the model means, whatever application shows it | `onDelete`, `dependsOn`, `category`, and validation rules such as `notBlank`, `pattern` and `uniqueBy` |
| **The Vernacular model file** (`.vernacular`, in the application's bundle) | How one application shows and lets users edit the model, without code | labels and tooltips, names, icons and decorators, grouping and partitions, the navigator's tabs, order and filters, table columns, set-value actions, wizard pages and layouts, preferences |
| **`Behavior`** (`<Model>Customization.createBehavior()`) | Model logic that a condition can't express | derived values, operations, reactions, initial values, conditional editing, value choices, conversions |
| **Code** on the document, `Presentation`, `Interaction` or `Initialization` | Everything else, and anything that needs SWT or the file system | label and image functions, computed columns, object actions and editing policies, initializers, replaced wizards and pages, save participants, find providers, importers and exporters |

- **Prefer the file** for presentation: it can change without rebuilding, the move tool fills it
  from older presentation annotations, and the IDE checks it as the model changes.
  Presentation annotations in the `.ecore` still work as a shortcut.
- **Prefer `Behavior`** for logic about the model itself, so every view, wizard, table and
  import sees the same derived values and rules. In a generated model, declare Vernacular's
  delegate on the feature or operation so the generated code uses it.
- **Use code** where the file would need a condition it can't express, or where the work isn't
  about one object, such as saving, finding or moving data in and out.

[Librarian](https://sdybiec.github.io/vernacular/developers/librarian/) uses each place.

## Building

You need Java 21 and Maven 3.9.9 or later, and Bindery built beside this repository. The UI tests need a
display; on Linux without one, use `xvfb-run`.

```bash
(cd ../bindery && mvn -B package -DskipTests)
```

```bash
mvn verify
```

[Building](https://sdybiec.github.io/vernacular/contributing/building/) has the rest: the transactional test run, templates and snapshots,
the model code, the browser core, and the repository's modules.

## Working in Eclipse

The Eclipse Installer sets up an IDE in one step from
`releng/com.humanfactor.emf.vernacular.ide/VernacularConfiguration.setup`, or import every project and set
`releng/com.humanfactor.emf.vernacular.ide/vernacular-ide.target` as the target platform. See
[Working in Eclipse](https://sdybiec.github.io/vernacular/contributing/eclipse/).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[Eclipse Public License 2.0](LICENSE).
