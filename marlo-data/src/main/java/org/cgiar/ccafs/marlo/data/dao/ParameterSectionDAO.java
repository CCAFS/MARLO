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

package org.cgiar.ccafs.marlo.data.dao;

import org.cgiar.ccafs.marlo.data.model.ParameterSection;

import java.util.List;


public interface ParameterSectionDAO {

  /**
   * This method gets a section by its identifier.
   *
   * @param id is the section identifier.
   * @return a ParameterSection object, or null when it does not exist.
   */
  public ParameterSection find(long id);

  /**
   * This method gets every section, active or not, in display order.
   *
   * @return the sections ordered by sort_order, an empty list when there are none (never null).
   */
  public List<ParameterSection> findAll();

  /**
   * This method gets a section by its code, compared case-insensitively by the table collation.
   *
   * @param code is the section code.
   * @return a ParameterSection object, or null when no section has that code.
   */
  public ParameterSection findByCode(String code);

  /**
   * This method inserts a new section or updates an existing one. It never goes through the audited overloads.
   *
   * @param section is the section to persist.
   * @return the persisted section.
   */
  public ParameterSection save(ParameterSection section);
}
