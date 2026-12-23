# Cambium's library

Models and data from [Cambium](https://github.com/sdybiec/Cambium)'s tests, for testing models that are
more than one package:

- `Library/2.1.5`: one `.ecore` with a nested package, `person105`. Its library's books are a feature
  map, `books`, with two derived containment lists over it, `borrowedBooks` and `returnedBooks`.
- `Library/2.4.0` and `Person/1.1.0`: two `.ecore` files. A library contains `patrons` of the other
  file's `Person`, which knows nothing of libraries.

`gutenberg.library` is Cambium's Project Gutenberg catalog cut down to 60 writers with their books, and
25 patrons. The patrons are made up. The whole catalog has 22,565 books.
