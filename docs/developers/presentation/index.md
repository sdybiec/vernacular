# Presentation

`com.humanfactor.emf.vernacular.edit` shows a model in the user's terms without changing its item providers.
`PresentationAdapterFactory` decorates any item providers, generated or reflective. It reads
its settings from Vernacular model files (below), from Ecore annotations with source
`http://www.humanfactor.com/vernacular/presentation`, or from code. Code wins over files, and files win over
annotations. Facts about the model itself, which any application would want, use the domain
source `http://www.humanfactor.com/vernacular/model` instead: `dependsOn`, `onDelete` and `category`, below.

```java
Presentation presentation = Presentation.fromAnnotations()
        .label(LibraryPackage.Literals.BOOK, "{title}[ by {author}]")
        .partition(LibraryPackage.Literals.LIBRARY__BOOKS, 50);
AdapterFactory adapterFactory = new PresentationAdapterFactory(itemProviders, presentation);
```
