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

import org.cgiar.ccafs.marlo.data.model.Institution;

import java.util.List;


/**
 * @author Hermes Jiménez - CIAT/CCAFS
 */

public interface InstitutionDAO {

  /**
   * This method removes a specific institution value from the database.
   * 
   * @param institutionId is the institution identifier.
   * @return true if the institution was successfully deleted, false otherwise.
   */
  public void deleteInstitution(long institutionId);

  /**
   * This method validate if the institution identify with the given id exists in the system.
   * 
   * @param institutionId is a institution identifier.
   * @return true if the institution exists, false otherwise.
   */
  public boolean existInstitution(long institutionId);

  /**
   * This method gets a institution object by a given institution identifier.
   * 
   * @param institutionId is the crpParameter identifier.
   * @return a Institution object.
   */
  public Institution find(long id);

  /**
   * This method gets an institution only when it is still active, checking institutions.is_active in SQL before the
   * entity is loaded. Institution.isActive() reads the same column since A2-2535; the query is kept so callers get
   * null for an inactive institution without loading it first.
   * 
   * @param id is the institution identifier
   * @return the Institution when it exists and is active, null otherwise
   */
  public Institution findActive(long id);

  /**
   * The active institutions that have a headquarters in the given country, read with a shared lock on the latest
   * committed rows (the duplicate guard of the partner request accept, design 7.3). An institution with several
   * headquarters rows in the country is listed once per row. The caller must hold the lock of the country row
   * ({@code LocElementDAO.lockForUpdate}) so a concurrent accept for the same country cannot slip past this read.
   * 
   * @param locElementId is the country (location element) identifier.
   * @return the institutions; never null, empty when there is none.
   */
  public List<Institution> findActiveHeadquarteredIn(long locElementId);

  /**
   * This method gets a list of institution that are active
   * 
   * @return a list from Institution null if no exist records
   */
  public List<Institution> findAll();

  /**
   * This method gets a list of ppa institution that are active for the crp
   * 
   * @param crpId the crp id we want to search institutions
   * @return a list from Institution null if no exist records
   */
  public List<Institution> findPPAInstitutions(long crpID);

  /**
   * get intitution quantity by crp and phase
   * 
   * @author IBD
   * @param phase phase of the project
   * @param institutionId intitution id
   * @param crpId crp id
   * @return quantity of intitutions
   */
  int getQuantityInstitutionByCrpAndPhase(long institutionId, long phaseId, long crpId);

  /**
   * This method saves the information of the given institution
   * 
   * @param Institution - is the institution object with the new information to be added/updated.
   * @return a number greater than 0 representing the new ID assigned by the database, 0 if the institution was
   *         updated
   *         or -1 is some error occurred.
   */
  public Institution save(Institution institution);

  public List<Institution> searchInstitution(String searchValue, int ppaPartner, int onlyPPA, long crpID);
}
