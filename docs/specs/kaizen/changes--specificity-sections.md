# Kaizen Entry — changes/specificity-sections

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-sections` |
| Date | 2026-12-16 |
| Branch | `feature/specificity-previews` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 12 | tasks.md |
| Reviewer FAIL rework attempts | 6 (T02 ×1, T05 ×1, T07 ×2, T09 ×1, T10 ×1) plus T12 round 25 (evidence gaps) | execution.md |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 1 (T06: P-21 refuted, auto-escaping exists) | execution.md — Pivot Record T06 |
| Budget | review rounds 26 against 18–24 (overrun accepted by the owner); LOC +5,667 of ≈ 6,000 | execution.md Summary |
| PRODUCT_BUGs | 1 (T12: seeded NULL vs posted "" audited as a change; fixed `d8bb4de9e5`) | execution.md T12 |
| Judgment-day severe findings | 2 confirmed in round 1, fixed; APPROVED after two re-judgments | judgment.md |
| Validation FAIL / WARN | 0 / 5 (R1–R4 fixed, R5 accepted) | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 1: the T12 PRODUCT_BUG passed T01, T02 and T04 reviews | execution.md T12 run 1 |

## Lessons

- **KZ-changes--specificity-sections-1 — An audited field compared the seeded NULL with the posted "" and logged changes nobody made.** (Product, High)
  - Root cause: the seed left `parameter_sections.description` NULL, the form posts an empty string, and
    `ParameterSectionManagerImpl.updateSection` compared the raw values with `Objects.equals`. The first save rewrote
    12 descriptions and wrote 12 `SECTION_DESCRIPTION_CHANGED` rows. No manager test started from a seeded NULL
    saved as "": the fix added 5 such cases, 4 of them red before it.
  - Evidence: execution.md T12 run 1 (PRODUCT_BUG) and T12 fix (red `Failures: 4`, falsifier `Failures: 3`).
  - Standardization: → P1

- **KZ-changes--specificity-sections-2 — SEC-001 "whatever the request" was not turned into a POST-only rule, so the same hole failed review twice.** (Product, Medium)
  - Root cause: a Struts action runs its save on a GET that carries `save`. The requirement said writes are refused
    "whatever the request", but neither the design nor the T05 and T07 task texts named a method check or a
    GET-with-save probe. The security lens failed T05 and then T07 on the same class.
  - Evidence: execution.md T05 attempt 1 (security reviewer FAIL) and T07 attempt record (lens 2 FAIL, "same class
    as the T05 FAIL").
  - Standardization: → P2

## Noted, not a lesson

- T02 attempt 1: the Leader redefined "clean DB" in the Implementer brief without approval. The brief contract
  (narrow-never-widen) already forbids it; the Reviewer caught it, and the owner set D6.
- T02 follow-up: the Consumer Sweep missed `PartnerRoutingSpecificityParityTest`, found by T04's full-suite run.
  This is covered by the existing Consumer Sweep rule.
- T06 Pivot: premise P-21 ("no automatic escaping") was stated without a primary-source check of the Struts /
  FreeMarker configuration. The Premise Ledger rule (d) already covers it.
- T10 attempt 1: the MIG-002 failure message named the file but not the key, as AC-008 requires.
- The T07 falsifier prediction ("last block wins") was wrong. Falsifiability item 8 already asks for observed reds;
  recorded as observed and DD-5 corrected at validation.
- Sixth spec on this branch to accept an unverified first visit on a login-only superadmin screen (watch item).

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `reports/ai-context/save-validation-matrix.md` |
| Edit | Add a rule: "An audited text field compares and stores a normalized value (blank → NULL) on both create and update, and its tests include a row seeded as NULL by a migration and saved through the form as an empty string." Source: KZ-changes--specificity-sections-1. |
| Severity | High |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `reports/ai-context/interceptor-validator-playbook.md` |
| Edit | Add a rule: "A Struts write action refuses any non-POST request before it saves (`isWriteAllowed(request.getMethod())` beside the role check), and its task carries a GET-with-`save` probe that must persist nothing." Source: KZ-changes--specificity-sections-2. |
| Severity | Medium |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `docs/trd/trd.md:950` (MO-1) |
| Edit | Replace "Exactly 5 change sites …" with the current list: one Flyway migration (optionally assigning `section_id` by code, never by id), both `APConstants.java` copies, the `BaseAction.hasSpecificities` guard, the FTL condition. Do not add a metadata JSON site: CHG-SPECSIMP-001 removed it. (Was staging item 1 in execution.md.) |
| Severity | Medium |
| Status | pending |

### P4

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `AGENTS.md` — Specificity Implementation Guide |
| Edit | Apply `changes--specificity-tab-simplify.md` P2 (same guide, current wording: optional `section_id` by code sub-select). Use it also in place of the "existing `area`" wording of the `changes--specificity-metadata-gate.md` item. No separate edit. (Was staging items 2–3 in execution.md.) |
| Severity | Medium |
| Status | pending |

### P5

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `docs/ux-ui/design.md` §4.13, §8.5, §8.6 |
| Edit | §4.13: add `superadmin/specificitySections.ftl` · Operate · `button[name="save"]` · sections catalog, no delete, code read-only after create. §8.6: add `.specificitySections` / `.specificitySectionsForm` and `.crpParameters` / `.crpParametersForm` in `superadmin/superadmin.css`, shared tokens only. §8.5: add the section filter chip (`button[aria-pressed]` with count), the `role=switch` toggle, the active-filter summary with "Clear all" (`aria-live`) and the up / down order control, plus the shapes `changes--superadmin-redesign-components.md` P5 lists. Drop the effect chips, which CHG-SPECSIMP-001 removed. (Was staging items 4–6 in execution.md.) |
| Severity | Low |
| Status | pending |
