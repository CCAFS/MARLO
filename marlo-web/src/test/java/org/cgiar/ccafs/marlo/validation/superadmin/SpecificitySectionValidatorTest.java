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

import org.cgiar.ccafs.marlo.data.model.ParameterSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Each "BUT" clause of DA-006 (AC-003), tested on the rules without a Struts context. That {@code validate()} runs
 * only on save and that errors block persistence is not provable here; it is checked live (T12).
 */
public class SpecificitySectionValidatorTest {

  private SpecificitySectionValidator validator;
  private List<ParameterSection> stored;

  private static ParameterSection section(Long id, String code, String name) {
    ParameterSection section = new ParameterSection();
    section.setId(id);
    section.setCode(code);
    section.setName(name);
    return section;
  }

  private Map<String, String> check(ParameterSection... posted) {
    return validator.findErrors(new ArrayList<ParameterSection>(Arrays.asList(posted)), stored);
  }

  private void assertOnly(Map<String, String> errors, String field, String key) {
    assertEquals(errors.toString(), 1, errors.size());
    assertEquals(key, errors.get(field));
  }

  @Before
  public void setUp() {
    validator = new SpecificitySectionValidator();
    stored = new ArrayList<ParameterSection>();
    stored.add(section(1L, "projects", "Projects"));
    stored.add(section(2L, "reporting", "Reporting"));
  }

  @Test
  public void aValidNewRowHasNoErrors() {
    assertTrue(this.check(section(null, "climateServices", "Climate services")).isEmpty());
  }

  @Test
  public void anExistingRowPostedUnchangedHasNoErrors() {
    assertTrue(this.check(section(1L, "projects", "Projects"), section(2L, "reporting", "Reporting")).isEmpty());
  }

  @Test
  public void aCodeThatDiffersOnlyInCaseFromAStoredOneIsADuplicate() {
    this.assertOnly(this.check(section(null, "Projects", "Another")), "sections[0].code",
      SpecificitySectionValidator.ERROR_CODE_DUPLICATE);
  }

  @Test
  public void aCodeRepeatedInThePostIsADuplicate() {
    this.assertOnly(this.check(section(null, "alpha", "Alpha"), section(null, "Alpha", "Beta")), "sections[1].code",
      SpecificitySectionValidator.ERROR_CODE_DUPLICATE);
  }

  @Test
  public void reservedCodesAreRefusedInAnyCase() {
    for (String code : new String[] {"other", "none", "mixed", "Other", "MIXED", "None"}) {
      this.assertOnly(this.check(section(null, code, "Name " + code)), "sections[0].code",
        SpecificitySectionValidator.ERROR_CODE_RESERVED);
    }
  }

  @Test
  public void aNameThatDiffersOnlyInCaseFromAStoredOneIsADuplicate() {
    this.assertOnly(this.check(section(null, "extra", "PROJECTS")), "sections[0].name",
      SpecificitySectionValidator.ERROR_NAME_DUPLICATE);
  }

  @Test
  public void aNameThatDiffersOnlyInCaseFromAnEarlierPostedOneIsADuplicate() {
    this.assertOnly(this.check(section(null, "alpha", "Climate"), section(null, "beta", "cLiMaTe")),
      "sections[1].name", SpecificitySectionValidator.ERROR_NAME_DUPLICATE);
  }

  @Test
  public void anExistingRowMayKeepItsOwnNameWithAnotherCase() {
    assertTrue(this.check(section(1L, "projects", "PROJECTS")).isEmpty());
  }

  @Test
  public void aBlankOrWhitespaceNameIsRequired() {
    for (String name : new String[] {null, "", "   ", "\t "}) {
      this.assertOnly(this.check(section(null, "alpha", name)), "sections[0].name",
        SpecificitySectionValidator.ERROR_NAME_REQUIRED);
    }
  }

  @Test
  public void aNameIsTrimmedBeforeItIsComparedAndMeasured() {
    this.assertOnly(this.check(section(null, "extra", "  projects  ")), "sections[0].name",
      SpecificitySectionValidator.ERROR_NAME_DUPLICATE);
    assertTrue(this.check(section(null, "extra", "  " + StringUtils.repeat('n', 100) + "  ")).isEmpty());
  }

  @Test
  public void aNameOfOneHundredAndOneCharactersIsTooLong() {
    this.assertOnly(this.check(section(null, "alpha", StringUtils.repeat('n', 101))), "sections[0].name",
      SpecificitySectionValidator.ERROR_NAME_TOO_LONG);
  }

  @Test
  public void aCodeOutsideThePatternIsInvalid() {
    String[] codes = {"1abc", "a", "a-b", StringUtils.repeat('a', 51), "Abc", "ab c", "", null};
    for (String code : codes) {
      this.assertOnly(this.check(section(null, code, "Name for " + code)), "sections[0].code",
        SpecificitySectionValidator.ERROR_CODE_INVALID);
    }
  }

  @Test
  public void theLimitsOfThePatternAreAccepted() {
    assertTrue(this.check(section(null, "ab", "Two"), section(null, "a" + StringUtils.repeat('b', 49), "Fifty"))
      .isEmpty());
  }

  @Test
  public void aPostedIdThatDoesNotExistIsRefused() {
    this.assertOnly(this.check(section(99L, "ghost", "Ghost")), "sections[0].code",
      SpecificitySectionValidator.ERROR_ID_UNKNOWN);
  }

  @Test
  public void theSameIdPostedTwiceIsRefused() {
    this.assertOnly(this.check(section(1L, "projects", "Projects"), section(1L, "projects", "Projects renamed")),
      "sections[1].name", SpecificitySectionValidator.ERROR_ID_DUPLICATE);
  }

  @Test
  public void everyViolationIsReportedAtOnceAndNullRowsAreSkipped() {
    Map<String, String> errors = validator.findErrors(
      Arrays.asList(section(null, "1abc", ""), null, section(null, "other", "Other thing")), stored);
    assertEquals(3, errors.size());
    assertEquals(SpecificitySectionValidator.ERROR_CODE_INVALID, errors.get("sections[0].code"));
    assertEquals(SpecificitySectionValidator.ERROR_NAME_REQUIRED, errors.get("sections[0].name"));
    assertEquals(SpecificitySectionValidator.ERROR_CODE_RESERVED, errors.get("sections[2].code"));
  }

  @Test
  public void anEmptyOrNullPostHasNoErrors() {
    assertTrue(validator.findErrors(null, stored).isEmpty());
    assertTrue(validator.findErrors(new ArrayList<ParameterSection>(), null).isEmpty());
  }
}
