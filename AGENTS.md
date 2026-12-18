# AGENTS.md

## Stack
- Java 25, Quarkus 4.0.x (NOT 3.x), Maven. Backend-rendered HTML: Qute + Quarkus REST.
- Frontend: htmx 4 (NOT 2), Alpine.js 3, daisyUI 5 on Tailwind CSS 4 (NOT daisyUI 4 / `tailwind.config.js`), bundled by Quarkus Web Bundler with npm packages via mvnpm. No Node, no npm install.
- All versions live in the `<properties>` of `pom.xml`. Don't change a version, add an extension, or add a dependency without asking. Check that any new Quarkus/Quarkiverse extension has a Quarkus 4 release first.

## Skills: load before you write
- Quarkus code, `pom.xml`, `application.properties`, tests, extensions: `quarkus4-guidance`.
- Build / startup / runtime errors, especially "worked on 3.x": `quarkus4-debugging`.
- UI (Qute templates, HTML, CSS, Tailwind classes): `daisyui-v5-guidance`.
- htmx attributes, events, swaps, htmx JS: `htmx4-guidance`.
- If your tool does not load skills automatically, open the skill's `SKILL.md` in the repo's skills directory and read it first.

## Hard rules (your memory likely says otherwise)
- Jackson 3: import `tools.jackson.*`, not `com.fasterxml.jackson.databind/core`. Annotations stay in `com.fasterxml.jackson.annotation`.
- Tests: `quarkus-junit`, never `quarkus-junit5`.
- SQL init: `schema.sql` / `data.sql`, never `import.sql`.
- CDI: `@Reserve`, not `@DefaultBean`. Leave existing `@Startup` as is.
- htmx 4: attributes are NOT inherited unless written `hx-target:inherited`; events are `htmx:after:swap` style; no `hx-ext` (just load the extension script); 4xx/5xx responses are swapped by default.
- daisyUI 5: no `tailwind.config.js`; the plugin is enabled in CSS with `@plugin "daisyui"`; v4 class names are gone.
- Don't invent config keys, artifact names, or class names. If unsure, check https://quarkus.io/guides (latest, never `/version/3.x/`), the Quarkus 4 migration guide, or ask.
- To upgrade versions, use `quarkus update --stream=4.0` and review the diff; don't hand-edit BOM versions.

## Conventions
- Business logic goes in a `@ApplicationScoped` service. Resources only parse the request and render a template.
- Qute templates are type-safe (`@CheckedTemplate`). Pages are full HTML; htmx endpoints return an HTML fragment (a Qute `{#fragment}`), never JSON.
- Escape user input: keep Qute's default HTML escaping, don't use `raw` on user data.
- Alpine only for pure client state (menus, toggles, inline edit). Server state changes go through htmx requests.
- Front-end entry points are `src/main/resources/web/app/app.js` and `app.css`. A library is bundled only if it is `import`ed there.

## Commands
- Dev mode with live reload: `make dev`
- Tests: `make test` (run before saying a change is done)
- Package: `make package`

## Working agreement
- Read the relevant skill and the files you will touch before editing.
- Keep changes small and focused; don't refactor unrelated code.
- After a change, run the tests and say what you ran. If you could not run something, say so instead of claiming it works.
