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

import org.cgiar.ccafs.marlo.data.manager.DeliverableActivityManager;
import org.cgiar.ccafs.marlo.data.model.DeliverableActivity;

import java.util.Collections;
import java.util.List;

/**
 * Hand-written in-memory fake of {@link DeliverableActivityManager} (P-12: no mocking library). Shared by
 * {@link ActivityManagerImplSaveTest} (BUG-ACTIVITIES-SAVE-001-T04) and
 * {@link ActivityManagerImplDeleteTest} (BUG-ACTIVITIES-SAVE-001-T05). Every method increments the call
 * counter so a test can assert the manager was never reached from inside the phase walk (DD-3).
 */
class FakeDeliverableActivityManager implements DeliverableActivityManager {

  private int calls;

  @Override
  public void deleteDeliverableActivity(long deliverableActivityId) {
    calls++;
  }

  @Override
  public boolean existDeliverableActivity(long deliverableActivityID) {
    calls++;
    return false;
  }

  @Override
  public List<DeliverableActivity> findAll() {
    calls++;
    return Collections.emptyList();
  }

  @Override
  public DeliverableActivity findByDeliverableAndActivitie(long deliverableId, long activityId) {
    calls++;
    return null;
  }

  @Override
  public List<DeliverableActivity> getDeliverableActivitiesByDeliverableID(long deliverableID) {
    calls++;
    return Collections.emptyList();
  }

  @Override
  public List<DeliverableActivity> getDeliverableActivitiesByDeliverableIDActivityAndPhase(long deliverableID,
    long activityID, long phaseId) {
    calls++;
    return Collections.emptyList();
  }

  @Override
  public List<DeliverableActivity> getDeliverableActivitiesByDeliverableIDAndPhase(long deliverableID,
    long phaseId) {
    calls++;
    return Collections.emptyList();
  }

  @Override
  public DeliverableActivity getDeliverableActivityById(long deliverableActivityID) {
    calls++;
    return null;
  }

  @Override
  public DeliverableActivity saveDeliverableActivity(DeliverableActivity deliverableActivity) {
    calls++;
    return deliverableActivity;
  }

  int getTotalCalls() {
    return calls;
  }
}
