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
package org.cgiar.ccafs.marlo.utils;

import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.RoleManager;
import org.cgiar.ccafs.marlo.data.model.CustomParameter;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.User;

import java.util.ArrayList;
import java.util.List;

import com.opensymphony.xwork2.TextProvider;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.slf4j.Logger;

/**
 * Builds the six emails of the partner and country-office requests (CHG-PARTREQ-001 FN-002, FN-003, FN-009, FN-010):
 * the two alerts to the support mailbox and the four answers to the requesters. Each email is the greeting
 * {@code email.role.dear}, a body key and the sign-off {@code email.role.bye}, inside the branded shell of its Global
 * Unit. The texts are read from the custom file of that unit with {@link UnitTextProvider}, because the JSON actions
 * that send them have no i18n interceptor. The arguments of a body are HTML-escaped; the arguments of a subject are
 * not, since the subject is a plain-text header. The class only builds text: whoever sends the email checks
 * {@link #isEnabled(GlobalUnit)} first, because the mail sender never suppresses mail to the notification mailbox.
 */
public final class PartnerRequestEmails {

  /** A subject and a body, ready for {@code SendMailS.send}. */
  public static final class Email {

    private final String subject;
    private final String body;

    Email(String subject, String body) {
      this.subject = subject;
      this.body = body;
    }

    public String getBody() {
      return this.body;
    }

    public String getSubject() {
      return this.subject;
    }
  }

  static final String SUPPORT_NAME_KEY = "marloRequestInstitution.mail.supportName";
  static final String NOT_PROVIDED_KEY = "marloRequestInstitution.mail.notProvided";

  private PartnerRequestEmails() {
  }

  /**
   * Builds an email: the subject from its plain arguments and the body inside the shell.
   *
   * @param texts the texts of the Global Unit of the email.
   * @param assetsUrl the URL the images of the shell are served from.
   * @param subjectKey the subject key.
   * @param subjectArgs the subject arguments, as they are shown.
   * @param dearName the name in the greeting.
   * @param bodyKey the body key.
   * @param bodyArgs the body arguments, to be escaped.
   */
  private static Email build(TextProvider texts, String assetsUrl, String subjectKey, String[] subjectArgs,
    String dearName, String bodyKey, String... bodyArgs) {
    return compose(texts, assetsUrl, subjectKey, subjectArgs, dearName,
      texts.getText(bodyKey, escapeAll(bodyArgs)));
  }

  /**
   * Wraps a body that is already built, with its arguments already escaped, between the greeting and the sign-off,
   * inside the shell.
   */
  private static Email compose(TextProvider texts, String assetsUrl, String subjectKey, String[] subjectArgs,
    String dearName, String content) {
    StringBuilder body = new StringBuilder();
    body.append(texts.getText("email.role.dear", new String[] {escape(dearName)}));
    body.append(content);
    body.append(texts.getText("email.role.bye"));
    String subject = texts.getText(subjectKey, plainAll(subjectArgs));
    return new Email(subject, EmailLayout.wrap(texts, assetsUrl, body.toString()));
  }

  private static String escape(String value) {
    return value == null ? "" : StringEscapeUtils.escapeHtml4(value);
  }

  /**
   * A text typed in a textarea, escaped, with its line breaks kept as {@code <br>}: an email client collapses a bare
   * line break, so a justification written in paragraphs would otherwise arrive as one block.
   */
  static String escapeMultiline(String value) {
    return value == null ? "" : escape(value.trim()).replaceAll("\\r\\n|\\r|\\n", "<br>");
  }

  private static String[] escapeAll(String[] values) {
    String[] escaped = new String[values.length];
    for (int i = 0; i < values.length; i++) {
      escaped[i] = escape(values[i]);
    }
    return escaped;
  }

  /**
   * Whether the Global Unit lets MARLO send these emails: the same rule as the email-notification switch has always
   * had, so a unit without the parameter, or with an empty value, sends. A missing unit sends nothing.
   */
  public static boolean isEnabled(GlobalUnit unit) {
    if (unit == null || unit.getCustomParameters() == null) {
      return false;
    }
    return unit.getCustomParameters().stream()
      .filter(c -> c.getParameter() != null && c.getParameter().getKey() != null
        && c.getParameter().getKey().equalsIgnoreCase(APConstants.CRP_EMAIL_NOTIFICATIONS))
      .allMatch(c -> c.getValue() == null || c.getValue().equalsIgnoreCase("true"));
  }

  /**
   * The addresses of the administrators that can be written to, comma separated in the form {@code SendMailS} parses;
   * a user without an email is skipped. Empty when there is none.
   */
  public static String administratorEmails(List<User> administrators) {
    List<String> emails = new ArrayList<String>();
    if (administrators != null) {
      for (User administrator : administrators) {
        if (administrator != null && StringUtils.isNotBlank(administrator.getEmail())) {
          emails.add(administrator.getEmail().trim());
        }
      }
    }
    return String.join(", ", emails);
  }

  /**
   * Looks up the administrators of the unit and returns their addresses as {@link #administratorEmails(List)} does.
   * A failed lookup is treated as "no administrator known": it is logged once, with the unit id and the exception and
   * no address, and the result is {@code null}, so that the caller sends the alert to the support mailbox alone
   * instead of losing it (CHG-PARTUNIT-001 FN-009).
   *
   * @param log the logger of the action, which owns the line.
   * @return the addresses, empty when no administrator can be written to, or {@code null} when the lookup failed.
   */
  public static String findAdministratorEmails(RoleManager roleManager, GlobalUnit unit, Logger log) {
    try {
      return administratorEmails(
        unit == null || unit.getId() == null ? null : roleManager.findUnitAdministrators(unit.getId()));
    } catch (Exception e) {
      log.warn("Could not read the administrators of the Global Unit {}; the alert goes to the support mailbox",
        unit == null ? null : unit.getId(), e);
      return null;
    }
  }

  /** The link to the review screen of the unit, as the alerts show it. */
  public static String reviewUrl(String baseUrl, GlobalUnit unit) {
    return baseUrl + "/admin/" + StringUtils.defaultString(acronym(unit)) + "/marloInstitutions.do";
  }

  /** The email to the administrators of the unit for a new country-office request. */
  public static Email newOffice(GlobalUnit unit, String assetsUrl, String requesterName, String requesterEmail,
    String institution, String countries, String countriesIso, String sourceProject, String reviewUrl) {
    TextProvider texts = unitTexts(unit);
    return build(texts, assetsUrl, "marloRequestInstitution.office.email.subject",
      new String[] {acronym(unit), countriesIso, institution}, texts.getText(SUPPORT_NAME_KEY),
      "marloRequestInstitution.mail.newOffice", requesterName, requesterEmail, institution, countries,
      sourceProject, reviewUrl);
  }

  /** The email to the administrators of the unit for a new partner request. */
  public static Email newPartner(GlobalUnit unit, String assetsUrl, String requesterName, String requesterEmail,
    String name, String acronym, String type, String country, String website, String source, String reviewUrl) {
    TextProvider texts = unitTexts(unit);
    String notProvided = texts.getText(NOT_PROVIDED_KEY);
    return build(texts, assetsUrl, "marloRequestInstitution.email.subject", new String[] {acronym(unit), name},
      texts.getText(SUPPORT_NAME_KEY), "marloRequestInstitution.mail.newPartner", requesterName, requesterEmail, name,
      orDefault(acronym, notProvided), type, country, orDefault(website, notProvided), source, reviewUrl);
  }

  /**
   * The answer to the requester of accepted country offices. An accept closes a request whose country the
   * institution already had without adding it, so the email names the added countries and the ones that were
   * already registered apart; when nothing was added it says so in its subject and body instead of "Approved".
   *
   * @param addedCountries the countries added by this decision, comma separated; empty when none was added.
   * @param existingCountries the requested countries the institution already had; empty when there were none.
   */
  public static Email officeAccepted(GlobalUnit unit, String assetsUrl, String dearName, String institution,
    String addedCountries, String existingCountries) {
    TextProvider texts = unitTexts(unit);
    boolean anyAdded = addedCountries != null && !addedCountries.trim().isEmpty();
    boolean anyExisting = existingCountries != null && !existingCountries.trim().isEmpty();
    if (!anyAdded && anyExisting) {
      return build(texts, assetsUrl, "marloRequestInstitution.office.existing.email.subject",
        new String[] {institution}, dearName, "marloRequestInstitution.mail.officeAlreadyRegistered", institution,
        existingCountries);
    }
    String content = texts.getText("marloRequestInstitution.mail.officeAccepted",
      new String[] {escape(institution), escape(addedCountries)});
    if (anyExisting) {
      content += texts.getText("marloRequestInstitution.mail.officeAcceptedExisting",
        new String[] {escape(existingCountries)});
    }
    return compose(texts, assetsUrl, "marloRequestInstitution.office.accept.email.subject",
      new String[] {institution}, dearName, content);
  }

  /** The answer to the requester of a rejected country office. */
  public static Email officeRejected(GlobalUnit unit, String assetsUrl, String dearName, String institution,
    String countries, String justification) {
    TextProvider texts = unitTexts(unit);
    return compose(texts, assetsUrl, "marloRequestInstitution.office.reject.email.subject",
      new String[] {institution}, dearName, texts.getText("marloRequestInstitution.mail.officeRejected",
        new String[] {escape(institution), escape(countries), escapeMultiline(justification)}));
  }

  /** The answer to the requester of an accepted partner. */
  public static Email partnerAccepted(GlobalUnit unit, String assetsUrl, String dearName, String institution,
    String partnerName) {
    TextProvider texts = unitTexts(unit);
    return build(texts, assetsUrl, "marloRequestInstitution.accept.email.subject", new String[] {partnerName},
      dearName, "marloRequestInstitution.mail.accepted", institution);
  }

  /** The answer to the requester of a rejected partner. */
  public static Email partnerRejected(GlobalUnit unit, String assetsUrl, String dearName, String partnerName,
    String justification) {
    TextProvider texts = unitTexts(unit);
    return compose(texts, assetsUrl, "marloRequestInstitution.reject.email.subject", new String[] {partnerName},
      dearName, texts.getText("marloRequestInstitution.mail.rejected",
        new String[] {escape(partnerName), escapeMultiline(justification)}));
  }

  /**
   * The texts of a Global Unit, read from its own custom file and not from the shared provider, which holds whichever
   * unit the server served last. A unit with no custom file gets the base texts.
   */
  public static TextProvider unitTexts(GlobalUnit unit) {
    String file = null;
    if (unit != null && unit.getCustomParameters() != null) {
      for (CustomParameter parameter : unit.getCustomParameters()) {
        if (parameter.getParameter() != null && APConstants.CRP_CUSTOM_FILE.equals(parameter.getParameter().getKey())) {
          file = parameter.getValue();
        }
      }
    }
    return UnitTextProvider.forCustomFile(file);
  }

  private static String acronym(GlobalUnit unit) {
    return unit == null ? null : unit.getAcronym();
  }

  /** The value, or the default text when the requester left the optional field empty. */
  private static String orDefault(String value, String defaultText) {
    return value == null || value.trim().isEmpty() ? defaultText : value;
  }

  private static String[] plainAll(String[] values) {
    String[] plain = new String[values.length];
    for (int i = 0; i < values.length; i++) {
      plain[i] = values[i] == null ? "" : values[i];
    }
    return plain;
  }
}
