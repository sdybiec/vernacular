# Upgrading models

A new version of an application can come with a new version of its model: a renamed class or feature,
a new or removed one. Its developers describe each change with [Cambium](https://github.com/sdybiec/EMF-Model-Evolution)
([Model versions](../developers/application/model-versions.md)), and data saved with an older version is
upgraded as follows.

| Where the data is | What happens | Your part |
|---|---|---|
| Files | Opening one saved with an older version asks first (EDOC-202), then upgrades it in memory; it's saved at the new version when the user saves | None |
| A CDO server | The same, in the user's transaction: their Commit stores the upgrade. Upgraded objects get new IDs | Fix references into the model from other documents (EDOC-303) |
| An EMFStore server | Stored projects are upgraded on the server, history included; clients upgrade their local copies | [Run the server once in migration mode](emfstore.md#upgrading-projects) |
| A Vellum server | Projects are migrated on the server; clients can't commit an upgraded model | [Run Vellum's `migrate` command for each project](vellum.md#upgrading-projects) |

Until an EMFStore or Vellum server is upgraded, users of the new version can still open its models,
upgraded and read-only, after the application asks.

Roll a new model version out in this order: upgrade the servers, then the applications. A model saved
with a newer version than the application knows doesn't open (EDOC-204).
