# Judgment Day — CHG-SPECSECT-001 design

| Field | Value |
|---|---|
| Target | `design.md` (with `requirements.md`, `tasks.md`, `proposal.md` as context), uncommitted, on `feature/specificity-previews` at `32ecfac691` |
| Mode | judgment_day, `/akili-specify` Step 2.5 *Review Design* (requested by the owner 2026-12-15) |
| Judges | Two blind, read-only `akili-reviewer` agents on `sonnet` (the author ran on opus, so author ≠ auditor). No shell |
| Round | 1 (initial judgment) |
| State | round 1 corrected; scoped re-judgment 1 found fix-caused R-1 (severity split) and R-2; round 2 corrected 2026-12-15; scoped re-judgment 2 (final) clean — **APPROVED** |

## Frozen ledger — round 1

### Confirmed severe (both judges)

| ID | Finding | Judge A | Judge B |
|---|---|---|---|
| C-1 | **No output escaping exists to rely on.** Design §7.3 says names are "printed with FreeMarker's HTML escaping". `APFreemarkerManager` sets no output format or auto-escape, and the superadmin templates print raw values (no `?html` anywhere under `views/superadmin`). Built as written, this is stored XSS through a section name. SEC-002 has no mechanism and no premise row | J-1 SEVERE | J-1 SEVERE |
| C-2 | **P-4 citation does not reproduce.** `MARLOCustomPersistFilter.java:48` is Javadoc and `:109` is the audit-context push. The transaction begins at `:115` and commits at `:122`. The claim stands; the citation is wrong | J-2 SEVERE | P-4 row + J-9 |

### Same issue, severity split (needs the owner's decision)

| ID | Finding | Judge A | Judge B |
|---|---|---|---|
| X-1 | **Sentinel collision.** The code pattern `^[a-z][a-zA-Z0-9]{1,49}$` allows `other` and `mixed`. The design uses `other` as the *Other* pseudo-group (`data-section`, URL fragment, history) and `mixed` in history. A real section coded `other` collides | J-5 WARNING | J-2 SEVERE |

### Suspect severe (one judge)

| ID | Finding | Judge |
|---|---|---|
| S-1 | **MIG-003 has no ordering check.** A gated insert that uses a code created only by a later-versioned migration resolves to NULL at run time. The key silently lands in *Other* and the gate stays green | B J-4 |

### Confirmed warnings (both judges): info

| ID | Finding | A | B |
|---|---|---|---|
| W-1 | An exception inside the `@Transactional` `reassignSection` marks the shared request transaction rollback-only. That rolls back the value saves of the same request, against §7.1 "values save unaffected". Only validation skips are specified | J-7 | J-9 |
| W-2 | `ParameterSection implements IAuditLog` contradicts DD-3. Requirements §8 still ticks "integrate with IAuditLog / HibernateAuditLogListener". The audited DAO overload with no phase would NPE at `HibernateAuditLogListener.java:188`. The real source of the audit columns is `AuditColumnHibernateListener` (`:75-102`), which the design does not name | J-4 | J-8 |
| W-3 | Budget and review mismatch. Design §12 says "T04, T06, T10 full", but tasks.md marks T01, T02, T04, T05, T07 and T10 `full` and T06 `checklist`. "6 gate cases" vs T10 "about 7" | J-8 | J-10 |
| W-4 | Intermediate commits break the screen. T03 removes area while the FTL still loops `areaOrder` (`marloParameters.ftl:114`). T07 and T08 change hooks that only T09's JS adapts. The "parallel-safe" claim ignores the shared `global.properties`, `superadmin.css` and menu | J-11 | J-11 |
| W-5 | §7.1 says "active catalog", but §7.2 `findAll` returns all sections, and the "(inactive)" option needs them. P-16 depends on an unwritten load order | J-13 | J-6 |
| W-6 | The gate's real-run test (`SpecificityMetadataGateTest.java:103-112`, gating from `…20261120_2222`) would gate the seed file and break. MIG-003 needs a new parse path for `parameter_sections` (`scanInsert` returns early at `:333`). MIG-004 needs a `gate()` signature and loader change | J-12 | J-5 |
| W-7 | The Struts `Map<String,String>` binding of `sectionAssignments['key']` (Struts 6.8.0) has no premise row. FN-008 rests on it | J-9 | missing row |
| W-8 | New entity hbm nullability is unstated. Copying `LocElementTypes.hbm.xml:55-64` (`not-null` `created_by` and justification) breaks on seeded NULL rows. `hbm2ddl` validate is commented out (`hibernate.cfg.xml:16-20`), so boot proves nothing | J-3 | J-3 |

### Single-judge warnings and suggestions: info

| ID | Finding | Judge |
|---|---|---|
| I-1 | `saveCatalog` create path: whitelist the copied fields. `findAllByKey` lacks a `category = 2` filter | A J-6 |
| I-2 | T02 diffs codes, not group names. Seeded English names are never compared with today's labels (`global.properties:2505-2516`) | A J-10 |
| I-3 | Validator: duplicate code within the post is missing from §7.3. Name uniqueness only among posted rows. The collation is case-insensitive while the code pattern allows `Projects` vs `projects`, which gives a 500 on the unique index | B J-7 |
| I-4 | Null or non-numeric `sectionAssignments` values are not handled. Mirrored selects can disagree for mixed keys | B J-12 |
| I-5 | `active_since` default and nullability are unstated. A seed `INSERT … SELECT` with no `FROM` is unverified on MySQL 8 | B J-13 |
| I-6 | History content for `SECTION_CREATED` is undefined. One move writes N `SECTION_REORDERED` rows. Migration `UPDATE`/`DELETE` on `parameter_sections` is not gated | B J-15 |
| I-7 | Menu label i18n key not listed | B J-16 |
| I-8 | A staging merge could add a migration between the old baseline and the seed, which would then be ungated | A J-15, B J-14 |
| I-9 | Every request runs `cache.evictAllRegions()` (`MARLOCustomPersistFilter.java:111-114`), so DD-4's cache rationale is weak (entity-wise updates remain fine) | A J-14, B P-5 |

## Counts

Confirmed severe 2 · Severity split 1 · Suspect 1 · Confirmed warnings 8 · Info 9.

## Round-1 correction (fix delta)

The owner chose to fix C-1, C-2, X-1, S-1, the confirmed warnings W-1…W-8, and the cheap single-judge items
I-1…I-9. The orchestrator applied them inline across `requirements.md`, `design.md` and `tasks.md`:

| ID | Where corrected |
|---|---|
| C-1 | req SEC-002 and §7 defect row; design §7.3 escaping + P-21; tasks T06/T07 escape grep + falsifier |
| C-2 | design P-4 citation → `MARLOCustomPersistFilter.java:115,122` |
| X-1 | req DA-006 + AC-003; design §5.1, §5.3, §7.3; tasks T05 tests + falsifier |
| S-1 | req MIG-003 + AC-008 (f); design §7.4 MIG-003; tasks T10 |
| W-1 | design §7.1 *Failure atomicity* |
| W-2 | req §8 audit line; design §2, §7.2 + P-22; tasks T01 |
| W-3 | design §12 budget (six `full` tasks, 8 gate cases) |
| W-4 | tasks: sequential order, T03 after T07, JS kept working in T07/T08, screen-works checks |
| W-5 | design §7.1 whole catalog loaded before parameters; P-16 |
| W-6 | design §7.4 (collector path, `gate()` signature, real-run test); tasks T10; P-25 |
| W-7 | design P-23 (UNVERIFIED, High); tasks T07 first step |
| W-8 | design §5.1 hbm nullability + P-24; tasks T01 mapping queries |
| I-1…I-9 | design §5.3 event table, §5.4 seed names + derived table, §7.1 value parsing, §7.2 whitelist + `category = 2`, §7.3 validator, §7.4 window assertion, §8.3 menu key, DD-4 rationale; tasks T02 name diff |

Closure sweep: `IAuditLog`, `SECTION_REORDERED`, `6 cases` / `7 cases`, `(a)–(e)`, `T04 first step`, `parallel`,
`Hibernate validates` grepped across the spec folder. Every remaining hit is intentional (deviation notes).
One cycle introduced by the fix (T03 ↔ T07) was found and removed.

## Scoped re-judgment 1 (2026-12-15, two blind judges, sonnet)

Both judges: 21 of 22 ledger IDs RESOLVED, I-6 PARTIAL (a migration `UPDATE`/`DELETE` on `parameter_sections`
is still ungated; I-6 was `info`, so it stays recorded as accepted residual, not fixed). Premise Ledger count
line confirmed (25 rows; 22 verified; 3 UNVERIFIED: P-16 Low, P-17 Low, P-23 High).

| ID | Judge A | Judge B | Merged | Claim |
|---|---|---|---|---|
| R-1 | SEVERE | WARNING | confirmed, severity split | T07 retired `marloParameters.area.*` keys while `SpecificityMetadataTest:94-95/:150` still asserts them until T03 → T07 commit red. Verified by the architect at source |
| R-2 | WARNING | WARNING | confirmed | History sentinel for "no section": design :135 said `other`, :148 and X-1 say `none`, T04 asserted `other` |
| R-3B | — | WARNING | suspect | design §7.2 "one history row per changed attribute" contradicts one `CATALOG_REORDERED` per save |
| R-4B | — | SUGGESTION | info | Reserved-code check case sensitivity unstated |
| R-3A | SUGGESTION | — | info | Escape check covers FTL only; JS-built rows and single-quoted attributes |
| R-4A / R-5B | SUGGESTION | SUGGESTION | info | Failure-atomicity rollback has no premise row or test |
| R-5A / R-6B | SUGGESTION | SUGGESTION | info | P-22 citation covers insert only; T10 "(a)–(o)" labels do not exist (gate test has methods A–I) |

## Round-2 correction (fix delta)

| ID | Where | Change |
|---|---|---|
| R-1 | tasks T07, T03 | T07 keeps the area keys (adds `section.*` only); T03 retires them in the same commit as the test rewrite |
| R-2 | design §5.3 :135, tasks T04 | One sentinel: `none` |
| R-3B | design §7.2 `saveCatalog` | History per the §5.3 event table; one `CATALOG_REORDERED` row per save |
| R-4B | requirements DA-006, tasks T05 | Reserved codes compared case-insensitively; mixed-case test cases |
| R-5A / R-6B | design P-22, tasks T10 | `:141` added for update; existing cases named as methods A–I |
| Not changed | R-3A, R-4A/R-5B, I-6 residual | `info` — left for T06/T07/T12 implementers to consider; recorded, not fixed |

## Scoped re-judgment 2 — final (2026-12-15, two blind judges, sonnet)

Both judges: R-1, R-2, R-3B, R-4B, R-5A/R-6B RESOLVED 5/5; both confirmed, reading the test source, that no
commit between T07 and T03 leaves `SpecificityMetadataTest` red. Fix-caused: SEVERE 0 (both).

| ID | A | B | Merged | Disposition |
|---|---|---|---|---|
| F-1 | WARNING | WARNING | confirmed, `info` | DD-8 challenge (1) still said keys "replaced in T07/T08" → editorial fix applied (keys retired in T03) |
| F-2 | — | SUGGESTION | `info` | §8.3 and T03 Consumers did not name T03 as the key-removal task → editorial fix applied |
| F-3 | SUGGESTION | — | `info` | design §5.x restates the reserved rule without "case-insensitively" (requirements DA-006 and T05 carry it) — not changed |
| F-4 | SUGGESTION | — | `info` | `data-section="other"` is DOM-only — not changed |

## Final counts

Round 1: 2 confirmed severe + 1 severity split + 1 suspect, all fixed. Re-judgment 1: 1 fix-caused severity
split (R-1), fixed in round 2. Re-judgment 2: 0 severe. Residual `info` accepted: I-6 (migration
`UPDATE`/`DELETE` on `parameter_sections` ungated), R-3A (JS-side escaping), R-4A/R-5B (rollback test), F-3, F-4.

JUDGMENT: APPROVED ✅
