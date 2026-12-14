/*****************************************************************
 * This file is part of Managing Agricultural Research for Learning &
 * Outcomes Platform (MARLO).
 * MARLO is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * at your option) any later version.
 * MARLO is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License
 * along with MARLO. If not, see <http://www.gnu.org/licenses/>.
 *****************************************************************/

package org.cgiar.ccafs.marlo.action.superadmin;

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.action.json.superadmin.EditPartnerRequestAction;
import org.cgiar.ccafs.marlo.action.json.superadmin.RejectPartnerRequestAction;
import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitManager;
import org.cgiar.ccafs.marlo.data.manager.InstitutionTypeManager;
import org.cgiar.ccafs.marlo.data.manager.LocElementManager;
import org.cgiar.ccafs.marlo.data.manager.PartnerRequestManager;
import org.cgiar.ccafs.marlo.data.manager.RoleManager;
import org.cgiar.ccafs.marlo.data.model.CountryOfficePOJO;
import org.cgiar.ccafs.marlo.data.model.CustomParameter;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.Institution;
import org.cgiar.ccafs.marlo.data.model.LocElement;
import org.cgiar.ccafs.marlo.data.model.Parameter;
import org.cgiar.ccafs.marlo.data.model.PartnerRequest;
import org.cgiar.ccafs.marlo.data.model.PartnerRequestOutcome;
import org.cgiar.ccafs.marlo.data.model.PartnerRequestOutcome.Status;
import org.cgiar.ccafs.marlo.data.model.ReviewerScope;
import org.cgiar.ccafs.marlo.data.model.User;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles.EnvelopeConfig;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles.RecordingSendMail;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles.Sent;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import javax.servlet.http.HttpServletRequest;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * CHG-PARTREQ-001-T03: the POST guard and the email rules of the review actions of {@link PartnerRequestAction}
 * (SEC-002, FN-004, FN-005, FN-008, FN-010, OPS-001). The manager is a recording double: a test asserts how many
 * times it was called and with which arguments, so a guard that never reaches it cannot pass as a decision that
 * worked. The mail sender records the arguments of every send.
 */
public class PartnerRequestReviewGuardTest {

  private static final String NOTIFY = "notify@unit.test";
  private static final String APPROVER = "approver@unit.test";
  private static final String CDN = "https://cdn.test";
  private static final long INSTITUTION_ID = 500L;

  /** The partner request manager: every call recorded as "method(args)", answers from the scenario by method name. */
  private static final class ManagerDouble {

    final List<String> calls = new ArrayList<>();
    final List<Object[]> arguments = new ArrayList<>();
    final Map<String, Function<Object[], Object>> answers = new HashMap<>();

    PartnerRequestManager proxy() {
      return (PartnerRequestManager) Proxy.newProxyInstance(PartnerRequestManager.class.getClassLoader(),
        new Class<?>[] {PartnerRequestManager.class}, (proxy, method, args) -> {
          this.calls.add(method.getName());
          this.arguments.add(args);
          Function<Object[], Object> answer = this.answers.get(method.getName());
          if (answer == null) {
            throw new UnsupportedOperationException("PartnerRequestManager." + method.getName());
          }
          return answer.apply(args);
        });
    }
  }

  /** The action with everything session-bound answered by the scenario. */
  private final class DrivenAction extends PartnerRequestAction {

    private static final long serialVersionUID = 1L;
    private final String httpMethod;
    private final Map<String, org.apache.struts2.dispatcher.Parameter> requestParameters;

    DrivenAction(PartnerRequestManager manager, GlobalUnitManager units, RecordingSendMail mail, String httpMethod,
      Map<String, org.apache.struts2.dispatcher.Parameter> requestParameters) {
      super(new EnvelopeConfig("pmu@unit.test", NOTIFY, "https://marlo.test"), manager, null,
        EmailSendDoubles.answering(InstitutionTypeManager.class, "findAll", args -> new ArrayList<>()),
        EmailSendDoubles.answering(LocElementManager.class, "findAll", args -> new ArrayList<>()), null, units, mail,
        PartnerRequestReviewGuardTest.this.roles());
      this.httpMethod = httpMethod;
      this.requestParameters = requestParameters;
    }

    @Override
    public boolean canAccessSuperAdmin() {
      return PartnerRequestReviewGuardTest.this.superAdmin;
    }

    @Override
    public String getBaseUrlCdn() {
      return CDN;
    }

    @Override
    public GlobalUnit getCurrentGlobalUnit() {
      return PartnerRequestReviewGuardTest.this.sessionUnit;
    }

    @Override
    public User getCurrentUser() {
      return user(9L, "Admin", APPROVER);
    }

    @Override
    public Map<String, org.apache.struts2.dispatcher.Parameter> getParameters() {
      return this.requestParameters;
    }

    @Override
    public HttpServletRequest getRequest() {
      return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
        new Class<?>[] {HttpServletRequest.class}, (proxy, method, args) -> {
          if (method.getName().equals("getMethod")) {
            return this.httpMethod;
          }
          throw new UnsupportedOperationException("HttpServletRequest." + method.getName());
        });
    }

    /** The namespace is the one the scenario names; a test never sets it through a request parameter. */
    @Override
    protected String invokedNamespace() {
      return PartnerRequestReviewGuardTest.this.namespace;
    }

    /** The messages are asserted by key: the texts of the page are the business of the page task. */
    @Override
    public String getText(String key) {
      return key;
    }

    /** The arguments the action hands to the message are kept, so a test reads what the action decided to show. */
    @Override
    public String getText(String key, String[] args) {
      PartnerRequestReviewGuardTest.this.textArguments.add(Arrays.asList(args));
      return key;
    }
  }

  private ManagerDouble manager;
  private RecordingSendMail mail;
  private Map<Long, GlobalUnit> units;
  private GlobalUnit unit;
  private Institution institution;
  private Logger actionLogger;
  private Logger editLogger;
  private Logger rejectLogger;
  private Level originalLevel;
  private Level editOriginalLevel;
  private Level rejectOriginalLevel;
  private ListAppender<ILoggingEvent> logged;
  // The scenario of the user: what the T01 query answers, the session unit, the namespace and the superadmin flag
  private Set<Long> administered;
  private final List<Long> roleQueries = new ArrayList<>();
  // When set, the role query throws it, as a database failure would (G4)
  private RuntimeException roleQueryFailure;
  private GlobalUnit sessionUnit;
  private String namespace;
  private boolean superAdmin;
  private final List<List<String>> textArguments = new ArrayList<>();

  /** The role manager: answers the units the scenario's user administers and records every user it was asked for. */
  private RoleManager roles() {
    return EmailSendDoubles.answering(RoleManager.class, "findAdministeredUnitIds", args -> {
      this.roleQueries.add((Long) args[0]);
      if (this.roleQueryFailure != null) {
        throw this.roleQueryFailure;
      }
      return new HashSet<>(this.administered);
    });
  }

  private static User user(Long id, String first, String email) {
    User user = new User();
    user.setId(id);
    user.setFirstName(first);
    user.setLastName("Test");
    user.setEmail(email);
    return user;
  }

  private static GlobalUnit unit(long id, boolean notificationsOn) {
    GlobalUnit unit = new GlobalUnit();
    unit.setId(id);
    unit.setAcronym("U" + id);
    if (notificationsOn) {
      unit.setCustomParameters(Collections.emptySet());
    } else {
      Parameter parameter = new Parameter();
      parameter.setKey(APConstants.CRP_EMAIL_NOTIFICATIONS);
      CustomParameter off = new CustomParameter();
      off.setParameter(parameter);
      off.setValue("false");
      unit.setCustomParameters(Collections.singleton(off));
    }
    return unit;
  }

  private static PartnerRequest request(long id, GlobalUnit unit, User creator, String country, String partnerName) {
    PartnerRequest request = new PartnerRequest();
    request.setId(id);
    request.setCrp(unit);
    request.setCreatedBy(creator);
    request.setPartnerName(partnerName);
    LocElement location = new LocElement();
    location.setName(country);
    request.setLocElement(location);
    return request;
  }

  @Before
  public void setUp() {
    this.manager = new ManagerDouble();
    this.manager.answers.put("findPendingForReview", args -> new ArrayList<PartnerRequest>());
    this.administered = new HashSet<>();
    this.roleQueries.clear();
    this.roleQueryFailure = null;
    this.sessionUnit = null;
    this.namespace = "/";
    this.superAdmin = false;
    this.textArguments.clear();
    this.mail = new RecordingSendMail();
    this.units = new HashMap<>();
    this.unit = unit(1L, true);
    this.units.put(1L, this.unit);
    this.units.put(2L, unit(2L, false));
    this.institution = new Institution();
    this.institution.setId(INSTITUTION_ID);
    this.institution.setAcronym("ACR");
    this.institution.setName("Acme Institute");
    this.actionLogger = (Logger) LoggerFactory.getLogger(PartnerRequestAction.class);
    this.originalLevel = this.actionLogger.getLevel();
    this.actionLogger.setLevel(Level.TRACE);
    this.logged = new ListAppender<>();
    this.logged.start();
    this.actionLogger.addAppender(this.logged);
    this.editLogger = (Logger) LoggerFactory.getLogger(EditPartnerRequestAction.class);
    this.editOriginalLevel = this.editLogger.getLevel();
    this.editLogger.setLevel(Level.TRACE);
    this.editLogger.addAppender(this.logged);
    this.rejectLogger = (Logger) LoggerFactory.getLogger(RejectPartnerRequestAction.class);
    this.rejectOriginalLevel = this.rejectLogger.getLevel();
    this.rejectLogger.setLevel(Level.TRACE);
    this.rejectLogger.addAppender(this.logged);
  }

  @After
  public void tearDown() {
    this.actionLogger.detachAppender(this.logged);
    this.actionLogger.setLevel(this.originalLevel);
    this.editLogger.detachAppender(this.logged);
    this.editLogger.setLevel(this.editOriginalLevel);
    this.rejectLogger.detachAppender(this.logged);
    this.rejectLogger.setLevel(this.rejectOriginalLevel);
  }

  /** The one logged line at the level that contains the needle; fails when there is none or more than one. */
  private String loggedLine(Level level, String needle) {
    List<String> matches = new ArrayList<>();
    for (ILoggingEvent event : this.logged.list) {
      if (event.getLevel() == level && event.getFormattedMessage().contains(needle)) {
        matches.add(event.getFormattedMessage());
      }
    }
    assertEquals("expected exactly one " + level + " line with '" + needle + "' in " + this.logged.list, 1,
      matches.size());
    return matches.get(0);
  }

  private DrivenAction action(String httpMethod) {
    return this.action(httpMethod, new HashMap<>());
  }

  private DrivenAction action(String httpMethod, Map<String, org.apache.struts2.dispatcher.Parameter> parameters) {
    GlobalUnitManager unitManager =
      EmailSendDoubles.answering(GlobalUnitManager.class, "getGlobalUnitById", args -> this.units.get(args[0]));
    return new DrivenAction(this.manager.proxy(), unitManager, this.mail, httpMethod, parameters);
  }

  private static CountryOfficePOJO officeSelection(Institution institution, String ids) {
    CountryOfficePOJO selection = new CountryOfficePOJO();
    selection.setInstitution(institution);
    selection.setIds(ids);
    return selection;
  }

  private static Map<String, org.apache.struts2.dispatcher.Parameter> parameters(String justification,
    String notify) {
    Map<String, org.apache.struts2.dispatcher.Parameter> parameters = new HashMap<>();
    parameters.put(APConstants.JUSTIFICATION_REQUEST,
      new org.apache.struts2.dispatcher.Parameter.Request(APConstants.JUSTIFICATION_REQUEST, justification));
    parameters.put(APConstants.PARTNER_REQUEST_SEND_NOTIFICATION,
      new org.apache.struts2.dispatcher.Parameter.Request(APConstants.PARTNER_REQUEST_SEND_NOTIFICATION, notify));
    return parameters;
  }

  private static void assertAllStrings(Map<String, String> outcomes) {
    for (Object value : ((Map<?, ?>) outcomes).values()) {
      assertTrue("outcomes must hold strings only, but held " + value.getClass(), value instanceof String);
    }
  }

  // ---- A GET writes nothing (SEC-002) ------------------------------------------------------------------------

  @Test
  public void testGetToAddPartnerNeverReachesTheManager() {
    DrivenAction action = this.action("GET");
    action.setRequestID(20L);

    assertEquals("success", action.addPartner());

    assertEquals("the manager must not be called on a GET", Collections.emptyList(), this.manager.calls);
    assertEquals("notAllowed", action.getOutcome());
    assertEquals(Arrays.asList("marloRequestInstitution.ui.outcome.notAllowed"),
      new ArrayList<>(action.getActionErrors()));
    assertTrue("a GET must not send mail", this.mail.sent.isEmpty());
  }

  @Test
  public void testGetToTheOfficeActionsNeverReachesTheManager() {
    DrivenAction accept = this.action("GET");
    accept.setCountryOfficePOJO(officeSelection(this.institution, "31,32"));
    assertEquals("success", accept.addCountryOffices());

    DrivenAction reject = this.action("GET", parameters("No reason", "true"));
    reject.setCountryOfficePOJO(officeSelection(this.institution, "31,32"));
    assertEquals("success", reject.rejectCountryOffices());

    assertEquals("the manager must not be called on a GET", Collections.emptyList(), this.manager.calls);
    for (DrivenAction action : Arrays.asList(accept, reject)) {
      assertFalse(action.isSuccess());
      assertEquals("notAllowed", action.getOutcome());
      assertTrue(action.getOutcomes().isEmpty());
    }
    assertTrue("a GET must not send mail", this.mail.sent.isEmpty());
  }

  // ---- Accept partner: one email, only for DONE (FN-004, FN-005) ---------------------------------------------

  @Test
  public void testAlreadyHandledAcceptSendsNoEmailAndTellsTheSuperadmin() {
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    this.manager.answers.put("acceptPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.ALREADY_HANDLED, copy, null));
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    assertEquals("success", action.addPartner());

    assertEquals(Arrays.asList("acceptPartnerRequest"), this.manager.calls);
    assertEquals("the manager must receive the id of the page", 20L, this.manager.arguments.get(0)[0]);
    assertEquals("alreadyHandled", action.getOutcome());
    assertEquals(Arrays.asList("marloRequestInstitution.ui.outcome.alreadyHandled"),
      new ArrayList<>(action.getActionErrors()));
    assertTrue("a request that was already handled must not be mailed again", this.mail.sent.isEmpty());
  }

  @Test
  public void testAcceptedPartnerMailsTheRequesterOnceWithTheNewInstitutionName() {
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    this.manager.answers.put("acceptPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.DONE, copy, this.institution));
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    assertEquals("success", action.addPartner());

    assertEquals("done", action.getOutcome());
    assertEquals(Arrays.asList("marloRequestInstitution.ui.outcome.done"),
      new ArrayList<>(action.getActionMessages()));
    assertEquals(1, this.mail.sent.size());
    Sent sent = this.mail.sent.get(0);
    assertEquals("ana@unit.test", sent.to);
    assertEquals(APPROVER, sent.cc);
    assertEquals(NOTIFY, sent.bcc);
    assertEquals("[MARLO] Partner verification - Approved Acme Seeds Ltd", sent.subject);
    assertTrue(sent.body, sent.body.contains("Dear Ana,"));
    assertTrue(sent.body, sent.body.contains("ACR - Acme Institute"));
    assertTrue(sent.html);
  }

  @Test
  public void testExternalRequesterIsMailedAndTheCreatorIsCopied() {
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    copy.setExternalUserMail("clarisa@external.test");
    copy.setExternalUserName("Clara");
    this.manager.answers.put("acceptPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.DONE, copy, this.institution));
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    action.addPartner();

    assertEquals(1, this.mail.sent.size());
    Sent sent = this.mail.sent.get(0);
    assertEquals("clarisa@external.test", sent.to);
    assertEquals(APPROVER + ", ana@unit.test", sent.cc);
    assertTrue(sent.body, sent.body.contains("Dear Clara,"));
  }

  @Test
  public void testSwitchOffSendsNothingEvenWhenTheDecisionWasApplied() {
    PartnerRequest copy = request(20L, this.units.get(2L), user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme");
    this.manager.answers.put("acceptPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.DONE, copy, this.institution));
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    action.addPartner();

    assertEquals(Arrays.asList("acceptPartnerRequest"), this.manager.calls);
    assertEquals("done", action.getOutcome());
    assertTrue("the unit's notification switch is off", this.mail.sent.isEmpty());
  }

  @Test
  public void testAcceptThatThrowsIsReportedAsFailedAndSendsNothing() {
    this.manager.answers.put("acceptPartnerRequest", args -> {
      throw new IllegalStateException("copy has no country");
    });
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    assertEquals("success", action.addPartner());

    assertEquals(Arrays.asList("acceptPartnerRequest"), this.manager.calls);
    assertEquals("failed", action.getOutcome());
    assertEquals(Arrays.asList("marloRequestInstitution.ui.outcome.failed"),
      new ArrayList<>(action.getActionErrors()));
    assertTrue(this.mail.sent.isEmpty());
  }

  // ---- Offices (FN-008) --------------------------------------------------------------------------------------

  private List<PartnerRequestOutcome> officeResults() {
    PartnerRequest done = request(31L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "x");
    PartnerRequest skipped = request(32L, this.unit, user(12L, "Bruno", "bruno@unit.test"), "Ghana", "x");
    PartnerRequest handled = request(33L, this.unit, user(13L, "Carla", "carla@unit.test"), "Peru", "x");
    return Arrays.asList(new PartnerRequestOutcome(31L, Status.DONE, done, this.institution),
      new PartnerRequestOutcome(32L, Status.SKIPPED_EXISTING, skipped, this.institution),
      new PartnerRequestOutcome(33L, Status.ALREADY_HANDLED, handled, null),
      new PartnerRequestOutcome(34L, Status.NOT_FOUND, null, null));
  }

  @Test
  public void testAcceptOfficesMailsDoneAndSkippedExistingRequestersOnlyAndPublishesStrings() {
    this.manager.answers.put("acceptOfficeRequests", args -> this.officeResults());
    DrivenAction action = this.action("POST");
    action.setCountryOfficePOJO(officeSelection(this.institution, "31, 32,33,34"));

    assertEquals("success", action.addCountryOffices());

    assertEquals(Arrays.asList("acceptOfficeRequests"), this.manager.calls);
    assertEquals(Arrays.asList(31L, 32L, 33L, 34L), this.manager.arguments.get(0)[0]);
    assertEquals(INSTITUTION_ID, this.manager.arguments.get(0)[1]);
    assertAllStrings(action.getOutcomes());
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("31", "done");
    expected.put("32", "skippedExisting");
    expected.put("33", "alreadyHandled");
    expected.put("34", "notFound");
    assertEquals(expected, action.getOutcomes());
    assertEquals("done", action.getOutcome());
    assertTrue(action.isSuccess());

    assertEquals("one email per notified requester, none for the refused ones", 2, this.mail.sent.size());
    Sent first = this.mail.sent.get(0);
    Sent second = this.mail.sent.get(1);
    assertEquals("ana@unit.test", first.to);
    assertEquals("bruno@unit.test", second.to);
    for (Sent sent : this.mail.sent) {
      assertEquals(APPROVER, sent.cc);
      assertEquals(NOTIFY, sent.bcc);
      assertEquals("[MARLO] Country office(s) verification - Approved ACR - Acme Institute", sent.subject);
      assertFalse("Ghana was already there, so it is not announced as added", sent.body.contains("Kenya, Ghana"));
      assertTrue(sent.body, sent.body.contains("as you requested:</p><p style=\"margin:0 0 16px 0;padding:12px 16px;"
        + "border-left:3px solid #0B7AA3;background-color:#FFFFFF;word-break:break-word;overflow-wrap:anywhere;\">"
        + "Kenya</p>"));
      assertTrue(sent.body, sent.body.contains("already registered in MARLO, so no change was needed:</p><p style=\""
        + "margin:0 0 16px 0;padding:12px 16px;border-left:3px solid #D9D9D9;background-color:#FFFFFF;"
        + "word-break:break-word;overflow-wrap:anywhere;\">Ghana</p>"));
      assertFalse("the refused request's country is not announced", sent.body.contains("Peru"));
    }
    assertTrue(first.body, first.body.contains("Dear Ana,"));
    assertTrue(second.body, second.body.contains("Dear Bruno,"));
  }

  @Test
  public void testAcceptOfficesThatAddsNothingSaysAlreadyRegisteredInsteadOfApproved() {
    PartnerRequest skipped = request(32L, this.unit, user(12L, "Bruno", "bruno@unit.test"), "Ghana", "x");
    this.manager.answers.put("acceptOfficeRequests",
      args -> Arrays.asList(new PartnerRequestOutcome(32L, Status.SKIPPED_EXISTING, skipped, this.institution)));
    DrivenAction action = this.action("POST");
    action.setCountryOfficePOJO(officeSelection(this.institution, "32"));

    assertEquals("success", action.addCountryOffices());

    assertEquals("skippedExisting", action.getOutcome());
    assertEquals(1, this.mail.sent.size());
    Sent sent = this.mail.sent.get(0);
    assertEquals("bruno@unit.test", sent.to);
    assertEquals("[MARLO] Country office(s) verification - Already registered ACR - Acme Institute", sent.subject);
    assertTrue(sent.body, sent.body.contains("were already registered in MARLO, so no change was needed:"));
    assertTrue(sent.body, sent.body.contains(">Ghana</p>"));
    assertFalse("nothing was added, so the email must not say it was", sent.body.contains("We have added"));
  }

  @Test
  public void testAcceptOfficesThatThrowsPublishesFailedAndSendsNothing() {
    this.manager.answers.put("acceptOfficeRequests", args -> {
      throw new IllegalStateException("boom");
    });
    DrivenAction action = this.action("POST");
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    assertEquals("success", action.addCountryOffices());

    assertEquals(Arrays.asList("acceptOfficeRequests"), this.manager.calls);
    assertFalse(action.isSuccess());
    assertEquals("failed", action.getOutcome());
    assertTrue(action.getOutcomes().isEmpty());
    assertTrue(this.mail.sent.isEmpty());
  }

  @Test
  public void testMissingSelectionIsCheckedBeforeAnythingIsUsed() {
    DrivenAction withoutSelection = this.action("POST");
    assertEquals("success", withoutSelection.addCountryOffices());

    DrivenAction withoutInstitution = this.action("POST", parameters("Reason", "true"));
    withoutInstitution.setCountryOfficePOJO(officeSelection(null, "31"));
    assertEquals("success", withoutInstitution.rejectCountryOffices());

    assertEquals("nothing to decide, so the manager is not called", Collections.emptyList(), this.manager.calls);
    for (DrivenAction action : Arrays.asList(withoutSelection, withoutInstitution)) {
      assertFalse(action.isSuccess());
      assertEquals("failed", action.getOutcome());
    }
    assertTrue(this.mail.sent.isEmpty());
  }

  @Test
  public void testRejectOfficesPassesTheJustificationAndUserAndMailsOnlyWhenAsked() {
    PartnerRequest done = request(31L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "x");
    this.manager.answers.put("rejectOfficeRequests",
      args -> Arrays.asList(new PartnerRequestOutcome(31L, Status.DONE, done, this.institution)));

    DrivenAction quiet = this.action("POST", parameters("Not a real office", "false"));
    quiet.setCountryOfficePOJO(officeSelection(this.institution, "31"));
    quiet.rejectCountryOffices();
    assertTrue("no notification was asked for", this.mail.sent.isEmpty());

    DrivenAction notifying = this.action("POST", parameters("Not a real office", "true"));
    notifying.setCountryOfficePOJO(officeSelection(this.institution, "31"));
    notifying.rejectCountryOffices();

    assertEquals(Arrays.asList("rejectOfficeRequests", "rejectOfficeRequests"), this.manager.calls);
    Object[] args = this.manager.arguments.get(1);
    assertEquals(Arrays.asList(31L), args[0]);
    assertEquals(INSTITUTION_ID, args[1]);
    assertEquals("Not a real office", args[2]);
    assertEquals(9L, ((User) args[3]).getId().longValue());
    assertEquals("done", notifying.getOutcome());
    assertEquals(1, this.mail.sent.size());
    Sent sent = this.mail.sent.get(0);
    assertEquals("ana@unit.test", sent.to);
    assertEquals("[MARLO] Country office(s) verification - Rejected ACR - Acme Institute", sent.subject);
    assertTrue(sent.body, sent.body.contains("Not a real office"));
    assertTrue(sent.body, sent.body.contains("Kenya"));
  }

  @Test
  public void testRejectOfficesRefusedByTheManagerSendsNothing() {
    PartnerRequest handled = request(31L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "x");
    this.manager.answers.put("rejectOfficeRequests",
      args -> Arrays.asList(new PartnerRequestOutcome(31L, Status.ALREADY_HANDLED, handled, null)));
    DrivenAction action = this.action("POST", parameters("Reason", "true"));
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    action.rejectCountryOffices();

    assertEquals(Arrays.asList("rejectOfficeRequests"), this.manager.calls);
    assertEquals("alreadyHandled", action.getOutcome());
    assertFalse("nothing was applied", action.isSuccess());
    assertTrue(this.mail.sent.isEmpty());
  }

  // ---- Failure lines name the action and the request ids (OPS-001) -------------------------------------------

  @Test
  public void testFailedAcceptOfficesLogsTheActionTheRequestIdsAndTheInstitution() {
    this.manager.answers.put("acceptOfficeRequests", args -> {
      throw new IllegalStateException("boom");
    });
    DrivenAction action = this.action("POST");
    action.setCountryOfficePOJO(officeSelection(this.institution, "31, 32"));

    action.addCountryOffices();

    assertEquals(Arrays.asList("acceptOfficeRequests"), this.manager.calls);
    assertEquals("failed", action.getOutcome());
    assertEquals("addCountryOffices: could not accept the office requests 31, 32 of institution 500",
      this.loggedLine(Level.ERROR, "addCountryOffices"));
  }

  @Test
  public void testFailedRejectOfficesLogsTheActionTheRequestIdsAndTheInstitution() {
    this.manager.answers.put("rejectOfficeRequests", args -> {
      throw new IllegalStateException("boom");
    });
    DrivenAction action = this.action("POST", parameters("Reason", "true"));
    action.setCountryOfficePOJO(officeSelection(this.institution, "31,32"));

    action.rejectCountryOffices();

    assertEquals(Arrays.asList("rejectOfficeRequests"), this.manager.calls);
    assertEquals("failed", action.getOutcome());
    assertEquals("rejectCountryOffices: could not reject the office requests 31,32 of institution 500",
      this.loggedLine(Level.ERROR, "rejectCountryOffices"));
  }

  @Test
  public void testUnparsableIdsAreLoggedRawWithoutLineBreaks() {
    DrivenAction action = this.action("POST");
    action.setCountryOfficePOJO(officeSelection(this.institution, "31,x\nFAKE"));

    action.addCountryOffices();

    assertTrue("the manager is not reached when the ids cannot be read", this.manager.calls.isEmpty());
    assertEquals("failed", action.getOutcome());
    assertEquals("addCountryOffices: could not accept the office requests 31,x FAKE of institution 500",
      this.loggedLine(Level.ERROR, "addCountryOffices"));
  }

  @Test
  public void testMissingInstitutionWarningNamesTheActionAndTheIdsThatWereSent() {
    DrivenAction action = this.action("POST", parameters("Reason", "true"));
    action.setCountryOfficePOJO(officeSelection(null, "31"));

    action.rejectCountryOffices();

    assertEquals("rejectCountryOffices: nothing decided, the posted selection has no institution (request ids 31)",
      this.loggedLine(Level.WARN, "rejectCountryOffices"));
  }

  @Test
  public void testManagerReturningNoOutcomeIsReportedAsFailed() {
    this.manager.answers.put("acceptPartnerRequest", args -> null);
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    assertEquals("success", action.addPartner());

    assertEquals("failed", action.getOutcome());
    assertTrue(this.mail.sent.isEmpty());
    this.loggedLine(Level.ERROR, "Could not accept partner request 20");
  }

  @Test
  public void testExternalRequesterWithoutNameIsGreetedByTheCreatorsFirstName() {
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    copy.setExternalUserMail("clarisa@external.test");
    this.manager.answers.put("acceptPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.DONE, copy, this.institution));
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    action.addPartner();

    assertEquals(1, this.mail.sent.size());
    assertTrue(this.mail.sent.get(0).body, this.mail.sent.get(0).body.contains("Dear Ana,"));
  }

  // ---- Edit and reject JSON actions (CHG-PARTREQ-001-T05: FN-006, FN-007, SEC-002, OPS-001) -------------------------

  private static HttpServletRequest requestOf(String httpMethod) {
    return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
      new Class<?>[] {HttpServletRequest.class}, (proxy, method, args) -> {
        if (method.getName().equals("getMethod")) {
          return httpMethod;
        }
        throw new UnsupportedOperationException("HttpServletRequest." + method.getName());
      });
  }

  /** The posted fields of the review page, one value per name. */
  private static Map<String, org.apache.struts2.dispatcher.Parameter> posted(String... namesAndValues) {
    Map<String, org.apache.struts2.dispatcher.Parameter> parameters = new HashMap<>();
    for (int i = 0; i < namesAndValues.length; i += 2) {
      parameters.put(namesAndValues[i],
        new org.apache.struts2.dispatcher.Parameter.Request(namesAndValues[i], namesAndValues[i + 1]));
    }
    return parameters;
  }

  private static Map<String, org.apache.struts2.dispatcher.Parameter> editFields(String requestId) {
    return posted(APConstants.PARTNER_REQUEST_ID, requestId, APConstants.INSTITUTION_NAME, " New Name ",
      "institutionAcronym", "NN", "institutionWebPage", "https://new.test", APConstants.INSTITUTION_TYPE_REQUEST_ID,
      "7", APConstants.COUNTRY_REQUEST_ID, "KE", APConstants.JUSTIFICATION_REQUEST, "Fixed the name");
  }

  private static Map<String, org.apache.struts2.dispatcher.Parameter> rejectFields(String requestId,
    String notify) {
    return posted(APConstants.PARTNER_REQUEST_ID, requestId, APConstants.JUSTIFICATION_REQUEST, "Not an institution",
      APConstants.PARTNER_REQUEST_SEND_NOTIFICATION, notify);
  }

  private final class DrivenEdit extends EditPartnerRequestAction {

    private static final long serialVersionUID = 1L;
    private final String httpMethod;
    private final Map<String, org.apache.struts2.dispatcher.Parameter> requestParameters;

    DrivenEdit(String httpMethod, Map<String, org.apache.struts2.dispatcher.Parameter> requestParameters) {
      super(new EnvelopeConfig("pmu@unit.test", NOTIFY, "https://marlo.test"),
        PartnerRequestReviewGuardTest.this.manager.proxy(),
        EmailSendDoubles.answering(InstitutionTypeManager.class, "none", args -> null),
        EmailSendDoubles.answering(LocElementManager.class, "none", args -> null),
        PartnerRequestReviewGuardTest.this.roles());
      this.httpMethod = httpMethod;
      this.requestParameters = requestParameters;
    }

    @Override
    public boolean canAccessSuperAdmin() {
      return PartnerRequestReviewGuardTest.this.superAdmin;
    }

    @Override
    public User getCurrentUser() {
      return user(9L, "Admin", APPROVER);
    }

    @Override
    public Map<String, org.apache.struts2.dispatcher.Parameter> getParameters() {
      return this.requestParameters;
    }

    @Override
    public HttpServletRequest getRequest() {
      return requestOf(this.httpMethod);
    }
  }

  private final class DrivenReject extends RejectPartnerRequestAction {

    private static final long serialVersionUID = 1L;
    private final String httpMethod;
    private final Map<String, org.apache.struts2.dispatcher.Parameter> requestParameters;

    DrivenReject(String httpMethod, Map<String, org.apache.struts2.dispatcher.Parameter> requestParameters) {
      super(new EnvelopeConfig("pmu@unit.test", NOTIFY, "https://marlo.test"),
        PartnerRequestReviewGuardTest.this.manager.proxy(),
        EmailSendDoubles.answering(GlobalUnitManager.class, "getGlobalUnitById",
          args -> PartnerRequestReviewGuardTest.this.units.get(args[0])),
        PartnerRequestReviewGuardTest.this.mail, PartnerRequestReviewGuardTest.this.roles());
      this.httpMethod = httpMethod;
      this.requestParameters = requestParameters;
    }

    @Override
    public boolean canAccessSuperAdmin() {
      return PartnerRequestReviewGuardTest.this.superAdmin;
    }

    @Override
    public String getBaseUrlCdn() {
      return CDN;
    }

    @Override
    public User getCurrentUser() {
      return user(9L, "Admin", APPROVER);
    }

    @Override
    public Map<String, org.apache.struts2.dispatcher.Parameter> getParameters() {
      return this.requestParameters;
    }

    @Override
    public HttpServletRequest getRequest() {
      return requestOf(this.httpMethod);
    }
  }

  private void answerReject(Status status) {
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    this.manager.answers.put("rejectPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], status, copy, null));
  }

  @Test
  public void testGetToEditAndRejectNeverReachesTheManager() throws Exception {
    DrivenEdit edit = new DrivenEdit("GET", editFields("20"));
    edit.prepare();
    assertEquals("success", edit.execute());

    DrivenReject reject = new DrivenReject("GET", rejectFields("20", "true"));
    reject.prepare();
    assertEquals("success", reject.execute());

    assertEquals("the manager must not be called on a GET", Collections.emptyList(), this.manager.calls);
    assertFalse(edit.isSuccess());
    assertEquals("notAllowed", edit.getOutcome());
    assertFalse(reject.isSuccess());
    assertEquals("notAllowed", reject.getOutcome());
    assertTrue("a GET must not send mail", this.mail.sent.isEmpty());
    this.loggedLine(Level.WARN, "editPartnerRequest refused for request 20: not an HTTP POST");
    this.loggedLine(Level.WARN, "rejectPartnerRequest refused for request 20: not an HTTP POST");
  }

  @Test
  public void testEditPassesThePostedFieldsToTheManagerAndReportsDone() throws Exception {
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    this.manager.answers.put("editPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.DONE, copy, null));
    this.administered.add(1L);
    DrivenEdit edit = new DrivenEdit("POST", editFields("20"));
    edit.prepare();

    assertEquals("success", edit.execute());

    assertEquals(Arrays.asList("editPartnerRequest"), this.manager.calls);
    Object[] passed = this.manager.arguments.get(0);
    assertEquals(Arrays.<Object>asList(20L, "New Name", "NN", "https://new.test", 7L, "KE", "Fixed the name"),
      Arrays.asList(passed).subList(0, 7));
    assertUnits(passed[7], 1L);
    assertTrue(edit.isSuccess());
    assertEquals("done", edit.getOutcome());
  }

  @Test
  public void testEditOfARequestThatIsNoLongerPendingReportsAlreadyHandled() throws Exception {
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    this.manager.answers.put("editPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.ALREADY_HANDLED, copy, null));
    DrivenEdit edit = new DrivenEdit("POST", editFields("20"));
    edit.prepare();

    assertEquals("success", edit.execute());

    assertEquals("the manager decides, once", Arrays.asList("editPartnerRequest"), this.manager.calls);
    assertEquals("alreadyHandled", edit.getOutcome());
    assertFalse(edit.isSuccess());
    this.loggedLine(Level.WARN, "editPartnerRequest: request 20 was not edited: ALREADY_HANDLED");
  }

  @Test
  public void testEditThatThrowsIsReportedAsFailedAndLogged() throws Exception {
    this.manager.answers.put("editPartnerRequest", args -> {
      throw new IllegalStateException("db down");
    });
    DrivenEdit edit = new DrivenEdit("POST", editFields("20"));
    edit.prepare();

    assertEquals("success", edit.execute());

    assertEquals(Arrays.asList("editPartnerRequest"), this.manager.calls);
    assertEquals("failed", edit.getOutcome());
    assertFalse(edit.isSuccess());
    this.loggedLine(Level.ERROR, "editPartnerRequest: could not edit partner request 20");
  }

  @Test
  public void testRejectWithSendNotificationUncheckedSendsNothing() throws Exception {
    this.answerReject(Status.DONE);
    DrivenReject reject = new DrivenReject("POST", rejectFields("20", "false"));
    reject.prepare();

    assertEquals("success", reject.execute());

    assertEquals(Arrays.asList("rejectPartnerRequest"), this.manager.calls);
    assertEquals(20L, this.manager.arguments.get(0)[0]);
    assertEquals("Not an institution", this.manager.arguments.get(0)[1]);
    assertEquals(APPROVER, ((User) this.manager.arguments.get(0)[2]).getEmail());
    assertTrue(reject.isSuccess());
    assertEquals("done", reject.getOutcome());
    assertTrue("send notification was unchecked", this.mail.sent.isEmpty());
  }

  @Test
  public void testRejectWithSendNotificationMailsTheRequesterOnceWithTheJustification() throws Exception {
    this.answerReject(Status.DONE);
    DrivenReject reject = new DrivenReject("POST", rejectFields("20", "true"));
    reject.prepare();

    assertEquals("success", reject.execute());

    assertEquals(Arrays.asList("rejectPartnerRequest"), this.manager.calls);
    assertEquals(1, this.mail.sent.size());
    Sent sent = this.mail.sent.get(0);
    assertEquals("ana@unit.test", sent.to);
    assertEquals(APPROVER, sent.cc);
    assertEquals(NOTIFY, sent.bcc);
    assertEquals("[MARLO] Partner verification - Rejected Acme Seeds Ltd", sent.subject);
    assertTrue(sent.body, sent.body.contains("Dear Ana,"));
    assertTrue(sent.body, sent.body.contains("Not an institution"));
    assertTrue(sent.html);
  }

  @Test
  public void testRejectOfARequestAlreadyHandledSendsNoEmailEvenWhenAskedTo() throws Exception {
    this.answerReject(Status.ALREADY_HANDLED);
    DrivenReject reject = new DrivenReject("POST", rejectFields("20", "true"));
    reject.prepare();

    assertEquals("success", reject.execute());

    assertEquals(Arrays.asList("rejectPartnerRequest"), this.manager.calls);
    assertEquals("alreadyHandled", reject.getOutcome());
    assertFalse(reject.isSuccess());
    assertTrue("nothing was rejected, so nobody is told so", this.mail.sent.isEmpty());
  }

  @Test
  public void testRejectThatThrowsIsFailedLoggedWithoutTheRecipientAndSendsNothing() throws Exception {
    this.manager.answers.put("rejectPartnerRequest", args -> {
      throw new IllegalStateException("db down");
    });
    DrivenReject reject = new DrivenReject("POST", rejectFields("20", "true"));
    reject.prepare();

    assertEquals("success", reject.execute());

    assertEquals("failed", reject.getOutcome());
    assertFalse(reject.isSuccess());
    assertTrue(this.mail.sent.isEmpty());
    this.loggedLine(Level.ERROR, "rejectPartnerRequest: could not reject partner request 20");
    for (ILoggingEvent event : this.logged.list) {
      assertFalse("no address in the logs", event.getFormattedMessage().contains("@"));
    }
  }

  // ---- Per-unit scope (CHG-PARTUNIT-001-T04: SEC-001, SEC-002, SEC-003, OPS-001, OPS-002, FN-006, UI-004) -----------

  private static void assertUnits(Object scope, Long... ids) {
    ReviewerScope reviewerScope = (ReviewerScope) scope;
    assertFalse("the scope must not be 'any'", reviewerScope.isAny());
    assertEquals(new HashSet<>(Arrays.asList(ids)), reviewerScope.getUnitIds());
  }

  /** The scope is the last argument of every decision method of the manager. */
  private static Object scopeOf(Object[] arguments) {
    return arguments[arguments.length - 1];
  }

  /** The manager calls that are decisions: the listing read of prepare() is not one. */
  private List<String> decisionCalls() {
    List<String> decisions = new ArrayList<>(this.manager.calls);
    decisions.removeIf("findPendingForReview"::equals);
    return decisions;
  }

  /** The arguments of the one decision the manager received. */
  private Object[] decisionArguments() {
    for (int i = 0; i < this.manager.calls.size(); i++) {
      if (!"findPendingForReview".equals(this.manager.calls.get(i))) {
        return this.manager.arguments.get(i);
      }
    }
    throw new AssertionError("the manager received no decision: " + this.manager.calls);
  }

  /**
   * A manager that refuses every decision on a request of unit 47, as the real one does for a foreign unit. The
   * refusal is built with the public constructor so that it CARRIES the request (unit 47, partner, requester,
   * country) and its institution: an action that echoed them would be caught by {@link #assertNothingPublished}.
   */
  private void managerRefusesUnit47() {
    PartnerRequest copy =
      request(31L, unit(47L, true), user(11L, "Secret", "ana@unit.test"), "Kenya", "Acme Seeds Ltd");
    PartnerRequestOutcome refusal = new PartnerRequestOutcome(31L, Status.NOT_AUTHORIZED, copy, this.institution);
    // The public constructor leaves the unit id null and the log line names it: set it as notAuthorized() does.
    try {
      Field unitId = PartnerRequestOutcome.class.getDeclaredField("requestUnitId");
      unitId.setAccessible(true);
      unitId.set(refusal, 47L);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
    this.manager.answers.put("acceptPartnerRequest", args -> refusal);
    this.manager.answers.put("rejectPartnerRequest", args -> refusal);
    this.manager.answers.put("editPartnerRequest", args -> refusal);
    this.manager.answers.put("acceptOfficeRequests", args -> Arrays.asList(refusal));
    this.manager.answers.put("rejectOfficeRequests", args -> Arrays.asList(refusal));
  }

  /** The user administers unit 45 only, in a session of unit 45; the request is of unit 47 (D1). */
  private void administratorOf45() {
    this.administered.add(45L);
    this.sessionUnit = unit(45L, true);
    this.managerRefusesUnit47();
  }

  /** What a refusal must leave behind: nothing mailed, and exactly one WARN naming the unit of the request (D9). */
  private void assertOneRefusalLine(String actionName) {
    assertTrue("a refusal must not send mail", this.mail.sent.isEmpty());
    assertEquals("a refusal writes exactly one log event: " + this.logged.list, 1, this.logged.list.size());
    ILoggingEvent event = this.logged.list.get(0);
    assertEquals(Level.WARN, event.getLevel());
    String line = event.getFormattedMessage();
    assertTrue(line, line.startsWith(actionName + " refused"));
    assertTrue("the user id", line.contains("user 9 "));
    assertTrue("the request id", line.contains("request 31 "));
    assertTrue("the unit of the request", line.endsWith("unit 47"));
    assertFalse("no address in the log", line.contains("@"));
  }

  private static void assertNothingPublished(String published) {
    String[] secrets = {"Acme Seeds Ltd", "Acme Institute", "Secret", "U47", "47", "Kenya", "ana@unit.test"};
    for (String secret : secrets) {
      assertFalse("the answer must not carry '" + secret + "': " + published, published.contains(secret));
    }
  }

  @Test
  public void testRefusedAddPartnerOfAnotherUnitPassesTheAdministeredScopeAndSendsNothing() throws Exception {
    this.administratorOf45();
    DrivenAction action = this.action("POST");
    action.prepare();
    action.setRequestID(31L);

    assertEquals("success", action.addPartner());

    assertEquals(Arrays.asList("acceptPartnerRequest"), this.decisionCalls());
    assertUnits(scopeOf(this.decisionArguments()), 45L);
    assertEquals("notAuthorized", action.getOutcome());
    assertEquals(Arrays.asList("marloRequestInstitution.ui.outcome.notAuthorized"),
      new ArrayList<>(action.getActionErrors()));
    assertOneRefusalLine("addPartner");
    assertNothingPublished(action.getOutcome() + action.isSuccess() + action.getActionErrors());
  }

  @Test
  public void testRefusedAcceptOfficesOfAnotherUnitPassesTheAdministeredScopeAndSendsNothing() throws Exception {
    this.administratorOf45();
    DrivenAction action = this.action("POST");
    action.prepare();
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    assertEquals("success", action.addCountryOffices());

    assertEquals(Arrays.asList("acceptOfficeRequests"), this.decisionCalls());
    assertUnits(scopeOf(this.decisionArguments()), 45L);
    assertEquals("notAuthorized", action.getOutcome());
    assertFalse(action.isSuccess());
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("31", "notAuthorized");
    assertEquals(expected, action.getOutcomes());
    assertOneRefusalLine("addCountryOffices");
    assertNothingPublished(action.getOutcome() + action.isSuccess() + action.getOutcomes());
  }

  @Test
  public void testRefusedRejectOfficesOfAnotherUnitPassesTheAdministeredScopeAndSendsNothing() throws Exception {
    this.administratorOf45();
    DrivenAction action = this.action("POST", parameters("Reason", "true"));
    action.prepare();
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    assertEquals("success", action.rejectCountryOffices());

    assertEquals(Arrays.asList("rejectOfficeRequests"), this.decisionCalls());
    assertUnits(scopeOf(this.decisionArguments()), 45L);
    assertEquals("notAuthorized", action.getOutcome());
    assertOneRefusalLine("rejectCountryOffices");
    assertNothingPublished(action.getOutcome() + action.isSuccess() + action.getOutcomes());
  }

  @Test
  public void testRefusedRejectOfAnotherUnitPassesTheAdministeredScopeAndSendsNothing() throws Exception {
    this.administratorOf45();
    DrivenReject reject = new DrivenReject("POST", rejectFields("31", "true"));
    reject.prepare();

    assertEquals("success", reject.execute());

    assertEquals(Arrays.asList("rejectPartnerRequest"), this.manager.calls);
    assertUnits(scopeOf(this.manager.arguments.get(0)), 45L);
    assertEquals("notAuthorized", reject.getOutcome());
    assertFalse(reject.isSuccess());
    assertOneRefusalLine("rejectPartnerRequest");
    assertNothingPublished(reject.getOutcome() + reject.isSuccess());
  }

  @Test
  public void testRefusedEditOfAnotherUnitPassesTheAdministeredScopeAndSendsNothing() throws Exception {
    this.administratorOf45();
    DrivenEdit edit = new DrivenEdit("POST", editFields("31"));
    edit.prepare();

    assertEquals("success", edit.execute());

    assertEquals(Arrays.asList("editPartnerRequest"), this.manager.calls);
    assertUnits(scopeOf(this.manager.arguments.get(0)), 45L);
    assertEquals("notAuthorized", edit.getOutcome());
    assertFalse(edit.isSuccess());
    assertOneRefusalLine("editPartnerRequest");
    assertNothingPublished(edit.getOutcome() + edit.isSuccess());
  }

  /** A manager that decides as the real one: the request of unit 47 is applied only when the scope permits it. */
  private void managerDecidesByScopeForUnit47() {
    PartnerRequest copy = request(20L, unit(47L, true), user(11L, "Secret", "ana@unit.test"), "Kenya", "Acme");
    this.manager.answers.put("acceptPartnerRequest", args -> ((ReviewerScope) args[2]).permits(copy.getCrp())
      ? new PartnerRequestOutcome((Long) args[0], Status.DONE, copy, this.institution)
      : PartnerRequestOutcome.notAuthorized((Long) args[0], 47L));
  }

  @Test
  public void testAdministratorOf47InASessionOfUnit45IsAllowedBecauseTheScopeComesFromTheDatabase() throws Exception {
    this.administered.add(47L);
    this.sessionUnit = unit(45L, true);
    this.managerDecidesByScopeForUnit47();
    DrivenAction action = this.action("POST");
    action.prepare();
    action.setRequestID(20L);

    action.addPartner();

    assertEquals("done", action.getOutcome());
    assertUnits(scopeOf(this.decisionArguments()), 47L);
    assertEquals("the units come from the user's roles, queried once", Arrays.asList(9L), this.roleQueries);
  }

  @Test
  public void testAdministratorOf45InASessionOfUnit47IsRefusedForARequestOf47() throws Exception {
    this.administered.add(45L);
    this.sessionUnit = unit(47L, true);
    this.managerDecidesByScopeForUnit47();
    DrivenAction action = this.action("POST");
    action.prepare();
    action.setRequestID(20L);

    action.addPartner();

    assertEquals("notAuthorized", action.getOutcome());
    assertUnits(scopeOf(this.decisionArguments()), 45L);
  }

  @Test
  public void testSuperAdminDecisionsPassTheAnyScopeWithoutQueryingTheRoles() throws Exception {
    this.superAdmin = true;
    DrivenReject reject = new DrivenReject("POST", rejectFields("20", "false"));
    this.answerReject(Status.DONE);
    reject.prepare();

    reject.execute();

    assertTrue(((ReviewerScope) scopeOf(this.manager.arguments.get(0))).isAny());
    assertTrue("a superadmin needs no role query", this.roleQueries.isEmpty());
  }

  @Test
  public void testFailedRoleQueryLeavesAnEmptyScope() throws Exception {
    DrivenReject reject = new DrivenReject("POST", rejectFields("20", "false"));
    this.answerReject(Status.NOT_FOUND);
    this.administered = null;
    reject.prepare();

    reject.execute();

    assertTrue(((ReviewerScope) scopeOf(this.manager.arguments.get(0))).isEmpty());
  }

  // ---- Listing from the namespace (D3, SEC-003, FN-004) ------------------------------------------------------

  @Test
  public void testAdminListingOfAUserWhoDoesNotAdministerTheSessionUnitReadsNothingAndAnswers403() throws Exception {
    this.namespace = "/admin";
    this.sessionUnit = unit(45L, true);
    this.administered.add(47L);
    DrivenAction action = this.action("GET");

    action.prepare();

    assertFalse("no request is read for a refused listing", this.manager.calls.contains("findPendingForReview"));
    assertEquals(BaseAction.NOT_AUTHORIZED, action.execute());
    assertEquals("403", BaseAction.NOT_AUTHORIZED);
    assertTrue(action.getPartners().isEmpty());
    assertTrue(action.getCountryOfficesList().isEmpty());
  }

  @Test
  public void testAdminListingOfAnAdministratorOfTheSessionUnitReadsThatUnitOnly() throws Exception {
    this.namespace = "/admin";
    this.sessionUnit = unit(45L, true);
    this.administered.add(45L);
    this.administered.add(47L);
    DrivenAction action = this.action("GET");

    action.prepare();

    assertEquals(Arrays.asList("findPendingForReview"), this.manager.calls);
    assertUnits(this.manager.arguments.get(0)[0], 45L);
    assertEquals(BaseAction.INPUT, action.execute());
  }

  @Test
  public void testAdminListingOfASuperAdminReadsTheSessionUnitOnly() throws Exception {
    this.namespace = "/admin";
    this.sessionUnit = unit(45L, true);
    this.superAdmin = true;
    DrivenAction action = this.action("GET");

    action.prepare();

    assertUnits(this.manager.arguments.get(0)[0], 45L);
    assertEquals(BaseAction.INPUT, action.execute());
  }

  @Test
  public void testSuperAdminNamespaceListsNothingBecauseThatScreenIsRemoved() throws Exception {
    this.namespace = "/superadmin";
    this.superAdmin = true;
    this.sessionUnit = unit(45L, true);
    this.administered.add(45L);
    DrivenAction action = this.action("GET");

    action.prepare();

    assertEquals(Arrays.asList("findPendingForReview"), this.manager.calls);
    assertUnits(this.manager.arguments.get(0)[0]);
  }

  @Test
  public void testAnyOtherNamespaceListsNothing() throws Exception {
    this.namespace = "/";
    this.administered.add(45L);
    this.sessionUnit = unit(45L, true);
    DrivenAction action = this.action("POST");

    action.prepare();

    assertEquals(Arrays.asList("findPendingForReview"), this.manager.calls);
    assertUnits(this.manager.arguments.get(0)[0]);
  }

  @Test
  public void testACrpIdRequestParameterDoesNotChangeTheListingScope() throws Exception {
    this.namespace = "/admin";
    this.sessionUnit = unit(45L, true);
    this.administered.add(45L);
    DrivenAction action = this.action("GET");
    action.setCrpID(47L);

    action.prepare();

    assertEquals(Arrays.asList("findPendingForReview"), this.manager.calls);
    assertUnits(this.manager.arguments.get(0)[0], 45L);
    assertEquals(BaseAction.INPUT, action.execute());
  }

  // ---- Duplicate (FN-006, UI-004, OPS-002) ------------------------------------------------------------------

  @Test
  public void testDuplicateAcceptNamesTheExistingInstitutionAndItsIdAsPlainTextWithOneInfoLine() {
    Institution existing = new Institution();
    existing.setId(4623L);
    existing.setName("World Vision International");
    PartnerRequest copy = request(20L, this.unit, user(11L, "Ana", "ana@unit.test"), "Kenya", "world vision");
    this.manager.answers.put("acceptPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.DUPLICATE, copy, existing));
    DrivenAction action = this.action("POST");
    action.setRequestID(20L);

    assertEquals("success", action.addPartner());

    assertEquals("duplicate", action.getOutcome());
    assertEquals(Arrays.asList("marloRequestInstitution.ui.outcome.duplicate"),
      new ArrayList<>(action.getActionErrors()));
    assertEquals(1, this.textArguments.size());
    assertEquals(Arrays.asList("World Vision International", "4623"), this.textArguments.get(0));
    assertNotEquals("the id has no grouping separator", "4,623", this.textArguments.get(0).get(1));
    String info = this.loggedLine(Level.INFO, "duplicates institution 4623");
    assertEquals("Partner request 20 was not accepted: it duplicates institution 4623", info);
    for (ILoggingEvent event : this.logged.list) {
      assertNotEquals("a duplicate is not logged as a warning", Level.WARN, event.getLevel());
    }
    assertEquals("exactly one line", 1, this.logged.list.size());
    assertTrue("a refused accept must not send mail", this.mail.sent.isEmpty());
  }

  // ---- The menu's memo (RB2-1) ------------------------------------------------------------------------------

  private static void injectRoleManager(BaseAction action, RoleManager roleManager) throws Exception {
    Field field = BaseAction.class.getDeclaredField("roleManager");
    field.setAccessible(true);
    field.set(action, roleManager);
  }

  @Test
  public void testReviewerAnswerIsKeptPerInstanceAndQueriedOnce() throws Exception {
    this.administered.add(45L);
    this.sessionUnit = unit(45L, true);
    DrivenAction first = this.action("GET");
    injectRoleManager(first, this.roles());

    assertTrue(first.isPartnerRequestReviewer());
    assertTrue(first.isPartnerRequestReviewer());

    assertEquals("two calls on one instance read the database once", 1, this.roleQueries.size());

    DrivenAction second = this.action("GET");
    injectRoleManager(second, this.roles());
    this.administered.clear();

    assertFalse("a new instance asks again and sees the new answer", second.isPartnerRequestReviewer());
    assertEquals("a new instance is a new query", 2, this.roleQueries.size());
  }

  @Test
  public void testReviewerIsTheSuperAdminOrAnAdministratorOfTheSessionUnit() throws Exception {
    this.sessionUnit = unit(45L, true);
    this.administered.add(47L);
    DrivenAction otherUnit = this.action("GET");
    injectRoleManager(otherUnit, this.roles());
    assertFalse(otherUnit.isPartnerRequestReviewer());

    this.superAdmin = true;
    DrivenAction superAdminAction = this.action("GET");
    injectRoleManager(superAdminAction, this.roles());
    assertTrue(superAdminAction.isPartnerRequestReviewer());
  }

  private static final String[] GUARDED_STACK_REFS = {"defaultStack", "crpAdminStack"};

  /** The marlo-web resources folder, whether the build runs from the repository root or from marlo-web. */
  private static Path resource(String name) {
    Path fromModule = Paths.get("src", "main", "resources", name);
    return Files.exists(fromModule) ? fromModule : Paths.get("marlo-web").resolve(fromModule);
  }

  /** The text of one {@code <action name="...">} element, from its opening tag to its closing tag. */
  private static String actionBlock(String file, String actionName) throws IOException {
    String xml = new String(Files.readAllBytes(resource(file)), StandardCharsets.UTF_8);
    int start = xml.indexOf("<action name=\"" + actionName + "\"");
    assertTrue(actionName + " is declared in " + file, start >= 0);
    assertEquals(actionName + " is declared once in " + file, -1,
      xml.indexOf("<action name=\"" + actionName + "\"", start + 1));
    int end = xml.indexOf("</action>", start);
    assertTrue(actionName + " has a closing tag", end > start);
    return xml.substring(start, end);
  }

  private static void assertGuardBeforeStack(String file, String actionName, String guardName) throws IOException {
    String block = actionBlock(file, actionName);
    int guard = block.indexOf("<interceptor-ref name=\"" + guardName + "\"");
    assertTrue(actionName + " lists " + guardName + " inside its own action", guard >= 0);
    int stack = -1;
    for (String ref : GUARDED_STACK_REFS) {
      int at = block.indexOf("<interceptor-ref name=\"" + ref + "\"");
      if (at >= 0) {
        stack = at;
      }
    }
    assertTrue(actionName + " lists a stack after the guard", stack >= 0);
    assertTrue(actionName + ": " + guardName + " must come before the stack (guard " + guard + ", stack " + stack
      + ")", guard < stack);
  }

  /** The {@code <interceptors>} block of the {@code json} package: the only place its routes can resolve a name. */
  private static String jsonPackageInterceptors() throws IOException {
    String xml = new String(Files.readAllBytes(resource("struts-json.xml")), StandardCharsets.UTF_8);
    int packageStart = xml.indexOf("<package name=\"json\"");
    assertTrue("the json package is declared", packageStart >= 0);
    int start = xml.indexOf("<interceptors>", packageStart);
    int end = xml.indexOf("</interceptors>", start);
    assertTrue("the json package declares its own interceptors", start > packageStart && end > start);
    return xml.substring(start, end);
  }

  @Test
  public void testReviewRoutesRunThePartnerRequestReviewerBeforeTheStack() throws Exception {
    assertGuardBeforeStack("struts-json.xml", "rejectPartnerRequest", "partnerRequestReviewer");
    assertGuardBeforeStack("struts-json.xml", "editPartnerRequest", "partnerRequestReviewer");
    assertGuardBeforeStack("struts-json.xml", "acceptOfficesRequest", "partnerRequestReviewer");
    assertGuardBeforeStack("struts-json.xml", "rejectOfficesRequest", "partnerRequestReviewer");
  }

  @Test
  public void testPartnerRequestReviewerIsDeclaredInsideTheJsonPackage() throws Exception {
    String declarations = jsonPackageInterceptors();
    int at = declarations.indexOf("<interceptor name=\"partnerRequestReviewer\"");
    assertTrue("partnerRequestReviewer is declared inside the json package's interceptors", at >= 0);
    assertTrue("it names the interceptor class", declarations.indexOf(
      "org.cgiar.ccafs.marlo.interceptor.admin.PartnerRequestReviewerInterceptor", at) > at);
  }

  @Test
  public void testReviewRoutesNoLongerRequireASuperAdmin() throws Exception {
    for (String name : new String[] {"rejectPartnerRequest", "editPartnerRequest", "acceptOfficesRequest",
      "rejectOfficesRequest"}) {
      assertFalse(name + " keeps no superAdminValidation",
        actionBlock("struts-json.xml", name).contains("superAdminValidation"));
    }
    assertFalse("the admin screen keeps no superAdminValidation",
      actionBlock("struts-admin.xml", "{crp}/marloInstitutions").contains("superAdminValidation"));
    assertFalse("the admin accept route has no superAdminValidation",
      actionBlock("struts-admin.xml", "{crp}/addPartner").contains("superAdminValidation"));
  }

  @Test
  public void testAdminRoutesUseTheAdminStackAndReturnToTheAdminScreen() throws Exception {
    String shell = "/WEB-INF/crp/views/admin/marloInstitutions.ftl";
    String screen = actionBlock("struts-admin.xml", "{crp}/marloInstitutions");
    assertGuardBeforeStack("struts-admin.xml", "{crp}/marloInstitutions", "requireUser");
    assertTrue("the screen's input result is the admin shell", screen.contains("name=\"input\">" + shell));
    assertFalse("the screen no longer redirects to the superadmin namespace", screen.contains("/superadmin"));

    String accept = actionBlock("struts-admin.xml", "{crp}/addPartner");
    assertTrue("addPartner runs the addPartner method", accept.contains("method=\"addPartner\""));
    assertGuardBeforeStack("struts-admin.xml", "{crp}/addPartner", "requireUser");
    assertTrue("addPartner uses crpAdminStack", accept.contains("<interceptor-ref name=\"crpAdminStack\""));
    assertTrue("addPartner input is the admin shell", accept.contains("name=\"input\">" + shell));
    assertTrue("success returns to the admin screen",
      accept.contains("<param name=\"actionName\">${crpSession}/marloInstitutions</param>"));
    assertTrue("success keeps edit", accept.contains("<param name=\"edit\">true</param>"));
    assertTrue("success keeps the phase", accept.contains("<param name=\"phaseID\">${phaseID}</param>"));
  }

  @Test
  public void testJsonReviewRoutesKeepTheFullGuardChainAndExposeTheOutcome() throws Exception {
    String[] names = {"rejectPartnerRequest", "editPartnerRequest", "acceptOfficesRequest", "rejectOfficesRequest"};
    for (String name : names) {
      String block = actionBlock("struts-json.xml", name);
      int previous = -1;
      for (String ref : new String[] {"logErrorStatus", "requireUser", "validPhase", "partnerRequestReviewer",
        "defaultStack", "SecurityControl"}) {
        int at = block.indexOf("<interceptor-ref name=\"" + ref + "\"");
        assertTrue(name + " lists " + ref + " after the previous one", at > previous);
        previous = at;
      }
      assertTrue(name + " exposes success and outcome", block.contains("success,outcome"));
    }
  }

  // ---- /akili-test G2: the request-less refusal the real manager returns, on every entry point ---------------------
  // SEC-001, SEC-002, OPS-001. managerRefusesUnit47() hands the actions a refusal that CARRIES the request; the real
  // manager hands them PartnerRequestOutcome.notAuthorized(id, unitId), with no request and no institution. An action
  // that reached into the request of a refusal (for the log, the mail or the answer) would throw only here.

  /** The user administers 45 only; the manager refuses request 31 of unit 47 exactly as refuseUnit() builds it. */
  private PartnerRequestOutcome managerRefusesUnit47WithoutTheRequest() {
    this.administered.add(45L);
    this.sessionUnit = unit(45L, true);
    PartnerRequestOutcome refusal = PartnerRequestOutcome.notAuthorized(31L, 47L);
    assertEquals("the fixture is the request-less refusal", null, refusal.getRequest());
    assertEquals("the fixture is the request-less refusal", null, refusal.getInstitution());
    this.manager.answers.put("acceptPartnerRequest", args -> refusal);
    this.manager.answers.put("rejectPartnerRequest", args -> refusal);
    this.manager.answers.put("editPartnerRequest", args -> refusal);
    this.manager.answers.put("acceptOfficeRequests", args -> Arrays.asList(refusal));
    this.manager.answers.put("rejectOfficeRequests", args -> Arrays.asList(refusal));
    return refusal;
  }

  @Test
  public void testRequestLessRefusalOfAcceptOfficesIsNotAuthorizedWithOneWarnAndNothingSent() throws Exception {
    this.managerRefusesUnit47WithoutTheRequest();
    DrivenAction action = this.action("POST");
    action.prepare();
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    assertEquals("success", action.addCountryOffices());

    assertEquals(Arrays.asList("acceptOfficeRequests"), this.decisionCalls());
    Object[] passed = this.decisionArguments();
    assertEquals(Arrays.asList(31L), passed[0]);
    assertEquals(INSTITUTION_ID, passed[1]);
    assertUnits(scopeOf(passed), 45L);
    assertEquals("notAuthorized", action.getOutcome());
    assertFalse(action.isSuccess());
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("31", "notAuthorized");
    assertEquals(expected, action.getOutcomes());
    assertOneRefusalLine("addCountryOffices");
    assertNothingPublished(action.getOutcome() + action.isSuccess() + action.getOutcomes());
  }

  @Test
  public void testRequestLessRefusalOfRejectOfficesIsNotAuthorizedWithOneWarnAndNothingSent() throws Exception {
    this.managerRefusesUnit47WithoutTheRequest();
    DrivenAction action = this.action("POST", parameters("Reason", "true"));
    action.prepare();
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    assertEquals("success", action.rejectCountryOffices());

    assertEquals(Arrays.asList("rejectOfficeRequests"), this.decisionCalls());
    Object[] passed = this.decisionArguments();
    assertEquals(Arrays.asList(31L), passed[0]);
    assertEquals(INSTITUTION_ID, passed[1]);
    assertEquals("Reason", passed[2]);
    assertUnits(scopeOf(passed), 45L);
    assertEquals("notAuthorized", action.getOutcome());
    assertFalse(action.isSuccess());
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("31", "notAuthorized");
    assertEquals(expected, action.getOutcomes());
    assertOneRefusalLine("rejectCountryOffices");
    assertNothingPublished(action.getOutcome() + action.isSuccess() + action.getOutcomes());
  }

  @Test
  public void testRequestLessRefusalOfRejectPartnerIsNotAuthorizedWithOneWarnAndNothingSent() throws Exception {
    this.managerRefusesUnit47WithoutTheRequest();
    DrivenReject reject = new DrivenReject("POST", rejectFields("31", "true"));
    reject.prepare();

    assertEquals("success", reject.execute());

    assertEquals(Arrays.asList("rejectPartnerRequest"), this.manager.calls);
    Object[] passed = this.manager.arguments.get(0);
    assertEquals(31L, passed[0]);
    assertUnits(scopeOf(passed), 45L);
    assertEquals("notAuthorized", reject.getOutcome());
    assertFalse(reject.isSuccess());
    assertOneRefusalLine("rejectPartnerRequest");
    assertNothingPublished(reject.getOutcome() + reject.isSuccess());
  }

  @Test
  public void testRequestLessRefusalOfEditPartnerIsNotAuthorizedWithOneWarnAndNothingSent() throws Exception {
    this.managerRefusesUnit47WithoutTheRequest();
    DrivenEdit edit = new DrivenEdit("POST", editFields("31"));
    edit.prepare();

    assertEquals("success", edit.execute());

    assertEquals(Arrays.asList("editPartnerRequest"), this.manager.calls);
    Object[] passed = this.manager.arguments.get(0);
    assertEquals(31L, passed[0]);
    assertUnits(scopeOf(passed), 45L);
    assertEquals("notAuthorized", edit.getOutcome());
    assertFalse(edit.isSuccess());
    assertOneRefusalLine("editPartnerRequest");
    assertNothingPublished(edit.getOutcome() + edit.isSuccess());
  }

  // ---- /akili-test G3: a superadmin decides every entry point under the 'any' scope (FN-005, NF-002) ---------------
  // The user ALSO administers 45 in a session of 45, so a scope built from the roles would be units{45}, not 'any'.

  private void superAdminWhoAlsoAdministers45() {
    this.superAdmin = true;
    this.administered.add(45L);
    this.sessionUnit = unit(45L, true);
    this.manager.answers.put("acceptPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.NOT_FOUND, null, null));
    this.manager.answers.put("editPartnerRequest",
      args -> new PartnerRequestOutcome((Long) args[0], Status.NOT_FOUND, null, null));
    this.manager.answers.put("acceptOfficeRequests",
      args -> Arrays.asList(new PartnerRequestOutcome(31L, Status.NOT_FOUND, null, null)));
    this.manager.answers.put("rejectOfficeRequests",
      args -> Arrays.asList(new PartnerRequestOutcome(31L, Status.NOT_FOUND, null, null)));
  }

  private void assertTheDecisionScopeIsAnyAndNoRoleWasQueried() {
    ReviewerScope scope = (ReviewerScope) scopeOf(this.decisionArguments());
    assertTrue("a superadmin decides under the 'any' scope", scope.isAny());
    assertTrue("a superadmin needs no role query: " + this.roleQueries, this.roleQueries.isEmpty());
  }

  @Test
  public void testSuperAdminAddPartnerPassesTheAnyScope() throws Exception {
    this.superAdminWhoAlsoAdministers45();
    DrivenAction action = this.action("POST");
    action.prepare();
    action.setRequestID(31L);

    action.addPartner();

    assertEquals(Arrays.asList("acceptPartnerRequest"), this.decisionCalls());
    assertEquals(31L, this.decisionArguments()[0]);
    this.assertTheDecisionScopeIsAnyAndNoRoleWasQueried();
  }

  @Test
  public void testSuperAdminAcceptOfficesPassesTheAnyScope() throws Exception {
    this.superAdminWhoAlsoAdministers45();
    DrivenAction action = this.action("POST");
    action.prepare();
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    action.addCountryOffices();

    assertEquals(Arrays.asList("acceptOfficeRequests"), this.decisionCalls());
    this.assertTheDecisionScopeIsAnyAndNoRoleWasQueried();
  }

  @Test
  public void testSuperAdminRejectOfficesPassesTheAnyScope() throws Exception {
    this.superAdminWhoAlsoAdministers45();
    DrivenAction action = this.action("POST", parameters("Reason", "false"));
    action.prepare();
    action.setCountryOfficePOJO(officeSelection(this.institution, "31"));

    action.rejectCountryOffices();

    assertEquals(Arrays.asList("rejectOfficeRequests"), this.decisionCalls());
    this.assertTheDecisionScopeIsAnyAndNoRoleWasQueried();
  }

  @Test
  public void testSuperAdminEditPassesTheAnyScope() throws Exception {
    this.superAdminWhoAlsoAdministers45();
    DrivenEdit edit = new DrivenEdit("POST", editFields("31"));
    edit.prepare();

    edit.execute();

    assertEquals(Arrays.asList("editPartnerRequest"), this.manager.calls);
    this.assertTheDecisionScopeIsAnyAndNoRoleWasQueried();
  }

  // ---- /akili-test G4: a failed role query fails closed and is logged on BaseAction (SEC-001, design 7.2) ----------

  /** Records what the BaseAction logger writes; the caller must detach it. */
  private ListAppender<ILoggingEvent> recordBaseActionLog(Logger baseLogger) {
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    baseLogger.addAppender(appender);
    return appender;
  }

  /** The one ERROR of the failed query: on the BaseAction logger, naming the user, carrying the cause. */
  private static void assertOneRoleQueryError(ListAppender<ILoggingEvent> baseLog, RuntimeException cause) {
    List<ILoggingEvent> errors = new ArrayList<>();
    for (ILoggingEvent event : baseLog.list) {
      if (event.getLevel() == Level.ERROR) {
        errors.add(event);
      }
    }
    assertEquals("exactly one ERROR for the failed query: " + baseLog.list, 1, errors.size());
    ILoggingEvent error = errors.get(0);
    assertEquals("logged on the BaseAction logger, not the root", BaseAction.class.getName(), error.getLoggerName());
    assertTrue(error.getFormattedMessage(), error.getFormattedMessage().contains("user 9"));
    assertEquals("the cause is attached", cause.getMessage(), error.getThrowableProxy().getMessage());
  }

  @Test
  public void testFailedRoleQueryRefusesAddPartnerAndLogsOneErrorOnBaseAction() throws Exception {
    Logger baseLogger = (Logger) LoggerFactory.getLogger(BaseAction.class);
    Level baseLevel = baseLogger.getLevel();
    baseLogger.setLevel(Level.TRACE);
    ListAppender<ILoggingEvent> baseLog = this.recordBaseActionLog(baseLogger);
    try {
      this.roleQueryFailure = new IllegalStateException("role query down");
      this.sessionUnit = unit(47L, true);
      this.managerDecidesByScopeForUnit47();
      DrivenAction action = this.action("POST");
      action.prepare();
      action.setRequestID(20L);

      assertEquals("success", action.addPartner());

      assertEquals("the query was attempted for the user", Arrays.asList(9L), this.roleQueries);
      assertEquals(Arrays.asList("acceptPartnerRequest"), this.decisionCalls());
      ReviewerScope scope = (ReviewerScope) scopeOf(this.decisionArguments());
      assertFalse("fail closed: never 'any'", scope.isAny());
      assertTrue("fail closed: the scope is empty", scope.isEmpty());
      assertEquals("notAuthorized", action.getOutcome());
      assertTrue("a refusal sends no mail", this.mail.sent.isEmpty());
      assertOneRoleQueryError(baseLog, this.roleQueryFailure);
      this.loggedLine(Level.WARN, "addPartner refused: user 9 may not decide request 20 of unit 47");
    } finally {
      baseLogger.detachAppender(baseLog);
      baseLogger.setLevel(baseLevel);
    }
  }

  @Test
  public void testFailedRoleQueryRefusesRejectPartnerAndLogsOneErrorOnBaseAction() throws Exception {
    Logger baseLogger = (Logger) LoggerFactory.getLogger(BaseAction.class);
    Level baseLevel = baseLogger.getLevel();
    baseLogger.setLevel(Level.TRACE);
    ListAppender<ILoggingEvent> baseLog = this.recordBaseActionLog(baseLogger);
    try {
      this.roleQueryFailure = new IllegalStateException("role query down");
      PartnerRequest copy = request(20L, unit(47L, true), user(11L, "Secret", "ana@unit.test"), "Kenya", "Acme");
      this.manager.answers.put("rejectPartnerRequest", args -> ((ReviewerScope) args[3]).permits(copy.getCrp())
        ? new PartnerRequestOutcome((Long) args[0], Status.DONE, copy, null)
        : PartnerRequestOutcome.notAuthorized((Long) args[0], 47L));
      DrivenReject reject = new DrivenReject("POST", rejectFields("20", "true"));
      reject.prepare();

      assertEquals("success", reject.execute());

      assertEquals(Arrays.asList(9L), this.roleQueries);
      assertEquals(Arrays.asList("rejectPartnerRequest"), this.manager.calls);
      ReviewerScope scope = (ReviewerScope) scopeOf(this.manager.arguments.get(0));
      assertFalse("fail closed: never 'any'", scope.isAny());
      assertTrue("fail closed: the scope is empty", scope.isEmpty());
      assertEquals("notAuthorized", reject.getOutcome());
      assertFalse(reject.isSuccess());
      assertTrue("a refusal sends no mail even when asked to notify", this.mail.sent.isEmpty());
      assertOneRoleQueryError(baseLog, this.roleQueryFailure);
      this.loggedLine(Level.WARN, "rejectPartnerRequest refused: user 9 may not decide request 20 of unit 47");
    } finally {
      baseLogger.detachAppender(baseLog);
      baseLogger.setLevel(baseLevel);
    }
  }
}
