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

package org.cgiar.ccafs.marlo.data.manager;

import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.User;

import java.util.List;

/**
 * Manager of the specificity sections catalog (CHG-SPECSECT-001).
 */
public interface ParameterSectionManager {

  /**
   * This method gets every section, active or not, in display order.
   *
   * @return the sections ordered by sort order, an empty list when there are none (never null).
   */
  public List<ParameterSection> findAll();

  /**
   * This method gets a section by its code.
   *
   * @param code is the section code.
   * @return a ParameterSection object, or null when no section has that code.
   */
  public ParameterSection findByCode(String code);

  /**
   * This method saves the posted catalog in one unit. A posted row without id is created, copying only code, name,
   * description and active flag; a posted row with id is updated (name, description, active flag and order, never the
   * code). The order of a row is its 1-based position in the posted list. A section that is not posted is left
   * untouched: sections are never deleted. Every change leaves a row in the insert-only history.
   *
   * @param posted is the posted catalog, in display order.
   * @param user is the Super Admin that saves; it signs every history row.
   */
  public void saveCatalog(List<ParameterSection> posted, User user);
}
