# Specificity Previews on the Parameters Screen — Requirements

**Spec ID:** CHG-SPECPREV-001
**Status:** Approved (Kenji Tanaka, 2026-12-14)
**Owner:** IBD Team — Kenji Tanaka
**Reviewers:** IBD team lead, Tech lead
**Last Updated:** 2026-12-14
**Related PRD sections:** docs/prd.md §3 (Super Admin persona: "control system-wide parameters and specificities"), §6.4 US-ADM-03, §6.5
**Related UX/UI Design sections:** docs/ux-ui/design.md §2 item 13 (Super Admin), §4 screen row `superadmin/marloParameters.ftl`
**Related TRD sections:** docs/trd/trd.md §3.7 (specificity tables), §5.3 (specificity gating), ADR-5, MO-1
**Companion docs:** docs/specs/domain/parameters/agent-context.md

> **Answer first.** The Specificities tab gets area groups, effect chips, filters and an OFF / ON screenshot
> preview. All of it is presentation: values, catalog, save pipeline and session plumbing do not change,
> and a flag nobody has described renders exactly as today, under *Other*.

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-previews` |
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Standard |
| Approval Mode | gated |
| Branch | `feature/specificity-previews` (from `origin/staging`, `--no-track`) |
| Source | `proposal.md` (approved 2026-12-14) + user decisions D1–D3 of 2026-12-14 (§9) |

## Glossary

| Term | Meaning here |
|---|---|
| Specificity | A `parameters` row with `category = 2`, shown on the Specificities tab |
| Stored key | `parameters.key` as stored (`crp_has_contact_point`), as opposed to the display key the screen relabels (`system_has_contact_point`) |
| Metadata | Per-stored-key codes: one area and zero or more effects |
| Area | Functional grouping of a specificity (Projects, Innovations, Login…) |
| Effect | What kind of consequence the flag has: Screen, Validation, Email, Login, Report |
| Preview | The pair of cropped screenshots showing the affected UI with the flag OFF and ON |
| *Other* | The group for specificities with no (or unusable) metadata |

## 1. Overview

Super admins toggle 80+ specificities per Global Unit from one flat list that shows only key, description
and Yes / No. This spec makes each flag's reach visible — where it acts, what kind of effect it has, and
for visual flags what the screen looks like either way — without touching how values are stored or saved.

## 2. Problem Statement

Current behaviour (each claim cited as run, 2026-12-14, at `aa7e601d4c`):

- Each Global Unit block renders three tabs; on the Specificities tab every row shows the display key, the
  description and a Yes / No pair (`marloParameters.ftl:80`, `:148-149`, `:154-161`).
- The list is flat and sorted by key (`marloParameters.ftl:92`; `marloParameters.js:90-121`), with 83–87
  distinct keys depending on the copy (`SELECT count(DISTINCT key) FROM parameters WHERE category = 2` → 83
  on `aiccradb_actsave`, 87 on `zz_ptu_prod`).
- A text search exists per tab and only shows / hides rows (`marloParameters.ftl:86-87`;
  `marloParameters.js:57-77`).
- A row that leaves the DOM is soft-deleted on save (`marloParameters.js:83-88`;
  `parameters/agent-context.md` → *Save Pipeline*).
- Nothing on the screen says where a flag acts or whether its effect is visible, a validation, an email, a
  login path or a report (`marloParameters.ftl:140-170`).

The pain: a super admin must read 80+ descriptions to find the relevant flags, cannot tell an inverted flag
(`homepage_hide_section_map`) from a normal one at a glance, and cannot see the UI consequence of a change
before making it in a live Global Unit. PRD §6.4 US-ADM-03 frames toggling specificities per Global Unit
as an admin story; on this screen the actor is the Super Admin (PRD §3).

## 3. In-Scope Requirements

### Functional

- **CHG-SPECPREV-001-FN-001** — On the Specificities tab, the system MUST show the rows under area groups,
  one heading per area that has at least one row, in a fixed area order with *Other* last.
- **CHG-SPECPREV-001-FN-002** — Each group heading MUST show how many of its rows are currently visible
  and how many it has, and MUST be collapsible and re-expandable by the user. Groups MUST start expanded.
- **CHG-SPECPREV-001-FN-003** — A specificity whose stored key has no metadata, or whose metadata names an
  unknown area, MUST appear under *Other* with today's row content (key, description, Yes / No).
- **CHG-SPECPREV-001-FN-004** — Each row MUST show one text chip per effect declared in its metadata; a row
  with no declared effect shows no chip.
- **CHG-SPECPREV-001-FN-005** — The tab MUST offer one filter per effect plus an "Only enabled" filter
  (rows whose selected value is Yes). Filters and the existing text search MUST combine with AND; group
  counts MUST follow the combined result; a group with zero visible rows MUST hide its heading while a
  filter or search is active.
- **CHG-SPECPREV-001-FN-006** — A row whose stored key has both preview images MUST show a Preview
  control. Activating it MUST toggle an inline panel with the OFF image, the ON image, both labelled, and
  the row's "Appears in" text when one exists. A row with zero or one of the two images MUST show no
  Preview control.
- **CHG-SPECPREV-001-FN-007** — If the metadata source is missing or cannot be read, the screen MUST still
  render and save: every row goes to *Other* with no chips, and the failure is logged once per load.
- **CHG-SPECPREV-001-FN-008** — Metadata and images MUST be keyed by the **stored** key; the display
  relabel (`crp_` → `system_`) MUST NOT affect which metadata a row gets.

### Data

- **CHG-SPECPREV-001-DA-001** — The change MUST NOT alter the `parameters` or `custom_parameters` schema
  and MUST NOT ship a migration.
- **CHG-SPECPREV-001-DA-002** — Grouping, collapsing, filtering and previewing MUST only hide or show
  elements; every parameter row of every Global Unit and every tab MUST remain in the submitted form.
  Saving after any combination of these actions MUST produce exactly the `custom_parameters` writes the
  current screen produces for the same values.

### UI

- **CHG-SPECPREV-001-UI-001** — Every new user-facing string (area names, effect chips, filter labels,
  Preview control, OFF / ON captions, "Appears in" texts) MUST come from i18n keys in `global.properties`.
- **CHG-SPECPREV-001-UI-002** — The Preview control and group toggles MUST be keyboard-operable and expose
  their expanded / collapsed state; each preview image MUST carry alt text; chips MUST convey their meaning
  by text, not colour alone.
- **CHG-SPECPREV-001-UI-003** — The Settings and Roles tabs MUST render and behave exactly as today.
- **CHG-SPECPREV-001-UI-004** — Preview images MUST be cropped to the affected area and MUST NOT exceed
  480 px width when displayed.

### Non-Functional

- **CHG-SPECPREV-001-NF-001** — Loading the screen MUST NOT add database queries; metadata is read from the
  application, not the database.
- **CHG-SPECPREV-001-NF-002** — Each preview image file MUST be at most 200 KB.

### Security

- **CHG-SPECPREV-001-SEC-001** — Committed preview images MUST NOT show personal names, emails, user ids,
  local paths, credentials or the notification mailbox (hard rule 12; KZ-changes--revive-local-partner-request-approval-3).
- **CHG-SPECPREV-001-SEC-002** — The screen's access control (superAdminStack, `canAccessSuperAdmin()` in
  `save()`) MUST stay unchanged.

### Operations

- **CHG-SPECPREV-001-OPS-001** — An automated test MUST fail the build when the metadata names an area or
  effect outside the allowed set, when a key has only one of its two images, when an image exists for a key
  with no metadata entry, or when an i18n key the metadata implies is missing from `global.properties`.
- **CHG-SPECPREV-001-OPS-002** — `docs/specs/domain/parameters/agent-context.md` MUST document the metadata
  file, the image naming rule and the optional "describe a new specificity" step, in the same change
  (KZ-enhancement--homepage-schedule-1).

### First content batch

- **CHG-SPECPREV-001-CT-001** — The metadata MUST assign an area to every specificity key present in the
  repository's migrations at implementation time.
- **CHG-SPECPREV-001-CT-002** — Previews MUST ship for at least `innovation_section_active` and the
  further flags chosen at the tasks gate (candidates in `proposal.md` §5), each captured from a real render
  with its capture method recorded (real toggle, or DOM removal equivalent to the FTL's hidden branch).

## 4. Out-of-Scope

- Changing `parameters.description` texts, values, the catalog or the save pipeline.
- Settings and Roles tabs; CRP-admin screens; `bi_parameters`; `tip_parameters`.
- Editing `AGENTS.md` or the TRD (D2). Making metadata mandatory for new specificities (D3, deferred epic).
- Uploading images through the UI.
- Previews for flags without a visible effect.

## 5. Personas Affected

- **Super Admin** (primary) — finds, understands and toggles specificities.
- **Developer / AKILI Implementer** — optionally adds metadata and images when creating a specificity.

## 6. Acceptance Criteria

**AC-001 (FN-001, FN-002, FN-003)** — Given AICCRA's Specificities tab, when it loads, then rows appear
under area headings in the fixed order with *Other* last, each heading shows `visible / total`, all groups
are expanded, and a key absent from the metadata appears under *Other* with key, description and Yes / No.

**AC-002 (FN-005)** — Given the tab, when the user selects the *Login* filter and types `otp`, then only
rows that carry the Login chip **and** match `otp` stay visible, counts update, and headings of groups with
no visible row are hidden; when both are cleared, every row and heading is visible again.

**AC-003 (FN-005)** — Given "Only enabled" is on, when the user changes a visible row from Yes to No, then
that row is hidden at once and the counts update without reloading; and when a row changed to Yes while the
filter was off, turning the filter on shows it. *(Amended 2026-12-14 at the T04 gate, approved by Kenji
Tanaka: under the filter a No row is hidden, so the original "changes a row from No to Yes" could not be
reached by a user. Meaning unchanged: "Only enabled" follows the current value without a reload.)*

**AC-004 (FN-006)** — Given `innovation_section_active` with both images, when the user activates
Preview, then the panel shows the labelled OFF and ON images and the "Appears in" text, and activating it
again closes the panel. Given a key with no images, then no Preview control is rendered.

**AC-005 (DA-002) — the save-parity gate.** Given a throwaway database copy, when the super admin collapses
two groups, applies a filter that hides most rows, opens a preview, changes one value and saves, then the
`custom_parameters` diff against the same save on the current screen is identical: the one changed value,
the same inserted defaults, and **no** soft-deleted row.
- BUT it must NOT soft-delete any row that was hidden or collapsed at save time.
- AND IT MUST be repeated with a second Global Unit block expanded, so indexes from two blocks are submitted.

**AC-006 (FN-007)** — Given the metadata file removed or made invalid, when the screen loads, then it
renders with every row under *Other*, no chips, one logged error, and Save still works.

**AC-007 (FN-008)** — Given `crp_has_contact_point` with metadata, when the tab renders, then the row shown
as `system_has_contact_point` carries that metadata.

**AC-008 (OPS-001)** — Given each of the four defects in OPS-001 introduced one at a time, when the test
suite runs, then the metadata test fails naming the offending key; reverted, it passes.

**AC-009 (UI-003, SEC-002)** — Given the Settings and Roles tabs, when compared with `staging`, then their
markup and behaviour are unchanged, and a non-super-admin still gets NOT_AUTHORIZED.

**AC-010 (SEC-001, NF-002, UI-004)** — Given every committed preview image, when the Reviewer opens it,
then it shows no personal data, is ≤ 200 KB, and is cropped to the affected area.

## 7. Defect Classes And Their Gates

| Defect class | Gate | Automated? |
|---|---|---|
| Row lost on save (DOM removal, broken index) | AC-005 save-parity run on a throwaway DB copy, `custom_parameters` diff | No harness exists for this screen — scripted browser run at the HITL pause, evidence committed |
| Java does not compile | Clean compile (`CLAUDE.md` gate) | Yes |
| Checkstyle violation | Checkstyle 8.18 delta vs HEAD | Yes |
| FTL does not parse | FreeMarker parse-only test on `marloParameters.ftl` | Yes |
| Metadata inconsistent (area / effect / image pair / i18n key) | Metadata unit test (OPS-001) | Yes |
| i18n apostrophe or brace dropped | i18n line review | Manual gate |
| Stale CSS / JS served | `cache-bust-check.sh` | Yes |
| Filter / search / count logic wrong | Browser walkthrough of AC-002, AC-003 | No JS test harness in MARLO — human check at the HITL pause |
| Preview does not match the real render | Side-by-side check against the live screen for each image | No automated check — human / T6 visual review |
| Personal data in an image | Reviewer opens every image (KZ-changes--partner-request-approval-per-unit-2) | No — human check |
| Layout breaks (panel overflow, chips wrapping badly) | Visual check at two widths (1366 px and 1024 px) | No — human / T6 visual review |

**Accepted risk:** screenshots age as screens change; no automated check detects a stale preview
(proposal R3). Mitigated by cropping and by recording each image's capture date in the metadata docs.

## 8. Constitutional Compliance Checklist

- [x] Phase replication: not applicable — no phased data is written.
- [x] Save validation: unchanged; the screen has no Validator by design (`parameters/agent-context.md`).
- [x] Permissions: no new action; superAdminStack unchanged (SEC-002).
- [x] Specificity: no new specificity; the change describes existing ones.
- [x] Migrations: none (DA-001).
- [x] i18n: all new strings keyed in `global.properties` (UI-001).
- [x] License header: any new Java file (metadata loader, test) carries the GPL header.
- [x] Code style: Checkstyle delta gate.
- [x] REST: not applicable.
- [x] Audit: not applicable — no new auditable entity.
- [x] Dependency floors preserved — Jackson already present (`marlo-web/pom.xml:102`).
- [x] Branching: `feature/specificity-previews` from `staging`, merge target `staging`.

## 9. Open Questions

- **Q1** — Final list of first-batch previews beyond `innovation_section_active` (CT-002). Decide at the tasks gate.
- **Q2** — Who signs off the area assignment of all keys (CT-001)? Proposed: Kenji at the tasks gate.

## 10. Decision Log

- 2026-12-14 — **D1** Metadata lives in `marlo-web/src/main/resources/specificities/specificity-metadata.json`,
  holding codes only (area, effects); all visible text in `global.properties`; `CrpParametersAction`
  exposes it to the FTL; a unit test validates it — Rationale: no migration, works on every fork and clean
  DB, testable; rejected an FTL map (untestable) and `.properties` (mixes config with i18n, apostrophe trap).
- 2026-12-14 — **D2** This spec documents the optional metadata step only in
  `parameters/agent-context.md`; it does not edit `AGENTS.md` or the TRD — Rationale: those are constitutional.
- 2026-12-14 — **D3** Enforcement that metadata stays current is deferred to a separate small epic:
  (A) a step in AGENTS.md's Specificity Implementation Guide, or (B) a test scanning migrations that fails
  when a new specificity has no metadata, which changes TRD MO-1. Leaning: B. Recorded as a pending item
  for `staging` — Rationale: changes a project rule, needs lead review.

## 11. Requirement ID Index

| ID | Short name | AC |
|---|---|---|
| FN-001 | Area groups | AC-001 |
| FN-002 | Group counts, collapse | AC-001, AC-002 |
| FN-003 | *Other* fallback | AC-001 |
| FN-004 | Effect chips | AC-002 |
| FN-005 | Filters combine with search | AC-002, AC-003 |
| FN-006 | Preview panel | AC-004 |
| FN-007 | Missing metadata degrades | AC-006 |
| FN-008 | Stored-key lookup | AC-007 |
| DA-001 | No schema change | §8 |
| DA-002 | Rows never leave the form | AC-005 |
| UI-001 | i18n | i18n gate |
| UI-002 | Accessibility | AC-004 walkthrough |
| UI-003 | Other tabs unchanged | AC-009 |
| UI-004 | Image crop / width | AC-010 |
| NF-001 | No extra DB queries | design review |
| NF-002 | Image size | AC-010 |
| SEC-001 | No personal data in images | AC-010 |
| SEC-002 | Access control unchanged | AC-009 |
| OPS-001 | Metadata test | AC-008 |
| OPS-002 | agent-context amended | review |
| CT-001 | Every key has an area | metadata test + review |
| CT-002 | First preview batch | AC-004, AC-010 |
