# Logging Standardization — Tasks

**Spec ID:** ENH-LOGGING-STANDARDIZATION-001
**Status:** In Execution — T01–T15 and T17 on `staging`; T16 open
**Owner:** IBD Team — Alliance of Bioversity International and CIAT
**Last Updated:** 2026-12-10

> **Reconciled against `staging` on 2026-12-10.** Every task except T16 is on `staging` (T08's branch
> `logging-json-appender` merged in `de0735ff0b`, 2026-11-18). T16 stays open on four decisions, all recorded for
> the owner and none taken here:
>
> 1. **centerSummaries and other stacks without `requireUser`** (`marloDefaultStack`, `publicSummaryStack`) log
>    no user context. Option A: accept as a known limit and scope SEC-001's positive case to routes that run
>    `RequireUserInterceptor`. Option B: fill the context in `ErrorStatusLogInterceptor`, first in every stack.
> 2. **FN-004 level:** `ExceptionTranslator` logs the `AuthorizationException` 401 at ERROR while the other 401s
>    log at INFO. Fix it, or accept it in the Decision Log.
> 3. **REST evidence:** `/api/*` reaches no controller on any environment (`WebAppInitializer` maps the
>    dispatcher only to `/swagger/*` and skips it under `pro`), so FN-004, FN-005 and Integrations 1 and 4 cannot
>    be inspected live. Accept the T17 handler tests as the evidence, or wait for the routing, which is outside
>    this spec.
> 4. **Owner of the deployed checks** (OPS-001 under `test`/`pro`, QA regression, two performance comparisons),
>    or mark them post-deploy verification.
>
> `requirements.md` and `design.md` still read Draft; approving them is the owner's call.
**Implements design:** docs/specs/enhancement/logging-standardization/design.md
**Branching:** `logging-standardization`, branched from `staging` (continues the A2-2435 work already merged there).
**Target merge:** staging (then promoted to main per release process).

---

## 1. Execution Context

- **Java:** 17. `marlo-parent/pom.xml` is the verification source for the active level.
- **Run script:** `scripts/run-marlo-java17.sh`.
- **Spring profile:** `dev` for local work; `test` and `pro` exercised for OPS-001 only.
- **Local properties:** `marlo-dev.properties` bootstrapped from `marlo-test.properties`; credential files are
  gitignored and never committed (`CLAUDE.md` rule 12).
- **Verification gates:** `~/.claude/skills/marlo-verify/scripts/clean-compile.sh` and
  `checkstyle.sh --baseline`. `mvn checkstyle:check` **cannot run in this checkout** —
  `maven-checkstyle-plugin` 2.9.1 against `checkstyle` 8.18 throws
  `NoSuchMethodError: Checker.setClassloader`. That is a plugin mismatch, not a code problem, and fixing it is
  a separate ticket. A plain `mvn compile` reports BUILD SUCCESS on code that does not compile, so the clean
  recompile is mandatory rather than advisory.
- **Related Jira:** new Enhancement under epic **A2-2055**, linked to **A2-2435** (logging noise reduction,
  Part 1 merged, Part 2 continued here) and **A2-1470** (Promtail on `marlotest`, background only).

## 2. Pre-flight Checklist

- [ ] `requirements.md` and `design.md` reviewed and moved to Approved.
- [ ] `git pull` on `staging`; confirm `logging-standardization` is not behind it.
- [x] Baseline captured before any edit, for the deltas the tasks below assert. Measured on this checkout at
      `f89d6c7195` with `grep -rn <pattern> --include='*.java' .` excluding `/target/`:
      `printStackTrace()` **108**, `System.out.print*` **198**, `System.err.print*` **3**, files with an SLF4J
      logger **338**, files importing `org.jfree.util.Log` **14**.
      An earlier draft of this section recorded 207 / 266 / 4 / 315 / 21. Those figures predate A2-2435 Part 1
      and the innovations SLF4J routing (`60df11865a`), both now in `staging`; the §8 delta assertions use the
      numbers above.
- [ ] Baseline Checkstyle counts captured for every file each task touches
      (`checkstyle.sh --baseline`), since the codebase carries pre-existing violations —
      `BaseAction.java` alone is 9 at HEAD, including `FileLength`.
- [ ] A `dev` log file from a full login-and-browse session kept for the before/after volume comparison in T01.

## 3. Task List

### ENH-LOGGING-STANDARDIZATION-001-T01 — Remove the dead REST logging aspect

- **Status:** Done, 2026-10-26: `logging/LoggingAspect.java` deleted, its `@Bean` and import dropped from
  `MarloRestApiConfig`, and the stale aspect comment removed from `ExceptionTranslator`. The Shiro advisor
  beans in the same class are untouched. No reference to `LoggingAspect` remains.
- **Depends on:** — (but land it with or after T02, which carries the replacement coverage)
- **Module:** marlo-web
- **Files touched:**
  - `logging/LoggingAspect.java` (**deleted**)
  - `MarloRestApiConfig.java` (modified — drop the `loggingAspect()` `@Bean` at `:78-81` and the now-unused
    import)
- **Constitutional checks:** English-only comments; 2-space indent, 120-char lines. No new file, so no GPL
  header applies. `@EnableAspectJAutoProxy` and the two Shiro advisor beans in the same class are untouched —
  they are what actually enforces REST authorization.
- **Rationale (ADR-8):** The pointcut `within(org.cgiar.ccafs.marlo.rest.*)` has matched nothing since it was
  added in January 2018, because all 386 classes are in subpackages. Repairing it is worse than removing it:
  the aspect never sees the response, so it cannot carry `status_code`, while `ExceptionTranslator:138`
  handles `Exception` and already receives every REST exception. A working pointcut would double-log every
  REST error, mark every legitimate 404 as ERROR, proxy ~190 beans, and stringify every argument and result —
  its `isDebugEnabled()` guard is always true, because `logback.xml:114` is `<root level="ALL">` with no
  logger scoping `org.cgiar.ccafs.marlo`.
- **Tests:**
  - Integration: an exception thrown from a class under `rest.controller.v2.controllist` still produces
    exactly one log event — from `ExceptionTranslator`, after T02 — and the HTTP response is unchanged.
- **Done when:**
  - `logging/LoggingAspect.java` no longer exists and no bean definition references it.
  - `grep -rn "LoggingAspect" --include='*.java' .` returns nothing.
  - The stale comment at `ExceptionTranslator:47-48` is removed, since the thing it refers to is gone (T02
    replaces it with the real explanation).
  - `logging/` is not left empty for long — T08 adds `MarloMdcJsonProvider.java` to it.
  - Clean recompile green; no new Checkstyle violations.
- **Verification:** `grep` proves the deletion. Force an exception in a v2 endpoint and confirm the response is
  byte-for-byte identical to before and that exactly one event is logged. Confirm the application still starts
  and an authorization-protected v2 endpoint still rejects an unauthorized caller — the deleted `@Bean` sits in
  the same `@Configuration` as the Shiro advisors, so a careless edit there breaks authorization, not
  logging.

### ENH-LOGGING-STANDARDIZATION-001-T02 — Log every REST error handler with its status

- **Status:** Done before 2026-10-26, outside this task list: `ExceptionTranslator` puts the status in `LogContext` and
  logs every handled REST error with it, at a level that follows the status (5xx ERROR and emailed, 429 DEBUG,
  401 and 404 INFO, other 4xx WARN). Verified by reading the code on 2026-10-26.
- **Depends on:** —
- **Module:** marlo-web
- **Files touched:**
  - `rest/errors/ExceptionTranslator.java` (modified)
- **Constitutional checks:** `detailed-design.md` §9.3 — REST error handling stays centralized in
  `rest/errors/`; never expose a stack trace to the client; the `ErrorDTO` shape and every `@ResponseStatus`
  are unchanged.
- **Tests:**
  - Integration: each of the 15 handlers produces exactly one log event carrying its status code.
- **Done when:**
  - All 15 `@ExceptionHandler` methods log (1 does today).
  - 5xx logs at ERROR, 4xx at WARN or INFO — a client asking for a missing record is not an ERROR.
  - Every log call passes the exception as the last argument, never `e.getMessage()` concatenated.
  - The stale comment at `:47-48` claiming the `LoggingAspect` handles these is **removed**, not reworded:
    after T01 the aspect no longer exists, and this class is now the whole of the REST error-logging path
    (ADR-8).
  - `status_code` is emitted so that `MarloMdcJsonProvider` (T08) can type it as a number — put the value in
    MDC under `status_code`, do not format it into the message text.
- **Verification:** Call a v2 endpoint with a non-existent id; confirm one line with `status_code: 404` where
  today there are none. Confirm the HTTP response body is byte-for-byte identical to before.

### ENH-LOGGING-STANDARDIZATION-001-T03 — Fix the shipped `log.folder` defaults

- **Status:** Done, 2026-10-26: the tracked `marlo-test.properties` now has `log.folder=${user.home}/marlo/logs`
  instead of `/home/julianrodriguez/logs`. The deployed environments run the `dev` and `pro` profiles with their
  own untracked files, so no deployment reads this template; only `logback.xml` reads `log.folder`. A probe with
  logback 1.2.13 confirmed a system property inside the value resolves and the missing folders are created.
  `marlo-dev.properties` is gitignored, so it is each developer's own file and is not changed here.
- **Depends on:** —
- **Module:** marlo-web (resources)
- **Files touched:**
  - `resources/config/marlo-dev.properties:99` (modified)
  - `resources/config/marlo-test.properties:139` (modified)
- **Constitutional checks:** No credential value added; these files stay the bootstrap templates.
- **Tests:** Not applicable — configuration only.
- **Done when:** Neither file names a developer's home directory
  (`/Users/ktanaka/Documents/logs`, `/home/julianrodriguez/logs` today). The default resolves to a path that
  exists in a fresh checkout.
- **Verification:** Fresh clone, `run-marlo-java17.sh`, confirm the log file is created without a manual edit.

### ENH-LOGGING-STANDARDIZATION-001-T04 — `environment` from the Spring profile

- **Status:** Done, 2026-10-08, ahead of T08: `environment=` is in the text log, not yet in a JSON one. Built as
  a logback `PropertyDefiner` instead of the `APConfig.getEnvironment()` first specified, and an `api`-only
  profile prints `API` instead of DEV/TEST/PROD. See `requirements.md` §9, 2026-10-08 entries.
- **Depends on:** —
- **Module:** marlo-web
- **Files touched:**
  - `logging/LogEnvironmentDefiner.java` (new)
  - `resources/logback.xml` (modified — `<define name="environment">` and ` environment=` in each pattern)
  - `test/.../logging/LogEnvironmentDefinerTest.java` (new)
- **Constitutional checks:** GPL header on the new files; no dependency added.
- **Tests:**
  - Unit: `pro` → PROD, `test` → TEST, `dev|fast|none` → DEV, other profile upper-cased, unsafe value →
    `UNKNOWN`, never null; the override wins; an unset `${marlo.environment:-}` is not an override.
  - Integration: the `<define>` of the shipped `logback.xml` is configured through `JoranConfigurator`, and
    every `<pattern>` prints the field.
- **Done when:**
  - Every log line carries `environment`, derived from the Spring active profile
    (`ApplicationContextConfig.java:58-62` defines the profile names).
  - An optional `marlo.environment` override exists for the case where one profile serves two machines.
  - **No new property is required for the default path** (OPS-001) — `marlo-pro.properties` is gitignored and
    absent from this repository, so a mandatory key would leave production emitting nothing.
- **Verification:** Start under `dev` and under `test`; confirm the two values differ with no property set.

### ENH-LOGGING-STANDARDIZATION-001-T05 — `LoggingContextFilter` and its registration

- **Status:** Done, 2026-10-02 (commit `812aac85cc`) and 2026-10-08 (`47906c6686`), ahead of T08 and in another shape:
  `logging/LogContext.java` fills and clears `request_id`, `controller_affected` and `status_code` per request
  instead of a `LoggingContextFilter`. The values are in the text log, not yet in a JSON one.
- **Depends on:** T04
- **Module:** marlo-web
- **Files touched:**
  - `web/filter/LoggingContextFilter.java` (**new**)
  - `WebAppInitializer.java` (modified)
- **Constitutional checks:** **GPL header from `AGENTS.md` on the new file.** `OncePerRequestFilter` + `@Named`,
  matching the four existing MARLO filters. No authorization decision (design §8).
- **Tests:**
  - Unit: `MDC.clear()` runs even when the chain throws.
  - Integration: two sequential requests on one worker thread share no context.
- **Done when:**
  - Registered on `/*` immediately after `CORSFilter`, so it is the outermost MARLO filter.
  - Sets `request_id`, `tool_name` (when resolvable) and `controller_affected`. Not `environment`: it is a
    logback context property set once by `LogEnvironmentDefiner` (T04), never an MDC value.
  - `MDC.clear()` is in a `finally` (NF-003). Follows the push/pop shape already used at
    `MARLOCustomPersistFilter:109,164`.
  - A failure inside the filter cannot fail the request (NF-005).
- **Verification:** Log in as user A, log out, log in as user B, and confirm no event of B's requests carries
  A's identity. This does not reproduce single-user; run it explicitly.

### ENH-LOGGING-STANDARDIZATION-001-T06 — `user_id` into the context

- **Status:** Done, 2026-10-02 (commit `812aac85cc`), through `LogContext`: `user_id` is put on authenticated requests
  and removed at the end of each request.
- **Depends on:** T05
- **Module:** marlo-web
- **Files touched:**
  - `web/filter/AddUserIdFilter.java` (modified)
- **Constitutional checks:** No additional query (NF-002) — the filter already reads
  `SecurityUtils.getSubject().getPrincipal()` at `:50-53`.
- **Tests:**
  - Integration: authenticated request carries `user_id`; anonymous request carries none.
- **Done when:** `user_id` is present on authenticated requests and **absent**, not stale or zero, on
  anonymous ones.
- **Verification:** Hit a public page and an authenticated page; inspect both.

### ENH-LOGGING-STANDARDIZATION-001-T07 — User name/email and tool enrichment

- **Status:** Done, 2026-10-02 to 2026-10-08 (commits `812aac85cc`, `47906c6686`), through `LogContext`: `tool_name`
  carries the Global Unit acronym, and `user_name`/`user_email` are kept pending and published only when the
  request fails with status 400 or more (SEC-001), sanitized so a name cannot split or fake a line.
- **Depends on:** T05, T06
- **Module:** marlo-web
- **Files touched:**
  - `interceptor/RequireUserInterceptor.java` (modified — Struts path)
  - `web/filter/AddSessionToRestRequestFilter.java` (modified — REST path)
- **Constitutional checks:** SEC-001 — `user_name`/`user_email` only on events with `status_code >= 400`.
  NF-002 — no new query: the interceptor already holds the `User` from the session at `:47-76`, the filter
  already resolves it at `:180-183`. The interceptor's authorization behaviour, `AuditLogContext` push and
  `finally` pop are untouched.
- **Tests:**
  - Integration: a successful request carries no `user_name`/`user_email`; an error event carries both.
- **Done when:** Both paths populate the keys; the PII restriction holds; `tool_name` is populated on the REST
  path from `addCrpToSession():94-115`.
- **Verification:** Inspect a successful and a failing request for the same user, on both the `.do` and the
  `/api/*` path.

### ENH-LOGGING-STANDARDIZATION-001-T08 — JSON appender

- **Status:** Done, 2026-10-27, through `/akili-execute` (branch `logging-json-appender`): `FILE-JSON` writes one JSON
  object per line behind `log.json`, and `MarloMdcJsonProvider` types the numbers and gates the personal data. Reviewer
  PASS on attempt 1; see `execution.md`.
- **Depends on:** T04, T05, T06, T07
- **Module:** marlo-web, repository root
- **Files touched:**
  - `marlo-parent/pom.xml` (modified — `logstash-logback-encoder` 6.6)
  - `marlo-web/pom.xml` (modified — dependency)
  - `logging/MarloMdcJsonProvider.java` (**new**)
  - `marlo-web/src/main/resources/logback.xml` (modified — `FILE-JSON`)
  - `resources/config/marlo-dev.properties`, `marlo-test.properties` (modified — `log.json`)
- **Constitutional checks:** **GPL header from `AGENTS.md` on the new provider.** `CLAUDE.md` rule 11 — no
  dependency downgraded; 6.6 pinned because 7.x requires logback 1.3+/SLF4J 2.x and this checkout is logback
  1.2.13 (design ADR-4). NF-001 — the four text appenders and their pattern are untouched. NF-004 — field
  names in one `<providers>` block.
- **Tests:**
  - Integration: every emitted line parses as JSON and carries the fields in design §11.
- **Done when:**
  - `FILE-JSON` writes `${log.folder}/marlo-json-${log.instance}.log`, `TimeBasedRollingPolicy`, 30-day
    history, matching the shape of the existing appenders.
  - Wired into the existing conditional `<root>` block behind `log.json` (OPS-002).
  - `stack_trace` truncation configured (SEC-003).
  - `MarloMdcJsonProvider` writes `status_code` and `user_id` as JSON **numbers** (NF-006), suppresses
    `user_name`/`user_email` unless `status_code >= 400` (SEC-001 — this task is where that requirement is
    finally enforced; nothing before it can), and omits `service_affected` rather than emitting it empty
    (design ADR-9).
  - An absent or unparseable `status_code` in MDC is treated as absent and never throws (NF-005).
  - `controller_affected` carries the request path without the query string (SEC-002).
  - The existing framework logger levels — including the two `net.sf.ehcache.pool.sizeof.*` loggers raised to
    ERROR by A2-2435 Part 1 — apply to the new appender without duplication, since they are logger-scoped.
- **Verification:** `cat marlo-json-dev.log | jq -e .` on a full session — every line must parse. Confirm
  `marlo-dev.log` is unchanged in shape. Confirm `log.json=false` produces no JSON file and leaves the text log
  working. Assert the typing without a cast:
  `jq -e 'select(.status_code >= 500)' marlo-json-dev.log` must select the 500s, and
  `grep -c '"status_code":"' marlo-json-dev.log` must return 0. Assert SEC-001 negatively: no line with
  `status_code` below 400, or with no `status_code` at all, may carry `user_email`. Because
  `logstash-logback-encoder` 6.6 was built against a 2.12-era Jackson and this checkout pins 2.18.9, the
  verification is a **started application with a parsed file**, not a green build — an incompatibility here
  fails at runtime in the appender.

### ENH-LOGGING-STANDARDIZATION-001-T09 — Cleanup: the save chain

- **Status:** Done, 2026-10-27, through `/akili-execute` (branch `logging-json-appender`). On 2026-10-26 the four
  `printStackTrace()` of `AbstractMarloDAO` were moved to `LOG.error` with the exception as the last argument and
  `{}` placeholders; `AuditLogMySQLDao` and `HibernateAuditLogListener` had no offender left. On 2026-10-27 the two
  remaining offenders, both in `ProjectInnovationPartnershipManagerImpl` (a log without the exception and an
  `e.getMessage()`-only log), now pass the exception. No `return`, `throw` or condition changed. The save-failure
  check is `SaveChainFailureLoggingTest`. Reopened the same day: a `System.out` split over two lines in
  `ProjectInnovationContributingOrganizationManagerImpl` had escaped the closing scan; the print-only loop is removed.
  Reviewer PASS on both; see `execution.md`.
- **Depends on:** T08 (so the effect is visible in the JSON log)
- **Module:** marlo-data
- **Files touched:**
  - `data/dao/mysql/AbstractMarloDAO.java`, `data/dao/mysql/AuditLogMySQLDao.java`,
    `data/HibernateAuditLogListener.java`
  - the five `data/manager/impl/ProjectInnovation*ManagerImpl.java` offenders
- **Constitutional checks:** Layered pattern untouched. Design §6 — **control flow must not change**: correct
  the logging statement in place; where a `catch` logs and returns `null`, leave the `null` unless a caller is
  verified to handle the alternative, and split that into its own task if so. Some files in this tree use CRLF
  endings; a scripted whole-file rewrite flips them to LF and buries the real diff — edit the lines.
- **Tests:**
  - Existing `marlo-data` unit tests unchanged and green.
- **Done when:** No `printStackTrace()` or `System.out`/`System.err` printing remains in these files; every
  `catch` that logs passes the exception as the last argument; `{}` placeholders replace concatenation.
- **Verification:** `git diff` shows no change to any `return`, `throw` or conditional. Force a save failure
  and confirm the stack trace now appears in `stack_trace` instead of on `System.err`.

### ENH-LOGGING-STANDARDIZATION-001-T10 — Cleanup: the authentication path

- **Status:** Done before 2026-10-26, outside this task list: `UserManagerImp` and `UserMySQLDAO` report through SLF4J
  only, a failed login is a WARN that names the user by id (`b204e93587`), and credentials are no longer
  printed (`3f1f23cd58`, A2-2652). Verified by reading the code on 2026-10-26.
- **Depends on:** T09
- **Module:** marlo-data
- **Files touched:**
  - `data/dao/mysql/UserMySQLDAO.java`, `data/manager/impl/UserManagerImp.java`
- **Constitutional checks:** SEC-004 — no credential value may be logged. `UserMySQLDAO:171` concatenates the
  email and password into the HQL query; that defect is **out of scope** (recorded in A2-2435) and this task
  must not obscure it — leave it visible and referenced.
- **Tests:**
  - Integration: a failed login produces one event at INFO, not ERROR (a wrong password is not an incident),
    and contains no credential.
- **Done when:** Both files report through SLF4J only; a failed login is not an ERROR.
- **Verification:** Attempt a login with a bad password; inspect the event level and assert no credential
  substring appears in the JSON log.

### ENH-LOGGING-STANDARDIZATION-001-T11 — Cleanup: filters and the REST layer

- **Status:** Done, 2026-10-26: the 60 `printStackTrace()` / `System.out` occurrences in `web/filter`,
  `rest/controller/v2/controllist` and `rest/services/deliverables` are gone. Caught exceptions are passed to
  `LOG.error` as the last argument; the metadata clients keep one log line per failure instead of two. The
  field error dumps before each `MARLOFieldValidationException` are DEBUG, null-safe per element, because
  `ExceptionTranslator` already logs the 400. The WOS response dump is DEBUG; an unknown GeoIP address is
  DEBUG and any other GeoIP failure WARN with the exception class only, since it runs on every REST request.
  The new messages carry no request-supplied text (entity acronym, outcome id, link), only numeric ids, so a
  crafted value cannot forge a log line. A debug print in `PolicyItem` that re-ran
  `policyMilestoneManager.findAll()` was removed, and four commented-out prints deleted. Seven `*Item`
  classes got an SLF4J `LOG`. No `return`, `throw` or condition changed; the controllers that swallow an
  exception still swallow it. The JSON check of the verification waits for T08.
- **Depends on:** T09
- **Module:** marlo-web
- **Files touched:**
  - `web/filter/*` (3 occurrences)
  - `rest/controller/v2/controllist/**` (≈50 occurrences)
  - `rest/services/deliverables/*` (8 occurrences)
- **Constitutional checks:** As T09. No `ErrorDTO` shape or HTTP status changes.
- **Tests:**
  - Integration: the v2 endpoints behave identically; responses unchanged.
- **Done when:** No `printStackTrace()` or `System.out` remains in these paths.
- **Verification:** Smoke the v2 endpoints that were touched; confirm identical responses and that failures now
  produce a JSON event.

### ENH-LOGGING-STANDARDIZATION-001-T12 — Cleanup: `MicroserviceReportAction`

- **Status:** Done, 2026-10-26: the 17 `System.out` lines of `MicroserviceReportAction` now go through SLF4J. Queue
  connection, publish, download and configuration failures are `LOG.error` with the exception; retries and
  progress are DEBUG. No URL is logged, since the File Management response can return a signed one. The
  three publisher methods keep their behaviour.
- **Depends on:** T09
- **Module:** marlo-web
- **Files touched:**
  - `action/report/MicroserviceReportAction.java` (modified — `:307`, `:316-322`, `:385`, `:479`)
- **Constitutional checks:** As T09. The three publisher methods keep their behaviour; only reporting changes.
- **Tests:**
  - Integration: a queue connection failure produces an ERROR event with the stack trace.
- **Done when:** RabbitMQ connection and publish failures reach Logback instead of `System.out`.
- **Verification:** Point `microservice.queueUrl` at an unreachable host and confirm the failure appears in the
  JSON log. Today it appears nowhere — which is also the reason the broker was rejected as a log transport
  (design ADR-1).

### ENH-LOGGING-STANDARDIZATION-001-T13 — Notification: identifiers, deduplication, REST 5xx

- **Status:** Done, 2026-10-06, branch `logging-error-notification` (commit `c4a902f95d`), ahead of T08: the
  `request_id` is in the text log, not yet in a JSON one. See `requirements.md` §9, 2026-10-06 entries.
- **Depends on:** T02, T08
- **Module:** marlo-web
- **Files touched:**
  - `action/UnhandledExceptionAction.java` (modified)
  - `rest/errors/ExceptionTranslator.java` (modified — route 5xx to the same notifier)
  - `logging/ErrorNotificationThrottle.java` (new — the deduplication decision and the correlation lines)
  - `logging/LogContext.java` (modified — `request_id`) and `logback.xml` (modified — prints it)
- **Constitutional checks:** No new notifier and no new channel — `SendMailS` is reused. Never expose a stack
  trace to the client (`detailed-design.md` §9.2); the trace goes to the internal mail and the log only.
- **Tests:**
  - Integration: two identical faults produce one mail.
  - Integration: a REST 5xx reaches the notifier; a REST 4xx does not.
- **Done when:**
  - The mail carries `request_id` and `status_code` (FN-007).
  - Deduplication on `tool_name + route + exception class + throwing frame + status_code`, one hour, the
    suppressed count in the next mail (FN-008; key amended 2026-10-06, `requirements.md` §9).
  - 5xx notifies; 4xx does not (design ADR-3 — 177 of the REST layer's `HttpStatus` usages are `NOT_FOUND`).
  - Existing behaviour preserved: always notify for AICCRA, production-only otherwise.
- **Verification:** Trigger the same exception twice; confirm one mail, and that its `request_id` finds the
  event in the JSON log.
- **Verification notes (2026-10-06):**
  - Gates: clean recompile of marlo-data + marlo-web (2405 + 1049 files), Checkstyle zero delta against HEAD,
    Java hygiene check clean, `mvn -o -pl marlo-web -am test` 365 tests, 0 failures — 9 new in
    `ErrorNotificationThrottleTest` (two identical faults → one mail, distinct faults mailed separately, count
    after the window, tracker cap) and 2 in `ExceptionTranslatorRouteKeyTest` (two ids of one endpoint share a
    key).
  - Live, local server on this branch: `reportingSummary.do?projectID=abc` requested three times in one
    session gave three ERROR lines (`request_id` `5ca5e71daddd61be`, `2fe72bc92689c6cb`, `8e6ef34e8ba65234`),
    one "has sent a message" and two "already reported within the hour" lines, and exactly one mail. The mail
    carried `Request id: 5ca5e71daddd61be`, `Status code: 500` and the route, and that id finds its lines in
    `marlo-dev.log`. Every log line of a request now carries `request_id=`.
  - REST: the dispatcher servlet loads on startup and started with no bean-creation error, so the constructor
    injection of `SendMailS` and `APConfig` into `ExceptionTranslator` resolves. A live REST 5xx was **not**
    exercised: `/api` answers 401 to the local dev account over BASIC, and a browser session is redirected to
    the dashboard. Still to do on `marlotest` with an API account: two 5xx on one endpoint with different
    ids → one mail; a 404 → no mail.

### ENH-LOGGING-STANDARDIZATION-001-T14 — Checkstyle guardrail

- **Status:** Done, 2026-10-27, through `/akili-execute` (branch `logging-json-appender`): rules
  `LoggingPrintStackTrace` and `LoggingSystemOut`, and explicit suppressions for the 5 files that still carry one.
  Reviewer PASS on attempt 2; see `execution.md`.
- **Depends on:** T09, T10, T11, T12 (so the suppressions file is not stale on arrival)
- **Module:** repository root
- **Files touched:**
  - `configuration/marlo-checkstyle.xml` (modified)
  - `configuration/marlo-checkstyle-suppressions.xml` (**new**)
- **Constitutional checks:** `detailed-design.md` §10.1 names Checkstyle the merge gate; §9.1 already forbids
  `System.out`/`printStackTrace`, so this adds the missing enforcement rather than a new rule. The config
  currently has 11 rules, none about logging, all at `severity=warning`.
- **Tests:**
  - A deliberately added `printStackTrace()` is reported; the pre-existing ones are not.
- **Done when:**
  - Two `RegexpSinglelineJava` rules cover `printStackTrace` and `System\.(out|err)\.print`.
  - A `SuppressionFilter` lists the files that still carry them, regenerated after T09–T12.
  - The gate is actionable on day one rather than firing ~473 times and being ignored.
- **Verification:** `checkstyle.sh` on a scratch file with a `printStackTrace()` — must report it. Then on a
  suppressed file — must not.

### ENH-LOGGING-STANDARDIZATION-001-T15 — ai-context document

- **Status:** Done, 2026-10-27, through `/akili-execute` (branch `logging-json-appender`):
  `reports/ai-context/logging-standard.md`. Reviewer PASS on attempt 2; see `execution.md`.
- **Depends on:** T08, T13
- **Module:** docs
- **Files touched:**
  - `reports/ai-context/logging-standard.md` (**new**)
- **Constitutional checks:** OPS-005. English only. `detailed-design.md` §9 is **not** edited (design ADR-6).
- **Tests:** Not applicable.
- **Done when:** The document carries the schema table, where each field is populated, the MDC contract, the
  thread-reuse trap, and a "what already exists that this must not duplicate" section naming
  `AuditLogContextProvider`, `UnhandledExceptionAction`/`SendMailS` and `LoggingAspect`.
- **Verification:** A developer unfamiliar with the spec can add a correctly-shaped log statement using only
  this document.

### ENH-LOGGING-STANDARDIZATION-001-T16 — QA pass against the acceptance criteria

- **Status:** Open, 2026-10-27 — QA pass run through `/akili-execute`: 20 of 31 rows demonstrated, 3 product
  findings and 8 checks not demonstrable locally; blocked on user decisions recorded in `execution.md`.
  2026-12-10: escalation items 1 and 2 are settled (the 2026-10-27 Decision Log entry and T17); the four
  decisions in the reconciliation note at the top remain.
- **Depends on:** T01 … T15, T17
- **Module:** —
- **Files touched:** None; `tasks.md` updated with verification notes.
- **Constitutional checks:** Full checklist from `requirements.md` §7 confirmed in the PR.
- **Tests:** The Testing Plan below, executed end to end.
- **Done when:** Every acceptance criterion in `requirements.md` §6 is demonstrated, including the negative
  ones (no `user_email` on success, no MDC crossover, no notification duplicate).
- **Verification:** Recorded per criterion in this file.

### ENH-LOGGING-STANDARDIZATION-001-T17 — REST v2 controllers propagate their errors

- **Status:** Done, 2026-10-28. Batch 1 and batch 2 each closed on Reviewer PASS at attempt 2 (see `execution.md`).
- **Added:** 2026-10-27, from the T16 QA pass; approved by the user (`requirements.md` §9).
- **Depends on:** T02, T11
- **Module:** marlo-web
- **Files touched:** the `catch` blocks of `rest/controller/v2/controllist/` that log an error and do not propagate
  it. Batch 1, the controllers: `ProjectPage`, `Expenditures`, `ExpectedStudies`, `ExpectedStudiesOther` (×2),
  `ParticipantsCapDev`, `Policies`, `ProgressTowards`, `StatusPlannedOutcomes`, plus the item classes their requests
  reach where a hidden failure needed validating (`ProjectPageItem`, `ExpendituresItem`, `ExpectedStudiesItem`,
  `ExpectedStudiesOtherItem`, `ParticipantsCapDevItem`, `PolicyItem`, `ProgressTowardsItem`,
  `StatusPlannedOutcomesItem`; added 2026-10-27 during batch 1). Batch 2, the item classes:
  `items/Deliverables/DeliverablesItem` (×4), `items/Deliverables/DeliverablesWOSItem`.
- **Constitutional checks:** REST error handling stays centralized in `rest/errors/ExceptionTranslator` (ADR-8); never
  expose a stack trace to the client; the `ErrorDTO` shape is unchanged. A successful response MUST NOT change. No
  change may introduce an exception that is not already thrown today: every value the changed code reads is
  validated (null receivers, `get(0)` on an empty list, unboxing of a null `Long`), and a `catch` is removed only
  after reading what its method returns on failure and what its callers expect.
- **Tests:**
  - Unit, per changed endpoint: a valid request returns the same status and body as before; an invalid or unknown
    identifier now reaches `ExceptionTranslator` and answers its status (400 for a field validation error, 404 for
    not found, 500 for anything else) with exactly one log event carrying `status_code`.
- **Done when:**
  - No `catch` in the REST v2 layer logs an error and returns `null` or an empty answer the caller cannot tell from
    "no data" (FN-006/FN-009 criterion), except fallbacks that are legitimate by design, each documented in place.
  - Successful responses are unchanged, verified per endpoint.
- **Verification:** clean compile and full suite with `-am`; Checkstyle delta 0; for each changed endpoint, the
  unit test above, and a falsifier run showing the test fails against the old `catch`.

## 4. Dependency Graph

```
T01 (delete aspect) ────┐
T02 (REST handlers) ────┼──────────────────────────► T13 (notification)
T03 (log.folder) ───────┤                                  ▲
T04 (environment) ──────┴─► T05 (LogContext listener)       │
                                └─► T06 (user_id)           │
                                      └─► T07 (name/email)  │
                                            └─► T08 (JSON appender) ──┘
                                                  └─► T09 (save chain)
                                                        ├─► T10 (auth)
                                                        ├─► T11 (filters + REST)
                                                        └─► T12 (MicroserviceReportAction)
                                                              └─► T14 (Checkstyle + suppressions)
                                                                    └─► T15 (ai-context)
                                                                          └─► T16 (QA pass) ◄── T17 (REST errors)
```

T03 and T04 are independent and can run in parallel with anything. T01 and T02 are formally independent but
should land together or T02 first: T01 deletes the only other component that could log a REST error, and T02 is
what replaces it (ADR-8). T14 must come after T09–T12 or its suppressions file is stale the moment it lands.
T08 must come after T05–T07, or the JSON ships with empty context fields and reads as a regression.

## 5. Testing Plan

### Unit

- `LogEnvironmentDefiner.resolve()`: each profile maps to its environment; unknown profile yields a safe
  default, never null (T04).
- `LogContext`: the context is cleared at the end of every request, even when the chain throws (T05; the
  `LoggingContextFilter` first planned was replaced by this listener on 2026-10-06).
- `MarloMdcJsonProvider`: `status_code` and `user_id` are written as numbers; `user_name`/`user_email` are
  written when `status_code` is 400 or above and omitted otherwise, including when `status_code` is absent
  entirely; an unparseable `status_code` is treated as absent and does not throw (T08).
- Existing `marlo-data` unit tests stay green through T09–T10; the cleanup must not touch behaviour.

### Integration

Run locally with `scripts/run-marlo-java17.sh` under `dev`, `log.json=true`:

1. Log in, open a project section, call an `/api/*` endpoint.
2. `cat marlo-json-dev.log | jq -e .` — every line parses. Assert with `jq` that `request_id`, `level`,
   `environment`, `tool_name` and `user_id` are present on each.
3. All events of one request share one `request_id`; an anonymous request carries **no** `user_id`.
4. A REST call with a non-existent id emits exactly one event with `status_code: 404`. Today it emits none.
5. An unhandled Struts exception emits `status_code: 500` with `user_name`/`user_email` present — and both are
   **absent** on the successful requests from step 1.
6. `jq -e 'select(.status_code >= 500)'` selects the 500 events with no `tonumber` cast, and
   `grep -c '"status_code":"'` returns 0 — the field is a number, not a quoted string.
7. `marlo-dev.log` is unchanged in shape (NF-001).
8. A code path fixed in T09–T12 puts its trace in `stack_trace` instead of on `System.err`.
9. The same fault twice sends one mail, carrying a `request_id` that locates the event.
10. `log.json=false` writes no JSON file and leaves the text log working.

### Regression (manual, QA team)

- Login, logout and session expiry — T06, T07 and T10 all touch the authentication path.
- One save in each of Project Description, Deliverables and Innovations — T09 touches the save chain and the
  `ProjectInnovation*ManagerImpl` classes.
- The v2 REST endpoints touched by T11: responses must be byte-for-byte unchanged.
- The report queue flow in `MicroserviceReportAction` (T12).
- Confirm the support mailbox still receives exception notifications, and that they are not duplicated.

### Non-functional

- Log volume of an identical `dev` session before and after T01, to prove the aspect fix did not turn into a
  flood (design §12).
- Every event is now written twice, once per format. Compare page render time on a warm Tomcat before and
  after T08; if the second write is material, wrap `FILE-JSON` in an `AsyncAppender` — that does not change
  the schema.
- Two concurrent users driving the app for several minutes, then inspect for MDC crossover. This is the check
  that does not reproduce single-user.

### Accessibility

Not applicable — no user-facing surface. No FTL, macro, JS or i18n change (design §5).

## 6. Operational Steps

### Migration deploy

Not applicable — no Flyway migration and no schema change (design §3). Nothing appears in
`flyway_schema_history`.

### Specificity rollout

Not applicable — the change ships unconditionally for all Global Units. Enablement is per environment through
`log.json`, an operational property, not a `parameters` / `custom_parameters` row (design §9).

### BI / AI coordination

Not applicable — no column, DTO or endpoint changes, so no Bronze refresh and no AI-service contract is
affected.

### Configuration changes

- `log.json` added per environment. Default it to `true` on `dev` and `test`; enable on production after the
  first clean run there.
- `marlo.environment` is **optional** and only needed where one profile serves two machines (T04).
- Production values live in a gitignored `marlo-pro.properties` this repository cannot see. The JSON appender
  writes to the same `log.folder` as the existing text appender, so if one works the other does.
- Disk: a second rolling file with the same 30-day retention. Confirm headroom on the production log volume
  before enabling.

### Backups

Not applicable to the data — nothing is persisted. Normal deploy-time DB backup verification still applies as
part of the release process.

### Notifications

- Slack `#marlo-deploys` on Jenkins success/failure, existing convention.
- Tell MARLO Support before enabling on production that the exception mails now carry a `request_id` and a
  `status_code`, and that repeats are collapsed — otherwise a drop in mail volume reads as a broken alert.
- **No external team is on the critical path.** The Promtail target, Loki retention, dashboards and the
  cross-tool field-name agreement are out of scope (`requirements.md` §4); a handoff note may be sent, and
  nothing here waits on a reply.

## 7. Rollback Plan

### Code

- Revert the merge commit on `staging`; re-deploy the previous artefact via Jenkins.
- Per phase, the revert is independent: T08 alone removes the JSON output and leaves T01–T07 in place, which
  are all fixes to already-broken behaviour and are worth keeping on their own.

### Data

Nothing to roll back — no migration, no column, no row written (design §3, §14).

### Specificity

Not applicable. The equivalent instant off switch is `log.json=false`, which stops the JSON output and leaves
the text log working, so the fallback is today's behaviour rather than no logging.

## 8. Definition of Done

- [ ] Every acceptance criterion in `requirements.md` §6 verified, negative cases included.
- [ ] Every item in the `requirements.md` §7 constitutional checklist confirmed in the PR.
- [ ] Clean recompile green: `clean-compile.sh` reports ~2,403 files in `marlo-data` and ~1,043 in `marlo-web`.
      A materially lower `marlo-web` count means Maven reused stale classes and the run proves nothing.
- [ ] `checkstyle.sh --baseline` shows no new violations on any touched file.
- [ ] The new Checkstyle rules reject a fresh `printStackTrace()` and stay silent on the suppressed backlog.
- [ ] Anti-pattern counts reduced against the T02 baseline in the critical paths, with the remaining
      `action/summaries` and `utils` backlog explicitly listed as deferred.
- [ ] No CSS/JS touched, so no cache-busting bump applies — stated rather than assumed.
- [ ] MDC crossover test run with two users and recorded as passed.
- [ ] Documentation: this `tasks.md` has verification notes on every task;
      `reports/ai-context/logging-standard.md` published; `detailed-design.md` deliberately unchanged, with the
      reason recorded (design ADR-6).
- [ ] Merged to `staging`.
- [ ] Promoted to `main` via the release pipeline.
- [ ] Production run confirmed: JSON file present, parsing, rotating, and the support mailbox receiving
      deduplicated notifications.
