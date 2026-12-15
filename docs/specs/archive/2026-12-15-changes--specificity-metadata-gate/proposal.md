# Proposal: Specificity Metadata Gate

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-metadata-gate` |
| Type | Change |
| Deliverable | software |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → no packaged skill (MARLO stack skills: `marlo-verify`, `marlo-commit`) |
| Approval Mode | gated |
| Date | 2026-12-15 |
| Owner | Kenji Tanaka |
| Requirement source | Pending item D3 (option B) of the archived spec `changes/specificity-previews` (`docs/specs/archive/2026-12-15-changes--specificity-previews/execution.md`, "D3"), and the 2026-12-15 conversation that chose it. No Jira ticket |
| Branch | `feature/specificity-previews`, shared with the previews spec: both are one development and go to QA together (Kenji, 2026-12-15). It needs the metadata file and loader that exist only on that branch |
| Status | Approved (Kenji, 2026-12-15) |
| Depends on | `changes/specificity-previews` (archived; not yet merged into `staging`) |

## 2. Intent

When a developer adds a new specificity and forgets its entry in `specificity-metadata.json`, a test should fail before the
change is merged. Today nothing fails: the row lands under *Other* without chips, and the only trace is a runtime log line.

## 3. Problem / Current Behavior

| # | Current behavior | Evidence |
|---|---|---|
| 1 | A specificity with no JSON entry is shown under *Other*, with no chips and no preview | `SpecificityMetadata.find` returns empty for an unknown key; the FTL groups it under `other` (archived spec FN-002) |
| 2 | Since `1ac97f539d`, the Specificities tab logs one `WARN` listing those keys. It runs at render time only | `CrpParametersAction.warnSpecificitiesWithoutMetadata` (commit `1ac97f539d`) |
| 3 | No test compares the migrations with the JSON | `SpecificityMetadataTest` checks only the JSON's own structure (areas, effects, image pairs, i18n keys) |
| 4 | **No CI pipeline runs the test suite.** The staging and dev workflows build with `-Dmaven.test.skip=true` | `.github/workflows/marlo-staging-ci.yml:9,55`; `.github/workflows/marlo-dev-cicd.yml:16,83` |
| 5 | **Re-playing the whole migration history to find every specificity does not work.** A literal parser over all 1,628 migrations finds 59 of the 87 JSON keys and reports 13 deleted or re-categorised keys as missing. It cannot read 9 files at all, 4 of them from 2026 | `probes/history-parse-probe.py`, run at `1ac97f539d` from the worktree root: `keys parsed 95 cat2 72 unparsed 9`, `JSON 87 cat2 in JSON 59`, 13 false positives such as `crp_covid_required` and `user_idea_section_active` |

Row 5 is why the gate cannot be what the D3 note sketched. History changed categories with `UPDATE … WHERE id = n`, removed keys with
`DELETE`, and seeded rows through `INSERT … SELECT DISTINCT` from other tables. A test that re-plays all of that is a partial
SQL interpreter, and it would still be wrong.

## 4. Proposed Outcome

A unit test in the normal suite that checks **only migrations added after a fixed baseline**:

- Every `INSERT` into `parameters` with category 2 in those migrations must have its key in `specificity-metadata.json`, or the test fails and names the key and the migration file.
- It **fails closed**. Any statement on the `parameters` table that the test cannot read — an `UPDATE` that sets the category, an
  unrecognised `INSERT` shape, a key that is not a string literal — fails with a message to either add the key to the JSON or record the file in a reviewed exemption list.
- The parser has its own fixture tests covering every `INSERT` shape found in the recent migrations: `VALUES`, `INSERT … SELECT` with literals, `SELECT … FROM (derived table)`, any column order, and escaped quotes. A parser that misses a shape goes red in those tests instead of letting a migration through.

The historical 87 keys stay covered as they are today, by the parity check the archived spec ran against the database and by the
runtime WARN.

## 5. Scope

- One new test class (plus a small parser, test-side or as a utility in `utils/specificity/`).
- A baseline marker, meaning the last migration version that existed when the gate was added. It is recorded in the test or in a tiny resource file.
- An exemption list (initially empty), so that any exemption gets reviewed in a diff.
- `docs/specs/domain/parameters/agent-context.md`: the "describe a new specificity" step becomes required, and the doc explains how to satisfy the gate.

## 6. Non-Goals

- Adding tests to CI. Workflows are infrastructure, governed by `docs/infrastructure.md` (out of scope for agents). Until a pipeline
  runs the suite, the gate fires on a local `mvn test` and in AKILI's verification gates.
- Re-playing or validating the migration history before the baseline.
- Detecting stale JSON entries for deleted specificities. They are harmless: the screen never shows them.
- Requiring preview images. They stay optional.
- Editing `docs/trd/trd.md` or `AGENTS.md` on this branch (Shared-File Write Discipline).

## 7. Affected Users, Systems, And Specs

| Affected | How |
|---|---|
| Developers / AKILI Implementers adding a specificity | One more required change site: the JSON entry |
| TRD scenario MO-1 (`docs/trd/trd.md:950`) | It says "Exactly 5 change sites … No other file changes". A required JSON entry makes it 6. **Pending item for `staging`**, and the archived D3 note says it needs lead review |
| `AGENTS.md` "Specificity Implementation Guide" | Gains the JSON step. **Pending item for `staging`** |
| `docs/specs/domain/parameters/agent-context.md` | Updated by this spec |
| Archived `changes/specificity-previews` | Read-only; this spec resolves its D3 item |

## 8. Visual Reference

- Source: None
- Notes: test-only change; no screen changes.

## 9. Requirement Delta Preview

### ADDED Requirements

- A test fails when a migration newer than the baseline inserts a category-2 parameter whose key has no entry in `specificity-metadata.json`.
- A test fails when a migration newer than the baseline touches the `parameters` table in a way the gate cannot read, unless the file is in the exemption list.
- The parser is covered by fixture tests for each `INSERT` shape found in the 2026 migrations.

### MODIFIED Requirements

- The archived spec's "optional describe-a-new-specificity step" becomes required for the JSON entry. The preview images stay optional.

### REMOVED Requirements

- None.

## 10. Approach Options

| Option | What it does | Pros | Cons |
|---|---|---|---|
| **A. Full-history re-play** (the D3 sketch) | Parse all migrations, rebuild the current set of category-2 keys, compare with the JSON | Covers history | Measured failure: 59/87 found, 13 false positives, 9 unreadable files. It would need to model `UPDATE … WHERE id`, `DELETE`, and `INSERT … SELECT` from tables, which amounts to an SQL interpreter |
| **B. Forward-only, fail-closed gate** | Check only migrations after a baseline; fail on anything about `parameters` it cannot read | Small and deterministic; no false positives on history; an unreadable new shape fails instead of passing | Relies on history being already covered (it is: the parity check and the WARN). The exemption list needs discipline |
| **C. Pin the 87 keys in a list** | A test fails if the JSON and a hand-kept list diverge | Trivial | Does not detect a new specificity at all; it only moves the same reminder into another file |

## 11. Recommended Approach

**Option B.** It is the smallest gate that can actually go red for the defect we care about, a new specificity without
metadata. Failing closed turns the parser's blind spots into failures instead of silent passes. The probe in row 5 shows
that option A's self-check ("it must find at least the JSON keys") cannot hold on this repository's history.

## 12. Risks, Dependencies, And Open Questions

| # | Item | Note |
|---|---|---|
| R1 | **The gate only bites where tests run.** No CI runs them (row 4) | **Decided (Kenji, 2026-12-15):** accepted as local `mvn test` + AKILI verification gates. CI wiring stays out of scope |
| R2 | A fail-closed parser may stop a legitimate migration with an odd shape | Mitigation: the error message says exactly what to do (add the JSON entry, or exempt the file with a reason) |
| R3 | MO-1 and AGENTS.md change on `staging` only after lead review | Recorded as pending items; this spec ships without them |
| R4 | Depends on an unmerged spec | Resolved: both specs live on `feature/specificity-previews` and merge to `staging` together, after QA of the whole development |
| R5 | Test budget | `KZ-changes--partner-request-routing-specificity-1`: falsifier-backed suites run 2–3.4× the production code, so budget the tests per parser shape, not as a fraction of the code |

## 13. Success Criteria

- Adding a fixture migration after the baseline with a category-2 `INSERT` for a key not in the JSON → the test is red and names the key and file.
- The same migration with the key added to the JSON → green.
- A post-baseline `UPDATE parameters SET category = 2 …` → red (fail-closed) unless exempted.
- On the current tree (no migration after the baseline) → green, and the parser fixture tests are green.
- Removing any shape's handling from the parser → that shape's fixture test is red.

## 14. Next Step

```text
/akili-specify changes/specificity-metadata-gate
```

Likely depth: Lite (one test class, one parser, one doc update).
