# Kaizen Entry — changes/specificity-metadata-gate

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-metadata-gate` |
| Date | 2026-12-15 |
| Branch | feature/specificity-previews (spec branch: nothing applied here; the items await the apply phase on `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 3 | tasks.md |
| Reviewer FAIL rework attempts | 1 task FAIL (T01 attempt 1, `ON DUPLICATE KEY UPDATE`) and 1 remediation-review FAIL (a §7.1 trigger bullet the Leader wrote) | execution.md: T01, Validation Remediation |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0. One approved execute-time amendment (hidden writes, option (a)) | execution.md: T01 gate decisions |
| Budget tripwire stops | 2: T01 gate (~700 → ~1,050) and T02 gate (1,067 → ~1,100) | execution.md, design.md §12 |
| PRODUCT_BUGs | n/a: no `/akili-test` run | — |
| Judgment-day severe findings | none recorded | — |
| Validation FAIL / WARN | Run 1: 1 / 5. Run 2: 0 / 0 | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 0 against a `REVIEW_SKIPPED` task. One defect escaped a full review: `UPDATE … SET category := 2` (T01, found at validation F1) | validation-report.md Run 1 |

## Lessons

- **KZ-changes--specificity-metadata-gate-1 — An "accepted limit" was written as a negative claim with no probe behind it.** (Product + Methodology, Medium)
  - Root cause: the Leader wrote design §7.1 "Accepted limits" from Reviewer advisories as statements that a shape
    "is not detected", without running the scanner on that shape. Two such claims were false:
    - the multi-table `UPDATE` is detected (validation W3);
    - a trigger on another table is detected (remediation Reviewer FAIL).

    The trigger that really is missed (on `parameters` itself) went unlisted. A limit is a claim about current
    behaviour, so it needs the same evidence as any other behaviour claim.
  - Evidence: `validation-report.md` Run 1 W3 and probe P2; `execution.md` "Validation Remediation", Reviewer
    round 1 FAIL; design.md §7.1 "Accepted limits" as corrected.
  - Standardization: → P1 (local), P2 (upstream)

## Recurrences (digest updates)

- **KZ-changes--specificity-previews-1** (a coverage set was enumerated with the spec's own definition instead of
  the consumer's). It recurred one spec later on the same branch.
  - The scanner's shape set came from the migration corpus: design P-5, P-6 and P-9 grepped what the migrations
    contain. The consumer is MySQL, which executes every legal write.
  - Three write paths absent from the corpus escaped the design: `ON DUPLICATE KEY UPDATE` (T01 FAIL),
    dynamic SQL and procedure bodies (T01 advisory, then an amendment), and the `:=` assignment (validation FAIL F1).
  - → P3
- **KZ-changes--partner-request-routing-specificity-1** (budget per gate-map case). The recurrence is on the helper,
  not only the tests.
  - Design §12 cited the lesson for the tests, but the test-tree scanner came in at 570 LOC against ~200.
  - Each fail-closed shape carries its own check, so a fail-closed parser costs per case too.
  - → P4
- **KZ-epic--design-language-baseline-2** (a citation is checked for content, not existence). The same miss sits on
  the author's side: the Leader shipped unprobed negative claims. It is covered by lesson 1 above; this item only
  adds the source spec.
  - → P5

## Noted, not a lesson

- **No `test-report.md`.** `/akili-test` was skipped and validation checked coverage directly. Nothing was lost
  here, because the falsifier-backed suite is the deliverable.
- **Suite-count confusion (1,769 against 1,768).** The 1,722 baseline was measured before a later commit added one
  test. Recording the commit next to a baseline count would have avoided an open question across two tasks.
- **Unapproved extra check (T02).** The Implementer added a non-version file name check that the task did not list.
  The Reviewer accepted it as a fail-closed form of P-1 and P-8. A narrow-never-widen signal on the worker side,
  below the bar.
- **Inert first falsifier attempt (validation W2, falsifier 9).** Pinning only the key column stayed green, because
  the fixture already had the key second. This is the "inert fixture" signal also noted in
  `changes--specificity-previews.md`; it was caught by the persona rule.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/design.md` |
| Edit | Under the premise ledger / accepted-limits guidance, add: "Each accepted limit (a shape the implementation does not handle) cites the probe or test that observed the current behaviour; a limit stated without one is an UNVERIFIED premise." |
| Severity | Medium |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `general-setup/design.md` template: an "accepted limit" / "not handled" statement is a behaviour claim and must cite the probe or test that observed it, the same as any premise-ledger row. Source: KZ-changes--specificity-metadata-gate-1. |
| Severity | Medium |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--specificity-previews-1 |
| Edit | Add source spec `changes/specificity-metadata-gate`; raise severity to High; recurrence note: "a parser's shape set was enumerated from the corpus (what migrations contain), not from the consumer (what MySQL executes): `ON DUPLICATE KEY UPDATE`, `:=`, dynamic SQL escaped." |
| Severity | High |
| Status | pending |

### P4

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--partner-request-routing-specificity-1 |
| Edit | Add source spec `changes/specificity-metadata-gate`; recurrence note: "applies to fail-closed helpers too: the scanner ran 570 LOC against ~200 because each shape carries its own check." Severity unchanged (High). |
| Severity | High |
| Status | pending |

### P5

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-epic--design-language-baseline-2 |
| Edit | Add source spec `changes/specificity-metadata-gate`; recurrence note: "author side too: the Leader wrote unprobed 'not detected' claims (see KZ-changes--specificity-metadata-gate-1)." Severity unchanged (Medium). |
| Severity | Medium |
| Status | pending |

### P6

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `docs/trd/trd.md:950` (MO-1 Measure cell) |
| Edit | Replace "**Exactly 5 change sites, all enumerated in `AGENTS.md`: one Flyway migration, both `APConstants.java` copies, the `BaseAction.hasSpecificities` guard, the FTL condition. No other file changes**" with "**Exactly 6 change sites, all enumerated in `AGENTS.md`: one Flyway migration, both `APConstants.java` copies, the `BaseAction.hasSpecificities` guard, the FTL condition, and the `specificity-metadata.json` entry (enforced by `SpecificityMetadataGateTest`). No other file changes**". Constitutional: needs lead review. |
| Severity | Medium |
| Status | pending |

### P7

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `AGENTS.md`, "Specificity Implementation Guide" |
| Edit | Insert `### 6. Add the metadata entry` ("Add the key to `marlo-web/src/main/resources/specificities/specificity-metadata.json` with an existing `area` and its real `effects`; `SpecificityMetadataGateTest` fails without it for migrations after its `BASELINE`; preview images stay optional.") and renumber the checklist to 7 with "- The key has an entry in `specificity-metadata.json` (`SpecificityMetadataGateTest` passes)." Full wording: archived `execution.md`, "Pending items for staging". Constitutional: needs lead review. |
| Severity | Medium |
| Status | pending |
