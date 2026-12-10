# Admin → Management, the Liaison Institution model, and user creation — Agent Context

Read this before touching the CRP admin **Management** screen (`/admin/{crp}/management`), **Regional Mapping**,
**PPA Partners**, **Users** (`/admin/{crp}/crpUsers`), or anything that reads `liaison_institutions` /
`liaison_users` / the `crp_cu` parameter. It is a compact, as-built operational guide; inspect the target source
files after reading it.

**Covers:** the liaison institution model (PMU, components, regions, partners), the `crp_cu` parameter, the
**Management**, **Regional Mapping** and **PPA Partners** screens as far as they touch it, **every path that
creates a `users` row** — see § *User creation* — and the **partner / country-office request flow and its
review screen** (`marloInstitutions`, one admin screen per unit; a superadmin uses it too) — see § *Partner requests*.

**Does not cover** — no agent context exists yet for these admin actions, so inspect the source directly:
`activityManager`, `siteIntegration`, `crpPhases`, `projectPhases`, `allianceLeversManagement`, `locations`,
`targetUnits`, `crpDeliverables`, `feedbackManagement`, `homepageBannerManagement`,
`timelineManagement`, `feedbackRolesPermissionsManagement`, `portfolioManagement`.
Add a section to this file when you document one of them.

**Incident record:** `docs/specs/archive/2026-12-10-bugfix--pmu-liaison-institution-missing/` (archived) (BUG-ADMIN-PMULIAISON-001) — the failure
that produced this document, its requirements, design and verification.

**Pairs with `docs/specs/domain/parameters/agent-context.md`.** That file explains how `parameters` /
`custom_parameters` reach `hasSpecificities()`. This one explains what the admin Management screen does with one
particular parameter (`crp_cu`) and the record it points to. Do not duplicate the parameters guide here.

## The One Table With Three Meanings

`liaison_institutions` looks like a list of institutions. It is not. It is the join point between "a part of a Global
Unit" and the POWB / Annual Report / project modules, and a row plays **one of three roles**, distinguished only by
which foreign keys are NULL:

| Role | `crp_program` | `institution_id` | Example in AICCRA |
|---|---|---|---|
| **The PMU of the unit** | `NULL` | `NULL` | id 336 |
| **A component / flagship / region** | the program id | `NULL` | `KS`, `WA`, `AW`, `PDO` |
| **A partner** | `NULL` | the institution id | `CGIAR ILRI`, `AICCRA Regional Partner - CORAF` |

Both NULLs together is what marks the PMU record. Three code paths depend on that literally:

- `CanEditPowbSynthesisInterceptor` — `if (liaisonInstitution.getInstitution() != null) { throw new
  NullPointerException(); }`, under the comment *"If the LiaisonInstitution is not a PMU or Flagship."*
- the same interceptor's liaison-user lookup — `&& lu.getLiaisonInstitution().getInstitution() == null`
- `ProjectDescriptionAction` — `.filter(c -> c.isActive() && c.getInstitution() == null)` (non-PPA branch)

**Never set `institution` on a PMU record**, even though the Global Unit itself has one
(`global_units.institution_id`). Those answer different questions: the Global Unit's institution is *which
organization this unit is*; the liaison record is *which part of the unit a person acts for*.

`liaison_users` then binds a person to one of those records: `user_id` + `institution_id` (FK to
**`liaison_institutions`**, not to `institutions`) + `global_unit_id`. All three columns are `NOT NULL`.

## Where Liaison Institutions Are Created

Never by hand. Always as a side effect of creating the thing they represent:

| Role | Created in | Name / acronym come from |
|---|---|---|
| PMU | `GlobalUnitCreationManagerImpl.createLiaisonInstitution()` (at Global Unit creation) | the create form, defaulting to `"PMU"` |
| PMU (repair) | `CrpAdminManagmentAction.resolvePmuLiaisonInstitution()` (on save, when missing) | hardcoded `"PMU"` |
| Component | `CrpAdminManagmentAction` (`saveProgramsData`, new flagship branch) | the `CrpProgram` |
| Region | `CrpProgamRegionsAction` (new regional program branch) | the `CrpProgram` |
| Partner | `CrpPpaPartnersAction` (three branches, on first contact point) | the `Institution` |

Program and region rows are **mirrors**: Management and Regional Mapping overwrite their `name` / `acronym` from the
`CrpProgram` on every save, iterating `crpProgram.getLiaisonInstitutions()` — a Hibernate set keyed on the
`crp_program` column. A pre-existing comment in `CrpAdminManagmentAction` says out loud that this duplication is not
understood; treat it as legacy, not as a designed abstraction.

**A PMU row has `crp_program = NULL`, so it is in no program's collection and no resync loop ever touches it.**
Whatever name it is given is permanent until someone changes it by hand.

## Where They Are Visualized

- **Project / cluster description** (`projectDescription.ftl`) — the selects labelled `project.liaisonInstitution`
  and `project.researchProgram`. AICCRA translates them as *Management Liaison* and *Lead Program*
  (`custom/aicrra.properties`, `custom/aiccra3.properties`). With `crp_ppa_enable_project_description = true` the list
  is **every active liaison institution of the unit**, PMU row included; without it, only rows with
  `institution == null`. Rendered through `LiaisonInstitution.getComposedName()` → `acronym - name`, or just `name`
  when the acronym is blank.
- **POWB / Annual Report / Synthesis** — the horizontal tab strip *is* the liaison institution list
  (`submenu-powb.ftl`: `[#list liaisonInstitutions as institution]`), and most sections are organised by it.
  **Currently unreachable:** `main-menu.ftl` disables both Synthesis entries with a hardcoded `false &&`
  (as it also does for `additionalReporting`). Direct URLs still resolve.
- **Impact Pathway** submenu.

**No admin screen lists them.** Management shows *components*, PPA Partners shows *partners*; the liaison record stays
behind. That is why a missing one surfaces only as a foreign-key violation while saving something else, and why a
badly named one surfaces only as a blank option in a dropdown.

## `crp_cu` — The Parameter, And Its Rival

`crp_cu` holds the `liaison_institutions.id` of the unit's PMU record.

```
custom_parameters (per Global Unit, editable in Superadmin -> Parameters)
   -> copied verbatim into the session by LoginAction and ValidSessionCrpInterceptor (no validation)
   -> read from the session ONLY by CrpAdminManagmentAction.prepare(), as the field cuId
```

`BaseAction` has the only other reader, and it is commented out. Inside the action `cuId` is used for exactly two
things: resolving the PMU record when a user is **added** to the team, and finding that person's liaison rows against
that record when they are **removed**.

**Everything else that needs the PMU record ignores `crp_cu` and looks it up by the literal acronym `"PMU"`:**
`ExternalPartnershipsAction`, `IndicatorsAction`, `ExternalPartnersSummaryAction`, and — through
`APConstants.CLARISA_ACRONYM_PMU` — `FinancialSummaryItem` and `ProgressTowardsItem` in the REST v2 API, which
returns *"A Liaison Institution with the acronym PMU could not be found for &lt;unit&gt;"*.

So there are **two independent ways to find the same row, and nothing keeps them in agreement.** Consequences:

- The acronym of a PMU record **must** be exactly `"PMU"`. It is a contract, not cosmetics.
- A `crp_cu` pointing at a row whose acronym is not `"PMU"` splits the two mechanisms: Management writes liaison rows
  against one record while the AR and the REST API look at another. AICCRA is in that state (row 336 has
  `acronym = NULL`).

### How `crp_cu` is meant to be set

Never typed, and never copied from another database — it is a derived id. The order is forced by the foreign keys:

```
1. the Global Unit          (the row needs global_unit_id)
2. the PMU liaison row      (the parameter needs its id)
3. crp_cu = that id
```

`createGlobalUnit()` does exactly this, steps 4 and 5, inside one `@Transactional` method. Any script that seeds a
Global Unit must do the same. Copying `custom_parameters` from another schema without the `liaison_institutions` rows
is what produced the incident recorded in `requirements.md`.

## Resolution Chain On Save (as built)

`CrpAdminManagmentAction.resolvePmuLiaisonInstitution()`, called before any role is persisted:

1. `getLiaisonInstitutionById(cuId)` — returned as is, **whatever it is** (see Known Gaps)
2. `findByAcronymAndCrp("PMU", loggedCrp.getId())`
3. first active liaison institution of the unit with `crpProgram == null`
4. create one (`crp = loggedCrp`, name and acronym `"PMU"`)

Steps 2–4 then repair `crp_cu` (the `CustomParameter`, the `cuId` field and the session key) and log a WARN. If
nothing resolves, the save adds `programManagement.pmuLiaisonInstitution.missing` to `invalidFields` and inserts
nothing.

Order matters: the institution is resolved **before** `saveUserRole` and the notification e-mail, because those two
commit independently and used to leave a person with a role and no liaison row.

## Landmines

- **`findAll()` returns `null` on an empty table** in 433 of 446 DAOs, and `marlo-web` dereferences `findAll()`
  without a guard in ~446 places. Harmless in mature databases, fatal in a freshly created Global Unit.
  `LiaisonUserMySQLDAO` and `CrpProgramLeaderMySQLDAO` were fixed to return the empty list; the rest were not.
  Check the DAO before streaming a `findAll()` in this area.
- **`validate()` does not abort the save.** It only calls `setInvalidFields(...)`; Struts still runs `save()`. A unit
  with no flagship programs always shows a `list-flagshipsPrograms` error and never `saving.saved`, even when the PMU
  user was persisted correctly.
- **Manager writes need `@Transactional`** or the pool rolls them back silently. `saveLiaisonUser` and
  `saveLiaisonInstitution` were missing it and now have it.
- **`liaison_users` deletion in this screen filters by person + institution only**, never by Global Unit
  (`CrpAdminManagmentAction`, the two `liaisonUserManager.findAll()` blocks). When two units share one PMU record,
  removing someone from one unit deletes the other unit's liaison row.
- **`liaisonName` / `liaisonAcronym` are dead inputs.** `GlobalUnitCreateAction` reads and forwards them, but no FTL
  or JS submits them, so every new unit gets a PMU record literally named `"PMU"`.

## User Creation

**Two screens create a `users` row, and they produce different accounts.** Everything else that looks like
creation is not: `CrpAdminManagmentAction:270` and `BaseAction:701` activate an existing account,
`APCustomRealm:336` writes the LDAP username onto one, and `PartnerRequestAction` / `CrpPpaPartnersAction`
build transient `User` objects that are only e-mail recipients.

| | **Admin → Users** | **The global "create user" dialog** |
|---|---|---|
| Route | `{crp}/crpUsers.do` → `CrpUsersAction.save()` | `createUser.do` → `json.global.ManageUsersAction.create()` |
| View / JS | `admin/crpUsers.ftl` · `crp/js/admin/crpUsers.js` | `global/macros/usersPopup.ftl` · `global/js/usersManagement.js` |
| Account state | **active** | **inactive** (`addUser()` saves, then sets `active = false` and saves again) |
| Role + `crp_users` | Guest role + membership | neither |
| Password | generated and e-mailed here, or never | never — activation generates it later |
| Welcome e-mail | yes | none |

The dialog's `create-user` block is **unconditional** in the macro, so every view that imports `usersPopup.ftl`
can create users: `projects/projectPartners`, `admin/management`, `regionalMapping`, `siteIntegration`,
`activityManager`, `ppaPartners`, `impactPathway/clusterActivities`, and the two superadmin views — plus six
legacy `center/` views. **Unmapped in every `struts-*.xml`, therefore dead:**
`center/json/global/ManageUsersAction` and `json/global/SearchUserAction` (mapped once in 2017 with
`method="create"` on a class that only has `execute()`, so it never ran).

### The three branches, duplicated in both actions

`CrpUsersAction:747-803` (was `:676-726` before 2026-12-10) and `ManageUsersAction:200-252` carry the same cascade, line for line. Change one and
you must change the other.

| | Condition | Names | `username` | `is_cgiar_user` | Password |
|---|---|---|---|---|---|
| 1 | `person.isFound()` | from the directory | from the directory | `1` | none — the e-mail points at corporate credentials |
| 2 | `isCognitoCgiarAddress(...)` | **required from the admin**, provisional | **never written** | `1` | none |
| 3 | otherwise | required from the admin | never written | `0` | `RandomStringUtils.randomNumeric(6)` |

**The directory is consulted before the specificity is read.** `isCognitoCgiarAddress` sits in the `else if`, so
`cognito_auth_active` is evaluated only after the directory has already failed to answer. Branch 2's names are
replaced by `CognitoCallbackAction:672-677` on first sign-in — from the **ID token**, not the directory, which is
why `username` stays null forever: nothing writes it after branch 2.

**Cognito never creates the account.** `CognitoIdentityMapper` gate 1 rejects an assertion with no matching row
and FN-002 forbids auto-provisioning, so a corporate user must be created here *first*.

### A directory outage is indistinguishable from an absent person

`LdapDirectoryService.findByEmail` catches **every** exception and returns `notFound(email, ERROR)`. It also
picks the connection from `!config.isProduction()`, so a non-production checkout targets the **internal**
controllers — `ciatroot4` / `ciatroot5.CGIARAD.ORG:3268`, which do not resolve outside the CIAT network.
**In any local environment branch 1 is unreachable and every corporate address falls to branch 2 or 3.** Plan
tests accordingly; the "directory found them" path cannot be exercised locally.

`findByEmail` is also called **twice per save** — `GuestUsersValidator:44` and `CrpUsersAction:676` — on separate
connections with no cache or pool. They can disagree on the same submission. **Fixed** *(2026-12-10)* by
`fc2d49791d` and `aa156cb66e`: `GuestUsersValidator.validate()` (`:61`) returns the `DirectoryPerson` it resolved,
and `CrpUsersAction.save()` reuses it through `resolveDirectoryPerson()` when it is for the address asked about, so
one save asks the directory once.

### How the screen decides to ask for the names

The browser cannot reach the directory, so the decision is the server's. Three inputs, all server-supplied:

- `crpUsers.ftl` renders `#cognitoAuthActive` (`hasSpecificities('cognito_auth_active')`, read from the session)
  and `#directoryUnconfirmed` (`invalidFields['input-user.firstName']` — set only when the directory failed to
  confirm the address on the last save).
- `crpUsers.js` `namesAreRequired()` reads both, plus `directoryFound` from `directoryByEmail.do`
  (`DirectoryByEmailAction`) — a **read-only** lookup gated on a session, the CRP administrator permission, and
  the corporate domain. A refused, unknown or failed lookup all answer `found: false`, so the names are asked for.
- The fields hide **only** when none of the three says otherwise and the address is corporate.

**Never add a directory lookup to `crpByEmail.do`.** It is in `struts-home.xml`'s `homeJson` package, which
extends `json-default` with **no interceptor stack** — public, and called unauthenticated by the login wizard.
It also carries an explicit FN-001 / R-D3 contract forbidding it from revealing whether an unknown address would
have been CGIAR or local.

### Landmines

- **`validate()` does not abort the save here either.** `GuestUsersValidator` reports through
  `BaseAction.addMessage`, which only appends to `validationMessage` and `missingFields` — no field error, no
  action error — so Struts runs `save()` regardless. The guard that actually stops a half-created account is
  `if (newUser.getId() != null)` inside `save()`.
- **A failed save shows the administrator nothing.** Both `[@s.iterator]` blocks in
  `global/pages/generalMessages.ftl` are commented out, so `global.js:226` finds no `#generalMessages #message`
  and notifies neither success nor error. The page simply comes back. **Fixed** *(2026-12-10)* by `63d24f29c9`:
  both iterators are restored (`generalMessages.ftl:13-14`).
- **A hidden input still posts.** `slideUp()` does not clear the field, and Struts binds the empty string, which
  is not `null`. Until A2-2449 (`641f69302a`, 2026-09-10) branch 3 only checked `!= null`, so from 2019 every
  corporate address the directory could not confirm was created with **blank names and `is_cgiar_user = 0`**.
  Those accounts are refused by Cognito gate 2 and still reach the local login. The count is unverified.
- **`required=(isCgiarUser)!true` and `required=(isCGIARUser)!true`** in `crpUsers.ftl` are dead conditions: the
  getter is `isCGIARUser()`, so neither spelling resolves and both fall through to the `!true` default.

### Known Gaps

- The superadmin variant of the screen (`crpUsers.ftl:62`) picks the Global Unit from a dropdown, but
  `#cognitoAuthActive` comes from the **session's** unit while the server resolves `isCognitoCgiarAddress`
  against the **selected** one. Worst case is names asked when they were not needed; the server still decides
  correctly.
- Branch 2 accounts can never sign in by username, because nothing writes `users.username` after creation.
  Persisting the directory's login when `directoryByEmail.do` returns one would close it, and needs a uniqueness
  check: `UserMySQLDAO.getEmailByUsername` uses `uniqueResult()` and the column has no unique constraint, so a
  duplicate breaks username sign-in for the account that already had it. **Partly closed** *(2026-12-10)* by
  `fc2d49791d`: `users.username` is in fact unique (`Users.hbm.xml:19`, `username_UNIQUE`), and both creation paths
  now refuse a directory login another row already holds (`getUserByUsername`, message
  `manageUsers.username.existing`). Branch 2 still never writes `username`.

## Known Gaps (deliberate, see requirements.md §8)

- Step 1 of the resolution chain does not check that the row belongs to the logged Global Unit, nor that it is a PMU
  row. A `crp_cu` pointing at another unit's record resolves and is used. As of 2026-09-02, 8 of 19 Global Units with
  the parameter were in that state; only AICCRA_III (47 → AICCRA's row 336) is an active unit. Closing it needs a data
  decision about the liaison rows already written against the shared record.
- `crp_fpl_rol` / `crp_fpm_rol` (`CrpAdminManagmentAction`), `crp_rpl_rol` / `crp_rpm_rol` (`CrpProgamRegionsAction`)
  and `crp_pl_rol` / `crp_pc_rol` (`ProjectPartnerAction`) are resolved with
  `roleManager.getRoleById(Long.parseLong((String) session.get(...)))` and assigned without a null check.
  `user_roles.role_id` is `NOT NULL`, so a dangling role parameter reproduces the same failure on another table.
  `CrpPpaPartnersAction`, `CrpContactPoint` and `FundingSourceListAction` do guard theirs.
- `createGlobalUnit()` and `resolvePmuLiaisonInstitution()` are two independent definitions of "a correctly
  configured PMU". They will drift.

## Partner Requests (`marloInstitutions`)

As built by `changes/revive-local-partner-request-approval` (CHG-PARTREQ-001),
`changes/partner-request-routing-specificity` (CHG-PARTROUTE-001) and
`archive/2026-11-30-changes--partner-request-approval-per-unit` (CHG-PARTUNIT-001). A user who cannot find an institution asks for it.
**Where a partner request goes depends on its Global Unit** — see § *Routing mode*: in MARLO mode (the default) the
request is reviewed **inside MARLO**, with no CLARISA call on the review path, by the **administrators of its own
Global Unit** on `/admin/{crp}/marloInstitutions.do` (a **superadmin** uses the same screen for the session unit and
can decide any unit's request; the `/superadmin` review screen was removed by T10, RM-002); in CLARISA mode the request is POSTed to CLARISA at submit and never stored. Country-office requests are
always local. Email texts: `reports/ai-context/role-assignment-email-catalog.md` §17.

### Who administers a unit (CHG-PARTUNIT-001 SEC-001)

One database definition, used by the menu, the listing, the JSON gate and the alerts (design DD-1):
`RoleMySQLDAO.findAdministeredUnitIds(userId)` (units a user administers) and `findUnitAdministrators(unitId)` (the
users to alert), through `RoleManager`. **User X administers unit U** when all hold: the user is active; X has an
**active** `crp_users` row for U; U's `crp_admin_active` parameter is an active `custom_parameters` row whose value is
`true` (constant `APConstants.CRP_ADMIN_ACTIVE`; a unit whose admin area is off has no administrators anywhere); and X
holds a role **of U** that is `CRP-Admin` (the one role-acronym literal) or is granted `Permission.CRP_ADMIN_EDIT_PRIVILEGES`
(`crp:{0}:admin:*`, permission id 421; a `DM` role holds only `crp:{0}:admin:canAcess`, id 422, and does **not** qualify).
`findUnitAdministrators` also drops blank emails and returns a user once. The role of another unit never counts, and a
superadmin is not an "administrator" for the alerts. The query is read at request time (not cached in the session), so a
change of role or of `crp_admin_active` applies to the next request, while the menu entry also depends on the
session-cached `partner_requests_to_clarisa` (§ *Routing mode*). Every failure of the query fails closed (empty set).

`ReviewerScope` (`marlo-data/.../model`) carries the answer to the manager: `any()` (superadmin: every unit, a request
without a unit included), `units(Set<Long>)` (defensive copy). `permits(unit)` is false for a null unit unless `any()`;
`units(null)` and `units({})` permit nothing. `BaseAction.buildReviewerScope(RoleManager)` builds it: superadmin ->
`any()`, otherwise `units(administeredUnitIds)`. The unit of the **request** (`partner_requests.global_unit_id`) is
checked, never the session unit and never `getCrpID()` (a request parameter can set it).

### Routing mode (`partner_requests_to_clarisa`)

| Item | Fact |
|---|---|
| Key / constant | `partner_requests_to_clarisa`; `APConstants.PARTNER_REQUESTS_TO_CLARISA` in `marlo-data/.../config/APConstants.java:135` and `marlo-web/.../config/APConstants.java:159`. Seed: `V2_6_0_20261120_1306__AddPartnerRequestsToClarisaSpecificity.sql` — one `parameters` row per Global Unit type 1-4 that exists, default `false`, **no** `custom_parameters` row, so deploying changes no unit |
| MARLO mode (off, default) | partner request stored as original + copy (`createPartnerRequest`, `PartnersSaveAction.java:524`), reviewed by the unit's administrators or a superadmin; alert sent to the unit's administrators (§ *Flow*) |
| CLARISA mode (on) | `save()` calls `sendToClarisa` (`PartnersSaveAction.java:515-516`, POST via `postToClarisa`, `:585`); nothing is stored. A failed send re-shows the form (`requestFailed`) and **never falls back to MARLO** (design §15 DD-4). The "Request Institutions" menu entry is hidden (design DD-6), for administrators and superadmins alike. T08 step 9: the entry is gone after re-login, but `/admin/{crp}/marloInstitutions.do` typed by hand still lists the unit's pending requests (the route is not gated by the mode) |
| Who flips it | a superadmin, per unit: Superadmin → Parameters → Specificities (FN-008). Only an **active** `custom_parameters` row whose value parses `true` turns it on |
| No unit | `loggedCrp == null` → nothing stored or sent, form re-shown (`PartnersSaveAction.java:506-511`, FN-010) |
| Office requests | `RequestCountryOfficeAction` is not touched by the switch: stored locally in both modes (FN-007) |

**Two readers, one lag (design §9, DD-2, DD-3, R-4).** The **submit** reads the unit's *stored* parameters
(`readClarisaMode()`, `PartnersSaveAction.java:608-620`, called at `:514`; exposed to the page by `isClarisaMode()`,
`:295`), so a switch applies to the very next submission. The **templates** (`menu-admin.ftl` entry,
`projectPartners.ftl` office link) use `action.hasSpecificities('partner_requests_to_clarisa')`, which reads the
**session**: they follow a switch only at the next login, unit switch or crp refresh. A stale template only shows or
hides a link; it cannot send data. The session can also hold another unit's `true` after a unit switch (design P-4),
which is why the submit does not use it.

**Leftover pending requests (FN-009).** Requests stored while a unit was in MARLO mode stay in `partner_requests`
after the unit moves to CLARISA mode. The review screen and the decide routes still work for them, but the menu entry
is hidden while the session unit is in CLARISA mode — reach them by URL, or switch the unit back.

**Open question P-9 (UNVERIFIED).** CLARISA's `misAcronym` is now `loggedCrp.getAcronym()` lower-cased
(`PartnersSaveAction.java:642`, `buildClarisaPayload` `:559-569`); pre-switch it was the literal `"aiccra"`. Unit 45
`AICCRA` still sends `aiccra`; unit 47 `AICCRA_III` would send `aiccra_iii`, which CLARISA may not know. Confirm with
the CLARISA team before switching any non-AICCRA unit on (design §16 P-9, R-5).

### Flow

| Step | Code (read it, do not trust this table blindly) | Writes |
|---|---|---|
| Ask for a **partner** (MARLO mode; CLARISA mode sends instead, § *Routing mode*) | `PartnersSaveAction.save()` → `partnerRequestManager.createPartnerRequest(original, copy)`; view `partnersSave.ftl`; route `{crp}/partnerSave` (`projectsStack`) | two `partner_requests` rows: the **original** (never edited) and its editable **copy** (`partnerRequest` parent set) |
| Ask for **country offices** | `RequestCountryOfficeAction.execute()` → `savePartnerRequest` once per country; route `requestCountryOffice` (struts-json) | one office row per country (`office=true`, no parent) |
| Alert the unit | `sendNewPartnerAlert()` / `sendNewOfficeAlert()`, **after** the save, best effort, only when `PartnerRequestEmails.isEnabled(unit)` | **To** the unit's administrators (`findUnitAdministrators`, comma-separated), **CC** the support mailbox, link `<baseUrl>/admin/<unit acronym>/marloInstitutions.do` in both alerts. A unit with **no** administrator (admin area off, or none) alerts the support mailbox alone and writes one INFO (§ *Log lines*) |
| Review | `PartnerRequestAction.prepare()` lists active rows through `PartnerRequestManager.findPendingForReview(scope)` (§ *Listing scope*): partners = copies (`!office`, parent set), offices grouped by institution | nothing |
| Decide | `addPartner` (form POST, redirect), `rejectPartnerRequest`, `editPartnerRequest`, `acceptOfficesRequest`, `rejectOfficesRequest`, each with the `ReviewerScope` of the caller | via `PartnerRequestManager` (below) |
| Tell the requester | `sendPartnerAcceptedEmail`, `RejectPartnerRequestAction.sendRejectedNotificationEmail`, `sendOfficeEmails` — only after the commit | email to requester, approver in CC, `<notification mailbox>` in BCC (decision emails unchanged by CHG-PARTUNIT-001, FN-010) |

The unit word in the stored source comes from `marloRequestCreation.source.project`: `Project P{0} - {1}` in
`global.properties`, `Cluster C{0} - {1}` in `custom/aicrra.properties` and `custom/aiccra3.properties`. The office
action has no i18n interceptor, so it reads the unit's own file with `PartnerRequestEmails.unitTexts(loggedCrp)`.
The other source labels (`Capdev`, `Funding Source`, `PowbSynthesis`, `Report Synthesis`) are still hardcoded in
`PartnersSaveAction`.

### Manager and outcomes

`PartnerRequestManagerImpl` — two kinds of `@Transactional` write. The five **decision** methods (`acceptPartnerRequest`, `rejectPartnerRequest`,
`editPartnerRequest`, `acceptOfficeRequests`, `rejectOfficeRequests`) call `findForUpdate` first and then apply the
refusal check below. `createPartnerRequest` and `savePartnerRequest` (the office-request write, called once per
country by `RequestCountryOfficeAction`) take **no lock and run no guard**; `deletePartnerRequest` is a third
unguarded write, not used by this flow.

| Method | What it does |
|---|---|
| `createPartnerRequest` | saves original + copy in one transaction |
| `acceptPartnerRequest(id, approver, scope)` | builds the `Institution` **from the copy** (a unit administrator or a superadmin may have edited it), its headquarters `InstitutionLocation`, marks copy accepted, closes copy and original. Throws `IllegalStateException` (rolled back) when type or country is missing |
| `rejectPartnerRequest(id, justification, user, scope)` | `markRejected` on the copy, closes copy and original |
| `editPartnerRequest(..., scope)` | edits the copy; an empty text field is blanked; type / country change only when given and found |
| `acceptOfficeRequests(ids, institutionId, scope)` | per id, ascending order: new non-headquarters location, or — when the country is already a location — the request closes `acepted=false` with a justification (`SKIPPED_EXISTING`) |
| `rejectOfficeRequests(ids, institutionId, justification, user, scope)` | same lock order and refusals |

`PartnerRequestDAO.findForUpdate(id)` (`PartnerRequestMySQLDAO`) does `session.get` then
`session.refresh(entity, LockMode.PESSIMISTIC_WRITE)`: the lock **and** a re-read, because OpenSessionInView may hold
a stale copy. Lock-only was proven to create two institutions; with refresh, one institution and one
`ALREADY_HANDLED` (`archive/2026-11-20-changes--revive-local-partner-request-approval/probes/t04-*.out`).

Every decision method takes a `ReviewerScope` as its last argument. Refusal order, same in the five decision methods
(`refusePartner` / `refuseOffice`): missing row → `NOT_FOUND`; **unit not in the scope → `NOT_AUTHORIZED`** (right after
the existence check, so the answer carries neither the request nor an institution, SEC-002; the request's unit id is kept
only for the log); wrong kind (not a copy, or an office row; an office row of another institution) → `WRONG_KIND`; not
pending (`isActive() && getAcepted() == null`) → `ALREADY_HANDLED`. An office batch checks **each id alone**: the ids of
another unit are refused and the rest proceed. A null scope permits nothing; a request without a unit is permitted only
by `any()` (SEC-004). Nothing is written on a refusal. `PartnerRequestOutcome.Status` is `DONE`, `ALREADY_HANDLED`,
`NOT_FOUND`, `WRONG_KIND`, `SKIPPED_EXISTING`, `NOT_AUTHORIZED`, `DUPLICATE`; `isNotifiable()` is true for `DONE` and
`SKIPPED_EXISTING`.

### Duplicate guard on accept (FN-006, FN-007)

`acceptPartnerRequest`, after the refusals and the "type or country missing" check and before the insert:
`LocElementDAO.lockForUpdate(country)` (concurrent accepts for the same country queue), then
`InstitutionDAO.findActiveHeadquarteredIn(country)` — **one HQL statement** over `InstitutionLocation join institution`
(headquarters, active institution, `PESSIMISTIC_READ`, no subquery, no `DISTINCT`; a subquery would read a stale
snapshot and write two institutions, design § 7.3 / J-15). The request name and every candidate name go through one
normalization — Unicode lower case, every run of `[\s\p{Z}]` replaced by one space, trimmed; **accent-sensitive** — and
a match returns `DUPLICATE` carrying the matched institution: nothing written, the copy stays pending, the screen names
the institution and its id and offers **no override**. Other country, or an inactive institution: no match. There is no
unique index (two tables, `TEXT` name, 42 existing same-name groups: DD-6).

### Guards and POST-only

| Route | File | Interceptors, in order |
|---|---|---|
| `/admin/{crp}/marloInstitutions` | `struts-admin.xml` | `i18nFile`, `requireUser`, `crpAdminStack` (`superAdminValidation` was **dropped**); `input` renders the admin shell `crp/views/admin/marloInstitutions.ftl`; a refused user gets the global `403` result (`BaseAction.NOT_AUTHORIZED`), which the app renders with HTTP 200 and the "Forbidden!" page (design P-37) |
| `/admin/{crp}/addPartner` (**new**, `PartnerRequestAction.addPartner`) | `struts-admin.xml` | `i18nFile`, `requireUser`, `crpAdminStack`; `success` redirects to `${crpSession}/marloInstitutions` with `edit=true` and `phaseID`; `input` renders the admin shell |
| `rejectPartnerRequest`, `editPartnerRequest`, `acceptOfficesRequest`, `rejectOfficesRequest` | `struts-json.xml` | `logErrorStatus`, `requireUser` (401), `validPhase` (404), **`partnerRequestReviewer`** (403, replaces `superAdminValidation`), `defaultStack`, `SecurityControl` |

`crpAdminStack` holds `validSessionCrp` (switches the session to the URL's `{crp}` for a member) and `accessibleStage`
(refuses every `/admin` route unless the unit's `crp_admin_active` is `true`). `superAdminValidation` =
`SuperAdminInterceptor` → `canAccessSuperAdmin()` = `Permission.FULL_PRIVILEGES`: a **global** privilege, no longer the
guard of any review route (T10 removed the two `/superadmin` ones). `partnerRequestReviewer` = `PartnerRequestReviewerInterceptor` (declared **inside the
`json` package**, `@Inject RoleManager`): superadmin, or a user whose `findAdministeredUnitIds` is non-empty, else 403;
it hands the session to the action first (it runs before `defaultStack`) and a query failure refuses. It is only the
**coarse** gate; the **fine** one is the manager's `ReviewerScope` per request (a crafted POST for a request of another
unit answers `notAuthorized`, T08 step 4). The five decision actions (`addPartner`, `addCountryOffices`, `rejectCountryOffices`, `RejectPartnerRequestAction`,
`EditPartnerRequestAction`) call `isHttpPost()` first; a GET answers `notAllowed` and writes nothing. The two request
creators (`PartnersSaveAction`, `RequestCountryOfficeAction`) do not check the method.

### JSON contract and UI

The four JSON routes publish `success` and `outcome` (offices also `outcomes.*`, request id → status) with
`includeProperties`; **strings only, never entities.** Status strings: `done`, `alreadyHandled`, `notFound`,
`wrongKind`, `skippedExisting`, `notAllowed`, `failed`, plus `notAuthorized` (text key `...ui.outcome.notAuthorized`, also the 403 mapping) and `duplicate`
(`...ui.outcome.duplicate`, `{0}` name, `{1}` id passed as a `String` so no grouping separator is added; `addPartner` only).
`statusName(Status)` is duplicated in three actions; its `default` is `failed`. An office
batch reports `done` if any id was done, else `skippedExisting`, else the first status.
`sessionExpired` (HTTP 401) and `notAuthorized` (403) never come from the body: `marloInstitutions.js`
(`statusOfError`) derives them from the HTTP status. Texts: `marloRequestInstitution.ui.outcome.*`, rendered by
`marloInstitutions.ftl` as `data-outcome-*` attributes on `#prqPage`.

**One template, one route (RM-001, RM-002).** `global/views/partnerRequests/reviewBody.ftl` is the body, included by the
admin shell `crp/views/admin/marloInstitutions.ftl` only (the superadmin shell was deleted by T10). The page lists one
unit, so it has no unit chip and no unit filter; each card keeps its "Unit" detail row. An accept `addPartner` form posts to the **same namespace** it was served from. A tag of the (since
removed) unit chip in `institutionRequestMacro.ftl` once ended `/>` instead of `/]` (square-bracket FreeMarker syntax): the shell then
threw at render time (T07 rework `3944ce7b1c`, found by T08). The screen is the `.prq` block (`global/css/superadmin/marloInstitutions.css`); `prqDialog` in
`global/js/superadmin/marloInstitutions.js` owns every dialog (role, focus trap, Escape, focus back to the opener).
Reject / accept-offices post by AJAX and show an inline note; `addPartner` is a full-page POST and redirect, answered
with an action message. The old read-only CRP-admin view is **replaced** by the admin shell above, and the menu
entry (`menu-admin.ftl`) shows when `isPartnerRequestReviewer()` (superadmin, or the session unit is one the user
administers) and the unit is not in CLARISA mode.

### Listing scope (FN-001, FN-005, SEC-003, SEC-004)

`PartnerRequestAction.prepare()` takes the scope from the **invoked namespace** (seam `invokedNamespace()`):
`/admin` → the session unit
(`getCurrentGlobalUnit()`, never `getCrpID()`) when the user is a superadmin or administers it, **otherwise nothing is read
and `execute()` returns the 403 result**; anything else, `/superadmin` included → nothing. `any()` is used only by
superadmin **decisions**; `findPendingForReview(any())` stays a valid API that no screen calls. The DAO (`findPendingForReview`) keeps the
partner-copy / office-row filters and throws on a null scope. A user with only a `DM` role gets no menu entry, the "Forbidden!" page on the route, and
"You are not allowed to review these requests." (no cards, no accept form) when the `input` view is reached with a
type-conversion error such as `addPartner.do?requestID=abc` (T05 gate amendment).

### Log lines (OPS-001, OPS-002, FN-009)

| Level | Line | When |
|---|---|---|
| WARN | `<action> refused: user {} may not decide request {} of unit {}` | a decision for a request outside the caller's units (replaces the generic non-DONE WARN); ids only |
| INFO | `Partner request {} was not accepted: it duplicates institution {}` | duplicate refusal (replaces the generic non-DONE WARN) |
| INFO | `The Global Unit {} has no administrator to alert; the new partner alert goes to the support mailbox` (office: `new office alert`) | alert fallback |
| ERROR | `Could not read the Global Units administered by user {}` | the administered-units query failed (the request is refused) |

None carries an email address or request content.

### Live proof

CHG-PARTUNIT-001 T08 ran the ten live steps on a throwaway copy (`partunit_probe`):
`docs/specs/archive/2026-11-30-changes--partner-request-approval-per-unit/probes/README.md`, § T08.

### Caveats

- **R-7 — the REST writer is unguarded.** `Institutions` → `InstitutionItem.acceptPartnerRequest` and
  `CountryOfficeRequestItem` still accept / reject requests with `getPartnerRequestById`: no pending guard, no row
  lock, no superadmin rule, **no unit scope and no duplicate guard**. Do not assume the manager's guarantees hold for a
  request that went through `/api/*`.
- **R-5 / J-17 — mail switches follow the sender's session unit.** `SendMailS` applies the notification and support-only
  switches of the **session** unit, not the request's. An administrator of 47 deciding from a session in 45 sends the
  requester's email under 45's switches; `PartnerRequestEmails.isEnabled(requestUnit)` still applies first.
- The original row is not locked on accept / reject; only the copy is.
- A batch that repeats a country closes the repeat as `acepted=false` plus a justification (legacy behaviour differed).
- **P-25.** Accept inserts into `institutions`, whose `created_by` is `NOT NULL` with no default and is not mapped by
  `Institution`. It works only on a server without strict SQL mode; a strict one fails every accept.
- The office-accepted email lists a skipped country as added.
