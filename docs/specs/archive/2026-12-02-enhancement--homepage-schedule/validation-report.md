# Validation Report — Homepage Schedule Card

> **Verdict: PASS with WARN. Not archive-ready until the spec is amended.** The code on `staging` does what the
> card needs to do, and the security, ES5, escaping and specificity constraints all hold. The spec, however,
> stopped at 2026-08-20. Five later Jira changes reshaped the card without touching the requirements: a fourth
> lane (A2-2424), a second upcoming panel (A2-2425), a zoom announcement (A2-2426), the pair offset that
> was added and then reverted (A2-2453 → `118cfcc535`), and hidden phase dates (`118cfcc535`). Several figures
> also disagree across the three documents. No finding is a FAIL: every difference is a deliberate, merged
> product change that the documents never caught up with.
>
> The one gap that is not documentation: the card has **never been verified in a running MARLO against real
> data** (`tasks.md` §8, last DoD item). It remains open.

## 1. Document Control

| Field | Value |
|---|---|
| Spec | `enhancement/homepage-schedule` (`ENH-HOMEPAGE-SCHEDULE-001`) |
| Date | 2026-12-02 |
| Code validated | `origin/staging` `f5cbb901e6`, in the worktree `MARLO-akili-docs` (branch `docs/akili-spec-hygiene`) |
| Validator | Claude Code (`claude-opus-5-5`), T3. The implementing session is not recorded; the spec predates AKILI's `execution.md` |
| Spec documents | `requirements.md`, `design.md`, `tasks.md` (renamed from `task.md` on this branch). No `proposal.md`, `execution.md` or `test-report.md`: the spec predates the AKILI lifecycle |
| Constraint | Another session holds a `cargo:run` from the main checkout. No Maven build and no run script were started (`CLAUDE.md` *Concurrency*) |

## 2. Summary

| Area | Result | Notes |
|---|---|---|
| Task completion | PASS with WARN | T01–T13 done; DoD live check open (V-1) |
| File existence | PASS | All seven files present; legacy names gone |
| Build integrity | PASS with WARN | `node --check` and Checkstyle (0) PASS; Maven compile not re-run here (V-2) |
| Requirement coverage | PASS with WARN | Behaviour present; five requirements describe a superseded card (V-3 to V-7) |
| Code quality and security | PASS | ES5, `textContent` only, `?json_string` + auto-escaping, no `?html` |
| Design conformance | PASS with WARN | Design §5 tree and §12 figures stale (V-6, V-8) |
| Cross-document figures | WARN | Key counts, lane height, token count disagree (V-8) |
| Design review (UI) | WARN | Not run: the app is not available to this session (V-9) |

## 3. Task Completion

| Task | Result | Evidence |
|---|---|---|
| T01 i18n keys | PASS | 31 `dashboard.schedule.*` keys defined, 31 referenced from `dashboard.ftl` + `schedule.js`, no orphan either way; no `custom/*.properties` override |
| T02 `timelineManagement.help` | PASS | Not re-read in this run; no later commit touched it |
| T03 tokens | PASS | `marlo-redesign.css:88-90,96` hold the four tokens; `--marlo-outline-dashed` absent, as recorded |
| T04 CSS block | PASS | `.scheduleCard` present; `grep reportTimeline` over `marlo-web/src` returns nothing |
| T05 `schedule.js` | PASS | 783 lines; `node --check` OK; no `let`/`const`/arrow; backticks only inside comments (lines 77, 133) |
| T06 FTL block + payload | PASS | Gate at `dashboard.ftl:85`; payload at `:218` with `?json_string`; `?html` appears only in the explanatory comment at `:214` |
| T07 dead 2016/2017 sequence | PASS | No `#list timeline` left |
| T08 `customJS` registration | PASS | `dashboard.ftl:7` `schedule.js?202608262` |
| T09 `initReportTimeline` removed | PASS | No survivor in `marlo-web/src` |
| T10 `DashboardAction` loader | PASS | `DashboardAction.java:205-220`: null-guarded, sorted `(order nullsLast, id)`, catches and logs at ERROR, called from `prepare()` at `:252` |
| T11 276px label column | WARN | Superseded: NF-003 withdrew the column; `--sched-label: 0px` (`dashboard.css:249`). The task row still states the old acceptance |
| T12 harness | PASS (recorded) | Evidence lives outside the repo (`tasks.md` §5 "Not covered") |
| T13 spec folder | PASS | — |
| DoD: live run against real data | **OPEN** | V-1 |

## 4. File Existence

All seven files of `tasks.md` §7 exist. `schedule.js` is the only new file. `marlo-data` is unchanged, as
designed. Later commits touched the same files (`550dd2fa10`, `a7447238f8`, `d2bcb2cd90`, `e9e15b885a`,
`7130ede698`, `118cfcc535`, `165bfd2394`, `6d704d4dd4`); those are covered under § 6 and § 8.

## 5. Build Integrity

| Gate | Result | Evidence |
|---|---|---|
| JS syntax | PASS | `node --check` on `schedule.js` and `dashboard.js` |
| Checkstyle | PASS | `.claude/skills/marlo-verify/scripts/checkstyle.sh` on `DashboardAction.java`: 0 violations |
| Java compile | WARN — not re-run | A `cargo:run` from another session was active in the main checkout. The last change to `DashboardAction.java` is `165bfd2394` (2026-10-27), merged into `staging` and built by every later branch, but this run produced no compile evidence of its own |
| Tests | n/a | No automated test exists for the card (`tasks.md` §5 "Not covered") |

## 6. Requirement Coverage

| Requirement | Result | Evidence / finding |
|---|---|---|
| FN-001 to FN-003 | WARN | Withdrawn, but AC-001 and AC-002 still test them, and FN-003's surviving `Opens in N days` / `Opens tomorrow` no longer exist: `118cfcc535` removed the phase dates from the next-phase panel and the `opensIn` keys with them (V-5) |
| FN-004 three lanes | WARN | Code packs **four**: `schedule.js:21` `LANES = 4`, `dashboard.ftl` `[#list 0..3]`, from `550dd2fa10` (A2-2424). Spec says "exactly three" (V-3) |
| FN-005 overflow chips + popover | PASS | Packing returns `chips` and `overflowTotal` (`schedule.js:379`); dedicated overflow row (`dashboard.css:628`) |
| FN-006 milestone capsule | PASS | `MILESTONE_W = 178` (`schedule.js:28`). Local data: every one of the 42 activities is single-day, so this is the dominant shape |
| FN-007 zoom 2/4/8/16, default 8 | PASS | `ZOOMS = [2, 4, 8, 16]` (`schedule.js:18`); modifier + wheel at `:735-740` |
| FN-008 `localStorage` | PASS | Key `marlo.schedule.weeks` (`schedule.js:32,241,665`) |
| FN-009 today marker | PASS (recorded) | Harness evidence in `tasks.md` §5 |
| FN-010 Today button, zoom keeps position | PASS (recorded) | Harness evidence; `renderAnchored` path |
| FN-011 honest footer | PASS | `data-placed` / `data-all-placed` with the lane count (`schedule.js:542-543`) |
| FN-012 one "what's next" panel | WARN | Now **one or two** panels (`a7447238f8`, A2-2425); requirement still names one (V-4) |
| FN-013 specificity gate | PASS | `dashboard.ftl:85`. Local data: AICCRA `true`, AICCRA_III `false` |
| FN-014 stack at 1250px, 300px, 44px reset | PASS with WARN | `dashboard.css:771,779,867-884`. Stacked panels now sit side by side in a wrapping row, not "full-width below" as AC-011c reads (V-4) |
| NF-001 140px lane region | WARN | With four lanes the region is `4 × 36 + 32` = **176px** (`dashboard.css:541,629`) (V-3) |
| NF-002 measured track | PASS | `trackWidth = Math.max(120, scroll.clientWidth - labelWidth)` (`schedule.js:262`) |
| NF-003 | — | Withdrawn |
| NF-004 WCAG 2.1 AA | PASS (recorded) + additive | Contrast and Label-in-Name evidence in `tasks.md`; `e9e15b885a` adds a polite live region (`dashboard.ftl:261`), not in the spec (V-7) |
| NF-005 escaping + `textContent` | PASS | No `innerHTML`, `insertAdjacentHTML`, `outerHTML` or `.html(` in `schedule.js`; 16 `textContent` writes; `?json_string` on every string in the payload |
| NF-006 ES5 | PASS | See T05 |
| NF-007 no schema / action / endpoint | PASS | Data travels on the value stack (`getScheduleActivities()`) |

**Open questions (`requirements.md` §8), checked on the local copies** (`aiccradb2`–`aiccradb4`, `aiccradb_actsave`;
`aiccradb1` no longer exists): `timeline.global_unit_id IS NULL` = **0** in all four; 42 rows, all on global unit 45.
`start_date` / `end_date` are nullable in the DDL, so Q2 (hbm vs DDL) still stands. Every row carries the same
date (`2024-12-02`), so the local copies are not representative of production dates.

## 7. Linting & Code Quality

Hard rules: no write path (rules 1, 2, 5 n/a); no new `*.json` path (3); specificity reused (4); no new Java
file (6); Checkstyle clean (7); English and i18n-keyed (8). Rule 9 is historical (`A2-2398-…` into `staging`).

**4R advisory (not spec violations):**

- *Reliability:* `loadScheduleActivities()` dereferences `loggedCrp.getId()` inside the `try`, so a null
  `loggedCrp` degrades to an empty card instead of an error page. Acceptable; `prepare()` already dereferences
  it first.
- *Risk:* the 44px side offset is a coupled constant (controls row height). `118cfcc535` re-asserted it for the
  two-panel case; any change to the zoom-button row silently misaligns the column. The stylesheet comment
  states the coupling (`dashboard.css:773-778`).
- *Readability:* the cache-bust param `?202608262` is a nine-digit string, outside the `?YYYYMMDD[-N]`
  convention; harmless.

## 8. Design Conformance

| Item | Result | Finding |
|---|---|---|
| §1 architecture (server dates, client scale) | PASS | Matches |
| §5 DOM tree | WARN | Says the side column is "dropped to 0 by `--pair`". `118cfcc535` reverted that: the offset now applies to one or two panels (`dashboard.css:778`), and no `--pair` rule exists. Tree also shows `__row--lane ×3` and a section row (V-6) |
| §5 height budget, §12 performance | WARN | §5 says 140px; §12 still says the lane region "stayed 272px"; the code gives 176px (V-8) |
| §13 security | PASS | Matches the code |
| ADR-6 | WARN | Titled "Five new tokens", lists four live ones plus one retired; §2 and T03 say four (V-8) |
| Header | WARN | "Implements FN-001 … FN-013" omits FN-014 |
| Requirements header | WARN | Links `docs/system-design/design.md` and `docs/detailed-design/detailed-design.md`, which no longer exist; the current baseline is `docs/ux-ui/design.md` and `docs/trd/trd.md` |

**Cross-document figure check (V-8):**

| Figure | Values found | Code |
|---|---|---|
| `dashboard.schedule.*` keys | 31 (`requirements.md` §7), 35 (`design.md` §1, §2), 44 (`tasks.md` T01, §5), 34 (`tasks.md` §9) | **31** |
| Lane region | 140px (NF-001, design §5), 272px (design §12, `tasks.md` §5 client table, DoD) | **176px** |
| New tokens | four (design §2, T03), five (ADR-6) | **four** |
| Lanes | three (FN-004, AC-003, design §5) | **four** |

## 9. Test Evidence Summary

- No `test-report.md`; the evidence is `tasks.md` §5: a FreeMarker 2.3.32 harness configured as Struts 6.8.0
  configures it, a browser harness with the real CSS and JS, an adversarial review that finished 15 of 46
  agents, and hand-run checks.
- That evidence predates the four-lane, two-panel and live-region changes. Those changes carry no recorded
  verification in this spec.
- **Never run in Tomcat against real data** (`tasks.md` §5 "Not covered", §8 DoD).

## 10. Agent Guide / Constitution Impact

No `## Constitution Impact` notes (no `execution.md`). One constitutional consequence surfaced:
`design.md` ADR-6 added four `--marlo-*` tokens, yet `docs/ux-ui/design.md` §7 still says MARLO has no token
system. This is already in scope of `epic/design-language-baseline` (proposal § 3.1), so no separate item.

## 11. Remediation

| ID | Severity | Finding | Fix |
|---|---|---|---|
| V-1 | WARN | Never verified live against real data | Render the homepage for AICCRA (`homepage_timeline_active = true`) on a local or test instance and record the result; or accept the gap explicitly at archive |
| V-2 | WARN | No compile evidence from this run | Run the clean-compile gate once no other build is active, or accept the `staging` build history |
| V-3 | WARN | Four lanes / 176px vs FN-004, NF-001, AC-003, AC-008 | Amend to four lanes and 176px, citing A2-2424 `550dd2fa10`, with a Decision Log entry |
| V-4 | WARN | One vs two panels; stacked layout | Amend FN-012, AC-011b and AC-011c for the two-panel column (A2-2425) and the wrapping stacked row |
| V-5 | WARN | Withdrawn FNs still tested; `Opens in` removed | Mark AC-001 and AC-002 withdrawn; amend FN-003 and AC-011 to "no phase dates in the panel" (`118cfcc535`) |
| V-6 | WARN | A2-2453 `--pair` described but reverted | Correct design §5 and `tasks.md` §9 A2-2453 with the revert |
| V-7 | WARN | Zoom live region undocumented | Add it to NF-004 or a new FN (A2-2426 `e9e15b885a`) |
| V-8 | WARN | Figures disagree | Set keys = 31, lane region = 176px, tokens = four, lanes = four everywhere; FN-014 in the design header; update the requirements header links |
| V-9 | WARN | No UI design review | Run the design review when the app can be started without disturbing another session |

Correction closure for V-3 to V-8: when amending, grep the spec folder for `three`, `140px`, `272px`, `35 keys`,
`44 keys`, `--pair` and `Opens in` (forward), and for documents citing these sections (backward:
`docs/specs/epic/design-language-baseline/proposal.md` cites `design.md:51,278-281`).

## 12. Archive Readiness Recommendation

**Not ready yet.** No FAIL remains, but archiving now would preserve a spec that describes a three-lane,
one-panel card that no longer exists. Smallest path:

1. Amend the spec for V-3 to V-8 (documentation only, one commit).
2. Close V-1 with one live render, or accept it explicitly as an archived gap.
3. Then `/akili-archive enhancement/homepage-schedule`.

## 13. Remediation applied (2026-12-02)

**Verdict: PASS. Ready to archive.** The owner chose to amend the spec and accept V-1.

| Finding | Outcome | Where |
|---|---|---|
| V-1 live run | **Accepted gap** (owner, 2026-12-02) | `requirements.md` Decision Log 2026-12-02; `tasks.md` §8 |
| V-2 compile evidence | Accepted: no build while another session's `cargo:run` was active; the file is unchanged since `165bfd2394`, merged into `staging` | — |
| V-3 four lanes / 176px | Fixed | FN-004, NF-001, AC-003; design §5 tree, height budget, packing, §12 |
| V-4 two panels, stacked row | Fixed | FN-012, FN-014, AC-011b, AC-011c; design §5 tree |
| V-5 withdrawn tests, `Opens in` | Fixed | AC-001, AC-002 withdrawn; FN-003, AC-011 |
| V-6 `--pair` revert | Fixed | design §5 note; `tasks.md` §9 |
| V-7 zoom live region | Fixed | NF-004, AC-013; design §5 tree |
| V-8 figures | Fixed | keys = 31 (design §1, §2), tokens = four (ADR-6), FN-014 in the design header, baseline links in the requirements header; `tasks.md` §10 maps the historical rows |
| V-9 design review | Accepted: the app could not be started in this session | — |

**Correction closure.** Forward: grep of the spec folder for `three lanes`, `exactly three`, `lanes 1–3`, `140px`,
`35 keys`, `44 keys`, `--pair` and `Opens in` leaves only historical text (the problem statement and dated
Decision Log entries). Backward: the one outside citer, `epic/design-language-baseline/proposal.md`, cited
`design.md` by line; its citation is to be repointed to the archived path when that branch is next edited.
