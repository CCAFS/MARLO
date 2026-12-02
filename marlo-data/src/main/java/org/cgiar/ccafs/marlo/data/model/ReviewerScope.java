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

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * The Global Units whose partner requests a user may decide. Built once per request: {@link #any()} for a
 * superadmin, {@link #units(Set)} for a unit administrator (the units returned by
 * {@code RoleManager.findAdministeredUnitIds}).
 * A request without a unit is permitted by {@link #any()} only.
 */
public final class ReviewerScope {

  private static final ReviewerScope ANY = new ReviewerScope(true, Collections.<Long>emptySet());

  /**
   * @return the scope that permits every request, including one without a unit.
   */
  public static ReviewerScope any() {
    return ANY;
  }

  /**
   * @param unitIds the ids of the permitted units; null is read as none. The set is copied, and null elements
   *        are dropped.
   * @return a scope that permits only requests of those units.
   */
  public static ReviewerScope units(Set<Long> unitIds) {
    Set<Long> copy = new HashSet<>();
    if (unitIds != null) {
      for (Long unitId : unitIds) {
        if (unitId != null) {
          copy.add(unitId);
        }
      }
    }
    return new ReviewerScope(false, Collections.unmodifiableSet(copy));
  }

  private final boolean all;

  private final Set<Long> unitIds;

  private ReviewerScope(boolean all, Set<Long> unitIds) {
    this.all = all;
    this.unitIds = unitIds;
  }

  /**
   * @return the ids of the permitted units, unmodifiable; empty for {@link #any()}, which is not bound to units.
   */
  public Set<Long> getUnitIds() {
    return this.unitIds;
  }

  /**
   * @return true when this scope permits every request, including one without a unit.
   */
  public boolean isAny() {
    return this.all;
  }

  /**
   * @return true when this scope permits no request at all.
   */
  public boolean isEmpty() {
    return !this.all && this.unitIds.isEmpty();
  }

  /**
   * @param unit the unit of a request; null for a request without a unit.
   * @return true when a request of that unit may be decided under this scope.
   */
  public boolean permits(GlobalUnit unit) {
    if (this.all) {
      return true;
    }
    return unit != null && unit.getId() != null && this.unitIds.contains(unit.getId());
  }

}
