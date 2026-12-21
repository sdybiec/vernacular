# Maven Central

Bundles that plain Java and Maven builds can use can also be published to Maven Central as
`com.humanfactor.emf:<bundle symbolic name>`: today the model, edit and validation bundles, the two
code generators and the model file tools. The others need artifacts that aren't on Central and are
in the p2 repository only (see [Maven Central and the
browser](../customization.md#maven-central-and-the-browser)). `releng/central/bundles.txt` lists
the published bundles, and `python3 releng/central/pom.py check --online` checks that everything
they require is on Central. To see what would be uploaded without uploading it, after building
Bindery beside Vernacular:

```bash
mvn -pl releng/com.humanfactor.emf.vernacular.target install
```

```bash
mvn -Pcentral -Dgpg.skip -DskipUpload=true -DskipTests -pl "$(python3 releng/central/pom.py modules)" deploy
```

The files are in `bundles/com.humanfactor.emf.vernacular.validation/target/central-deferred`. The
"Publish to Maven Central" workflow (`.github/workflows/central.yml`) uploads them for real. It
runs only when started from the Actions tab on a release tag, publishing `v0.1.0`'s
`0.1.0-SNAPSHOT` build as `0.1.0`, and needs four repository secrets: `CENTRAL_TOKEN_USERNAME` and
`CENTRAL_TOKEN_PASSWORD` (a Central Portal user token for the `com.humanfactor` namespace), and
`GPG_PRIVATE_KEY` and `GPG_PASSPHRASE` (the signing key, whose public half is on a key server
Central reads).
