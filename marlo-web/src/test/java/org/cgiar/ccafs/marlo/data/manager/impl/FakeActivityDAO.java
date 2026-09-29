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

import org.cgiar.ccafs.marlo.data.dao.ActivityDAO;
import org.cgiar.ccafs.marlo.data.model.Activity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-written in-memory fake of {@link ActivityDAO} (P-12: no mocking library). Shared by
 * {@link ActivityManagerImplSaveTest} (BUG-ACTIVITIES-SAVE-001-T04) and
 * {@link ActivityManagerImplDeleteTest} (BUG-ACTIVITIES-SAVE-001-T05).
 * <p>
 * The fixed lookup (DD-1) is reproduced in {@link #getActivitiesByComposedIDPhaseIDProjectID}: filtered by composed
 * id, phase and project, newest id first.
 */
class FakeActivityDAO implements ActivityDAO {

  private final Map<Long, Activity> store = new LinkedHashMap<>();
  private final Map<Long, Integer> deleteCallCounts = new LinkedHashMap<>();
  private long nextId = 1;
  private int insertCount;
  private int updateCount;

  @Override
  public void deleteActivity(long activityId) {
    Activity activity = store.get(activityId);
    if (activity != null) {
      activity.setActive(false);
    }
    deleteCallCounts.merge(activityId, 1, Integer::sum);
  }

  @Override
  public boolean existActivity(long activityID) {
    return store.containsKey(activityID);
  }

  @Override
  public Activity find(long id) {
    return store.get(id);
  }

  @Override
  public List<Activity> findAll() {
    return new ArrayList<>(store.values());
  }

  @Override
  public List<Activity> getActiveActivitiesByProject(long projectId, long phaseId) {
    return Collections.emptyList();
  }

  @Override
  public List<Map<String, Object>> getActivityTitleRelations(long globalUnitId, long currentPhaseId) {
    return Collections.emptyList();
  }

  @Override
  public List<Activity> getActivitiesByComposedID(String composedID, long phaseId) {
    return Collections.emptyList();
  }

  @Override
  public List<Activity> getActivitiesByComposedIDPhaseIDProjectID(String composedID, long phaseId, long projectId) {
    List<Activity> matches = new ArrayList<>();
    for (Activity activity : store.values()) {
      if (activity.isActive() && composedID.equals(activity.getComposeID()) && activity.getPhase() != null
        && activity.getPhase().getId() != null && activity.getPhase().getId().longValue() == phaseId
        && activity.getProject() != null && activity.getProject().getId() != null
        && activity.getProject().getId().longValue() == projectId) {
        matches.add(activity);
      }
    }
    // Fixed lookup (DD-1): newest copy first.
    matches.sort((a, b) -> Long.compare(b.getId(), a.getId()));
    return matches;
  }

  @Override
  public int getActivitiesByDeliverableAndPhaseQuantity(long deliverableId, long phaseId) {
    return 0;
  }

  @Override
  public List<Activity> getActivitiesByProject(long projectId, long phaseId) {
    return Collections.emptyList();
  }

  @Override
  public int getActivitiesByProjectAndUserQuantity(long projectId, long phaseId, long projectPersonId) {
    return 0;
  }

  @Override
  public Activity save(Activity activity) {
    if (activity.getId() == null) {
      activity.setId(nextId++);
      insertCount++;
    } else {
      updateCount++;
    }
    store.put(activity.getId(), activity);
    return activity;
  }

  Collection<Activity> all() {
    return store.values();
  }

  /**
   * How many times {@link #deleteActivity(long)} was called for one activity id. Used by the delete-walk
   * falsifier: a walk that starts at the current phase instead of its next phase deactivates the current row
   * twice.
   */
  int getDeleteCallCount(long activityId) {
    return deleteCallCounts.getOrDefault(activityId, 0);
  }

  int getInsertCount() {
    return insertCount;
  }

  int getUpdateCount() {
    return updateCount;
  }

  void seed(Activity activity) {
    store.put(activity.getId(), activity);
    if (activity.getId() >= nextId) {
      nextId = activity.getId() + 1;
    }
  }
}
