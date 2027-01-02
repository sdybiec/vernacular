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
| EDOC-206 | Changes not carried | The project was upgraded, and the user's uncommitted changes couldn't move with it: open the copy read-only and Save As... to keep them |
| EDOC-408 | Model not supported | Nothing on the server: CDO can't store the feature map the message names, so the developers have to replace it in the model |
| EDOC-501 | Sign-in needed | The user's name and password for the EMFStore server |
| EDOC-502 | Access denied | The user's rights on the server; on Vellum and EMFStore, a project's administrators change its users' roles with File > Access... |
| EDOC-503 | Session expired | Whether the user's password changed. A session that ends is signed in again without asking; this means that the server refused the password it was given before. The next call asks for the new one |
| EDOC-504 | Last administrator | Make someone else an administrator first |
| EDOC-505 | Unknown user | The name, or add the user on the EMFStore server |
| EDOC-506 | Access not changed | The message gives the server's reason |
| EDOC-601 | Server unreachable | The server is running, its host and port, firewalls (CDO's port is 2036, EMFStore's and Vellum's 8080) |
| EDOC-602 | Connection lost | The network, or whether the user's password changed; the user's uncommitted changes stay open. For CDO models, a bar above the model says so after two seconds; the application connects again by itself, at most 30 seconds apart, and **Connect Now** in the bar tries at once. If the password was refused, it stops trying until the user chooses that |
| EDOC-604 | In maintenance | The server isn't taking changes to the project; the message gives the reason. Changes stay in the local copy |
| EDOC-701 | Commit refused | Another user committed conflicting changes; the user resolves them in the conflict dialog |
| EDOC-702 | Merge needed | Update or Sync found conflicts; the user resolves them with Resolve Conflicts.... It may be only that several objects have the same key; the user chooses which to keep, or combines them |
| EDOC-703 | Out of date | The local copy is behind the server; Update or Sync first |
| EDOC-704 | Locked | Another user holds a lock; the message names them |
| EDOC-707 | Busy | Other users were syncing the same EMFStore or Vellum project the whole time; the user tries again. If it lasts, a client holds the project, which the server frees after 30 seconds |
| EDOC-708 | Duplicate key | Nothing was sent, because several objects have the same key and the model's key policy doesn't let that through; the user chooses which to keep, combines them or changes a key, and commits again |

If an application can't reach an EMFStore server that is running, check that it was given the server's
certificate: see [Certificates](emfstore.md#certificates).
