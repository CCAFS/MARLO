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


import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.dao.ActivityDAO;
import org.cgiar.ccafs.marlo.data.dao.DeliverableActivityDAO;
import org.cgiar.ccafs.marlo.data.dao.PhaseDAO;
import org.cgiar.ccafs.marlo.data.dao.ProjectDAO;
import org.cgiar.ccafs.marlo.data.dao.ProjectPartnerPersonDAO;
import org.cgiar.ccafs.marlo.data.manager.ActivityManager;
import org.cgiar.ccafs.marlo.data.manager.DeliverableActivityManager;
import org.cgiar.ccafs.marlo.data.model.Activity;
import org.cgiar.ccafs.marlo.data.model.DeliverableActivity;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.ProjectPartnerPerson;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Named;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Christian Garcia
 */
@Named
public class ActivityManagerImpl implements ActivityManager {

  private static final Logger LOG = LoggerFactory.getLogger(ActivityManagerImpl.class);

  private ActivityDAO activityDAO;
  private PhaseDAO phaseDAO;
  private ProjectDAO projectDAO;
  private DeliverableActivityDAO deliverableActivityDAO;
  private DeliverableActivityManager deliverableActivityManager;
  private ProjectPartnerPersonDAO projectPartnerPersonDAO;


  @Inject
  public ActivityManagerImpl(ActivityDAO activityDAO, PhaseDAO phaseDAO, ProjectDAO projectDAO,
    DeliverableActivityDAO deliverableActivityDAO, ProjectPartnerPersonDAO projectPartnerPersonDAO,
    DeliverableActivityManager deliverableActivityManager) {
    this.activityDAO = activityDAO;
    this.phaseDAO = phaseDAO;
    this.projectDAO = projectDAO;
    this.deliverableActivityDAO = deliverableActivityDAO;
    this.projectPartnerPersonDAO = projectPartnerPersonDAO;
    this.deliverableActivityManager = deliverableActivityManager;
  }

  /**
   * clone the activity info
   * 
   * @param activityAdd activity to clone
   * @param activity base
   * @param phase the current phase
   */
  public void cloneActivity(Activity activityAdd, Activity activity, Phase phase) {
    activityAdd.setActivityProgress(activity.getActivityProgress());
    activityAdd.setActivityStatus(activity.getActivityStatus());
    activityAdd.setComposeID(activity.getComposeID());
    activityAdd.setDescription(activity.getDescription());
    activityAdd.setEndDate(activity.getEndDate());
    activityAdd.setPhase(phase);
    activityAdd.setProject(projectDAO.find(activity.getProject().getId()));
    activityAdd.setProjectPartnerPerson(this.getPartnerPerson(phase, activity.getProjectPartnerPerson()));
    activityAdd.setStartDate(activity.getStartDate());
    activityAdd.setTitle(activity.getTitle());
    activityAdd.setActivityTitle(activity.getActivityTitle());
  }

  /**
   * clone the cloneDeliverableActivity info
   * 
   * @param deliverableActivityAdd deliverableActivity to clone
   * @param deliverableActivity base deliverableActivity
   * @param activityAdd the new activity base
   */
  public void cloneDeliverableActivity(DeliverableActivity deliverableActivityAdd,
    DeliverableActivity deliverableActivity, Activity activityAdd, Phase phase) {
    deliverableActivityAdd.setActivity(activityAdd);
    deliverableActivityAdd.setDeliverable(deliverableActivity.getDeliverable());
    deliverableActivityAdd.setPhase(phase);
  }

  @Override
  public Activity copyActivity(Activity activity, Phase phase) {

    Activity activityAdd = new Activity();
    this.cloneActivity(activityAdd, activity, phase);
    activityAdd = activityDAO.save(activityAdd);
    if (activityAdd.getComposeID() == null) {
      activity.setComposeID(activity.getProject().getId() + "-" + activityAdd.getId());
      activityAdd.setComposeID(activity.getComposeID());

      activityAdd = activityDAO.save(activityAdd);
    }
    if (activity.getDeliverables() != null) {
      for (DeliverableActivity deliverableActivity : activity.getDeliverables()) {
        DeliverableActivity deliverableActivityAdd = new DeliverableActivity();
        this.cloneDeliverableActivity(deliverableActivityAdd, deliverableActivity, activityAdd, phase);
        deliverableActivityDAO.save(deliverableActivityAdd);
      }
    }
    return activityAdd;
  }

  public void deletActivityPhase(Phase next, long projecID, Activity activity) {
    Phase phase = phaseDAO.find(next.getId());

    // Fixed lookup (DD-1): same composed_id/phase/project lookup the save walk uses.
    List<Activity> activities =
      this.getActivitiesByComposedIDPhaseIDProjectID(activity.getComposeID(), phase.getId(), projecID);

    if (activities != null) {
      for (Activity activityDB : activities) {
        activityDAO.deleteActivity(activityDB.getId());
        // DD-5: the future copy's own active links are deactivated along with the copy itself.
        this.deactivateActiveDeliverables(activityDB);
      }
    }

    if (phase.getNext() != null) {
      this.deletActivityPhase(phase.getNext(), projecID, activity);
    }
  }

  @Override
  @Transactional
  public void deleteActivity(long activityId) {

    Activity activity = this.getActivityById(activityId);
    activityDAO.deleteActivity(activityId);
    // DD-5: the current phase's own active links are deactivated along with the row (previously only the row
    // was deactivated; see the open TODO at ProjectActivitiesAction.java:145).
    this.deactivateActiveDeliverables(activity);

    Phase currentPhase = phaseDAO.find(activity.getPhase().getId());
    if (currentPhase.getDescription().equals(APConstants.PLANNING) && activity.getPhase().getNext() != null) {
      this.deletActivityPhase(activity.getPhase().getNext(), activity.getProject().getId(), activity);
    }

    // Uncomment this line to allow reporting replication to upkeep
    // if (currentPhase.getDescription().equals(APConstants.REPORTING)) {
    // if (currentPhase.getNext() != null && currentPhase.getNext().getNext() != null) {
    // Phase upkeepPhase = currentPhase.getNext().getNext();
    // if (upkeepPhase != null) {
    // this.deletActivityPhase(upkeepPhase, activity.getProject().getId(), activity);
    // }
    // }
    // }
  }

  @Override
  public boolean existActivity(long activityID) {

    return activityDAO.existActivity(activityID);
  }

  @Override
  public List<Activity> findAll() {

    return activityDAO.findAll();

  }


  @Override
  public List<Activity> getActiveActivitiesByProject(long projectId, long phaseId) {
    return activityDAO.getActiveActivitiesByProject(projectId, phaseId);
  }

  @Override
  public List<Map<String, Object>> getActivityTitleRelations(long globalUnitId, long currentPhaseId) {
    return activityDAO.getActivityTitleRelations(globalUnitId, currentPhaseId);
  }

  @Override
  public List<Activity> getActivitiesByComposedID(String composedID, long phaseId) {
    return activityDAO.getActivitiesByComposedID(composedID, phaseId);
  }

  @Override
  public List<Activity> getActivitiesByComposedIDPhaseIDProjectID(String composedID, long phaseId, long projectId) {
    return activityDAO.getActivitiesByComposedIDPhaseIDProjectID(composedID, phaseId, projectId);
  }


  @Override
  public int getActivitiesByDeliverableAndPhaseQuantity(long deliverableId, long phaseId) {
    return activityDAO.getActivitiesByDeliverableAndPhaseQuantity(deliverableId, phaseId);
  }

  @Override
  public List<Activity> getActivitiesByProject(long projectId, long phaseId) {
    return activityDAO.getActivitiesByProject(projectId, phaseId);
  }


  @Override
  public int getActivitiesByProjectAndUserQuantity(long projectId, long phaseId, long projectPersonId) {
    return activityDAO.getActivitiesByProjectAndUserQuantity(projectId, phaseId, projectPersonId);
  }

  @Override
  public Activity getActivityById(long activityID) {

    return activityDAO.find(activityID);
  }


  private ProjectPartnerPerson getPartnerPerson(Phase phase, ProjectPartnerPerson projectPartnerPerson) {
    if (projectPartnerPerson != null) {
      projectPartnerPerson = projectPartnerPersonDAO.find(projectPartnerPerson.getId());

      List<Map<String, Object>> result = projectPartnerPersonDAO.findPartner(
        projectPartnerPerson.getProjectPartner().getInstitution().getId(), phase.getId(),
        projectPartnerPerson.getProjectPartner().getProject().getId(), projectPartnerPerson.getUser().getId());
      if (!result.isEmpty()) {
        Long id = Long.parseLong(result.get(0).get("id").toString());
        return projectPartnerPersonDAO.find(id);
      }
    }
    return null;
  }

  @Override
  @Transactional
  public Activity saveActivity(Activity activity) {

    Activity resultActivity = activityDAO.save(activity);
    if (resultActivity.getComposeID() == null || resultActivity.getComposeID().isEmpty()) {
      resultActivity.setComposeID(resultActivity.getProject().getId() + "-" + resultActivity.getId());
      resultActivity = activityDAO.save(resultActivity);
    }

    Phase currentPhase = phaseDAO.find(activity.getPhase().getId());

    this.saveCurrentPhaseDeliverables(resultActivity, activity.getDeliverables(), currentPhase);

    if (currentPhase.getDescription().equals(APConstants.PLANNING) && currentPhase.getNext() != null) {
      this.saveActvityPhase(currentPhase.getNext(), resultActivity.getProject().getId(), resultActivity);
    }

    // Uncomment this line to allow reporting replication to upkeep
    if (currentPhase.getDescription().equals(APConstants.REPORTING) && currentPhase.getNext() != null
      && currentPhase.getNext().getNext() != null) {
      Phase upkeepPhase = currentPhase.getNext().getNext();
      if (upkeepPhase != null) {
        // DD-6: pass resultActivity (the saved entity, composeID guaranteed set), not the raw activity parameter.
        this.saveActvityPhase(upkeepPhase, resultActivity.getProject().getId(), resultActivity);
      }
    }

    return resultActivity;
  }

  /**
   * Save activities for next phase
   * 
   * @param next
   * @param projecID
   * @param activity
   */
  public void saveActvityPhase(Phase next, long projecID, Activity activity) {
    Phase phase = phaseDAO.find(next.getId());
    // Fixed lookup (DD-1): composed_id bound as a named parameter, newest copy first. activities.get(0) is
    // therefore the copy to update; a second or later element is a pre-existing duplicate that is left alone.
    List<Activity> activities =
      this.getActivitiesByComposedIDPhaseIDProjectID(activity.getComposeID(), phase.getId(), projecID);

    Activity activityCopy;
    if (activities == null || activities.isEmpty()) {
      // Create new Activity
      activityCopy = new Activity();
      this.cloneActivity(activityCopy, activity, phase);

      activityDAO.save(activityCopy);

      if (activityCopy.getComposeID() == null || activityCopy.getComposeID().isEmpty()) {
        activity.setComposeID(activity.getProject().getId() + "-" + activityCopy.getId());
        activityCopy.setComposeID(activity.getComposeID());
        activityDAO.save(activityCopy);
      }

      LOG.debug("saveActvityPhase: created activity {} copy {} in phase {}", activity.getComposeID(),
        activityCopy.getId(), phase.getId());
    } else {
      // Update the newest existing copy; no fourth/second copy is created (AC-03).
      activityCopy = activities.get(0);
      this.cloneActivity(activityCopy, activity, phase);

      activityDAO.save(activityCopy);

      LOG.debug("saveActvityPhase: updated activity {} copy {} in phase {}", activity.getComposeID(),
        activityCopy.getId(), phase.getId());
    }

    // One walk per target phase (DD-3): links are reconciled here, once, for this phase's copy. No call into
    // DeliverableActivityManager, which would walk the phase chain again.
    this.saveCurrentPhaseDeliverables(activityCopy, activity.getDeliverables(), phase);

    if (phase.getNext() != null) {
      this.saveActvityPhase(phase.getNext(), projecID, activity);
    }
  }

  /**
   * Deactivates every active deliverable link of the given activity copy, through {@link DeliverableActivityDAO}
   * only (DD-5). Used by {@link #deleteActivity(long)} for the current phase's own row and by
   * {@link #deletActivityPhase(Phase, long, Activity)} for each future copy it deactivates.
   *
   * @param activity the activity copy whose active links are deactivated; a null activity or a null/empty link
   *        collection is a no-op.
   */
  private void deactivateActiveDeliverables(Activity activity) {
    if (activity == null || activity.getDeliverableActivities() == null) {
      return;
    }
    for (DeliverableActivity deliverableActivity : activity.getDeliverableActivities()) {
      if (deliverableActivity.isActive()) {
        deliverableActivityDAO.deleteDeliverableActivity(deliverableActivity.getId());
      }
    }
  }

  /**
   * Save/Delete activityDeliverable of the current phase.
   * <p>
   * Reconciles the phase copy's active links against the desired deliverable ids with
   * {@link DeliverableActivityLinkReconciler} (DD-2) and writes the difference through
   * {@link DeliverableActivityDAO} only -- never through {@link DeliverableActivityManager}, whose own save/delete
   * methods walk the phase chain again (DD-3). An unchanged link is left untouched and keeps its row id.
   * <p>
   * Each newly saved link is also added to {@code activityDB}'s in-memory {@code getDeliverableActivities()}
   * (Scope item 3, added 2026-09-29): within one Hibernate session, a second walk over the same managed copy --
   * two current-phase activities sharing a {@code composed_id} before the T09 cleanup, or a repeated id from
   * {@code ActivitiesReplicationAction} -- would otherwise see the stale, pre-save collection and reconcile
   * against it again, inserting the same link a second time and breaking FN-004's "exactly one".
   */
  private void saveCurrentPhaseDeliverables(Activity activityDB, List<DeliverableActivity> deliverableActivitiesUI,
    Phase currentPhase) {
    List<DeliverableActivity> deliverableActivitiesDB =
      activityDB.getDeliverableActivities().stream().filter(da -> da.isActive()).collect(Collectors.toList());

    List<Long> desiredDeliverableIds = null;
    Map<Long, DeliverableActivity> deliverableActivitiesUIById = new LinkedHashMap<>();
    if (deliverableActivitiesUI != null) {
      desiredDeliverableIds = new ArrayList<>();
      for (DeliverableActivity deliverableActivity : deliverableActivitiesUI) {
        if (deliverableActivity.getDeliverable() != null && deliverableActivity.getDeliverable().getId() != null) {
          Long deliverableId = deliverableActivity.getDeliverable().getId();
          desiredDeliverableIds.add(deliverableId);
          deliverableActivitiesUIById.putIfAbsent(deliverableId, deliverableActivity);
        }
      }
    }

    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(deliverableActivitiesDB, desiredDeliverableIds);

    for (DeliverableActivity deliverableActivity : result.getDeactivate()) {
      deliverableActivityDAO.deleteDeliverableActivity(deliverableActivity.getId());
    }

    for (Long deliverableId : result.getAdd()) {
      DeliverableActivity deliverableActivityAdd = new DeliverableActivity();
      this.cloneDeliverableActivity(deliverableActivityAdd, deliverableActivitiesUIById.get(deliverableId), activityDB,
        currentPhase);
      deliverableActivityDAO.save(deliverableActivityAdd);
      // Scope item 3: keep the in-memory collection current so a second walk over this same managed copy, in
      // the same request, reconciles against what was just written instead of a stale snapshot.
      activityDB.getDeliverableActivities().add(deliverableActivityAdd);
    }
  }
}
