# Browser applications

A browser application is a folder of static files: a page, its scripts and the application's model
folder (its `.ecore` files, Vernacular model file, translations and icons), which the page reads at run
time. Serve the folder from any web server. Librarian's is built with `npm run librarian` in `web/`, into
`web/examples/librarian/dist/`.

- **HTTPS.** Serve it over HTTPS, or from `localhost`. Browsers give a page its private file system, where
  documents are kept between visits, only in a secure context.
- **Files.** Documents live in the browser's private file system for the page's origin. In browsers that let
  pages open and save files the user picks (Chrome and Edge), File > Open and Save As can use those files
  too. Exports go to the file the user picks there, and are downloads elsewhere.
- **Preferences** are kept in the browser's local storage under the key the application names (Librarian's
  is `librarian`). Clearing the site's data clears them, and the documents in the private file system.
- **The clipboard.** Copy and Paste between tabs use the system clipboard, which browsers also offer only in a
  secure context. Ctrl+V needs no permission. Edit > Paste does, and the browser may ask the user for it.
- **Diagrams** load their layout code (elkjs) only when a diagram first opens, as a script of its own, or,
  where the application says where elkjs's worker script is served, in a web worker. Serve the whole
  folder, `chunks/` included, and, for Librarian, `elk-worker.js` beside the page.
- **Servers.** A browser application can work offline on a Vellum server, as
  [Vellum servers](vellum.md#browser-applications) describes. Shared and offline models on CDO and EMFStore
  servers are desktop-only.
