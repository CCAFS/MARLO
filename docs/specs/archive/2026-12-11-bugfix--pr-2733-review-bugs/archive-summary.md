# Archive Summary — PR #2733 Review Defects (A2-2835..A2-2839)

**Final status: delivered, validated PASS WITH WARNINGS, all eight warnings applied or accepted.** The five
QA-confirmed PR #2733 defects are fixed in 7 production files (34 insertions, 17 deletions). Three FreeMarker render
tests prove two of the fixes. The other three are proven by an old-vs-new JS harness and live local checks. The branch
is pushed; the PR to `staging` and QA's retest on the test environment remain.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-PR2733-REVIEW-001 |
| Type | Bug (Bug Mode, Standard depth) |
| Command | `/akili-archive` |
| Archive date | 2026-12-11 |
| Branch | `A2-2835-Fix-PR-2733-review-bugs`, base `865ea70385` (`staging`), head `fc02a2f857` on origin |
| Approval Mode | pre-approved through `/akili-validate` (owner, 2026-12-10). The archive commit and push are asked for separately |
| Kaizen entry | `docs/specs/kaizen/bugfix--pr-2733-review-bugs.md` |

## 2. Original Spec Path

`docs/specs/bugfix/pr-2733-review-bugs/` → `docs/specs/archive/2026-12-11-bugfix--pr-2733-review-bugs/`

## 3. Archive Date

2026-12-11

## 4. Final Status

| Phase | Result |
|---|---|
| `/akili-security` (quick, scoped) | 0 confirmed in the fix diff; S-1..S-3 pre-existing, `needs_validation` (`docs/specs/audits/security-2026-12-10.md`) |
| `/akili-propose` | Approved by the owner 2026-12-10 (Option A) |
| `/akili-specify` | Approved; judgment-day terminal state `ESCALATED`, design accepted by the owner after fix round 2 (`judgment.md`) |
| `/akili-execute` | 7 of 7 tasks closed: T01–T06 PASS (T05 and T06 on attempt 2), T07 `REVIEW_SKIPPED` |
| `/akili-test` | PASS for every requirement in scope; 0 product bugs |
| `/akili-validate` | PASS WITH WARNINGS: 41 PASS, 8 WARN, 0 FAIL, 0 BLOCKED. Ready to archive |

## 5. Requirements Delivered

| Requirement | Ticket | Behaviour delivered | Evidence |
|---|---|---|---|
| FN-001 | A2-2835 | A commenter on a read-only form gets a writable *New comment* box; edit mode and the reply box are unchanged | `QaPopUpNewCommentRenderTest` (red on base), T06 L1 |
| FN-002 | A2-2836 | Remove, Add, Undo on Cluster Activities never reuses an index | T05 A1, A2 (old `0,1,2,2`, new `0,1,2,3`), T06 L2 |
| FN-003 | A2-2837 | A read-only OICR shows each link and publication from its own row, escaped once | `OicrCommunicationsReadOnlyRenderTest`, `OicrCommunicationsReadOnlyDisplayRenderTest` (both red on base), T06 L3 |
| FN-004 | A2-2838 | Emptying the Alliance OICR ID empties the chip; read-only keeps the saved text (clause amended 2026-12-11) | T05 B1, B2, B3, B3b, T06 L4 |
| FN-005 | A2-2839 | A refused or redirecting save leaves no tab behind; a successful save restores the tab once | T06 L5 (REDIRECT), L6; NOT_AUTHORIZED by code reading (gap G-8) |
| NF-001 | — | No widened permission, endpoint, parameter or session value; one new key `studyIndexTab:<expectedID>` | T01, security index, validation §7 |
| NF-002 | — | Cache-bust params changed on both edited JS references (`?20261210`, accepted as W-3) | T04 |
| NF-003 | — | Clean recompile, Checkstyle delta 0, hygiene clean, parse OK, `-am` suite 1710 passed / 6 skipped / 1 environmental error | T04, `test-report.md` §8 |
| OPS-001 | — | One commit per ticket plus spec commits, each owner-approved, `[SPEC:]`-prefixed, no attribution | T07, `execution.md` §4 |

## 6. Files Changed Summary

From `execution.md` T01 and T07, re-checked with `git diff --stat 865ea70385 HEAD`.

| Area | Files | Commit |
|---|---|---|
| A2-2835 | `WEB-INF/global/macros/forms.ftl`; test `QaPopUpNewCommentRenderTest.java` (228) | `fc9663e0a5` |
| A2-2836 | `crp/js/projects/projectActivities.js`, `WEB-INF/crp/views/projects/projectActivities.ftl` (cache-bust) | `dad98c6443` |
| A2-2837 | `WEB-INF/global/macros/studiesTemplates.ftl`; test `OicrCommunicationsReadOnlyRenderTest.java` (254) | `e4e88fe608` |
| A2-2838 | `crp/js/projects/oicrForm.js`, `WEB-INF/crp/views/projects/projectStudy.ftl` (cache-bust) | `d872607f29` |
| A2-2839 | `action/projects/ProjectExpectedStudiesAction.java` | `109b05d33e` |
| Extra test (`/akili-test`) | `OicrCommunicationsReadOnlyDisplayRenderTest.java` (191). All three tests live under `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/` | `62ef9d77d0` |
| Spec documents | this folder and `docs/specs/audits/security-2026-12-10.md` | `d176135bcd`, `e6946f5f6a`, `fc02a2f857` |

Totals: production 7 files, +34 / −17; tests 673 LOC (482 at execute close, +191 from `/akili-test`).

## 7. Test Evidence Summary

| Suite | Result |
|---|---|
| Render tests | 3 classes, 12 methods; red on base for each defect case, green on the fix; falsifier mutations executed |
| Full `-am` suite | 1717 run: 1710 passed, 6 skipped, 1 error (`EmbeddedPhantomJsTest`, environmental, accepted) |
| JS harness (scratch) | A1, A2, B1, B2, B3, B3b: base red, fix green; re-run by a non-author |
| Live local (`pr2733_live` throwaway copy) | L1–L6 pass; screenshots opened by the Reviewer |
| Accepted gaps | G-1 no committed JS test (no JS runner); G-8 NOT_AUTHORIZED not driven live |

## 8. Validation Summary

`validation-report.md`: PASS WITH WARNINGS, archive-ready. No defect in the seven production hunks. All eight
warnings were evidence-quality or document-hygiene items: W-1, W-4, W-6, W-7 and W-8 applied; W-2, W-3 and W-5
accepted by the owner (validation §11).

## 9. Accepted Warnings Or Follow-Ups

| Item | State |
|---|---|
| PR to `staging` | Open — next step |
| QA retest on the test environment | Open; closes A2-2835..A2-2839 (`tasks.md` §8, the one unticked DoD line) |
| A2-2840 | Read-only OICR hides the Alliance Alignment tab and the Alliance OICR ID (pre-existing, P-23) |
| A2-2841 | Quantification rows duplicated on OICR save (pre-existing, seen in T06) |
| A2-2842 | Safeguards section name mismatch, `safeguard` stored vs `safeguards` requested (pre-existing) |
| A2-2843 | S-1: Activities save reassigns another project's activity by id (confirmed live) |
| A2-2844 | S-3: feedback QA comment created by a cross-site GET (confirmed live) |
| S-2 | Weak-auth finding on the feedback endpoint; recorded, no ticket |
| A2-2839 sibling tab stores | Deliverable, Innovation and AR2018 investigated live: not user-reachable; latent variant, no ticket |
| W-2 PhantomJS error, W-3 cache-bust date | Accepted by the owner |
| Persona drift, retired `nestjs-expert` reference | Already tracked for `staging` (`docs/specs/kaizen/bugfix--submit-unsubmit-email-defects.md` P7; `docs/specs/audits/drift-2026-12-10.md` L26, M37) |

## 10. Historical Notes

- The five fixes were written before the spec existed. The spec governed their audit, tests, live checks and commits;
  the production diff never changed after T01 (34/17 throughout).
- Three Pivots, all Low impact: a fifth `qaPopUpMultiple` caller (`safeguard.ftl`, P-3), and two about read-only
  rendering (FN-004 hidden input, P-22; the collapsed Alliance field, P-23). See the kaizen entry.
- T01 ran under a `degraded-pair` waiver: the fixes were written on `opus`, so the audit ran on `sonnet`.
- The budget tripwire stopped the run at T03 (test LOC +27 %); the owner raised the budget to ~480.
- T06 saves ran only on the throwaway database `pr2733_live`, each after the owner's go-ahead.

## 11. Diagrams

No `diagrams/` folder and no interactive view. `design.md` §1 carries the only diagram, inline. No baseline diagram
slot is made stale: the change adds no module, flow or data path.
