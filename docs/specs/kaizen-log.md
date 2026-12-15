# Kaizen Log

Continuous-improvement record for this project. The `## Active Lessons` digest below is
refreshed only by the `kaizen` skill's Apply Mode, on the default branch (`staging`). Other AKILI
commands read only this table — keep it at 10 rows or fewer. Per-retrospective entries
live in `docs/specs/kaizen/`, one file per spec.

## Active Lessons

| ID | Lesson | Source Spec | Severity | Target | Standardized In | Status |
|---|---|---|---|---|---|---|
| KZ-changes--migrate-ad-authentication-to-cognito--directory-abstraction-1 | A correction note is a self-declared index of a defect class: harvest every note quoting its own former text, grep that text family-wide, and treat any hit outside the note as a surviving sibling. A sweep greps the wording **and** reads each added line that mentions the rule's subject, outside the files already named | changes/migrate-ad-authentication-to-cognito/directory-abstraction · **recurred in** auth-flow, password-login-switch, revive-local-partner-request-approval | **High** | Product + Methodology | `.agents/reviewer.md` | Applied 2026-09-17; recurrences merged 2026-12-04 |
| KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1 | An amendment must record the closure sweep it ran — forward for the superseded value (including strings the spec quotes from code), backward for every document citing the amended behaviour (`reports/ai-context/`, `docs/specs/domain/*/agent-context.md`, the spec's own log). An unswept correction is relocated, not applied | changes/migrate-ad-authentication-to-cognito/auth-flow · **recurred in** center-email-otp-login, partner-request-approval-per-unit, portable-pdf-engine, epic/design-language-baseline, fix-status-justification-ux, login-terms-checkbox-deadlock, remove-tip-module | **High** *(raised 2026-12-04)* | Product | `docs/specs/general-setup/requirements.md` | Applied 2026-09-17; recurrences merged 2026-12-04, 2026-12-10, 2026-12-15 |
| KZ-changes--partner-request-routing-specificity-1 | Budget test LOC per gate-map case (~25–30 LOC each), not as a fraction of the code: falsifier-backed suites run 2–3.4× the production code | changes/partner-request-routing-specificity · **recurred in** partner-request-approval-per-unit, remove-tip-module | **High** *(raised 2026-12-04)* | Product + Methodology | `docs/specs/general-setup/design.md` | Applied 2026-12-04; recurrence merged 2026-12-15 |
| KZ-changes--password-login-switch-2 | Tally every budgeted measure (tasks, LOC, review rounds) in Budget Tracking, and budget 2–3 review rounds per `full`-review security or cross-spec task | changes/password-login-switch · **recurred in** email-layout-default, portable-pdf-engine, bugfix/submit-unsubmit-email-defects | **Medium** *(raised 2026-12-04)* | Product + Methodology | `.agents/leader.md` | Applied 2026-12-04 |
| KZ-changes--local-pdf-report-engine-1 | A replacement spec fixes parity as an automated comparison against the old system on real production data, measured by the spike before the design picks an engine | changes/local-pdf-report-engine | High | Product + Methodology | `docs/specs/general-setup/requirements.md` | Applied 2026-12-04 |
| KZ-changes--local-pdf-report-engine-2 | A platform- or data-dependent task closes only on evidence from the target platform and a real-data input; macOS or fixture-only runs are partial evidence | changes/local-pdf-report-engine | High | Product + Methodology | `.agents/leader.md` | Applied 2026-12-04 |
| KZ-changes--partner-request-approval-per-unit-2 | The Reviewer opens every evidence screenshot and reports anything visible beyond the claim under test; a screenshot held for a later human check is evidence nobody examined | changes/partner-request-approval-per-unit | High | Product + Methodology | `.agents/reviewer.md` | Applied 2026-12-04 |
| KZ-epic--design-language-baseline-2 | A citation is checked for content, not existence: open the cited clause and confirm it states the attributed claim | epic/design-language-baseline · **recurred in** remove-tip-module (twice) | Medium | Product + Methodology | `.agents/reviewer.md` | Applied 2026-12-04; recurrence merged 2026-12-15 |
| KZ-changes--revive-local-partner-request-approval-3 | Committed probe evidence is scrubbed before each commit: notification address, personal emails or names, home or scratchpad paths, DB credentials | changes/revive-local-partner-request-approval | Medium | Product | root `CLAUDE.md` hard rule 12, `AGENTS.md` | Applied 2026-12-04 |
| KZ-enhancement--homepage-schedule-1 | A change to behaviour an active spec describes amends that spec in the same change, under its `[SPEC:]` prefix | enhancement/homepage-schedule · **recurred in** login-terms-checkbox-deadlock, retire-covid19-impact-section, readonly-select-label-not-resolved | Medium | Product + Methodology | `marlo-commit` skill | Applied 2026-12-04; recurrences merged 2026-12-10 |

> **ID note.** The `auth-flow` entry file numbers its own lessons `L1` / `L2`. Those labels are left
> untouched there; the digest carries them under the canonical `KZ-<safe-spec-slug>-<n>` grammar so the
> ID column stays uniform. `-1` is that entry's L1, `-2` is its L2.

> **Recurrence (AF-P5, applied 2026-09-17).** The `directory-abstraction-1` root cause — *every
> enumeration in the run was scoped to classes a reviewer had already named* — recurred twice in
> `auth-flow`, both times in the Leader's own work: T11b's *"there is no third route"* (a third existed
> in `ClarisaPublicAccesFilter:79`), and the `execution.md` §37.1 enumeration of nine `refuse()` callers
> that missed three refusals returning from the shared tail, which became V-7. Severity raised and
> `auth-flow` added as a source spec rather than opening a duplicate lesson.

> **Apply pass 2026-12-04.** Ten `digest-update` items merged into the first four rows (severity raised where
> proposed). The table holds the ten lessons with the highest severity or recurrence; to stay within 10 rows,
> `directory-abstraction-2`, `directory-abstraction-3` and `auth-flow-2` (applied 2026-09-17, no recurrence) were
> retired, and the other lessons applied in this pass live only in their entry files under `docs/specs/kaizen/`.

> **Apply pass 2026-12-15.** Three `digest-update` items from `changes/remove-tip-module` (P3–P5) were merged,
> each re-verified and amended before writing. No row was added or retired.
> - `design-language-baseline-2`: two recurrences, both outside the Reviewer's doc-diff check. The audit
>   `drift-2026-12-10` L6 and premise P-9 each cited the `hibernate.cfg.xml` `validate` line as active, but it
>   sits inside an XML comment (`:16-21`). The line was checked for existence, not content. Severity stays
>   Medium. The lesson is standardized only in `reviewer.md` and did not reach audit or premise-ledger authors.
> - `auth-flow-1`: the P-5 / OPS-001 amendments left stale text in `proposal.md` (missed entirely), `design.md`,
>   `requirements.md`, `tasks.md` and `execution.md` (validation-report F1–F4, F7). The P-9 sweep also missed the
>   rollback line in `tasks.md` (`execution.md:266`).
> - `partner-request-routing-specificity-1`: recurred even though `general-setup/design.md:48` already held the
>   rule. The design budgeted "~40 added" and left out the planned T01 parse test (99 lines). The tripwire fired
>   at T01 and the budget was amended to ~150. Severity stays High.
