# Contributing to Vernacular

Thanks for helping. A few things keep the project healthy.

## Build and test

```bash
mvn verify
```

Every change needs tests. New behaviour gets a test that fails without it; bug fixes get a
test that reproduces the bug. Tests live in `tests/<bundle>.tests` and run headless.

## Code

- Java 17 language level for runtime bundles. No new third-party dependencies without
  discussion: the runtime should need only EMF and the Eclipse platform.
- Every source file starts with the EPL-2.0 header used in the existing files.
- Public API gets Javadoc that says what it does for the caller.
- User-facing text speaks the user's language: messages name objects and features through
  `Labels`, not metamodel names.

## Licensing

By contributing you agree that your contribution is licensed under the
[Eclipse Public License 2.0](LICENSE). Don't copy code from other projects unless its license
is compatible with EPL-2.0. Say where it came from in the pull request and record it in
[NOTICE.md](NOTICE.md).
