# Contributing to Vernacular

Thanks for helping. A few things keep the project healthy.

## Build and test

```bash
mvn verify
```

Every change needs tests. New behaviour gets a test that fails without it; bug fixes get a
test that reproduces the bug. Tests live in `tests/<bundle>.tests` and run headless.

## Working in Eclipse

Use the Eclipse IDE for RCP and RAP Developers, run on a JDK of at least the bundles' Java level.

1. File > Import > General > Existing Projects into Workspace, select the clone, and check
   "Search for nested projects".
2. Open `releng/com.humanfactor.emf.vernacular.target/com.humanfactor.emf.vernacular.target.target` and click "Set as Active
   Target Platform".
3. Import Bindery's projects from its checkout beside this one (`../bindery`) the same way. The
   application bundles need them, and the target platform doesn't include Bindery: the Maven
   build reads it from a p2 repository built from that checkout. Keep Vernacular's target
   platform active: it includes everything Bindery needs.

Each project's `.classpath` and `.settings` set its Java level, from its manifest's
`Bundle-RequiredExecutionEnvironment`, and UTF-8 source. If a project changes Java level, change
its manifest, `.classpath` and `org.eclipse.jdt.core.prefs` together. Tycho compiles with the
same settings.

## Code

- Java 21 language level, for runtime bundles too. No new third-party dependencies without
  discussion: the runtime needs only EMF, the Eclipse platform, and the model projects it
  builds on (Bindery for persistence, Cambium for model upgrades).
- Every source file starts with the EPL-2.0 header used in the existing files.
- Public API gets Javadoc that says what it does for the caller.
- User-facing text speaks the user's language: messages name objects and features through
  `Labels`, not metamodel names.

## Licensing

By contributing you agree that your contribution is licensed under the
[Eclipse Public License 2.0](LICENSE). Don't copy code from other projects unless its license
is compatible with EPL-2.0. Say where it came from in the pull request and record it in
[NOTICE.md](NOTICE.md).
