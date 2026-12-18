# @humanfactor/vernacular-web

Vernacular in the browser: the headless core, in TypeScript on [Sapwood](https://www.npmjs.com/org/emf-sapwood)
0.2.0 and Bindery's web package. It reads the same `.ecore` annotations and `.vernacular` model file as the
desktop, and gives the same labels, columns, forms, problems and actions. Unpublished, like Bindery's web package.
See [Vernacular in the browser](../docs/customization.md#vernacular-in-the-browser).

| Module | What it does |
| --- | --- |
| `file.ts` | Reads and checks the Vernacular model file, with translations |
| `path.ts`, `condition.ts`, `dependencies.ts` | Paths with `^`, conditions, and watching what they read |
| `presentation.ts`, `label.ts`, `decorators.ts`, `tree.ts` | Names, labels, tooltips, icons, decorators, order, filters, groups and partitions |
| `navigator.ts`, `columns.ts` | The navigator's tree and tabs; table and tree-table columns and cells |
| `layouts.ts` | Wizard and form pages, and a headless form over one object |
| `validation.ts` | Rules from the validation annotation and code, Sapwood's structural checks, and a problem tracker |
| `actions.ts` | Object actions from code, the model file and the `actions` annotation |
| `document.ts` | A Bindery document with the application's customizations: changes by commands, undo, validation |

Bindery's web package is linked from a Bindery checkout beside this repository's (`../../bindery/web`), at the
commit `.github/workflows/build.yml` pins:

```bash
npm ci
npm run check
npm test
```

Bindery's web package has its own copy of Sapwood, and Sapwood checks classes by identity, so the tests load
`test/dedupe.ts`, which sends every Sapwood import to this package's copy. A bundler does the same with its dedupe
option.
