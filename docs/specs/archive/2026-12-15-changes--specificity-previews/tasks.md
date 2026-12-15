# Specificity Previews on the Parameters Screen — Tasks

**Spec ID:** CHG-SPECPREV-001
**Status:** Approved (Kenji Tanaka, 2026-12-14)
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-14
**Implements design:** docs/specs/changes/specificity-previews/design.md
**Branching:** `feature/specificity-previews` (from `origin/staging`, `--no-track`; pushed 2026-12-14)
**Target merge:** staging

> **Answer first.** Seven tasks:
> 1. Loader and metadata test (T01).
> 2. Action getters (T02).
> 3. FTL grouping (T03).
> 4. JS filters (T04).
> 5. CSS (T05).
> 6. Content: areas for every key and the first preview images (T06).
> 7. Save-parity QA and documentation (T07).
>
> T01→T02→T03 is the backbone. T04 and T05 run after T03, and T06 runs after T01. No task is
> `skip-eligible`.

## 1. Execution Context

| Item | Value |
|---|---|
| Worktree | `../MARLO-specificity-previews` — the main checkout is shared with another session, so never switch branches there |
| Java | 17 (`marlo-parent/pom.xml`) |
| Local run | A second instance per the worktree recipe (separate cargo ports, throwaway DB copy). Never `scripts/run-marlo-java17.sh` while another agent's instance or build is running (`CLAUDE.md` → *Concurrency*) |
| Throwaway DB | A fresh copy of an AICCRA schema for T06 captures and T07 parity runs; never `zz_ptu_prod` (another session's) |
| Mail | Before running, confirm `email.host` / `email.port` in the instance's properties point at a dead end, so a provoked error sends no mail |
| Gates | Clean compile; Checkstyle 8.18 delta vs HEAD; unit tests with `-am`; FreeMarker parse; i18n line review; `cache-bust-check.sh` (`marlo-verify`) |

## 2. Pre-flight Checklist

- [x] `requirements.md` and `design.md` approved (2026-12-14).
- [x] Worktree on `feature/specificity-previews`, rebased on current `origin/staging`.
- [x] **Baseline for AC-005, before T03** (kaizen: a before-state baseline precedes the first task that changes it). The Leader, on the throwaway DB copy and the **unchanged** screen:
  - expand one Global Unit;
  - change one Specificities value and save;
  - dump the `custom_parameters` diff (inserted, updated and soft-deleted rows) to `docs/specs/changes/specificity-previews/probes/baseline-save.md`.

  Repeat with a second block expanded. This blocks T07.

## 3. Task List

### CHG-SPECPREV-001-T01 — Metadata loader, value class and consistency test

- **Status:** [x] done (2026-12-14, PASS — see execution.md) · **Size:** M · **Depends on:** —
- **Requirements:** FN-003 (unknown area → *Other*), FN-007, FN-008 (lookup by stored key), OPS-001 (all four defects), UI-001 (area / effect labels)
- **Design:** §2, §3, §11, DD-1, DD-2; P-7, P-8
- **Scope:**
  - `src/main/resources/specificities/specificity-metadata.json` (new): the `areas` and `effects` lists, plus one
    entry, `innovation_section_active` (area `innovations`, effects `screen`). The rest of the content is T06.
  - `utils/specificity/SpecificityMetadataLoader.java`, `SpecificityMetadata.java` (new, GPL header):
    - parse with Jackson;
    - missing or invalid resource → empty metadata plus one `ERROR`;
    - an unknown area resolves to `other`;
    - unknown effects are dropped with one `WARN` listing the keys;
    - lookup by exact stored key;
    - the preview-pair rule, as a method that takes an existence predicate (consumed by T02).
  - `global.properties`: `marloParameters.area.*` (including `other`) and `marloParameters.effect.*`.
  - `src/test/.../utils/specificity/SpecificityMetadataTest.java` (new, GPL header). It reads the real
    JSON, the real `global.properties` and the real `src/main/webapp/global/images/specificities/` by
    relative path (P-8). Cases:
    - (a) the real files pass;
    - (b) an unknown area fails, naming the key;
    - (c) an unknown effect fails;
    - (d) a lone `-on.png` fails;
    - (e) an image for a key with no entry fails;
    - (f) a missing `marloParameters.area.<code>` fails;
    - (g) a missing resource gives empty metadata without throwing;
    - (h) malformed JSON gives empty metadata without throwing;
    - (i) at runtime an unknown area resolves to *Other*;
    - (j) the lookup is by stored key — `system_has_contact_point` finds nothing, `crp_has_contact_point` finds its entry.

    Cases (b)–(f) run the same checker on **in-test fixtures** (a temp dir with JSON, properties and
    images), so the real files stay clean.
  - Backend route: `stack other; implement lead existing design support none — project conventions; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:** cases (a)–(j) above.
- **Falsifier:**
  - Make the checker skip the pair rule → case (d) goes red (the lone image is no longer reported).
  - Make the lookup apply the `crp_` → `system_` relabel → case (j) goes red.
  - Make the loader rethrow → cases (g) and (h) go red.
- **Red run:** `predicted — greenfield artifact (observed in T01)`. Done requires each falsifier's red quoted verbatim in `execution.md`.
- **Disqualifier:** if cases (b)–(f) pass when pointed at the real files instead of their fixtures, they do not exercise the defect and are not evidence. Each fixture must differ from a valid one in exactly the defect it names.
- **Consumers:** none — `grep -rln "marloParameters\|CrpParametersAction\|parameter-search\|parametersTable" marlo-web/src/test` → no hits (run 2026-12-14).
- **Review:** `full` — new Java plus the build gate every later content change relies on.
- **Skills:** `marlo-verify`, `tdd`, `error-handling-patterns`
- **Done when:**
  - clean compile;
  - Checkstyle delta 0;
  - `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMetadataTest` green;
  - the three falsifier reds quoted;
  - the new properties lines reviewed for `'` and `{`.

### CHG-SPECPREV-001-T02 — Action getters

- **Status:** [x] done (2026-12-14, PASS on attempt 2 — see execution.md) · **Size:** S · **Depends on:** T01
- **Requirements:** FN-006 (control only with both images), NF-001, SEC-002
- **Design:** §4, §12, DD-2, DD-3; P-9
- **Scope:** `CrpParametersAction`:
  - `getSpecificityMetadata()`: lazy, memoised per action instance, via the T01 loader;
  - `getSpecificityPreviewKeys()`: the keys with metadata whose `-off` **and** `-on` resources exist, using
    `ServletContext.getResource` through T01's predicate method.

  No setter. `prepare()`, `save()` and the interceptor stack stay untouched.
  - Backend route: `stack other; implement lead existing design support none — project conventions`
- **Tests:** in `SpecificityMetadataTest`:
  - (k) the pair predicate with both present / one present / none present → included / excluded / excluded;
  - (l) a key without metadata is excluded even when both images exist.
- **Falsifier:** change the predicate from AND to OR → case (k) "one present" goes red.
- **Red run:** `predicted — greenfield artifact (observed in T02)`; the quoted red goes in `execution.md`.
- **Disqualifier:** a green run with `prepare()` or `save()` diffs in the task's change → the task left its scope. Reject it, whatever the tests say.
- **Consumers:** none (same grep as T01).
- **Review:** `checklist` — two getters; the Reviewer confirms there is no setter and no diff in `prepare()`, `save()` or `struts-superadmin.xml`.
- **Skills:** `marlo-verify`
- **Done when:** clean compile, Checkstyle delta 0, test (k)–(l) green with the falsifier red quoted.

### CHG-SPECPREV-001-T03 — FTL: grouped Specificities tab, chips, preview markup

- **Status:** [x] done (2026-12-14, PASS — see execution.md) · **Size:** M · **Depends on:** T02
- **Requirements:** FN-001, FN-002 (count markup, initially expanded), FN-003, FN-004, FN-006 (markup), FN-008, DA-002 (index preserved), UI-001, UI-002 (`aria-*`, alt text, chip text), UI-003, UI-004 (`max-width` hook)
- **Design:** §5.1, §5.2, §5.4, DD-4, DD-5; P-1, P-9, P-10
- **Scope:** `marloParameters.ftl`:
  - Settings and Roles branch byte-identical;
  - Specificities (`type.id == 2`) branch: the filter bar, then one section and one `table.parametersTable`
    per non-empty area group in `areas` order with *Other* last; group heading `<button>` with
    `aria-expanded` and count; rows via `parameterMacro` with **`index=crpParameter_index` unchanged**;
  - in `parameterMacro`, only when the category is Specificities: the chips, the Preview button
    (`aria-expanded`, `aria-controls`) when the key is in `specificityPreviewKeys`, and the hidden panel in
    the same `<td>` with two `<img loading="lazy">` with i18n captions and alt text, plus "Appears in"
    when the key exists;
  - `global.properties`: the filter, preview, count and alt keys (§5.4);
  - bump the FTL's own `?YYYYMMDD` params when T04 / T05 land (rule in `marlo-verify`);
  - new `MarloParametersTemplateParseTest` (GPL header, precedent `PartnerRequestReviewTemplatesParseTest`).
  - Design route: `load impeccable-bridge → design-routing.md; playbook layout, harden; ENV-2; mode Operate; polish light; motion none; platform mwg, pin default`
- **Tests:**
  - parse test on `marloParameters.ftl`;
  - render check on the local instance: view-source of one Global Unit block, extract every `name="crps[` attribute, and compare the sorted list with the same extraction on the baseline screen. The two lists must be **identical**.
- **Falsifier:**
  - Change `index=crpParameter_index` to `index=row_index` inside a group → the sorted name lists differ.
  - Delete a `[/#if]` → the parse test goes red.
- **Red run:** the name-list falsifier is `predicted — greenfield artifact (observed in T03)`. The parse-test red is also observed in T03. Both are quoted in `execution.md`.
- **Disqualifier:** a name-list comparison taken from one Global Unit only, or from a block that was never expanded, is not evidence. Take it from the full page source, where every block is present.
- **Consumers:**
  - `crp/css/projects/projectInnovations.css:496-516` and `crp/css/impactPathway/outcomes.css:24-51` style `.crpParameters .blockTitle` / `.blockContent`; those classes must keep their markup (P-4);
  - no test file pins the view.
- **Review:** `full` — the form-binding risk lives here.
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - parse test green;
  - name lists identical, with both lists' line counts quoted;
  - the Settings / Roles branch diff is empty;
  - i18n lines reviewed;
  - evidence sentence from `design-routing.md` recorded.

### CHG-SPECPREV-001-T04 — JS: combined filter, counts, toggles

- **Status:** [x] done (2026-12-14, PASS — see execution.md) · **Size:** M · **Depends on:** T03
- **Requirements:** FN-002 (counts, collapse), FN-005 (all clauses: AND with search, counts follow, empty headings hidden while active), FN-006 (toggle), DA-002 (hide only), UI-002 (keyboard, `aria-expanded` flips), UI-003 (Settings / Roles search unchanged)
- **Design:** §5.3, DD-4, DD-6; P-2, P-3
- **Scope:**
  - `marloParameters.js`: generalise `filterParametersBySearch` so its `data-target` may be a pane or a table;
  - add the effect toggles and "Only enabled" (re-evaluated on radio change);
  - per-group counts, plus hiding empty groups while any filter or search is active;
  - group and preview toggles;
  - no `.remove()`, `.detach()`, `.empty()`, `.html()` or `.clone()` on rows;
  - bump `?YYYYMMDD` in the FTL.
  - Design route: as T03.
- **Tests:** a browser walkthrough on the local instance, recorded in `execution.md` with screenshots:
  - AC-002: *Login* + `otp`, then clear;
  - AC-003: Only enabled, then flip a visible row to No (hidden at once); flip a row to Yes with the filter off, then turn it on (shown) — as amended 2026-12-14;
  - AC-004: preview open / close, and a key with no images has no control;
  - keyboard-only pass over a group toggle and a preview toggle;
  - Settings-tab search compared with `staging`.
- **Falsifier:**
  - Combine the filters with OR → AC-002 shows rows without the Login chip.
  - Replace `.hide()` with `.remove()` → after filtering, the `crps[` count in `document.forms` drops. Check it with a console count before and after filtering.
- **Red run:** `predicted — greenfield artifact (observed in T04)`; both reds quoted in `execution.md`.
- **Disqualifier:** a walkthrough run before JS initialises (Save or filters clicked during page load) is not evidence. Wait for the DataTables header arrows first.
- **Consumers:** none outside `marloParameters.ftl` (P-4).
- **Review:** `full` — DA-002 can fail silently here.
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - walkthrough rows all pass;
  - the `crps[` input count is identical before and after every filter combination (numbers quoted);
  - `cache-bust-check.sh` ok line quoted;
  - `grep -nE "\.(remove|detach|empty|clone)\(" marlo-web/src/main/webapp/global/js/superadmin/marloParameters.js` shows no new hit on rows (diff vs HEAD quoted).

### CHG-SPECPREV-001-T05 — CSS: scoped styles

- **Status:** [x] done (2026-12-15, PASS on attempt 2 — see execution.md) · **Size:** S · **Depends on:** T03
- **Requirements:** UI-002 (chips readable without colour), UI-004 (≤ 480 px images)
- **Design:** §2, §5.2; P-5
- **Scope:**
  - `superadmin.css`: rules only under `.crpParameters .spec-*` (filter bar, group heading, chips, preview panel, image `max-width: 480px`);
  - bump `?YYYYMMDD` in the FTL.
  - Design route: as T03.
- **Tests:**
  - visual check at 1366 px and 1024 px widths (no overflow of the panel or table, chips wrap cleanly), as screenshots in `execution.md`;
  - one other super-admin screen that loads `superadmin.css` (e.g. Global Units) compared before and after.
- **Falsifier:** drop the `.crpParameters` scope from one rule → the other super-admin screen changes in the comparison.
- **Red run:** `predicted — greenfield artifact (observed in T05)`.
- **Disqualifier:** screenshots at a single width, or taken with the browser zoomed, are not evidence. State the effective CSS px.
- **Consumers:** the 17 views loading `superadmin.css` (P-5).
- **Review:** `checklist` — the Reviewer confirms every new selector starts with `.crpParameters` and opens the screenshots.
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:** both widths are clean, the other screen is unchanged, and the `cache-bust-check.sh` ok line is quoted.

### CHG-SPECPREV-001-T06 — Content: areas for every key, first preview batch

- **Status:** [x] done (2026-12-15, PASS on attempt 2 — see execution.md) · **Size:** M · **Depends on:** T01 (T03 for captures)
- **Requirements:** CT-001, CT-002, SEC-001, NF-002, UI-004 (cropping), FN-006 ("Appears in" texts)
- **Design:** §3, §13, §14 (`tip_*` overlap); P-11
- **Scope:**
  1. **First step: settle P-11.**
     - Enumerate the `category` 2 keys from the migrations
       (`grep -rhoE "'[a-zA-Z_0-9]+', *'[^']*', *'1', *'(true|false)', *'2'" marlo-web/src/main/resources/database/migrations`,
       refined as needed) and from two local schema copies.
     - Record the commands and counts. Keys only in a database copy are listed separately.
  2. Assign an area and effects to every repository key in the JSON.
     - Kenji signs off the assignment at a HITL pause.
     - Omit `tip_*` if `changes/remove-tip-module` has merged.
  3. Write `marloParameters.appearsIn.<key>` for each preview key.
  4. Capture the first batch on the throwaway DB:
     - `innovation_section_active` (reuse the proposal's pair if it still matches), plus the flags chosen at the tasks gate;
     - real toggle preferred; DOM removal allowed only when it equals the FTL's hidden branch, with the method recorded;
     - crop to the affected area.
  5. Check each image: ≤ 200 KB, no personal data, scrubbed per hard rule 12.
- **Tests:** `SpecificityMetadataTest` case (a) green on the full content.
- **Falsifier:** add a deliberately wrong area code to one entry → case (a) goes red. Revert it.
- **Red run:** `predicted — greenfield artifact (observed in T06)`.
- **Disqualifier:**
  - A preview captured from a role or phase in which the flag's element would not render anyway (e.g. Planning for a Reporting-only menu item) is not evidence of the flag's effect. Record the role and phase.
  - An image the Reviewer has not opened is unexamined.
- **Consumers:** none.
- **Review:** `checklist` — the Reviewer opens **every** image (KZ-changes--partner-request-approval-per-unit-2) and checks size, crop and visible data.
- **Skills:** `marlo-verify`
- **Done when:**
  - P-11 settled with its commands quoted;
  - the assignment is signed off;
  - every image is listed in `agent-context.md` with capture date, Global Unit, phase, role and method;
  - case (a) green.

### CHG-SPECPREV-001-T07 — Save parity, degraded mode, docs

- **Status:** [x] done (2026-12-15, PASS — see execution.md) · **Size:** M · **Depends on:** T04, T05, T06, Pre-flight baseline
- **Requirements:** DA-002 (AC-005, including both BUT / AND IT MUST clauses), FN-007 (AC-006), FN-008 (AC-007), UI-003 + SEC-002 (AC-009), AC-010, OPS-002, P-6
- **Design:** §6, §11, §14, DD-6, DD-7; P-2, P-6
- **Scope:**
  1. **AC-005**, on the throwaway DB:
     - collapse two groups, filter so most rows are hidden, open a preview, change one value, save;
     - diff `custom_parameters` against the Pre-flight baseline: identical, with no soft-deleted row;
     - repeat with a second Global Unit block expanded.
  2. **AC-006:** remove and then corrupt the JSON on the local instance. The screen renders, everything is under *Other*, one `ERROR` is logged per load (quote the emitting log call from the loader source), and Save still works.
  3. **AC-007** (`crp_has_contact_point` chips shown on the `system_…` row) and **AC-009** (Settings and Roles unchanged; a non-super-admin gets NOT_AUTHORIZED).
  4. `docs/specs/domain/parameters/agent-context.md`: the metadata file, the image naming rule, the optional "describe a new specificity" step, and the preview catalog (OPS-002).
  5. The D3 pending item (enforcement epic, option B leaning), recorded for `/akili-archive` to write into the kaizen entry.
  6. **P-6:** after the branch reaches dev, check that one image URL under `baseUrlCdn` returns 200. Mark it "handed off (Kenji, <date>)" if dev is not yet deployed when the task closes.
- **Tests:** AC-005 / 006 / 007 / 009 evidence in `probes/`, scrubbed per hard rule 12.
- **Falsifier:** apply T04's `.remove()` mutation and repeat the AC-005 run → the diff shows soft-deleted rows. Revert it.
- **Red run:** `predicted — greenfield artifact (observed in T07)`. Quote the soft-delete count.
- **Disqualifier:**
  - A parity run on a database other than the baseline's copy is not evidence.
  - A run where the changed value differs from the baseline's change is not evidence.
  - A diff that ignores `is_active` flips is not evidence.
- **Consumers:** the `crp_refresh` / session plumbing is untouched, so nothing reads the result beyond the table itself.
- **Review:** `full` — the single gate for the change's highest-impact defect class.
- **Skills:** `marlo-verify`, `systematic-debugging` (if parity fails)
- **Done when:**
  - AC-005 / 006 / 007 / 009 / 010 evidence committed and scrubbed;
  - `agent-context.md` amended;
  - the D3 item recorded;
  - P-6 settled or handed off with an owner.

## 4. Dependency Graph

```
Pre-flight baseline ───────────────────────────────┐
T01 loader + test ─┬─ T02 getters ─ T03 FTL ─┬─ T04 JS ──┐
                   │                         └─ T05 CSS ─┼─ T07 parity + docs
                   └─ T06 content (captures after T03) ──┘
```

T04 and T05 can run in parallel after T03; T06 runs in parallel with T02–T05.

## 5. Coverage (scenario and clause level)

| Clause | Owner |
|---|---|
| FN-001 groups, fixed order, *Other* last; FN-002 counts, collapse, start expanded | T03 (markup), T04 (behaviour) |
| FN-003 no metadata / unknown area → *Other* | T01 case (i), T03 |
| FN-004 chips | T03 |
| FN-005 AND with search · counts follow · empty headings hidden while active · Only enabled | T04 (AC-002, AC-003) |
| FN-006 control only with both images · panel content · toggle | T01 (pair rule), T02 (k, l), T03, T04 (AC-004) |
| FN-007 missing / invalid → render, *Other*, logged | T01 (g, h), T07 (AC-006) |
| FN-008 stored key | T01 (j), T07 (AC-007) |
| DA-001 no migration | Reviewer diff check, every task |
| DA-002 rows stay; same writes; **BUT** no soft-delete of hidden rows; **AND IT MUST** repeat with two blocks | T03 (name lists), T04 (input counts), T07 (AC-005, both clauses) |
| UI-001 i18n | T01, T03 |
| UI-002 keyboard, `aria-expanded`, alt, chip text | T03 (markup), T04 (keyboard pass), T05 (chip legibility) |
| UI-003 Settings / Roles unchanged | T03 (empty branch diff), T04 (search), T07 (AC-009) |
| UI-004 crop, ≤ 480 px | T05, T06 |
| NF-001 no DB queries | T02 (Reviewer: no manager call added) |
| NF-002 ≤ 200 KB | T06, T07 (AC-010) |
| SEC-001 no personal data | T06, T07 (AC-010) |
| SEC-002 access control unchanged | T02, T07 (AC-009) |
| OPS-001 four defects fail the build | T01 (b)–(f) |
| OPS-002 agent-context | T07 |
| CT-001 every repository key has an area | T06 |
| CT-002 first batch with capture method | T06 |

## 6. Testing Plan

- **Unit:** `SpecificityMetadataTest` (a)–(l); `MarloParametersTemplateParseTest`.
- **Integration / manual:**
  - name-list parity (T03);
  - JS walkthrough (T04);
  - width checks (T05);
  - save parity on a throwaway DB (T07).
- **Regression:** Settings / Roles tabs; one other super-admin screen loading `superadmin.css`.
- **Accessibility:** keyboard-only pass (T04).

## 7. Operational Steps

None at deploy: no migration, no configuration. After the branch reaches dev, run the P-6 image URL check (T07).

## 8. Rollback Plan

Revert the merge. There is no data to undo, and the screen returns to the flat list.

## 9. Definition of Done

- [ ] T01–T07 done with their evidence in `execution.md`.
- [ ] All gates green: compile, Checkstyle delta, unit tests with `-am`, parse, i18n, cache-bust.
- [ ] AC-001–AC-010 evidenced.
- [ ] `agent-context.md` amended; D3 pending item recorded.
- [ ] Status rows flipped when merged into staging.
