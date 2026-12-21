# Operators

This part is for the people who install and run Vernacular applications, and the servers that shared
and offline models live on. Developers build an application; you put it in front of its users.

A Vernacular application comes in one or both of two forms:

- **A desktop application**, an Eclipse RCP product that runs on Java 21. Its developers build it from
  Vernacular's p2 repository, and choose which optional features it carries:

    | Feature | Brings | Needs |
    |---|---|---|
    | `com.humanfactor.emf.vernacular.feature` | The runtime: validation, presentation and the application framework, with Bindery | Nothing more |
    | `com.humanfactor.emf.vernacular.transaction.feature` | Documents in EMF Transaction domains | Nothing more |
    | `com.humanfactor.emf.vernacular.diagram.feature` | The diagram editor, on GEF Classic | Nothing more |
    | `com.humanfactor.emf.vernacular.cdo.feature` | Shared models on a CDO server | A [CDO server](cdo.md) |
    | `com.humanfactor.emf.vernacular.cdo.offline.feature` | Working offline against a CDO server | A [CDO server](cdo.md) set up for it |
    | `com.humanfactor.emf.vernacular.vellum.feature` | Working offline against a Vellum server | A [Vellum server](vellum.md) |
    | `com.humanfactor.emf.vernacular.emfstore.feature` | Working offline against an EMFStore server | An [EMFStore 1.9.0 server](emfstore.md) |

- **A browser application**, a folder of static files that any web server can serve. See
  [Browser applications](browser.md).

Documents are files (XMI) unless the application opens them from a server. Files need no server at all.

When the model changes between versions of an application, files and server data are upgraded: see
[Upgrading models](upgrading.md). When something goes wrong, the message names a Bindery error code:
see [Troubleshooting](troubleshooting.md).
