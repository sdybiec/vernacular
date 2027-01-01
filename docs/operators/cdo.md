# CDO servers

Applications with `com.humanfactor.emf.vernacular.cdo.feature` open shared models from a
[CDO](https://eclipse.dev/cdo/) server through Bindery's CDO engine: several users edit the same model,
and each sees the others' commits as they arrive. Set up and run the server with CDO's own documentation;
this page lists what Vernacular applications need from it. Developers have
[a server of their own](../developers/application/shared-models.md#a-server-to-develop-with), which isn't for
production.

## Connecting

- Clients use CDO 4.28, from the Eclipse 2025-09 release, over Net4j's TCP transport, on CDO's port
  **2036** unless the document's URI names another. An application can connect another way, such as over
  SSL, when its developers give Bindery a connector.
- A document's URI is `cdo://<server>[:<port>]/<repository>/<path>`: the server, then the repository
  name and the resource's path in the repository.
- A server that can't be reached fails with EDOC-601; a connection lost while a document is open with
  EDOC-602, and the user's uncommitted changes stay open. The application connects again by itself.

- Opening a model loads all of it, so the client needs memory for the whole model. A library of 33,900
  objects sends about 5 MB.

## Repository setup

What the repository keeps decides what users can do:

| Users want | The repository must |
|---|---|
| To edit a shared model together, with locks | Nothing more |
| History: past commits, Compare with Now, commit comments | Keep audits (`supportingAudits`) |
| Branches: Switch, New and Merge Branch | Keep audits and branches (`supportingBranches`) |
| To work offline against it (`cdo.offline.feature`) | Make object IDs on the client (`idGenerationLocation` `CLIENT`, so IDs are UUIDs) and keep audits and branches |
| Duplicate keys refused, whatever application sends them | Commit one at a time (`serializeCommits`) and have Bindery's check (`keyCheck`) |
| Find to search on the server | Nothing more, if the server has CDO's OCL query handler (`org.eclipse.emf.cdo.server.ocl`) |

Users see what a repository lacks with **File > Repository Information**: it lists what the repository offers and the
settings above it would need for the rest, to copy into a message to you.

Checking a model out for offline work from any other repository fails with EDOC-109 and changes
nothing. Online editing works with either setup. Offline work uses the repository's `MAIN` branch only.

Decide this before the repository has data: a repository keeps the audits, branches and kind of IDs it was created
with.

### A cdo-server.xml with everything

CDO's server reads its settings from `cdo-server.xml`, in its configuration folder. This one offers everything in the
table, and asks users to sign in:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<cdoServer>

  <acceptor type="tcp" listenAddr="0.0.0.0" port="2036"/>

  <repository name="library">

    <!-- History, branches and offline work -->
    <property name="supportingAudits" value="true"/>
    <property name="supportingBranches" value="true"/>
    <property name="idGenerationLocation" value="CLIENT"/>

    <!-- Duplicate keys refused -->
    <property name="serializeCommits" value="true"/>
    <keyCheck/>

    <!-- Sign-in, with a line name=password for each user -->
    <userManager type="file" description="@config/users.properties"/>

    <store type="db">
      <mappingStrategy type="horizontal"/>
      <dbAdapter name="h2"/>
      <dataSource class="org.h2.jdbcx.JdbcDataSource" URL="jdbc:h2:file:/var/lib/cdo/library"/>
    </store>

  </repository>

</cdoServer>
```

- **Change the names**: the repository's, which is part of each document's address, and the database's folder.
- **`keyCheck`** needs the bundles `com.humanfactor.emf.bindery.engine.cdo.server` and `com.humanfactor.emf.bindery.keys`
  in the server. Vernacular's p2 repository has both, in
  `com.humanfactor.emf.vernacular.cdo.server.feature`. CDO ignores the element without a word if they aren't there, so
  try a duplicate key once.
- **The users' file** holds the passwords as they are, so let only the server's account read it. Without
  `userManager`, the server asks nobody to sign in.
- **The connection isn't encrypted.** Keep the port inside a private network or a VPN, or use Net4j's SSL
  acceptor, for which the application's developers give Bindery a connector.
- **Another database**, such as PostgreSQL, needs its adapter and driver in the server, and its names in `dbAdapter`
  and `dataSource`. See CDO's documentation. Vernacular is tested with H2.
- **Back up** the database as its maker says; it holds every version of every model.

## Local copies

An application working offline keeps one local copy per server and repository, in a small CDO
repository of its own on the user's machine, stored by CDO's DB store in H2. By default it's in the
application's data area; its developers can choose another folder. Every offline document of one
repository shares that copy, so a Commit sends the saved changes of all of them as one commit.

## Upgrades

CDO keeps each object under the model version it was committed with. When a user opens a model stored
under an older version, the application asks first (EDOC-202), then upgrades it in the user's
transaction, and the user's Commit stores the upgrade. The upgraded objects get new IDs, so references
into them from other documents need fixing (EDOC-303). See [Upgrading models](upgrading.md).
