# TASK-009A implementation plan
Approved scope: native JavaFX question bank only; existing owner-scoped REST, schema and authoring behavior remain authoritative.
1. Extend BankBrowseModel with explicit all/unclassified scopes and catalog-aware combined search; regression tests.
2. Replace browse presentation with scoped design tokens, responsive classification panels, virtualized rows and read-only side detail.
3. Route exact question/version to existing authoring editor without persistence on navigation.
4. Run native smoke/behavior at 1024x720, 1280x800, 1920x1080; capture actual rendered scenes. Run Gradle checks, report fixtures vs database/DEV limitations.
5. Document PRODUCT.md, DESIGN.md and actual results. Stop for owner acceptance; no commit/push.

## Direction contract
Mode: Operate. THESIS: classify, scan, inspect questions in one stable workspace.
OWN-WORLD: approved purple #7047EB, white surfaces, restrained borders, Segoe UI, 4px spacing scale.
STORY: choose subject/chapter and metadata filters, inspect read-only, edit through quiz builder.
FIRST VIEWPORT: title/search/refresh, three classification panels, context/chips/action, compact rows and right detail.
FORM: seed: none (pinned). “Ba panel nằm ngang”; colors and type pinned by TASK-009A. Approved image files are not present in this conversation or repository; image fidelity cannot be certified.
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
