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
  `createInteraction()`, `createInitialization()` and `configure(document)`, for save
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
| `pluginId`, `packageName`, `projectDirectory` | `<model plug-in>.app` | Where the plug-in goes |

Unknown keys and bad values are reported as warnings, and the rest is still generated; an
unknown root class stops generation. As with validation code, regeneration keeps methods marked
`@generated NOT` and leaves an edited `MANIFEST.MF`, `build.properties` and `plugin.xml` alone.
A Vernacular model file is written only when there is none, so it's the application's own
afterwards; delete it to use the annotations alone. An application generated before files existed
needs `model/` added to `bin.includes` in its `build.properties`, since that file isn't rewritten.
The generator also runs from code: `ApplicationGenerator.generate(genModel, monitor)`. Model
upgrades stay in the model plug-in, where Cambium finds them.

## Generating without Eclipse

Both generators, the application's and the validation code's, also run in plain Maven with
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
        </generatorAdapterFactories>
        <generatorClasspath> <!-- (2) -->
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.validation.codegen.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.app.codegen.jar</element>
          <element>${vernacular.plugins}/com.humanfactor.emf.vernacular.validation.jar</element>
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

1. **`generatorAdapterFactories`** names Vernacular's two generators. ModelForge creates each
   from its `DESCRIPTOR`. Listed factories replace EMF's own, so this execution writes no model or
   edit code: keep those in an execution of their own, with `projectTypes`. List one factory to
   run only that generator.
2. **`generatorClasspath`** is where ModelForge loads the generators from: the jars of
   `com.humanfactor.emf.vernacular.validation.codegen`, `com.humanfactor.emf.vernacular.app.codegen` and
   `com.humanfactor.emf.vernacular.validation` (the validation generator reads the model's rules with it), taken
   from the `plugins` folder of a build of Vernacular's p2 repository
   (`releng/com.humanfactor.emf.vernacular.repository/target/repository`), renamed without their versions here.
   The application generator loads the validation generator's classes, so list all three even
   to run it alone.
3. **`customProjectTypes`** sends each generator's plug-in to a folder. `name` is the
   generator's project type; `workspaceDirectory` is the project the GenModel names for it (by
   default the model plug-in's directory followed by `.validation` or `.app`, or the
   `projectDirectory` key of the GenModel's annotations); `outputDirectory` is where it goes.
4. **`uriMappings`** is needed only when the GenModel refers to its `.ecore` or to other models
   through `platform:/resource/...` or `platform:/plugin/...` URIs, as one saved in an Eclipse
   workspace usually does. Map each such prefix to the folder that holds it; both name and value
   end in `/`. A GenModel whose references are relative paths needs none.

What ModelForge generates is the same, file for file, as Eclipse's Generate Application and
Generate Validation Code, apart from the `.project`, `.classpath` and `.settings` files an Eclipse
workspace adds. Regenerating keeps `@generated NOT` methods and leaves an edited `MANIFEST.MF`,
`build.properties` and `plugin.xml` alone, as in Eclipse. `examples/modelforge-librarian` is a
working project that generates Librarian's plug-ins this way: `generate.sh` copies the jars from a
built repository and runs it, and CI compares its output with Eclipse's.
