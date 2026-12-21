# Releasing

A release is a `v<version>` tag on `main`. CI builds and tests the tag, checks the install, and
publishes the zipped p2 repository as a GitHub Release. Afterwards, every version moves to the
next snapshot.

## 1. Before tagging

- `main` is green in CI.
- The version in the root `pom.xml` is the one to release: `0.1.0-SNAPSHOT` releases as `0.1.0`.
  To release a different version, change it first, as in step 4.
- The API is as intended. From the second release on, the baseline check in CI compares it with
  the last release and fails when a package version didn't rise enough (see [api.md](api.md)).
- `NOTICE.md` matches what ships. Check it whenever the Bindery pin (`BINDERY_REF` in
  `.github/workflows/build.yml`), the target platform or the features changed.
- The roadmap and README describe what the release contains.

## 2. Tag

Tag the commit on `main` that CI built, and push the tag:

```bash
git fetch origin main
```

```bash
git tag -a v0.1.0 -m "Vernacular 0.1.0" origin/main
```

```bash
git push origin v0.1.0
```

The tag must match the version in `pom.xml`, or the release job stops before publishing.

## 3. Let CI publish

The Build workflow runs for the tag as for any push:

1. builds Bindery at its pinned commit, then Vernacular, with all tests;
2. compares the API with the last release, if there is one;
3. installs both features from the built repository into a bare Eclipse platform;
4. uploads the zipped repository.

The `release` job then checks the tag against `pom.xml` and creates the GitHub Release
`v<version>`, titled "Vernacular <version>", with `vernacular-repository-<version>.zip` attached
and notes generated from the merged pull requests. Edit the notes on GitHub if they need it.

Bundles in a release keep their timestamp qualifiers, such as `0.1.0.202612081543`.

If the build fails, nothing is published. Fix it on `main`, then move the tag to the fixed commit:

```bash
git push --delete origin v0.1.0
```

```bash
git tag -d v0.1.0
```

Then tag again as in step 2.

### Maven Central

The Build workflow doesn't publish to Maven Central. To publish the release's Central bundles
(README, Maven Central), start the "Publish to Maven Central" workflow from the Actions tab with
**Use workflow from** set to the release tag. It refuses any other ref, sets the release version in
its own checkout, and by default leaves the validated deployment in the Central Portal until it is
published there. Versions on Central are permanent.

## 4. Move to the next snapshot

Do this right after the release. Until it is merged, CI on `main` fails: once the release exists,
the baseline check sees bundles that changed but still carry the released version.

Pick the next version: the next micro version (`0.1.1`) if only fixes are planned, or the next
minor version (`0.2.0`) for new API. Then, on a branch:

```bash
mvn -B org.eclipse.tycho:tycho-versions-plugin:5.0.4:set-version -DnewVersion=0.2.0-SNAPSHOT
```

This updates the root and module poms, every `Bundle-Version`, the feature versions, and the
exported package versions that equal the old version. It needs neither Bindery nor the target
platform. Check the diff, build, and merge it through a pull request.

## 5. Check the release

- Download the zip from the release, and install it into Eclipse 2025-09 as
  [Installing](operators/installing.md) describes.
- Point [vernacular.target](https://github.com/sdybiec/vernacular/blob/main/docs/vernacular.target) at the zip, set it as the target platform, and
  build an application against it.
