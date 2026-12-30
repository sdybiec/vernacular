# API

Vernacular's API is the set of packages its bundles export without `x-internal` or `x-friends`.
From 0.1.0 on, those packages follow [OSGi semantic versioning](https://docs.osgi.org/whitepaper/semantic-versioning/),
and the build checks them against the last release.

## Reference documentation

<div class="grid cards" markdown>

-   **Java API**

    ---

    Javadoc for every package a Vernacular bundle exports as API, without `x-internal` or `x-friends`.

    <a href="java/">Open the Java API</a>

-   **TypeScript API**

    ---

    The API of `@humanfactor/vernacular-web`, browser Vernacular's headless core and its web components.

    <a href="typescript/">Open the TypeScript API</a>

</div>

## Packages

| Package | Bundle | Status |
|---|---|---|
| `com.humanfactor.emf.vernacular.expression` | expression | API |
| `com.humanfactor.emf.vernacular.expression.dependency` | expression | API |
| `com.humanfactor.emf.vernacular.expression.path` | expression | API |
| `com.humanfactor.emf.vernacular.validation` | validation | API |
| `com.humanfactor.emf.vernacular.validation.fix` | validation | API |
| `com.humanfactor.emf.vernacular.validation.tracking` | validation | API |
| `com.humanfactor.emf.vernacular.validation.edit` | validation.edit | API |
| `com.humanfactor.emf.vernacular.validation.ui` | validation.ui | API |
| `com.humanfactor.emf.vernacular.edit` | edit | API |
| `com.humanfactor.emf.vernacular.edit.delete` | edit | API |
| `com.humanfactor.emf.vernacular.edit.derived` | edit | API |
| `com.humanfactor.emf.vernacular.edit.init` | edit | API |
| `com.humanfactor.emf.vernacular.edit.label` | edit | API |
| `com.humanfactor.emf.vernacular.edit.ui` | edit.ui | API |
| `com.humanfactor.emf.vernacular.edit.ui.properties` | edit.ui | API |
| `com.humanfactor.emf.vernacular.edit.ui.table` | edit.ui | API |
| `com.humanfactor.emf.vernacular.app` | app | API |
| `com.humanfactor.emf.vernacular.app.report` | app | API |
| `com.humanfactor.emf.vernacular.report` | report | API |
| `com.humanfactor.emf.vernacular.app.ui` | app.ui | API |
| `com.humanfactor.emf.vernacular.validation.codegen` | validation.codegen | Internal, friends: the generator bundles and their tests |
| `com.humanfactor.emf.vernacular.validation.codegen.templates` | validation.codegen | Internal |
| `com.humanfactor.emf.vernacular.validation.codegen.ui` | validation.codegen.ui | Internal, friends: app.codegen.ui and the generator tests |
| `com.humanfactor.emf.vernacular.app.codegen` | app.codegen | Internal, friends: app.codegen.ui and its tests |
| `com.humanfactor.emf.vernacular.app.codegen.templates` | app.codegen | Internal |
| `com.humanfactor.emf.vernacular.app.codegen.ui` | app.codegen.ui | Internal, friends: its tests |

**The runtime packages are API.** Applications use them directly: generated code and the
Librarian example call `ModelApplication`, `ModelWorkbenchAdvisor`, `ModelNavigator`,
`ModelPerspective`, `ModelDocument`, `Presentation`, `VernacularValidator`, `ModelRules` and
`DeletionRules`. Applications extend or configure the editors, views, property sheet, tables,
rules and fixes. Helpers that only their own package uses are package-private.

**The generator packages are internal.** The generators plug into EMF's `Generator` as their own
project types, so tools reach them through EMF and through the Generate Validation Code and
Generate Application commands, never by calling Vernacular's classes. The Ecore annotations that
the generators read are documented in the README, and are treated as API.

## Rules

- **Package versions.** An exported API package is versioned on its own. Adding to it, such as a
  new public method or class, raises its minor version. Removing or changing something raises its
  major version. A change that leaves its API alone raises only its micro version.
- **Bundle versions.** A bundle's version rises at least as much as its highest package version
  rise. After a release, every bundle moves past the released version, even before it changes.
- **Internal packages** carry `x-internal:=true`, or `x-friends` naming the bundles allowed to
  use them. Their versions don't follow the API rules, and the baseline check skips them.
- **New public classes** are API from the release that adds them, so keep helpers
  package-private unless another package needs them.

## The baseline check

The `api-baseline` profile in `pom.xml` runs `tycho-baseline-plugin` against a released p2
repository. CI downloads the zip of the latest GitHub Release and passes it in, so the check runs
on every build once 0.1.0 is released. It fails the build when:

- an API package changed but its version did not rise enough (the report suggests a version), or
- a bundle's content changed but its version is still the released one.

To run the check locally against a release:

```bash
mvn verify -Dbaseline.repository='jar:file:/path/to/vernacular-repository-0.1.0.zip!/'
```

The example and the test bundles are never released, so they set `tycho.baseline.skip`. A new
bundle has no baseline either, so until its first release it sets
`pom.model.property.tycho.baseline.skip = true` in its `build.properties`.
