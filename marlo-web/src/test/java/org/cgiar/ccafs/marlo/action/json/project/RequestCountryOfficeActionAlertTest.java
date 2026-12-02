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

package org.cgiar.ccafs.marlo.action.json.project;

import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.RoleManager;
import org.cgiar.ccafs.marlo.data.model.CustomParameter;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.Parameter;
import org.cgiar.ccafs.marlo.data.model.User;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles.EnvelopeConfig;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles.RecordingSendMail;
import org.cgiar.ccafs.marlo.utils.EmailSendDoubles.Sent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * CHG-PARTREQ-001-T11b: the new-office alert hands the bare project id to the email, and the unit's own text adds
 * the word and the letter ("project: P77", "cluster: C77"). The action holds no unit check (NF-001).
 */
public class RequestCountryOfficeActionAlertTest {

  private static final String NOTIFY = "notify@unit.test";
  private static final String ADMIN_EMAIL = "admin@unit.test";
  private static final String SECOND_ADMIN_EMAIL = "second@unit.test";
  private static final String[] TEXT_FILES = {null, "aicrra", "aiccra3"};

  private static final class DrivenAction extends RequestCountryOfficeAction {

    private static final long serialVersionUID = 1L;

    DrivenAction(RecordingSendMail mail, RoleManager roles) {
      super(new EnvelopeConfig("pmu@unit.test", NOTIFY, "https://marlo.test"), null, null, null, null, null, mail,
        roles);
    }

    @Override
    public String getBaseUrlCdn() {
      return "https://cdn.test";
    }

    @Override
    public User getCurrentUser() {
      User user = new User();
      user.setFirstName("Ana");
      user.setLastName("Lopez");
      user.setEmail("ana@unit.test");
      return user;
    }
  }

  private static User admin(String email) {
    User user = new User();
    user.setEmail(email);
    return user;
  }

  /** A role manager that answers the administrators of unit 1 only, and records every unit id it is asked for. */
  private static RoleManager roles(List<User> administrators, List<Long> lookups) {
    return EmailSendDoubles.answering(RoleManager.class, "findUnitAdministrators", args -> {
      lookups.add((Long) args[0]);
      return Long.valueOf(1L).equals(args[0]) ? administrators : Collections.<User>emptyList();
    });
  }

  private static GlobalUnit unit(String acronym, String customFile) {
    GlobalUnit unit = new GlobalUnit();
    unit.setId(1L);
    unit.setAcronym(acronym);
    unit.setCustomParameters(new HashSet<CustomParameter>());
    if (customFile != null) {
      Parameter parameter = new Parameter();
      parameter.setKey(APConstants.CRP_CUSTOM_FILE);
      CustomParameter custom = new CustomParameter();
      custom.setParameter(parameter);
      custom.setValue(customFile);
      unit.getCustomParameters().add(custom);
    }
    return unit;
  }

  private static GlobalUnit unitWithSwitchOff(String file) {
    GlobalUnit unit = unit("AICCRA", file);
    Parameter parameter = new Parameter();
    parameter.setKey(APConstants.CRP_EMAIL_NOTIFICATIONS);
    CustomParameter off = new CustomParameter();
    // Rows with no id are equal to each other, so a second row would be dropped from the set
    off.setId(2L);
    off.setParameter(parameter);
    off.setValue("false");
    unit.getCustomParameters().add(off);
    return unit;
  }

  /** Sends the alert of project 77 for the unit and returns the body of the one email recorded. */
  private static String alertBody(GlobalUnit unit) throws Exception {
    return alert(unit, Arrays.asList(admin(ADMIN_EMAIL)), new ArrayList<Long>()).body;
  }

  /** Sends the alert of project 77 for the unit, with the administrators the role manager answers. */
  private static Sent alert(GlobalUnit unit, List<User> administrators, List<Long> lookups) throws Exception {
    RecordingSendMail mail = new RecordingSendMail();
    DrivenAction action = new DrivenAction(mail, roles(administrators, lookups));
    Field loggedCrp = RequestCountryOfficeAction.class.getDeclaredField("loggedCrp");
    loggedCrp.setAccessible(true);
    loggedCrp.set(action, unit);
    Field projectID = RequestCountryOfficeAction.class.getDeclaredField("projectID");
    projectID.setAccessible(true);
    projectID.set(action, 77L);
    Method send = RequestCountryOfficeAction.class.getDeclaredMethod("sendNewOfficeAlert", String.class,
      String.class, String.class);
    send.setAccessible(true);
    send.invoke(action, "Acme", "Kenya", "KE");
    if (unit.getCustomParameters().stream().anyMatch(c -> "false".equals(c.getValue()))) {
      assertEquals("the switch is off: nothing is sent", 0, mail.sent.size());
      return null;
    }
    assertEquals("one alert is sent", 1, mail.sent.size());
    return mail.sent.get(0);
  }

  /** The source text the office rows are saved with for project 77, as the unit's texts compose it. */
  private static String requestSource(GlobalUnit unit, String title) throws Exception {
    DrivenAction action = new DrivenAction(new RecordingSendMail(), null);
    Field loggedCrp = RequestCountryOfficeAction.class.getDeclaredField("loggedCrp");
    loggedCrp.setAccessible(true);
    loggedCrp.set(action, unit);
    Field projectID = RequestCountryOfficeAction.class.getDeclaredField("projectID");
    projectID.setAccessible(true);
    projectID.set(action, 77L);
    return action.buildRequestSource(title);
  }

  @Test
  public void testStoredSourceNamesTheClusterForAiccraUnits() throws Exception {
    for (String file : new String[] {"aicrra", "aiccra3"}) {
      assertEquals("Cluster C77 - My title", requestSource(unit("AICCRA", file), "My title"));
    }
  }

  @Test
  public void testStoredSourceNamesTheProjectForOtherUnitsAndToleratesNoTitle() throws Exception {
    assertEquals("Project P77 - My title", requestSource(unit("CCAFS", null), "My title"));
    assertEquals("Project P77 - ", requestSource(unit("CCAFS", null), null));
  }

  @Test
  public void testAiccraUnitsSeeTheRequestingClusterWithItsLetter() throws Exception {
    for (String file : new String[] {"aicrra", "aiccra3"}) {
      String body = alertBody(unit("AICCRA", file));
      assertTrue(file + ": " + body, body.contains("<li>Requested from cluster: C77</li>"));
    }
  }

  @Test
  public void testOtherUnitsSeeTheRequestingProjectWithItsLetter() throws Exception {
    for (String file : new String[] {null, "pabra"}) {
      String body = alertBody(unit("CCAFS", file));
      assertTrue(file + ": " + body, body.contains("<li>Requested from project: P77</li>"));
    }
  }

  @Test
  public void testTheAdministratorsAreWrittenToAndSupportIsCopiedWithTheReviewLink() throws Exception {
    for (String file : TEXT_FILES) {
      List<Long> lookups = new ArrayList<>();
      Sent sent = alert(unit("AICCRA", file), Arrays.asList(admin(ADMIN_EMAIL), admin(null), admin(SECOND_ADMIN_EMAIL)),
        lookups);
      assertEquals(file, ADMIN_EMAIL + ", " + SECOND_ADMIN_EMAIL, sent.to);
      assertEquals(file, NOTIFY, sent.cc);
      assertNull(file, sent.bcc);
      assertEquals(file, Collections.singletonList(1L), lookups);
      assertTrue(file + ": " + sent.body,
        sent.body.contains("<a href=\"https://marlo.test/admin/AICCRA/marloInstitutions.do\">"));
    }
  }

  @Test
  public void testAUnitWithoutAdministratorsAlertsSupportAlone() throws Exception {
    for (String file : TEXT_FILES) {
      Sent sent = alert(unit("AICCRA", file), Collections.<User>emptyList(), new ArrayList<Long>());
      assertEquals(file, NOTIFY, sent.to);
      assertNull(file, sent.cc);
      assertNull(file, sent.bcc);
      assertTrue(file + ": " + sent.body,
        sent.body.contains("<a href=\"https://marlo.test/admin/AICCRA/marloInstitutions.do\">"));
    }
  }

  @Test
  public void testAFailedAdministratorsQueryAlertsSupportAloneAndLogsOneLineWithoutAnEmail() throws Exception {
    Logger logger = (Logger) LoggerFactory.getLogger(RequestCountryOfficeAction.class);
    Level original = logger.getLevel();
    ListAppender<ILoggingEvent> logged = new ListAppender<>();
    logged.start();
    logger.setLevel(Level.TRACE);
    logger.addAppender(logged);
    try {
      List<Long> lookups = new ArrayList<>();
      RoleManager failing = EmailSendDoubles.answering(RoleManager.class, "findUnitAdministrators", args -> {
        lookups.add((Long) args[0]);
        throw new IllegalStateException("the administrators query failed for " + ADMIN_EMAIL);
      });
      RecordingSendMail mail = new RecordingSendMail();
      DrivenAction action = new DrivenAction(mail, failing);
      Field loggedCrp = RequestCountryOfficeAction.class.getDeclaredField("loggedCrp");
      loggedCrp.setAccessible(true);
      loggedCrp.set(action, unit("AICCRA", null));
      Method send = RequestCountryOfficeAction.class.getDeclaredMethod("sendNewOfficeAlert", String.class,
        String.class, String.class);
      send.setAccessible(true);
      send.invoke(action, "Acme", "Kenya", "KE");

      assertEquals(Collections.singletonList(1L), lookups);
      assertEquals("the alert is not lost", 1, mail.sent.size());
      Sent sent = mail.sent.get(0);
      assertEquals(NOTIFY, sent.to);
      assertNull(sent.cc);
      assertNull(sent.bcc);
      assertTrue(sent.body, sent.body.contains("<a href=\"https://marlo.test/admin/AICCRA/marloInstitutions.do\">"));
      List<String> lines = new ArrayList<>();
      for (ILoggingEvent event : logged.list) {
        if (event.getLevel().isGreaterOrEqual(Level.INFO)) {
          lines.add(event.getFormattedMessage());
        }
      }
      assertEquals(Collections.singletonList(
        "Could not read the administrators of the Global Unit 1; the alert goes to the support mailbox"), lines);
    } finally {
      logger.detachAppender(logged);
      logger.setLevel(original);
    }
  }

  @Test
  public void testTheSwitchOffSendsNothingAndAsksForNoAdministrators() throws Exception {
    for (String file : TEXT_FILES) {
      List<Long> lookups = new ArrayList<>();
      assertNull(file, alert(unitWithSwitchOff(file), Arrays.asList(admin(ADMIN_EMAIL)), lookups));
      assertTrue(file, lookups.isEmpty());
    }
  }
}
