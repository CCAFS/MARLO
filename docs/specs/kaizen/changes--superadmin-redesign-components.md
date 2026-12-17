# Kaizen Entry — changes/superadmin-redesign-components

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/superadmin-redesign-components` |
| Date | 2026-12-16 |
| Branch | `feature/specificity-previews` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 6 plus the Pre-flight (3 added by owner amendments) | tasks.md |
| Reviewer FAIL rework attempts | 5 (T01c ×1; T03 rounds 1, 2, 10, 11) | execution.md |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 1 (T03: whole *PTF Parameters* joins the redesign) | execution.md — Pivot Record: T03 |
| Budget | ~260 LOC → ~960 over four tripwires; actual 939, 12 / 12 review rounds | design.md §10 |
| PRODUCT_BUGs | n/a (no test-report.md) | — |
| Judgment-day severe findings | not run | — |
| Validation FAIL / WARN | 0 / 4 (R1–R3 fixed, R4 accepted) | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 0 | validation-report.md |

## Lessons

- **KZ-changes--superadmin-redesign-components-1 — A part-of-screen redesign did not ask whether the rest of the same screen stays legacy.** (Product + Methodology, High)
  - Root cause: the proposal's OQ-1 asked whether the *other* superadmin screens stay legacy, but nobody asked about
    the Settings and Roles tabs, the Global Unit blocks and the Save of the *same* screen. At the T03 screen review the
    owner saw half a screen redesigned and asked for all of it. This caused a Pivot, three new tasks and four budget
    tripwires (~260 → ~960 LOC).
  - Evidence: proposal.md OQ-1; execution.md Pivot Record: T03 and the budget tripwires at T01, T01b, T01c and T01d.
  - Standardization: → P1 (local), P2 (upstream)

- **KZ-changes--superadmin-redesign-components-2 — Restyling a native radio's wrapper moved its hit area onto the neighbouring label.** (Product, Medium)
  - Root cause: T01c reset the Bootstrap `.radio-inline` padding to draw a segmented Yes/No pair. Each invisible
    native radio then sat over the previous label, so a click on the right edge of *Yes* selected *No*, which would
    save the wrong boolean. The task's checks read colours and rings, not which control a click reaches.
  - Evidence: execution.md T01c attempt 1 (Reviewer FAIL quote, `document.elementFromPoint` remediation).
  - Standardization: → P3

## Noted, not a lesson

- Recurrence of KZ-changes--specificity-preview-viewer-2: T03 rounds 2 and 10 failed on clauses with no reading.
  Examples are the focus ring on the restyled code field and, after the amendments, the PTF danger border and the
  role select. The check list followed the ACs, not every clause the amendments added. → P4 (`digest-update`).
- `OtpMailSenderTest` failed twice once in the full suite at validation (ConcurrentModificationException) and passed
  3/3 in isolation. It is outside this spec; recorded as follow-up F-5.
- The AC-004 baseline drifted (`12e6…` → `f39d…`) because a live T03 section move changed row order in the
  throwaway DB. The next spec caught it at pre-flight (P-14). Live probes that save should restore the DB or re-take
  the baseline. Below the lesson bar here.
- Fifth spec in the family to accept an unverified first visit on a login-only superadmin screen (watch item).

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/requirements.md` |
| Edit | Scope guidance: "A change that redesigns part of a screen states, for each other part of the same screen, whether it stays legacy, and the owner confirms it against a capture of the whole screen before design." Source: KZ-changes--superadmin-redesign-components-1. |
| Severity | High |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-propose` Step 1.1 (clarify scope): for a visual change to part of a screen, ask whether the rest of the same screen stays as it is, not only whether other screens do. |
| Severity | High |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/ux-ui/design.md` |
| Edit | §8.5 radio / segmented note: "When a restyle moves or resizes a native radio or checkbox wrapper, verify with `document.elementFromPoint` at both edges of each label that a click reaches its own input." Source: KZ-changes--superadmin-redesign-components-2. |
| Severity | Medium |
| Status | pending |

### P4

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--specificity-preview-viewer-2 |
| Edit | Add `changes/superadmin-redesign-components` as a source (T03 rounds 2 and 10: amended clauses with no reading); recurrence noted; severity stays Medium. |
| Severity | Medium |
| Status | pending |

### P5

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `docs/ux-ui/design.md` |
| Edit | When CHG-SPECSECT-001 pending items 4–6 add the §8.5 / §8.6 rows for these screens, name the shapes this spec added: the card on `.specificitySections` (`spsec-card__head`, `__title`, `__body`), `spsec-btn--primary` / `--ghost`, `spsec-saveBar` (namespace `.specificitySections` / `.specificitySectionsForm`) and `crpp-saveBar` with the Global Unit card head (namespace `.crpParameters` / `.crpParametersForm`). |
| Severity | Low |
| Status | pending |
