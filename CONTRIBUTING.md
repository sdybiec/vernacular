# Contributing to Vernacular

Thanks for helping. A few things keep the project healthy.

## Build and test

```bash
mvn verify
```

Every change needs tests. New behaviour gets a test that fails without it; bug fixes get a
test that reproduces the bug. Tests live in `tests/<bundle>.tests` and run headless.

## Working in Eclipse

[Working in Eclipse](https://sdybiec.github.io/vernacular/contributing/eclipse/) sets up an IDE in one step with the Eclipse Installer, or
by hand: import every project, searching for nested projects, and set
`releng/com.humanfactor.emf.vernacular.ide/vernacular-ide.target` as the active target platform. It
has Bindery, from the p2 repository Bindery publishes, so its projects needn't be in the workspace.

Each project's `.classpath` and `.settings` set Java 21 and UTF-8 source, as Tycho compiles. After
adding a module or a test bundle, or changing the build's target platform, run
`python3 releng/com.humanfactor.emf.vernacular.ide/eclipse.py --write`; CI checks it.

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
