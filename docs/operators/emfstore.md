# EMFStore servers

Applications with `com.humanfactor.emf.vernacular.emfstore.feature` keep documents as projects on an
[EMFStore](https://eclipse.dev/emfstore/) **1.9.0** server, through Bindery's EMFStore engine, and work
on local copies offline. Install and run the server with EMFStore's own documentation; this page lists
what Vernacular applications need from it. The client installs from EMFStore's site,
`https://download.eclipse.org/emfstore/releases_19/190`, which Vernacular's p2 repository references.

## Certificates

EMFStore's client trusts a server only through its certificate, and the keystore EMFStore 1.9.0 ships
holds a certificate that expired in 2011 (SHA-1, 1024-bit RSA). So:

1. Give the server a keystore of its own, `emfstoreServer.keystore` in the server's folder; the JDK's
   `keytool` makes one.
2. Give the application's developers the server's X.509 certificate, PEM or DER. The application adds it
   for each server, with its host and port (`EmfStoreDocumentEngine.addServer`), before File > Open from
   Server... offers that server. A server the application never added fails to connect.

## Signing in

EMFStore's server always asks users to sign in. The application asks for the user's name and password
the first time it reaches a server, up to three times, and fails with EDOC-501 if they're refused. It
never stores the password. An expired session fails the call with EDOC-503, and the next call signs in
again.

## Projects

- A document's URI is `emfstore://<host>[:<port>]/<projectId>`, on port 8080 unless it names another. New makes a project from
  `emfstore://<host>[:<port>]/new/<name>`, and the document then takes the project's ID.
- Users check a project out into a local copy, and Commit, Update and Sync exchange changes with the
  server. A copy behind the server fails a Commit with EDOC-703 until Update or Sync brings it up to date.

## Upgrading projects

When the model changes, the server's stored projects are upgraded by Bindery's Cambium migrator,
`com.humanfactor.emf.bindery.engine.emfstore.migration`, which `emfstore.feature` also installs on
clients:

1. Install the migrator bundle on the server, with the application's model bundles and their Cambium
   upgraders.
2. Start the server once in EMFStore's migration mode, `-Demfstore.migration=true`. It upgrades every
   stored project, history included, and stops without serving.
3. Start the server as usual.

Elements keep their IDs, so history still applies. A value that an upgrade step changes in code shows
its old value in history from before the upgrade. A project the migrator can't read or upgrade is left
as it was, and EMFStore logs why. The migrator works with change packages kept in memory, EMFStore's
default; a server that keeps them in files (`emfstore.server.fileBasedChangePackage`) is refused.

Clients with the migrator upgrade their local copies, uncommitted changes included, when the
application starts, so they go on working against the upgraded server. Until the server is upgraded, a
newer client opens its projects read-only, upgraded in memory, after asking (EDOC-202).
