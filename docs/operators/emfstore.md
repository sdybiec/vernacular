# EMFStore servers

Applications with `com.humanfactor.emf.vernacular.emfstore.feature` keep documents as projects on an
EMFStore server, through Bindery's EMFStore engine, and work on local copies offline. They need **EMFStore
2.16.1**, from a [fork of EMFStore](https://github.com/sdybiec/org.eclipse.emf.emfstore.core) that runs
on Java 21. An EMFStore 1.9.0 server doesn't understand its client: see [Moving from EMFStore
1.9.0](#moving-from-emfstore-190).

**Update every server that runs an earlier 2.x version.** Up to 2.13.1, a server opened addresses that a request
named, such as a file of its own or a web address in its network, and a login attempt was enough. Since 2.13.2, it doesn't.

Download the server for Linux, Windows or macOS from the fork's
[release 2.16.1](https://github.com/sdybiec/org.eclipse.emf.emfstore.core/releases/tag/v2.16.1), and run it
with the fork's documentation; this page lists what Vernacular applications need from it. The client installs
from `https://sdybiec.github.io/org.eclipse.emf.emfstore.core/releases/2.16.1/`, which Vernacular's p2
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

A new server keeps users' passwords in its own data; one that was set up before 2.3.0 goes on reading them from
`conf/user.properties` until you move them. To stop someone signing in without deleting the account, disable it. EMFStore's
[Users and access](https://github.com/sdybiec/org.eclipse.emf.emfstore.core/blob/v2.16.1/docs/administration.md#users-and-access)
describes both.

## Projects

- A document's URI is `emfstore://<host>[:<port>]/<projectId>/<name>`, on port 8080 unless it names another. New makes a project
  from `emfstore://<host>[:<port>]/new/<name>`, and the document's URI then has the project's ID. A project's own address,
  `emfstore://<host>[:<port>]/<projectId>`, still opens it while it holds one document, so saved addresses go on working.
- A project can hold several documents, in folders. Who may use them is decided for the whole project.
- Users check a project out into a local copy, and Commit, Update and Sync exchange changes with the
  server. A copy behind the server fails a Commit with EDOC-703 until Update or Sync brings it up to date.
- Users who sync at the same moment wait their turn on the server. After 30 seconds a Sync fails with
  EDOC-707, and the user's changes stay pending: they try again.
- The server accepts serialized Java values only of the classes it is told about. If documents hold
  attachments, set `emfstore.serialization.allow` in `conf/es.properties` to
  `com.humanfactor.emf.bindery.core.EDocumentAttachment;com.humanfactor.emf.bindery.core.EDocumentAttachment$SerializedForm`;
  a Commit that sets an attachment fails without it.
- A server in maintenance, or whose disk is almost full, refuses changes and still answers reads: Commit and
  Sync fail with EDOC-604 and the server's reason, and the changes stay in the local copy.

## Who may use a project

A project's administrators decide in the application, with File > Access..., who may read it (Reader), also
commit (Writer), or also delete it and change access (Administrator). A server administrator can do so for
every project.

- The user must exist on the server (EDOC-505): add accounts there first.
- Only a server administrator can take the role of administrator away again, and the last one stays (EDOC-504).
- The dialog lists only roles given to a user directly. Members of a group and the server's administrators can
  have access too.
- A server without `AssignRoleToOrgUnit` in `emfstore.accesscontrol.projectadmin` keeps every role change to
  its own administrators (EDOC-502).

## Upgrading projects

When the model changes, the server's stored projects are upgraded by the fork's Cambium migrator,
`org.eclipse.emf.emfstore.migration.cambium`, which `emfstore.feature` also installs on clients:

1. Install the fork's feature *EMFStore Cambium Migration* on the server, with the application's model
   bundles and their Cambium upgraders. The server finds upgraders that are declared with Cambium's
   extension points; an application that builds its versions in code, with `ModelEvolution`, needs a bundle on
   the server that registers them with `CambiumUpgraders.getDefault()`.
2. Try it with `-Demfstore.migration=dry-run`, which changes nothing and reports what would fail.
3. Start the server once in EMFStore's migration mode, `-Demfstore.migration=true`. It makes a backup, upgrades
   every stored project, history included, and stops without serving.
4. Start the server as usual.

Elements keep their IDs, so history still applies. If a project can't be read or upgraded, the run ends with
an error and the projects are as they were. If an upgrade step computes values, the log names the versions whose
history no longer leads to the upgraded state: users with a copy of an older version have to check the
project out again. EMFStore's
[Upgrading stored models](https://github.com/sdybiec/org.eclipse.emf.emfstore.core/blob/v2.16.1/docs/administration.md#upgrading-stored-models)
has the details.

Clients with the migrator upgrade their local copies, uncommitted changes included, when EMFStore's client
starts, so they go on working against the upgraded server. Each copy is first kept as it was, in the folder
`before-upgrade` of the client's workspace. If one copy can't be upgraded, no EMFStore model opens until it can:
EDOC-301 names the copy and the reason. Until the server is upgraded, a
newer client opens its projects read-only, upgraded in memory, after asking (EDOC-202).

## Moving from EMFStore 2.0.0

A 2.0.0 server stored some clients' commits as links that are empty after a restart, though not the commits of
Vernacular applications, whose pending changes are kept in memory. If other clients commit to your server, read
[Versions that 2.0.0 damaged](https://github.com/sdybiec/org.eclipse.emf.emfstore.core/blob/v2.16.1/docs/administration.md#versions-that-200-damaged)
before you upgrade it.

## Moving from EMFStore 1.9.0

EMFStore 2 reads the server folders and client workspaces of 1.9.0, but the two can't talk to each other, and
there is no way back once 2.x has written its data. Copy the server's folder first, then upgrade the server and
every client together, as EMFStore's
[migration guide](https://github.com/sdybiec/org.eclipse.emf.emfstore.core/blob/HEAD/docs/migrating-from-1.x.md)
describes. Give the server a new key if it still uses the one EMFStore 1.x came with, which everybody has.
