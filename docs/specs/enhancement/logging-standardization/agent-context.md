# Logging Standardization — Agent Context

**Spec:** ENH-LOGGING-STANDARDIZATION-001
**Last Updated:** 2026-10-08
**Read this first.** Open `requirements.md` / `design.md` / `tasks.md` only for broad, architectural or
formally tracked work.

---

## 1. The One Thing To Know First

MARLO logs through **SLF4J + Logback** (`marlo-web/src/main/resources/logback.xml`). The `log4j-api`,
`log4j-core` and `log4j-slf4j2-impl` jars are also in the WAR and **never bind** — `log4j-slf4j2-impl` needs
SLF4J 2.x and this checkout resolves SLF4J 1.7.x through logback-classic 1.2.13. There is no `log4j2.xml`.
Do not "fix" the log by editing a Log4j2 config; there isn't one, and Logback is the active provider.

Second thing: **`org.jfree.util.Log` is used as a logger in 12 files** (measured 2026-10-08; list in §6.1) and no `LogTarget` is ever registered,
so every one of those calls goes nowhere. If a class seems to log and nothing appears, check its import first.

## 2. The Schema, In One Table

One JSON object per line, written by the `FILE-JSON` appender to
`${log.folder}/marlo-json-${log.instance}.log`, alongside the text log, whose format is unchanged apart from the
`key=value` context fields NF-001 permits.

| Field | Type | Where it comes from | When |
|---|---|---|---|
| `timestamp` | str | Logback | always, ISO 8601 UTC, ms |
| `level` | str | call site | always |
| `request_id` | str | `LogContext` request listener, random; already `request_id=` in the text log | every event inside a request |
| `environment` | str | `LogEnvironmentDefiner` (logback `<define>`) ← Spring active profile, `marlo.environment` override; already `environment=` in the text log | always |
| `tool_name` | str | `LogContext.putGlobalUnit()` from `RequireUserInterceptor` (`SESSION_CRP`); REST: `AddSessionToRestRequestFilter` | once the global unit is known |
| `module_section` | str | logger name (the emitting class) | always |
| `controller_affected` | str | request path **without query string**, `LogContext` request listener (`putRoute`) | every event inside a request |
| `message` | str | call site | always |
| `status_code` | **num** | `LogContext.putStatusCode()`: `ExceptionTranslator` per handler; 401/403/404 from `ErrorStatusLogInterceptor`; 500 from `UnhandledExceptionAction` | error events only |
| `user_id` | **num** | `LogContext.putUserId()` from `RequireUserInterceptor`; REST: `AddSessionToRestRequestFilter`, Shiro principal | authenticated requests |
| `user_name`, `user_email` | str | `LogContext.putUserName()` from `RequireUserInterceptor`; REST: `AddSessionToRestRequestFilter`; already in the text log | **only** when `status_code >= 400` |
| `stack_trace` | str | Logback throwable provider, truncated | when an exception is passed |
| `payload` | obj | call site, allow-list only | rarely, explicitly |
| `service_affected` | — | — | **omitted**; no meaning for a monolith |

`user_id` / `user_name` / `user_email` are three flat keys, not a nested `user` object — the MDC is a flat
string map. Field names live in **one** `<providers>` block in `logback.xml`. The cross-tool naming is not settled
(`tool`/`module` vs `tool_name`/`module_section` in the source agreement), so a rename must stay a single edit.

**The two numeric fields are not free, and that flat string map is why.** The pinned encoder (6.6, because 7.x
needs logback 1.3) has no typed-MDC writer, so anything read straight from MDC serializes as `"404"` — and
`status_code` is the field every query over the log filters on, where `"404" >= "500"` compares text.
`logging/MarloMdcJsonProvider.java` exists for exactly that, and it is also the **only** place that can
enforce SEC-001: `user_name`/`user_email` enter the
context when the request starts and `status_code` is known when it ends, so "only on errors" can only be
applied when the line is written. The same class omits `service_affected`. If you are changing any of those
three behaviours, that file is the one to open — not `logback.xml`, not the filters.

## 3. Where The Context Comes From, And Why It's Split

Two insertion points, because the user is not known when the request starts. As built (2026-10-06), the
request-scoped part is a `ServletRequestListener`, not a filter: the web.xml Struts filter ends the chain, so a
filter registered in `WebAppInitializer` never sees a `.do` request (`requirements.md` §9).

```
LogContext (@WebListener)   [requestInitialized: clear(), request_id, controller_affected; requestDestroyed: clear()]
  → RemoveSessionFromUrlFilter → CORSFilter → MARLOCustomPersistFilter (AuditLogContext + tx)
  → Shiro filter → AddUserIdFilter   (AuditLogContext only; it writes nothing to the log context)
    → Struts: RequireUserInterceptor         [user_id, user_name/user_email, tool_name from the session]
              ErrorStatusLogInterceptor      [status_code of the 401/403/404 pages]
    → REST:   AddSessionToRestRequestFilter  [user_id, user_name/user_email, tool_name]
```

Nothing here issues a database query. Every value already exists in the request: the `User` and the global unit
in the Struts session, and the principal and `User` the REST filter already resolves through
`UserManager.getUser(id)`. **Keep it that way** — adding a lookup puts a query on every request.

## 4. The Trap: MDC Leaks Across Pooled Threads

Tomcat reuses worker threads. An MDC left populated attributes one user's `user_id` to the next request served
by that thread. It is a privacy defect and **it does not reproduce under single-user testing.**

- `LogContext.clear()` runs in `requestInitialized` and `requestDestroyed`, which wrap every request; do not
  move it into a filter, which would miss the `.do` requests.
- Any new per-request key goes through a `LogContext.put*` method and is removed in `LogContext.clear()`.
- Verify by driving the app as two different users in sequence and grepping the JSON log for crossover.

## 5. Conventions For Any Log Statement

From A2-2435. **Not yet enforced by Checkstyle:** as of 2026-10-08 neither `configuration/marlo-checkstyle.xml`
nor `ccafs-java-style-config.xml` carries a rule for `System.out` / `System.err` or `printStackTrace()`, so
nothing stops a new offender from landing (see §6.1).

- `private static final Logger LOG = LoggerFactory.getLogger(MyClass.class);` — the repo has 8 declaration
  variants and 3 names (`LOG` 253, `logger` 59, `log` 5). Use `LOG`, `static final`.
- `LOG.error("saveX() > Could not save deliverable {}", id, e)` — placeholders, exception **last**. Never
  concatenate `e.getMessage()`: 135 call sites do, and they lose the originating line.
- Never `printStackTrace()` or `System.out.println()`. They write to `System.err`, bypass Logback entirely, and
  are lost on the server.
- Never swallow an exception and return `null`. Either propagate, or return an explicit empty result and stop
  calling it an ERROR.
- **ERROR means someone must intervene.** A failed login is INFO.
- **Name a user by id in the message text, never by email or name.** The email and name are log fields that
  SEC-001 publishes on failed requests only; text in the message bypasses that rule. Never log what a login
  form carried before the account is verified: it can be a password typed in the wrong field.
- Log where you handle, throw where you detect. Not both for the same event.

## 6. Known Gaps And Traps

- **`LoggingAspect` advised nothing for years, and is now deleted.** Its pointcut was
  `within(org.cgiar.ccafs.marlo.rest.*)`, and no `.java` file lives directly in that package — all 386 are in
  subpackages, which `pkg.*` does not match. It was **not** repaired: the aspect never sees the response, so
  it cannot carry `status_code`, and `ExceptionTranslator:138` handles `Exception` and already receives every
  REST exception. A working pointcut would double-log every REST error, record every legitimate 404 at ERROR,
  proxy ~190 beans, and stringify every argument and result — the `@Around` guard reads `isDebugEnabled()`,
  which is always true because `logback.xml:114` is `<root level="ALL">` and nothing scopes
  `org.cgiar.ccafs.marlo`. If you are looking for the REST-side logging hook, it is `ExceptionTranslator`.
- **`ExceptionTranslator` had 15 handlers and 1 log call.** REST errors were returned to clients with no
  server-side record. It is also the only place in the codebase where the HTTP status is known, so it is the
  only place `status_code` can be populated.
- **`log.folder` shipped pointing at developer home directories** (`marlo-dev.properties:99`,
  `marlo-test.properties:139`). Production values live in a gitignored `marlo-pro.properties` this repo cannot
  see.
- **`environment` is not in `APConfig`.** It is computed once by `logging/LogEnvironmentDefiner`, which
  `logback.xml` declares, because logback configures before Spring starts. It derives from
  `spring.profiles.active` precisely so no new server-side key is needed. If every line prints
  `environment=UNKNOWN`, the `<define>` in `logback.xml` failed to load; `LogEnvironmentDefinerTest` guards it.
- **`mvn checkstyle:check` cannot run here.** Plugin 2.9.1 against checkstyle 8.18 throws
  `NoSuchMethodError: Checker.setClassloader`. Use
  `~/.claude/skills/marlo-verify/scripts/checkstyle.sh --baseline`. Separate ticket.
- **Some `.java` files use CRLF.** A scripted whole-file rewrite flips them to LF and buries the real diff.
  Edit lines, not files.
- **`UserMySQLDAO:171` concatenates email and password into the HQL query.** Out of scope here (recorded in
  A2-2435) — do not obscure it while cleaning that file.
- **`action/summaries` (168 offenders) and `utils` (84) are deliberately deferred.** Largest concentration,
  its own commit series.

### 6.1 Remaining Offenders Inventory (measured 2026-10-08, on `staging`)

> **Status 2026-11-18:** `src/main` has no live `System.out` / `System.err` and no `printStackTrace()` left.
> `e5e20e5ff9` closed the last five, in `marlo-utils`, and their Checkstyle suppressions were removed. The two
> `printStackTrace(new PrintWriter(...))` in `UnhandledExceptionAction` and `ExceptionEmail` build the error email
> text and are not offenders. The inventory below is the 2026-10-08 snapshot, kept as history.

Production sources only (`marlo-{core,data,utils,web}/src/main/java`), lines starting with `//` or `*` excluded.
`src/test` has no `System.out`. Re-measure before quoting — these numbers move with every cleanup commit:

```
grep -rnE 'System\.(out|err)\.print|\.printStackTrace\(' --include='*.java' marlo-*/src/main/java \
  | grep -vE ':[0-9]+:\s*(//|\*)'
```

| Pattern outside the SLF4J standard | Live lines | Files |
|---|---|---|
| `System.out.println` / `System.err.println` | 138 | 57 |
| `e.printStackTrace()` | 91 | 58 |
| `org.jfree.util.Log` (discards every call) | — | 12 |
| `java.util.logging` | 2 | 2 |
| `LOG.x("..." + e.getMessage())` (concatenation, stack trace lost) | ~149 | — |
| Logger named `logger` / `log` instead of `LOG` | ~64 | — |

**Fix first — these leak sensitive data to stdout (`catalina.out`), outside SEC-001:**

1. `action/summaries/UserSummaryAction.java:267-283` — prints email, full name, last login and roles of every
   user in the report.
2. `action/summaries/ReportingSummaryAction.java:3223, 4246` — prints `"confidential " + delivConfidentialUrl`.
3. `marlo-utils/.../utils/ExternalPostUtils.java:113, 175` — on a non-2xx response prints the full outgoing
   request payload (`parameters`).
4. `action/summaries/BaseStudySummaryData.java:1528`, `ReportingSummaryAction.java:7860` — print the exception
   raised while reading the microservice API key.
5. `rest/controller/v2/controllist/items/Deliverables/DeliverablesItem.java:338, 712, 1493, 1989` — print the
   whole WoS JSON response on every REST save.

**Where the rest concentrates:**

- **Summaries / reports (~60% of `System.out`):** `ReportingSummaryAction` (26), `BaseStudySummaryData` (19),
  `MicroserviceReportAction` (17), `StudySummaryAction` (9), `AIReportService` (3). Mostly caught errors that
  belong in `LOG.error(..., e)`.
- **REST v2 items (`rest/controller/v2/controllist/items/*`):** one copied idiom, ~25 times,
  `fieldErrors.forEach(e -> System.out.println(e.getMessage()))` — Policy, ProgressTowards,
  KeyExternalPartnership, CrossCGIARCollaborations, ExpectedStudies(+Other), StatusPlanned{Outcomes,Milestones},
  Deliverables.
- **Debug leftovers on hot paths:** `EditProjectInterceptor:238-239` and
  `EditProjectLp6ContributionInterceptor:246-247` print years on every request; also
  `CapacityDevelopmentDetailAction:568`, `ProjectInnovationAction:2825`, `StudiesOICRAction:313`.
- **Scratch classes in `src/main`:** `action/center/capdev/test.java` and `TestJsonCompare.java` have no
  references. Candidates to move or delete — a proposal, not part of a cleanup commit unless asked.
- **`printStackTrace()`:** ~14 interceptors (`EditProject*`, `CanEdit*`, `FundingSourceInterceptor`), the
  repository clients in `rest/services/deliverables/*` (CGSpace, MEL, CIMMYT, IFPRI, ILRI, Metadata, Dataverse),
  `AbstractMarloDAO` (4), and — ironically — the two global handlers `UnhandledExceptionAction` (2) and
  `ExceptionTranslator` (1).
- **`org.jfree.util.Log` (12 files):** `DeliverableValidator`, `ProjectExpectedStudiesValidator`,
  `ProjectSectionValidator`, `EditDeliverableInterceptor`, `SendNotificationEmailAction`,
  `BaseStudySummaryData`, `PublicationAction`, `TIPManagementAction`, `ReportsManagementAction`,
  `FundingSourceListAction`, `FundingSourceByInstitutionFinanceCodeAction`,
  `DeliverablesByDisseminationURLHandleDOIAction`.
- **`java.util.logging`:** `action/json/global/GetInstitutions.java:43` (JUL logger) and
  `action/projects/PartnersSaveAction.java:574` (JUL call although the class already has an SLF4J `LOG`).

**Trap — two `ExternalPostUtils` with the same FQN.** `org.cgiar.ccafs.marlo.utils.ExternalPostUtils` exists in
both `marlo-utils` and `marlo-web`. `marlo-web/pom.xml` sets `archiveClasses`, so both end up as jars side by side
in `WEB-INF/lib` (`WEB-INF/classes` is empty) and which one loads depends on jar order. Since `e5e20e5ff9` both
log through SLF4J and log the body size, never the body (it carries the requester's email for CLARISA partner
requests). Change both copies together.

## 7. Change Recipes

**Adding a log statement anywhere:** follow §5. Nothing else — the context fields are already in MDC and the
appender picks them up.

**Adding a new field to the schema:** put it in the `<providers>` block in `logback.xml` and, if it is
per-request, populate it through `LogContext` and remove it in `LogContext.clear()`. Check §4 before adding any
`MDC.put`. If the field must be
a number, must be conditional on another field, or must be omitted when empty, it goes through
`MarloMdcJsonProvider` instead — `logback.xml` alone cannot express any of those.

**Adding a REST error handler:** log it in `ExceptionTranslator` with the status its `@ResponseStatus`
declares — 5xx at ERROR, 4xx at WARN or INFO. Do not change the `ErrorDTO` shape; clients depend on it.

**Changing what alerts:** `UnhandledExceptionAction` (Struts) and `ExceptionTranslator.notifySupport` (REST),
both through `SendMailS`. Alerts fire from **500**, not 400 — 177 of the `HttpStatus` usages in the REST layer
are `NOT_FOUND`, overwhelmingly legitimate. Whether a mail goes out is decided by
`logging/ErrorNotificationThrottle`: the key is `tool_name + route + exception class + throwing frame +
status_code` (REST: the handler's mapping pattern, never the called path), one hour, with the suppressed count
in the next mail. A new channel goes through the same throttle; never add a second notifier.

**Silencing framework noise:** add a logger-scoped `<logger>` entry in `logback.xml`, as A2-2435 Part 1 did for
the two `net.sf.ehcache.pool.sizeof.*` classes (31,983 lines, 37% of a dev log). Logger-scoped entries apply to
every appender, so never duplicate them per appender.

## 8. What Already Exists That This Must Not Duplicate

- **`AuditLogContextProvider` / `AuditLogContext`** — the existing per-request propagation primitive, pushed
  and popped at `MARLOCustomPersistFilter:109,164` and `RequireUserInterceptor:52,69`. It feeds the audit
  tables, **not** the log. Copy its push/pop shape; do not extend it to carry log fields, and do not add a
  third context object.
- **`UnhandledExceptionAction` + `SendMailS`** — the alerting path. Already emails the support team with user,
  CRP, phase and `actionName`. Extend it; never add a parallel notifier.
- **`ExceptionTranslator`** — the REST-side hook, and the only component that knows the HTTP status. Add
  handlers and log there rather than adding per-controller try/catch logging. `LoggingAspect` used to be
  described as this hook; it never worked and has been deleted (§6).
- **The framework logger levels at `logback.xml:57-146`** — Struts, Shiro, Hibernate, Tomcat, Spring, ehcache
  are already tuned. Check there before concluding something "doesn't log".

## 9. Boundaries — What This Spec Does *Not* Cover

The queue and the Pre-Processor from the cross-tool agreement; any Promtail target, scrape config or agent
(A2-1470 left one on `marlotest` only, tailing `catalina.out`; production has none); Loki retention, Grafana
dashboards and Loki-side alert rules; the cross-tool field-name and mandatory-field agreement; the status-code
alert control list; `detailed-design.md` §9, which already prescribes what this implements; APM and metrics.
Also not adopted: the source document's prescribed `[Nest] ...` console error line — it is NestJS output, the
text pattern stays as it is (NF-001), and the JSON event carries the same fields.

See `requirements.md` §4 for why each is out, and §8 for the questions still owned by the DevOps group.

## 10. Verification Log

Recorded as tasks complete. Every entry states what was run and what it printed — see `tasks.md` §8.
