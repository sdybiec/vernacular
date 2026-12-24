# EMFStore servers

Applications with `com.humanfactor.emf.vernacular.emfstore.feature` keep documents as projects on an
EMFStore server, through Bindery's EMFStore engine, and work on local copies offline. They need **EMFStore
2.0.0**, from a [fork of EMFStore](https://github.com/sdybiec/org.eclipse.emf.emfstore.core) that runs
on Java 21. An EMFStore 1.9.0 server doesn't understand its client: see [Moving from EMFStore
1.9.0](#moving-from-emfstore-190).

Download the server for Linux, Windows or macOS from the fork's
[release 2.0.0](https://github.com/sdybiec/org.eclipse.emf.emfstore.core/releases/tag/v2.0.0), and run it
with the fork's documentation; this page lists what Vernacular applications need from it. The client installs
from `https://sdybiec.github.io/org.eclipse.emf.emfstore.core/releases/2.0.0/`, which Vernacular's p2
repository references.

## Certificates

EMFStore's client trusts a server only through its certificate, and a new client holds none. So:

1. Start the server. It makes its own keystore, `emfstoreServer.keystore` in its folder, and writes its
   certificate beside it, `emfstoreServer.crt`. To use a key of your own, put your keystore there first,
   and set its alias and password in `conf/es.properties`.
2. Give the application's developers that certificate, PEM or DER. The application adds it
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
- Users who sync at the same moment wait their turn on the server. After 30 seconds a Sync fails with
  EDOC-707, and the user's changes stay pending: they try again.
- The server accepts serialized Java values only of the classes it is told about. If documents hold
  attachments, set `emfstore.serialization.allow` in `conf/es.properties` to
  `com.humanfactor.emf.bindery.core.EDocumentAttachment;com.humanfactor.emf.bindery.core.EDocumentAttachment$SerializedForm`;
  a Commit that sets an attachment fails without it.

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

## Moving from EMFStore 1.9.0

EMFStore 2.0 reads the server folders and client workspaces of 1.9.0, but the two can't talk to each other, and
there is no way back once 2.0 has written its data. Copy the server's folder first, then upgrade the server and
every client together, as EMFStore's
[migration guide](https://github.com/sdybiec/org.eclipse.emf.emfstore.core/blob/HEAD/docs/migrating-from-1.x.md)
describes. Give the server a new key if it still uses the one EMFStore 1.x came with, which everybody has.
