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

package org.cgiar.ccafs.marlo.data.manager.impl;

import org.cgiar.ccafs.marlo.data.dao.ProjectPartnerPersonDAO;
import org.cgiar.ccafs.marlo.data.model.ProjectPartnerPerson;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Hand-written in-memory fake of {@link ProjectPartnerPersonDAO} (P-12: no mocking library). Shared by
 * {@link ActivityManagerImplSaveTest} (BUG-ACTIVITIES-SAVE-001-T04) and
 * {@link ActivityManagerImplDeleteTest} (BUG-ACTIVITIES-SAVE-001-T05).
 */
class FakeProjectPartnerPersonDAO implements ProjectPartnerPersonDAO {

  @Override
  public void deleteProjectPartnerPerson(long projectPartnerPersonId) {
    // not exercised: fixtures never set a projectPartnerPerson
  }

  @Override
  public boolean existProjectPartnerPerson(long projectPartnerPersonID) {
    return false;
  }

  @Override
  public ProjectPartnerPerson find(long id) {
    return null;
  }

  @Override
  public List<ProjectPartnerPerson> findAll() {
    return Collections.emptyList();
  }

  @Override
  public List<ProjectPartnerPerson> findAllActiveForProjectPartner(long projectPartnerId) {
    return Collections.emptyList();
  }

  @Override
  public List<ProjectPartnerPerson> findAllForOtherPartnerTypeWithDeliverableIdAndPartnerId(long deliverableId,
    long partnerId) {
    return Collections.emptyList();
  }

  @Override
  public List<ProjectPartnerPerson> findAllForProjectPartner(long projectPartnerId) {
    return Collections.emptyList();
  }

  @Override
  public List<Map<String, Object>> findPartner(long institutionId, long phaseId, long projectId, long userId) {
    return Collections.emptyList();
  }

  @Override
  public ProjectPartnerPerson save(ProjectPartnerPerson projectPartnerPerson) {
    return projectPartnerPerson;
  }
}
