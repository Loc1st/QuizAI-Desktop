# V5/V6 catalog count audit — 2026-12-11

Owner evidence: `.gradle/task011-v6-dev/20261211T133833304-0157dd5c5c5a46cfbe4b1e281782cb4c/`. Identity/role/schema, exact V5 history/checksums, catalog object keys and catalog definitions all PASS. The first failing guard is V5_CONSTRAINT_COUNT_f. No migration was attempted; data fingerprints were NOT_RUN.

## Exact root cause and before/after values

The old expression inside `V6DevPreflight.verify` was:

```java
catalog.names().values().stream().filter(item.getKey()::equals).count()
```

For key `f` this counts every object whose kind equals f, without filtering its namespace. `V2DatabaseRunner.catalog` combines separate catalogs in one map:

- `constraint:<table>:<name>` → pg_constraint.contype: f means FOREIGN KEY.
- `function:<name>` → pg_proc.prokind: f means ordinary FUNCTION.

The source contract has42 FK constraints and28 functions. The old Java actual was **70**, compared to expected **42**. The direct PostgreSQL constraint query correctly reports42. A regression using the complete archived V5 object map reproduced expected42/actual70 before the fix (`build/task011-catalog-count-red.log`). Integer/Long comparison, column counts and V5/V6 expected FK differences are not the cause.

Object-key and definition comparisons passed because those maps correctly preserve both namespaces. The later aggregate discarded that distinction. This explains the apparent contradiction without any database/schema defect.

Fixed location: `V6DevPreflight.java:80` now calls shared `V6CatalogCounts.validate`; `V6CatalogCounts.java:10` counts only entries whose key starts with the requested namespace, then checks the kind. Expected counts are derived from the exact signed migration bytes, not changed to match observed counts.

## Authoritative contracts

The first five migration byte copies must match the archived signed SHA/CRC. Source object parsing for that prefix equals every object/type in `v2-release-v5.properties`; parsing all six equals the current frozen release. Tests verify both full maps, not just totals.

| Metric | V5 | V6 |
|---|---:|---:|
| Business tables |24|24|
| PRIMARY KEY |24|24|
| FOREIGN KEY |42|42|
| UNIQUE constraints |28|28|
| CHECK |62|64|
| Total p/f/u/c constraints |156|158|
| Functions |28|28|
| Triggers |73|73|
| Standalone indexes |24|26|

V6 adds two CHECK constraints and two standalone unique indexes. Those indexes are not additional pg_constraint UNIQUE rows. Each FK counts once, including composite FKs; no conkey column counting is used. PostgreSQL18 NOT NULL metadata and Flyway's own objects are excluded from this business p/f/u/c total, while their signatures remain validated separately.

## Entire pipeline audit and remediation

| Area | Finding/action |
|---|---|
| V5 aggregate guards | Fixed namespace collision for all p/f/u/c categories; deterministic ordering; source-derived expectations |
| V6 aggregate guards | Same shared typed counter now validates all categories, tables, functions, triggers and standalone indexes after migration |
| Frozen TEST report writer | `V6AccountUpgrade.java:130` used the same broad filter, so historical before/after reports contain constraint_count.f=70. Definitions are correct. The frozen writer and existing reports are preserved byte-for-byte; active validators never trust that mislabeled aggregate. They reconstruct kinds from accepted definitions and verify against signed SQL, yielding42/42 for both versions. No accepted hash or evidence is rewritten |
| Production readiness | Existing SQL counts pg_constraint and pg_proc separately:24/42/28/64,73 triggers,28 functions. No analogous namespace bug; untouched |
| Diagnostics | Every live aggregate guard records name, expected, actual and PASS/FAIL, including history/pending/executed/validated migration counts, data row counts and users backfill |
| Safe read-only collection | After trusted identity/catalog prerequisites, independent counts and table fingerprint components can all be recorded. Any FAIL still prevents a PASS receipt. Real migration rejects failed guards before Flyway |
| Backup/fingerprints | Existing UTC/ordering/NULL/JSON/MD5 algorithm unchanged; PowerShell/Java compatibility tests retained. Count diagnostics preserve exact original fingerprint-text equality as well as numeric equality. No bypass or automatic write retry |
| Flyway/postflight | Exactly V6 pending/executed; exact history, validation6/no pending, V6 typed catalog counts, all old signatures and all24 table fingerprints/backfill; unchanged production readiness |

The old frozen report counter is historical presentation metadata, not a replacement database contract. New offline verification explicitly recomputes and logs both accepted TEST contracts from their definitions, without modifying the old files or rerunning PostgreSQL TEST.

## Evidence preservation and runtime boundary

Existing private backup/receipt were rechecked: receipt SHA equals the owner's recorded `2d30a6fb694774ee0f88e6b9763ca6fb96cd9b739d5def6367f3c30203f0e249`; archive bytes/SHA match; pg_restore --list reads its TOC and users table;24 fingerprint entries remain. No new dump, receipt edit, restore or database connection by the agent. This verifies archive integrity/TOC, not a tested restore or current data freshness.

TEST V6 SHA remains `e58377fcde38ed3e54db31334b9cb4b7283fc4bc9f13718e0f7f8ae756a2ad9a`; release SHA remains `2191b928a66ad52092df2c1b1b5ebdbd98f31af6289a5ed8ca14d260d673f8f9`. Operator-only hotfix files are outside the frozen source set. V1–V6 migrations, checksum history, HMAC and business code are untouched. Existing failed-run evidence is unchanged.

Regression covers actual mixed V5 objects, signed V5/V6 contracts separately and cross-version rejection, function/procedure collisions, independent count collection with final rejection, multiple fingerprint failures, and exact receipt comparison. Logs: `build/task011-catalog-count-verification.log`, `build/task011-catalog-count-operator-regression.log`. Live DEV acceptance remains pending the next owner-run read-only preflight; no migration command is provided.

Final results:26/26 DEV operator tests,14/14 existing operator fixtures,67/67 schema tests PASS; backend assemble and accepted TEST/source verification exit0. Existing historical CRLF failures were neither hidden nor changed; these focused results are not a whole-system PASS.
