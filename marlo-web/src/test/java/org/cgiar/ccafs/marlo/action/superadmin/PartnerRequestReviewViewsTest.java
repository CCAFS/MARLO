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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-PARTUNIT-001-T07 / T10 (RM-001, RM-002, UI-001, UI-002, SEC-003): static pins of the review templates. They prove
 * the wiring of the templates (one shared body, the admin shell, the admin menu condition, no superadmin screen), not
 * what the browser renders; the rendered behaviour is checked by hand in T08 and T11. The expected strings are
 * literals of this test, never read from the files under test.
 */
public class PartnerRequestReviewViewsTest {

  private static final Path WEB_INF = Paths.get("src/main/webapp/WEB-INF");
  private static final Path BODY = WEB_INF.resolve("global/views/partnerRequests/reviewBody.ftl");
  private static final Path SUPERADMIN_SHELL = WEB_INF.resolve("global/views/superadmin/marloInstitutions.ftl");
  private static final Path SUPERADMIN_MENU = WEB_INF.resolve("global/views/superadmin/menu-superadmin.ftl");
  private static final Path SCRIPT = Paths.get("src/main/webapp/global/js/superadmin/marloInstitutions.js");
  private static final Path STYLES = Paths.get("src/main/webapp/global/css/superadmin/marloInstitutions.css");
  private static final Path SUPERADMIN_STRUTS = Paths.get("src/main/resources/struts-superadmin.xml");
  private static final Path ADMIN_SHELL = WEB_INF.resolve("crp/views/admin/marloInstitutions.ftl");
  private static final Path GENERAL_MESSAGES = WEB_INF.resolve("global/pages/generalMessages.ftl");
  private static final Path MACRO = WEB_INF.resolve("global/macros/institutionRequestMacro.ftl");
  private static final Path ADMIN_MENU = WEB_INF.resolve("crp/views/admin/menu-admin.ftl");
  private static final String INCLUDE_BODY =
    "[#include \"/WEB-INF/global/views/partnerRequests/reviewBody.ftl\" /]";
  private static final String REVIEWER_CONDITION = "[#if action.isPartnerRequestReviewer()]";

  private static int count(String text, String part) {
    int found = 0;
    int from = text.indexOf(part);
    while (from >= 0) {
      found++;
      from = text.indexOf(part, from + part.length());
    }
    return found;
  }

  private static String read(Path file) throws IOException {
    return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
  }

  @Test
  public void acceptFormPostsToTheReviewBaseOfTheShellNotToTheSuperadmin() throws IOException {
    String macro = read(MACRO);
    assertEquals(1, count(macro, "action=\"${prqReviewBase}/addPartner\""));
    assertFalse("the accept form must not keep the literal superadmin route", macro.contains("superadmin/addPartner"));
  }

  @Test
  public void adminMenuEntryNeedsTheSuperadminConditionAndTheReviewerCheck() throws IOException {
    List<String> entries = new ArrayList<String>();
    for (String line : read(ADMIN_MENU).split("\n")) {
      if (line.contains("'slug': 'institutions'") && !line.trim().startsWith("<#--")) {
        entries.add(line);
      }
    }
    assertEquals("one live institutions entry", 1, entries.size());
    String entry = entries.get(0);
    assertTrue(entry, entry.contains("action.isPartnerRequestReviewer()"));
    assertTrue(entry, entry.contains("!action.hasSpecificities('partner_requests_to_clarisa')"));
    assertTrue(entry, entry.contains("action.hasSpecificities('institutions')"));
  }

  @Test
  public void adminShellIncludesTheBodyOnlyForAReviewer() throws IOException {
    String shell = read(ADMIN_SHELL);
    assertEquals("the admin shell includes the body once", 1, count(shell, INCLUDE_BODY));
    int condition = shell.indexOf(REVIEWER_CONDITION);
    int include = shell.indexOf(INCLUDE_BODY);
    int otherwise = shell.indexOf("[#else]", condition);
    assertTrue("the reviewer condition exists", condition >= 0);
    assertTrue("the include sits inside the reviewer condition", condition < include && include < otherwise);
    assertTrue("a non reviewer gets the notice", shell.indexOf("marloRequestInstitution.ui.outcome.notAuthorized",
      otherwise) > otherwise);
    assertEquals(1, count(shell, "[#assign prqReviewBase = \"admin/${crpSession}\" /]"));
  }

  @Test
  public void bodyHoldsTheSinglePageAndPassesTheReviewBaseToBothLists() throws IOException {
    String body = read(BODY);
    assertEquals(1, count(body, "id=\"prqPage\""));
    assertEquals(2, count(body, "prqReviewBase=prqReviewBase"));
  }

  @Test
  public void bodyDoesNotUseAnExtraHtmlEscape() throws IOException {
    assertFalse("auto-escaping already applies; the built-in is a parse error there", read(BODY).contains("?html"));
  }

  @Test
  public void cardsKeepTheUnitDetailRowButNoChipNorUnitAttribute() throws IOException {
    String macro = read(MACRO);
    assertEquals("each card keeps its Unit detail row", 1,
      count(macro, "[@readRow labelKey=\"marloRequestInstitution.ui.unit\" value=(request.crp.acronym)!\"\" /]"));
    assertFalse(macro.contains("unitChip"));
    assertFalse(macro.contains("data-prq-unit"));
    assertFalse(macro.contains("unitOf("));
    assertFalse(macro.contains("groupUnits"));
  }

  @Test
  public void noTemplateScriptOrStyleOfTheScreenKeepsTheUnitFilter() throws IOException {
    for (Path file : Arrays.asList(BODY, MACRO, ADMIN_SHELL, SCRIPT, STYLES)) {
      String text = read(file);
      assertFalse(file + " keeps prqUnitFilter", text.contains("prqUnitFilter"));
      assertFalse(file + " keeps data-prq-unit", text.contains("data-prq-unit"));
      assertFalse(file + " keeps the unit filter control", text.contains("prq-unitFilter"));
      assertFalse(file + " keeps the unit filter flag", text.contains("data-unit-filter"));
    }
  }

  @Test
  public void theSuperadminReviewScreenIsGone() throws IOException {
    assertFalse("the superadmin shell is deleted", Files.exists(SUPERADMIN_SHELL));
    assertFalse("the superadmin shell is not referenced by any admin view",
      read(ADMIN_SHELL).contains("views/superadmin/marloInstitutions.ftl"));
    int live = 0;
    for (String line : read(SUPERADMIN_MENU).split("\n")) {
      if (line.contains("'action': 'marloInstitutions'") && !line.trim().startsWith("[#--")) {
        live++;
      }
    }
    assertEquals("the System Admin menu has no Request Institutions entry", 0, live);
  }

  @Test
  public void theSuperadminStrutsPackageDeclaresNeitherReviewRoute() throws IOException {
    String xml = read(SUPERADMIN_STRUTS);
    assertFalse("no marloInstitutions action", xml.contains("<action name=\"marloInstitutions\""));
    assertFalse("no addPartner action", xml.contains("<action name=\"addPartner\""));
    assertFalse("no result renders the deleted shell", xml.contains("views/superadmin/marloInstitutions.ftl"));
  }

  @Test
  public void theAdminShellIsTheOnlyShellAndKeepsTheSharedBody() throws IOException {
    String admin = read(ADMIN_SHELL);
    assertEquals(1, count(admin, INCLUDE_BODY));
    assertFalse(admin.contains("partnersList"));
    assertFalse(admin.contains("officesRequest"));
    assertFalse(admin.contains("id=\"prqPage\""));
  }

  @Test
  public void adminShellKeepsItsOutcomesOutOfTheGlobalMessageLayerBeforeTheMenuInclude() throws IOException {
    String admin = read(ADMIN_SHELL);
    String assign = "[#assign prqOwnMessages = true /]";
    String menu = "[#include \"/WEB-INF/global/pages/main-menu.ftl\" /]";
    assertEquals(1, count(admin, assign));
    assertEquals(1, count(admin, menu));
    assertTrue("the switch is set before main-menu.ftl includes generalMessages.ftl",
      admin.indexOf(assign) < admin.indexOf(menu));
  }

  @Test
  public void generalMessagesRendersTheHiddenListUnlessThePageOptsOut() throws IOException {
    String text = read(GENERAL_MESSAGES);
    String guard = "[#if !(prqOwnMessages!false)]";
    assertEquals("one opt-in guard, default off", 1, count(text, guard));
    int guardAt = text.indexOf(guard);
    int listAt = text.indexOf("<ul class=\"messages\" style=\"display: none;\">");
    int endAt = text.indexOf("[/#if]", listAt);
    assertTrue("the guard opens before the hidden list", guardAt >= 0 && guardAt < listAt);
    assertTrue("the guard closes after the hidden list", endAt > text.indexOf("</ul>", listAt));
    int errorsAt = text.lastIndexOf("[@s.iterator value=\"actionErrors\"]");
    assertTrue("both iterators stay inside the guard", errorsAt > guardAt && errorsAt < endAt);
  }
}
