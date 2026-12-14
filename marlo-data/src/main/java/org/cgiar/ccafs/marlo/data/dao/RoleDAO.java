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

import org.cgiar.ccafs.marlo.data.model.Role;
import org.cgiar.ccafs.marlo.data.model.User;

import java.util.List;
import java.util.Set;


public interface RoleDAO {

  /**
   * This method removes a specific role value from the database.
   * 
   * @param roleId is the role identifier.
   * @return true if the role was successfully deleted, false otherwise.
   */
  public void deleteRole(long roleId);

  /**
   * This method validate if the role identify with the given id exists in the system.
   * 
   * @param roleID is a role identifier.
   * @return true if the role exists, false otherwise.
   */
  public boolean existRole(long roleID);

  /**
   * This method gets a role object by a given role identifier.
   * 
   * @param roleID is the role identifier.
   * @return a Role object.
   */
  public Role find(long id);

  /**
   * This method gets a list of role that are active
   * 
   * @return a list from Role null if no exist records
   */
  public List<Role> findAll();

  /**
   * This method gets the list of roles that belong to a given global unit.
   *
   * @param globalUnitId globalUnit identifier
   * @return a list from Role, empty if no exist records
   */
  public List<Role> findAllByGlobalUnit(long globalUnitId);


  /**
   * This method gets a list of role that are active
   * 
   * @param globalUnitId globaUnit identifier
   * @param acronym acronym
   * @return a list from Role null if no exist records
   */
  public List<Role> findByGloablUnitAndAcronym(long globalUnitId, String acronym);

  /**
   * The Global Units a user administers (CHG-PARTUNIT-001 SEC-001): the user is active and has an active membership
   * of the unit, the unit's admin area is on, and the user holds there the {@code CRP-Admin} role or a role granted
   * the admin edit privilege.
   *
   * @param userId the user identifier.
   * @return the distinct ids of the administered units, empty when none.
   */
  public Set<Long> findAdministeredUnitIds(long userId);

  /**
   * The users who administer a Global Unit (same definition as {@link #findAdministeredUnitIds(long)}), with a
   * non-blank email, one entry per user.
   *
   * @param unitId the global unit identifier.
   * @return the administrators, empty when none.
   */
  public List<User> findUnitAdministrators(long unitId);

  /**
   * Clone role_permissions from template global unit roles to target global unit roles by matching acronym.
   *
   * @param templateGlobalUnitId template global unit id
   * @param targetGlobalUnitId target global unit id
   * @return number of inserted rows
   */
  public int cloneRolePermissionsByAcronym(long templateGlobalUnitId, long targetGlobalUnitId);

  /**
   * Ensure target Global Unit has a SuperAdmin role and seed its permissions from template Global Unit.
   *
   * @param targetGlobalUnitId target global unit id
   * @param templateGlobalUnitId template global unit id used as permissions source
   * @return number of inserted role_permissions rows
   */
  public int ensureSuperAdminRoleAndPermissions(long targetGlobalUnitId, long templateGlobalUnitId);

  /**
   * Validate that all permission names exist in permissions table.
   *
   * @param permissionNames permission literals to validate
   * @return true when all permission names exist
   */
  public boolean existsPermissionsByNames(List<String> permissionNames);


  /**
   * This method saves the information of the given role
   * 
   * @param role - is the role object with the new information to be added/updated.
   * @return a number greater than 0 representing the new ID assigned by the database, 0 if the role was
   *         updated
   *         or -1 is some error occurred.
   */
  public Role save(Role role);
}
