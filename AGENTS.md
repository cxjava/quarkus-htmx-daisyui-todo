## Stack
- Quarkus 4.0.x (NOT 3.x), Java 25.
- Before writing or changing Quarkus code, use the `quarkus4-guidance` skill. For build/startup/runtime errors, use `quarkus4-debugging`.
- Before writing or changing UI (Qute templates, HTML, CSS, Tailwind classes), use the `daisyui-v5-guidance` skill (daisyUI v5, NOT v4).
- Before writing or changing htmx attributes, events, swaps or htmx-related JS, use the `htmx4-guidance` skill. Must use htmx 4 syntax (NOT htmx 2): explicit `:inherited` modifier, colon event names like `htmx:after:swap`, no `hx-ext`.

## Hard rules (your training data likely says otherwise)
- Jackson 3: import `tools.jackson.*`, not `com.fasterxml.jackson.databind/core`. Annotations are still `com.fasterxml.jackson.annotation`.
- Tests: `quarkus-junit` (not `quarkus-junit5`).
- SQL init: `schema.sql` / `data.sql`, never `import.sql`.
- Don't invent config keys or artifact names. Docs: https://quarkus.io/guides (latest), not /version/3.x.
