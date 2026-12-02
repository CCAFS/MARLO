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
package org.cgiar.ccafs.marlo.data.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-PARTUNIT-001-T03: the name comparison behind the duplicate guard (FN-006, design 7.3, J-23, J-24). Every
 * expected value is written by hand from the requirement: case-insensitive, leading and trailing spaces removed, inner
 * runs of spaces collapsed to one, accents significant.
 */
public class InstitutionNamesTest {

  private static final String NBSP = String.valueOf((char) 0x00A0);
  private static final String NARROW_NBSP = String.valueOf((char) 0x202F);
  private static final String O_ACUTE = String.valueOf((char) 0x00F3);

  private static void assertSame(String first, String second) {
    assertTrue("'" + first + "' should match '" + second + "'", InstitutionNames.sameName(first, second));
    assertTrue("'" + second + "' should match '" + first + "'", InstitutionNames.sameName(second, first));
  }

  private static void assertDifferent(String first, String second) {
    assertFalse("'" + first + "' should not match '" + second + "'", InstitutionNames.sameName(first, second));
    assertFalse("'" + second + "' should not match '" + first + "'", InstitutionNames.sameName(second, first));
  }

  @Test
  public void caseAndSurroundingAndInnerSpacesDoNotMatter() {
    assertSame("World  Vision International ", "world vision international");
    assertSame("WORLD VISION INTERNATIONAL", "world vision international");
    assertSame("  World Vision", "World Vision");
  }

  @Test
  public void tabsAndNonBreakingSpacesCountAsSpaces() {
    assertSame("World\tVision", "world vision");
    assertSame("World" + NBSP + "Vision", "world vision");
    assertSame("World" + NARROW_NBSP + "Vision", "world vision");
    assertSame("World " + NBSP + NARROW_NBSP + "\t Vision", "world vision");
    assertSame(NBSP + "World Vision" + NARROW_NBSP, "world vision");
  }

  @Test
  public void differentWordsOrAccentsDoNotMatch() {
    assertDifferent("World Vision", "World Visions");
    assertDifferent("Asociaci" + O_ACUTE + "n", "Asociacion");
    assertDifferent("World Vision", "WorldVision");
  }

  @Test
  public void aBlankOrMissingNameMatchesNothing() {
    assertDifferent(null, null);
    assertDifferent("", "");
    assertDifferent("   ", NBSP);
    assertDifferent(null, "World Vision");
    assertDifferent("", "World Vision");
  }

  @Test
  public void normalizeIsLowerCaseWithSingleSpaces() {
    String messy = "  World " + NBSP + " Vision\tInternational ";
    assertEquals("world vision international", InstitutionNames.normalize(messy));
    assertEquals("", InstitutionNames.normalize(null));
    assertEquals("", InstitutionNames.normalize(" \t "));
  }
}
