# Generating an application

**Generate Application** on a GenModel (or its `.genmodel` file) writes a `<model>.app` plug-in
next to the model plug-in. It contains the four classes of [an application](workbench.md), plus a model class that makes
the application's one document, and a `plugin.xml` that registers the application, a product,
the perspective and the navigator. By default:
- the root class is the class that nothing contains;
- labels, icons and children come from the edit plug-in's item providers;
- rules come from the model's validation annotations, and the perspective shows the Problems
  view;
- the perspective shows the Properties and Form views below the editors, and Window > Show
  View offers the Find view, which Edit > Find also opens;
- the product starts in Eclipse's light theme, or its dark one where the system is dark, and Window > Preferences offers the
  [choice](preferences.md);
- each package gets a starter Vernacular model file, `model/<package>.vernacular`, naming the
  package and its current model version, which the model class's `loadPresentation()` loads
  before the document is made. Presentation you put there wins over the model's annotations.
  The generator writes it once, from the GenModel, and never overwrites it:
  - each concrete class's label template, from the GenClass's label feature, such as
    `label="{title}"` (so labels show the value alone, without the class name EMF's generated
    item providers put first);
  - its table columns: the label, then each stored, single-valued feature that has a property;
  - its wizard pages, where any of those features has a property category: the uncategorized
    features on a page named after the class, then a page per category.
  - one example preference, `example`, used by nothing, so Window > Preferences shows the
    application's preference page from the start; rename it and use it, or delete it.
- a `<Model>Customization` class holds the application's code hooks: `createBehavior()`,
  `createInteraction()`, `createInitialization()`, `createValueEditors()` and `configure(document)`, for save
  participants, importers and exporters. Each starts empty; mark the ones you fill in
  `@generated NOT`.

To change these, add an annotation with source `http://www.humanfactor.com/vernacular/application` to the
GenModel:

| Key | Default | |
|---|---|---|
| `rootClass` | the class nothing contains | The class each document holds |
| `name` | the model name | The application's name, in the window title and the product |
| `extension` | the package's first file extension | Files the application opens |
| `itemProviders` | `generated` | `generated` uses the edit plug-in; `reflective` needs none |
| `validation` | `annotations` | `annotations` uses `ModelRules`; `generated` uses the validation plug-in; `none` leaves validation off |
| `cdo` | `false` | `true` also opens models [shared on a CDO server](#models-on-a-cdo-server) |
| `offline` | `false` | `true`, with `cdo`, also works offline on local copies of those models |
| `pluginId`, `packageName`, `projectDirectory` | `<model plug-in>.app` | Where the plug-in goes |
| `webProjectDirectory` | `<model project>.web` | Where the [browser application](#generating-a-browser-application) goes |
| `webVellum` | `false` | `true` gives the browser application working offline on a Vellum server |
| `webCheckouts` | none | A folder with checkouts of Vernacular and Bindery side by side, for a browser application that takes their browser packages from there instead of npm |

Unknown keys and bad values are reported as warnings, and the rest is still generated; an
unknown root class stops generation. As with validation code, regeneration keeps methods marked
`@generated NOT` and leaves an existing `MANIFEST.MF`, `build.properties`, `plugin.xml` and launch configuration alone.
A Vernacular model file is written only when there is none, so it's the application's own
afterwards; delete it to use the annotations alone. An application generated before files existed
needs `model/` added to `bin.includes` in its `build.properties`, since that file isn't rewritten.
The generator also runs from code: `ApplicationGenerator.generate(genModel, monitor)`. Model
upgrades stay in the model plug-in, where Cambium finds them.

## Models on a CDO server

With `cdo` set to `true`, the application opens files and also [models shared on a CDO server](shared-models.md):

- its `MANIFEST.MF` requires `com.humanfactor.emf.vernacular.cdo.ui`;
- its application class installs `SharedModels`, for Commit, Rollback, locks, conflicts, branches and Repository Information;
- Window > Show View offers the History view;
- a launch configuration, **`<Prefix>` CDO Server**, starts the [development server](shared-models.md#a-server-to-develop-with),
  which keeps its data in the workspace. Start it, then the application; make a model, and choose
  File > Save on Server..., which asks for the address, `cdo://localhost:2036/repo`.

With `offline` set to `true` as well, the application class also installs `OfflineActions`, for
[local copies](offline.md) of the models: Open from Server..., Commit, Update and Sync.

The features they need go in the target platform and the product:

| Feature | For | In the product |
|---|---|---|
| `com.humanfactor.emf.vernacular.cdo.feature` | `cdo` | yes |
| `com.humanfactor.emf.vernacular.cdo.offline.feature` | `offline`; without it, the offline actions have no CDO server to open from | yes |
| `com.humanfactor.emf.vernacular.cdo.server.feature` | the launch configuration | no |

`docs/vernacular.target` has all three, in a comment to remove.

CDO can't store feature maps, so the generator warns about each one that the model's objects would be saved with. Use one
list of a common supertype instead.

To add either setting to an application generated before, delete its `MANIFEST.MF` first, or add
`com.humanfactor.emf.vernacular.cdo.ui` to its `Require-Bundle` yourself, since that file isn't rewritten.

## Generating a browser application

**Generate Browser Application** on the same GenModel writes a browser application into a folder of its own,
`<model project>.web`, as a project with no natures. It has the same name, root class and file extension as the
desktop application, and reads the model when its page starts, so changing the model needs no regeneration:

- `src/main.ts` reads each package's `.ecore` and Vernacular model file from `model/` beside the page, opens
  `opfs:/<Prefix>.<extension>` in the browser's private file system (or makes and saves a new one), and shows it in
  `vn-app`, with the model's validation rules unless `validation` is `none`;
- `src/behavior.ts` holds the application's code, as `<Model>Customization` does on the desktop:
  `createBehavior()`, `createInitialization()`, `createImporters()` and `createExporters()`, each empty;
- `build.mjs` builds the page into `dist/` with esbuild, and copies elkjs's worker, the `.ecore` files from where
  the model's project keeps them, and the Vernacular model files; `index.html`, `package.json`, `tsconfig.json`,
  a `README.md` and a `.gitignore` go with it.

`src/behavior.ts`, `README.md` and `.gitignore` are written only when they aren't there, so they are the application's
own afterwards; the other files are written again on every generation. The Vernacular model files are the browser
application's own `model/` folder's if it has them, or else the desktop application's, so that both applications
read one file (generate the desktop application first for that), or else starters written into its own `model/`.

With `webVellum` set to `true`, the application also works offline on a Vellum server named by `?vellum=` (see
[Browser applications](../../operators/browser.md)), and `build.mjs` adds Vellum's worker, engine and Bindery's
icons. `package.json` asks for Vernacular's and Bindery's browser packages from npm; until they are published there,
`webCheckouts` names a folder holding checkouts of both, as `vernacular/` and `bindery/`, for `file:` dependencies.
In code, `BrowserApplicationGenerator.generate(genModel, monitor)` does the same.

```bash
npm install
npm run build
npx serve dist
```

### Without Java

`vernacular-generate`, a command of the `@humanfactor/vernacular-web` npm package, writes the same files from the
same templates, for teams without Java. It reads a `.genmodel` and the `.ecore` files it names, or `.ecore` files
alone:

```bash
npx vernacular-generate model/library.genmodel --workspace .. --out ../library.web
```

```bash
npx vernacular-generate model/library.ecore --out library.web --vellum
```

- With a `.genmodel`, the GenModel's names and its application settings are used, as in Eclipse: the model's name,
  each package's prefix and file extensions, label features, properties and property categories for starter model
  files, and `webProjectDirectory` for where the application goes. `--workspace` names the folder the GenModel's
  projects are in, for `platform:/resource/` references and the desktop application's model files; by default it's
  the folder above the model project's.
- With `.ecore` files alone, it uses what EMF puts in a GenModel it makes from them: the first package's name as
  the model's name, each package's name capitalized as its prefix, and as each class's label a `name` attribute, or
  else an `id`, or else the first single-valued attribute. `--out` is needed then.
- `--set key=value` gives an application setting as the GenModel's annotation would (`--vellum` and
  `--checkouts <folder>` are short for `webVellum` and `webCheckouts`), and `--model-files <folder>` names the
  Vernacular model files to read.

A test in `web/` has it generate from the same GenModels as the Java generator's tests and fails if a byte differs
from their snapshots; `RendererInputsTest` in the codegen tests keeps those GenModels in
`snapshots/inputs`. In code, `generateBrowserApplication(model, options)` from
`@humanfactor/vernacular-web/generate`, with `readGenModel` or `readEcores`, does the same.

## Generating without Eclipse

The generators, those of the applications, the icons and the validation code, also run in plain Maven with
[ModelForge](https://github.com/sdybiec/ModelForge) 1.0.6 or later, with no Eclipse workspace.
A team adds them to its build as a ModelForge execution:

```xml
<plugin>
  <groupId>com.humanfactor.modelforge</groupId>
  <artifactId>modelforge-maven-plugin</artifactId>
  <version>1.0.6</version>
  <executions>
    <execution>
      <id>vernacular</id>
      <phase>generate-sources</phase>
      <goals><goal>generate</goal></goals>
      <configuration>
        <genmodel>${project.basedir}/model/library.genmodel</genmodel>
        <generatorAdapterFactories> <!-- (1) -->
          <factory>com.humanfactor.emf.vernacular.validation.codegen.ValidationGeneratorAdapterFactory</factory>
          <factory>com.humanfactor.emf.vernacular.app.codegen.ApplicationGeneratorAdapterFactory</factory>
          <factory>com.humanfactor.emf.vernacular.app.codegen.BrowserApplicationGeneratorAdapterFactory</factory>
          <factory>com.humanfactor.emf.vernacular.app.codegen.IconsGeneratorAdapterFactory</factory>
        </generatorAdapterFactories>
        <generatorClasspath> <!-- (2) -->
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.validation.codegen.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.app.codegen.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.validation.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.icons.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.edit.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.expression.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.model.jar</element>
        </generatorClasspath>
        <customProjectTypes> <!-- (3) -->
          <customProjectType>
            <name>com.humanfactor.emf.vernacular.validation.codegen.ValidationProject</name>
            <workspaceDirectory>/library.validation</workspaceDirectory>
            <outputDirectory>${project.basedir}/../library.validation</outputDirectory>
          </customProjectType>
          <customProjectType>
            <name>com.humanfactor.emf.vernacular.app.codegen.ApplicationProject</name>
            <workspaceDirectory>/library.app</workspaceDirectory>
            <outputDirectory>${project.basedir}/../library.app</outputDirectory>
          </customProjectType>
          <customProjectType>
            <name>com.humanfactor.emf.vernacular.app.codegen.BrowserApplicationProject</name>
            <workspaceDirectory>/library.web</workspaceDirectory>
            <outputDirectory>${project.basedir}/../library.web</outputDirectory>
          </customProjectType>
          <customProjectType>
            <name>com.humanfactor.emf.vernacular.app.codegen.IconsProject</name>
            <workspaceDirectory>/library.app</workspaceDirectory>
            <outputDirectory>${project.basedir}/../library.app</outputDirectory>
          </customProjectType>
        </customProjectTypes>
        <uriMappings> <!-- (4) -->
          <property>
            <name>platform:/resource/library/</name>
            <value>${project.baseUri}</value>
          </property>
        </uriMappings>
      </configuration>
    </execution>
  </executions>
</plugin>
```

1. **`generatorAdapterFactories`** names Vernacular's four generators. ModelForge creates each
   from its `DESCRIPTOR`. Listed factories replace EMF's own, so this execution writes no model or
   edit code: keep those in an execution of their own, with `projectTypes`. List one factory to
   run only that generator.
2. **`generatorClasspath`** is where ModelForge loads the generators from: the jars of
   `com.humanfactor.emf.vernacular.validation.codegen`, `com.humanfactor.emf.vernacular.app.codegen`,
   `com.humanfactor.emf.vernacular.validation` and `com.humanfactor.emf.vernacular.expression` (the validation
   generator reads the model's rules with these two), taken
   from the `plugins` folder of a build of Vernacular's p2 repository
   (`releng/com.humanfactor.emf.vernacular.repository/target/repository`), renamed without their versions here.
   The application generator loads the validation generator's classes, so list all four even
   to run it alone. The icons generator also needs the bundles `com.humanfactor.emf.vernacular.icons`,
   `com.humanfactor.emf.vernacular.edit` and `com.humanfactor.emf.vernacular.model`.
3. **`customProjectTypes`** sends each generator's plug-in to a folder. `name` is the
   generator's project type; `workspaceDirectory` is the project the GenModel names for it (by
   default the model plug-in's directory followed by `.validation`, `.app` or `.web`, or the
   `projectDirectory` or `webProjectDirectory` key of the GenModel's annotations); `outputDirectory` is where it
   goes. List the browser application after the application, so it reads the application's model file,
   and the [icons](../presentation/icons.md#generating-the-icons) last, with the application's folders: they are
   made from its model file and go beside it.
4. **`uriMappings`** is needed only when the GenModel refers to its `.ecore` or to other models
   through `platform:/resource/...` or `platform:/plugin/...` URIs, as one saved in an Eclipse
   workspace usually does. Map each such prefix to the folder that holds it; both name and value
   end in `/`. A GenModel whose references are relative paths needs none.

What ModelForge generates is the same, file for file, as Eclipse's Generate Application and
Generate Validation Code, apart from the `.project`, `.classpath` and `.settings` files an Eclipse
workspace adds; the browser application's `build.mjs` names the `.ecore` files relative to where it is written. Regenerating keeps `@generated NOT` methods and leaves an edited `MANIFEST.MF`,
`build.properties` and `plugin.xml` alone, as in Eclipse. `examples/modelforge-librarian` is a
working project that generates Librarian's plug-ins and browser application this way: `generate.sh` copies the jars from a
built repository and runs it, and CI compares its output with Eclipse's.
