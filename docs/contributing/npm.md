# npm

The browser package, `@humanfactor/vernacular-web` in `web/`, can be published to npm, so browser
applications, generated ones included, depend on it by version. It depends on Bindery's browser
packages, `@humanfactor/bindery-web` and `@humanfactor/bindery-web-vellum`, which Bindery publishes
to npm itself.

`web/scripts/stage-npm.mjs` builds it into `web/target/npm`: its sources compiled to JavaScript in
`dist/`, with type declarations and source maps that carry their sources, the README and the
license, and a `package.json` whose exports (`.`, `./ui`, `./vellum` and `./vellum-worker`) name
`dist/`. In the repository the package keeps running from its TypeScript sources and stays marked
private, so nothing publishes it from there by mistake.

- **Versions.** The published package asks for a compatible version (`^`) of Sapwood, elkjs and
  Bindery's web package, so an app's own copy of Sapwood is the one used: two copies of Sapwood's
  core don't work together.
- **Vellum is optional.** Only `./vellum` and `./vellum-worker` use Vellum, so
  `@humanfactor/bindery-web-vellum`, `@emf-vellum/client` and `@emf-vellum/sapwood` are optional
  peer dependencies: an app that keeps files installs nothing of Vellum, and one that works on a
  Vellum server adds them.
- **Against Bindery as published.** The script compiles against Bindery's browser packages as
  Bindery builds them for npm, with its `releng/npm/stage.mjs`, in the Bindery checkout beside
  this one, at the commit CI pins.

To build it and check it, as CI does:

```bash
npm ci --prefix ../bindery/releng/npm
npm ci --prefix ../bindery/web
npm ci --prefix ../bindery/web-vellum
npm ci --prefix ../bindery/web-emfstore
node ../bindery/releng/npm/stage.mjs
```

```bash
npm ci --prefix web
node web/scripts/stage-npm.mjs --smoke
```

`--smoke` installs it with Bindery's two tarballs into an empty project, with everything else from
npm, imports it in Node, and type-checks an app against its declarations.

The "Publish to npm" workflow (`.github/workflows/npm.yml`) publishes it, at the version
`web/package.json` states, only when started from the Actions tab; tick `dry_run` to see what it
would publish. It refuses until Bindery's browser packages are on npm at the version it depends on,
and skips a version already there. Versions on npm are permanent. One-time setup:

1. **The organization.** `humanfactor` on npmjs.com, which owns the `@humanfactor` scope, as for
   Bindery's packages.
2. **The first publish.** Create a granular access token with read and write access to the
   organization's packages, with **Bypass two-factor authentication (2FA)** ticked and a short
   expiry, and save it in this repository as an Actions secret named `NPM_TOKEN`.
3. **Trusted publisher.** Once the package is on npm, open its **Settings → Trusted Publisher** and
   add GitHub Actions with the user `sdybiec`, the repository `vernacular` and the workflow
   `npm.yml`. Then delete the `NPM_TOKEN` secret and revoke the token.
