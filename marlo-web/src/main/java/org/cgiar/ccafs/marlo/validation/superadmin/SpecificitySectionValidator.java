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

package org.cgiar.ccafs.marlo.validation.superadmin;

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.validation.BaseValidator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import javax.inject.Named;

/**
 * Rules of the specificity sections catalog save (CHG-SPECSECT-001 DA-006).
 * <p>
 * The rules live in {@link #findErrors(List, List)}, which needs no Struts context: it returns the field name and the
 * i18n key of every violation. {@link #validate(BaseAction, List, List)} turns them into field errors. The stored
 * sections are passed in by the caller, which loads them in {@code prepare()}: a manager call inside
 * {@code validate()} would commit what {@code prepare()} left half-edited.
 */
@Named
public class SpecificitySectionValidator extends BaseValidator {

  /** The pattern of a section code (DA-006): a lowercase letter followed by 1 to 49 letters or digits. */
  public static final Pattern CODE_PATTERN = Pattern.compile("^[a-z][a-zA-Z0-9]{1,49}$");

  /** Codes that mean "no section" in the UI and the history, so no real section may take them (X-1). */
  public static final Set<String> RESERVED_CODES = Set.of("other", "none", "mixed");

  public static final int NAME_MAX_LENGTH = 100;

  public static final String ERROR_CODE_INVALID = "specificitySections.error.code.invalid";
  public static final String ERROR_CODE_RESERVED = "specificitySections.error.code.reserved";
  public static final String ERROR_CODE_DUPLICATE = "specificitySections.error.code.duplicate";
  public static final String ERROR_NAME_REQUIRED = "specificitySections.error.name.required";
  public static final String ERROR_NAME_TOO_LONG = "specificitySections.error.name.tooLong";
  public static final String ERROR_NAME_DUPLICATE = "specificitySections.error.name.duplicate";
  public static final String ERROR_ID_UNKNOWN = "specificitySections.error.id.unknown";
  public static final String ERROR_ID_DUPLICATE = "specificitySections.error.id.duplicate";

  /** The property the posted rows are bound to; field errors are keyed {@code sections[i].code} / {@code .name}. */
  private static final String LIST_FIELD = "sections";

  public SpecificitySectionValidator() {
    super();
  }

  /**
   * Checks the posted catalog against the stored one.
   *
   * @param posted the posted rows in posted order; a null element is skipped.
   * @param stored the sections currently in the database (id, code and name are read); null is treated as empty.
   * @return the violations in field order, field name to i18n key (one per field), empty when the post is valid.
   */
  public Map<String, String> findErrors(List<ParameterSection> posted, List<ParameterSection> stored) {
    Map<String, String> errors = new LinkedHashMap<String, String>();
    if (posted == null) {
      return errors;
    }
    List<ParameterSection> storedRows = stored == null ? new ArrayList<ParameterSection>() : stored;

    Set<Long> storedIds = new HashSet<Long>();
    Set<String> takenCodes = new HashSet<String>();
    for (ParameterSection section : storedRows) {
      if (section == null) {
        continue;
      }
      if (section.getId() != null) {
        storedIds.add(section.getId());
      }
      if (section.getCode() != null) {
        takenCodes.add(this.fold(section.getCode()));
      }
    }

    Set<String> postedNames = new HashSet<String>();
    Set<Long> postedIds = new HashSet<Long>();
    for (int i = 0; i < posted.size(); i++) {
      ParameterSection row = posted.get(i);
      if (row == null) {
        continue;
      }
      String codeField = LIST_FIELD + "[" + i + "].code";
      String nameField = LIST_FIELD + "[" + i + "].name";

      if (row.getId() == null) {
        String codeError = this.checkNewCode(row.getCode(), takenCodes);
        if (codeError != null) {
          errors.put(codeField, codeError);
        }
        if (row.getCode() != null) {
          takenCodes.add(this.fold(row.getCode()));
        }
      } else if (!storedIds.contains(row.getId())) {
        errors.put(codeField, ERROR_ID_UNKNOWN);
      }

      String nameError = this.checkName(row, storedRows, postedNames);
      if (row.getId() != null && !postedIds.add(row.getId())) {
        nameError = ERROR_ID_DUPLICATE;
      }
      if (nameError != null) {
        errors.put(nameField, nameError);
      }
      String name = row.getName() == null ? "" : row.getName().trim();
      if (!name.isEmpty()) {
        postedNames.add(this.fold(name));
      }
    }
    return errors;
  }

  /**
   * Validates the posted catalog and reports each violation as a field error on the action.
   *
   * @param action the action being validated.
   * @param posted the posted rows, in posted order.
   * @param stored the sections as loaded in {@code prepare()}.
   */
  public void validate(BaseAction action, List<ParameterSection> posted, List<ParameterSection> stored) {
    Map<String, String> errors = this.findErrors(posted, stored);
    for (Map.Entry<String, String> error : errors.entrySet()) {
      action.addFieldError(error.getKey(), action.getText(error.getValue()));
    }
    if (!errors.isEmpty()) {
      action.addActionError(action.getText("saving.fields.required"));
    }
  }

  /**
   * The code of a new row. Reserved and taken are checked before the pattern, and both ignore case: the pattern wants
   * a lowercase first letter, so {@code Other} or {@code Projects} would otherwise only read as "invalid" and hide
   * the real reason it is refused.
   */
  private String checkNewCode(String code, Set<String> takenCodes) {
    if (code == null) {
      return ERROR_CODE_INVALID;
    }
    String folded = this.fold(code);
    if (RESERVED_CODES.contains(folded)) {
      return ERROR_CODE_RESERVED;
    }
    if (takenCodes.contains(folded)) {
      return ERROR_CODE_DUPLICATE;
    }
    if (!CODE_PATTERN.matcher(code).matches()) {
      return ERROR_CODE_INVALID;
    }
    return null;
  }

  /**
   * The name of a row: required after trimming, at most 100 characters, and not used (ignoring case) by another
   * stored section nor by an earlier posted row.
   */
  private String checkName(ParameterSection row, List<ParameterSection> storedRows, Set<String> postedNames) {
    String name = row.getName() == null ? "" : row.getName().trim();
    if (name.isEmpty()) {
      return ERROR_NAME_REQUIRED;
    }
    if (name.length() > NAME_MAX_LENGTH) {
      return ERROR_NAME_TOO_LONG;
    }
    String folded = this.fold(name);
    if (postedNames.contains(folded)) {
      return ERROR_NAME_DUPLICATE;
    }
    for (ParameterSection section : storedRows) {
      if (section == null || section.getName() == null) {
        continue;
      }
      boolean sameRow = row.getId() != null && row.getId().equals(section.getId());
      if (!sameRow && this.fold(section.getName().trim()).equals(folded)) {
        return ERROR_NAME_DUPLICATE;
      }
    }
    return null;
  }

  private String fold(String value) {
    return value.toLowerCase(Locale.ROOT);
  }
}
