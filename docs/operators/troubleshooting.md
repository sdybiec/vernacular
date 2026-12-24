# Troubleshooting

Vernacular applications report problems with documents and servers with Bindery's error codes. The full
catalog is [Bindery's errors](https://github.com/sdybiec/Bindery/blob/main/docs/spec/03-errors.md); these
are the ones operators meet most:

| Code | Meaning | What to check |
|---|---|---|
| EDOC-101 | Not found | The document's URI: the server, repository or project, and path |
| EDOC-108 | No local copy | The application doesn't check out on Open; use File > Open from Server... |
| EDOC-109 | Offline unavailable | The CDO repository's setup for offline work ([CDO servers](cdo.md#repository-setup)) |
| EDOC-201 | Metamodel not installed | The application doesn't have the model the project was made with |
| EDOC-202 | Upgrade needed | The data is at an older model version; see [Upgrading models](upgrading.md) |
| EDOC-204 | Newer version | The data is at a newer model version than the application; upgrade the application |
| EDOC-303 | Unresolved references | References into objects an upgrade replaced, or into a document that moved |
| EDOC-401 | Not saved | For Vellum, a commit from a different metamodel than the project's |
| EDOC-501 | Sign-in needed | The user's name and password for the EMFStore server |
| EDOC-503 | Session expired | Nothing: the next call signs in again |
| EDOC-601 | Server unreachable | The server is running, its host and port, firewalls (CDO's port is 2036, EMFStore's and Vellum's 8080) |
| EDOC-602 | Connection lost | The network; the user's uncommitted changes stay open |
| EDOC-701 | Commit refused | Another user committed conflicting changes; the user resolves them in the conflict dialog |
| EDOC-702 | Merge needed | Update or Sync found conflicts; the user resolves them with Resolve Conflicts... |
| EDOC-703 | Out of date | The local copy is behind the server; Update or Sync first |
| EDOC-704 | Locked | Another user holds a lock; the message names them |
| EDOC-707 | Busy | Other users were syncing the same EMFStore or Vellum project the whole time; the user tries again. If it lasts, a client holds the project, which the server frees after 30 seconds |

If an application can't reach an EMFStore server that is running, check that it was given the server's
certificate: see [Certificates](emfstore.md#certificates).
