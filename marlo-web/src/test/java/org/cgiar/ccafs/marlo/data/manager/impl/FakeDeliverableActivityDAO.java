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

import org.cgiar.ccafs.marlo.data.dao.DeliverableActivityDAO;
import org.cgiar.ccafs.marlo.data.model.DeliverableActivity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-written in-memory fake of {@link DeliverableActivityDAO} (P-12: no mocking library). Shared by
 * {@link ActivityManagerImplSaveTest} (BUG-ACTIVITIES-SAVE-001-T04) and
 * {@link ActivityManagerImplDeleteTest} (BUG-ACTIVITIES-SAVE-001-T05).
 */
class FakeDeliverableActivityDAO implements DeliverableActivityDAO {

  private final Map<Long, DeliverableActivity> store = new LinkedHashMap<>();
  private long nextId = 1;
  private int insertCount;
  private int deactivateCount;

  @Override
  public void deleteDeliverableActivity(long deliverableActivityId) {
    DeliverableActivity link = store.get(deliverableActivityId);
    if (link != null) {
      link.setActive(false);
    }
    deactivateCount++;
  }

  @Override
  public boolean existDeliverableActivity(long deliverableActivityID) {
    return store.containsKey(deliverableActivityID);
  }

  @Override
  public DeliverableActivity find(long id) {
    return store.get(id);
  }

  @Override
  public List<DeliverableActivity> findAll() {
    return new ArrayList<>(store.values());
  }

  @Override
  public DeliverableActivity findByDeliverableAndActivitie(long deliverableId, long activityId) {
    return null;
  }

  @Override
  public List<DeliverableActivity> getDeliverableActivitiesByDeliverableID(long deliverableID) {
    return Collections.emptyList();
  }

  @Override
  public List<DeliverableActivity> getDeliverableActivitiesByDeliverableIDActivityAndPhase(long deliverableID,
    long activityID, long phaseId) {
    return Collections.emptyList();
  }

  @Override
  public List<DeliverableActivity> getDeliverableActivitiesByDeliverableIDAndPhase(long deliverableID,
    long phaseId) {
    return Collections.emptyList();
  }

  @Override
  public DeliverableActivity save(DeliverableActivity deliverableActivity) {
    if (deliverableActivity.getId() == null) {
      deliverableActivity.setId(nextId++);
      insertCount++;
    }
    store.put(deliverableActivity.getId(), deliverableActivity);
    return deliverableActivity;
  }

  Collection<DeliverableActivity> allLinks() {
    return store.values();
  }

  int getDeactivateCount() {
    return deactivateCount;
  }

  int getInsertCount() {
    return insertCount;
  }
}
