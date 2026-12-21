# Importing and exporting

An application moves data in and out of other formats with importers and exporters it writes
and registers with the document. File > Import and File > Export appear once there is one,
and open a wizard that lists them and asks for the file.

```java
document.addImporter(new Importer() {
    public String getName() { return "Books from CSV"; }
    public List<String> getExtensions() { return List.of("csv"); }
    public Command read(ModelDocument d, URI source) throws IOException {
        return AddCommand.create(d.getEditingDomain(), d.getRoot(), BOOKS, readBooks(source));
    }
});
document.addExporter(new Exporter() {
    public String getName() { return "Catalog as HTML"; }
    public void write(ModelDocument d, URI target) throws IOException { writeCatalog(d, target); }
});
```

- **An import is one command**, labeled "Import from" the file, so one Undo reverses it. An
  importer returns `null` when there's nothing to import. If it can't read the file, or the
  command can't run, nothing changes and the user is told why.
- **A report is an exporter**, written however the application likes, for example to HTML or
  PDF. Vernacular bundles no reporting engine.
- `document.importFrom(importer, uri)` and `exportTo(exporter, uri)` do the same from code.
  `Interaction.askImport` and `askExport` can be replaced to ask another way.
- Register importers and exporters before a model opens, or call `DocumentActions.update()`
  afterwards, so the actions are enabled.
