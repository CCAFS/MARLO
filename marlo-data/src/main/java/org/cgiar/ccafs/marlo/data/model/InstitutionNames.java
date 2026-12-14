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

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The one way institution names are compared by the duplicate guard (FN-006, design 7.3): Unicode lower case, every
 * run of white space or Unicode space separators (tab, no-break space U+00A0, narrow no-break space U+202F, ...)
 * collapsed to a single space, leading and trailing spaces removed. Accents are significant: "Asociacion" and its
 * accented spelling are two names (J-24).
 */
public final class InstitutionNames {

  private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");

  private InstitutionNames() {
  }

  /**
   * @param name any name, possibly null.
   * @return the name in its comparable form; the empty string for a null, empty or all-space name.
   */
  public static String normalize(String name) {
    if (name == null) {
      return "";
    }
    // Replace first, trim second: String.trim() leaves a leading or trailing no-break space in place.
    return SPACES.matcher(name.toLowerCase(Locale.ROOT)).replaceAll(" ").trim();
  }

  /**
   * @return true when both names are non-blank and equal once normalized. A blank name never matches anything, so an
   *         institution without a name is never reported as a duplicate.
   */
  public static boolean sameName(String first, String second) {
    String normalized = normalize(first);
    return !normalized.isEmpty() && normalized.equals(normalize(second));
  }
}
