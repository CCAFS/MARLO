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
import org.cgiar.ccafs.marlo.data.dao.DeliverableActivityDAO;
import org.cgiar.ccafs.marlo.data.dao.PhaseDAO;
import org.cgiar.ccafs.marlo.data.dao.ProjectDAO;
import org.cgiar.ccafs.marlo.data.dao.ProjectPartnerPersonDAO;
import org.cgiar.ccafs.marlo.data.manager.DeliverableActivityManager;
import org.cgiar.ccafs.marlo.data.model.Activity;
import org.cgiar.ccafs.marlo.data.model.CrpProgram;
import org.cgiar.ccafs.marlo.data.model.Deliverable;
import org.cgiar.ccafs.marlo.data.model.DeliverableActivity;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.Project;
import org.cgiar.ccafs.marlo.data.model.ProjectPartnerPerson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Covers BUG-ACTIVITIES-SAVE-001-T04's 7 cases for {@link ActivityManagerImpl#saveActivity},
 * {@link ActivityManagerImpl#saveActvityPhase} and the link reconciliation inside them.
 * <p>
 * Every DAO/manager collaborator is a hand-written in-memory fake (no mocking library, P-12). The fixed lookup
 * (DD-1) is reproduced inside {@link FakeActivityDAO#getActivitiesByComposedIDPhaseIDProjectID}: filtered by
 * composed id, phase and project, newest id first. Every link submitted by a "save" mirrors
 * {@code ProjectActivitiesAction.bindDeliverablesForActivity}: a fresh {@link DeliverableActivity} with a
 * {@code null} id.
 */
public class ActivityManagerImplSaveTest {

  private static final long PROJECT_ID = 5000L;

  private FakeActivityDAO activityDAO;
  private FakeDeliverableActivityDAO deliverableActivityDAO;
  private FakePhaseDAO phaseDAO;
  private FakeProjectDAO projectDAO;
  private FakeProjectPartnerPersonDAO projectPartnerPersonDAO;
  private FakeDeliverableActivityManager deliverableActivityManager;
  private ActivityManagerImpl manager;
  private Project project;

  private static Deliverable deliverable(long id) {
    Deliverable deliverable = new Deliverable();
    deliverable.setId(id);
    return deliverable;
  }

  private static Phase phase(long id, String description, Phase next) {
    Phase phase = new Phase();
    phase.setId(id);
    phase.setDescription(description);
    phase.setNext(next);
    return phase;
  }

  private static DeliverableActivity uiLink(Deliverable deliverable) {
    // Mirrors ProjectActivitiesAction.bindDeliverablesForActivity: a fresh link, never a persisted id.
    DeliverableActivity link = new DeliverableActivity();
    link.setDeliverable(deliverable);
    return link;
  }

  /**
   * Simulates re-loading the activity from the database: the active links the fake DAO actually holds for it,
   * newest-independent order (mirrors the {@code order-by="id"} in {@code Activities.hbm.xml}).
   */
  private static void syncLinks(Activity activity, FakeDeliverableActivityDAO dao) {
    Set<DeliverableActivity> links = new LinkedHashSet<>();
    List<DeliverableActivity> all = new ArrayList<>(dao.allLinks());
    all.sort((a, b) -> Long.compare(a.getId(), b.getId()));
    for (DeliverableActivity link : all) {
      if (link.isActive() && link.getActivity() != null && activity.getId().equals(link.getActivity().getId())) {
        links.add(link);
      }
    }
    activity.setDeliverableActivities(links);
  }

  @Before
  public void setUp() {
    activityDAO = new FakeActivityDAO();
    deliverableActivityDAO = new FakeDeliverableActivityDAO();
    phaseDAO = new FakePhaseDAO();
    project = new Project();
    project.setId(PROJECT_ID);
    projectDAO = new FakeProjectDAO(project);
    projectPartnerPersonDAO = new FakeProjectPartnerPersonDAO();
    deliverableActivityManager = new FakeDeliverableActivityManager();
    manager = new ActivityManagerImpl(activityDAO, phaseDAO, projectDAO, deliverableActivityDAO,
      projectPartnerPersonDAO, deliverableActivityManager);
  }

  private void registerChain(Phase... phases) {
    for (Phase phase : phases) {
      phaseDAO.register(phase);
    }
  }

  private Activity newSubmittedActivity(Phase phase, String description, Deliverable... deliverables) {
    Activity activity = new Activity();
    activity.setProject(project);
    activity.setPhase(phase);
    activity.setDescription(description);
    activity.setActivityStatus(1);
    List<DeliverableActivity> links = new ArrayList<>();
    for (Deliverable deliverable : deliverables) {
      links.add(uiLink(deliverable));
    }
    activity.setDeliverables(links);
    return activity;
  }

  private Activity copyInPhase(String composeId, Phase phase) {
    List<Activity> matches =
      activityDAO.getActivitiesByComposedIDPhaseIDProjectID(composeId, phase.getId(), PROJECT_ID);
    return matches.isEmpty() ? null : matches.get(0);
  }

  // --- Test 1: Regression (Bug Mode) -----------------------------------------------------------------------

  @Test
  public void secondSaveOfUnchangedActivityWritesNothing() {
    Deliverable d10 = deliverable(10L);
    Deliverable d20 = deliverable(20L);
    Phase p1 = phase(100L, "Planning", null);
    Phase p2 = phase(101L, "Reporting", null);
    Phase p3 = phase(102L, "Reporting", null);
    p1.setNext(p2);
    p2.setNext(p3);
    registerChain(p1, p2, p3);

    Activity activity = newSubmittedActivity(p1, "Unchanged description", d10, d20);
    Activity saved = manager.saveActivity(activity);

    // Simulate a fresh load of every phase copy the first save produced, the way ProjectActivitiesAction would
    // hand it back to the manager on the next request.
    for (Activity stored : activityDAO.all()) {
      syncLinks(stored, deliverableActivityDAO);
    }

    int deliverableActivityWritesBefore = deliverableActivityManager.getTotalCalls()
      + deliverableActivityDAO.getInsertCount() + deliverableActivityDAO.getDeactivateCount();
    int activityInsertsBefore = activityDAO.getInsertCount();

    Activity resubmit = activityDAO.find(saved.getId());
    resubmit.setDescription("Unchanged description");
    resubmit.setDeliverables(Arrays.asList(uiLink(d10), uiLink(d20)));
    manager.saveActivity(resubmit);

    int deliverableActivityWritesAfter = deliverableActivityManager.getTotalCalls()
      + deliverableActivityDAO.getInsertCount() + deliverableActivityDAO.getDeactivateCount();

    assertEquals(
      "a second save of an unchanged activity must not insert or deactivate any deliverable_activities row",
      deliverableActivityWritesBefore, deliverableActivityWritesAfter);
    assertEquals("a second save of an unchanged activity must not insert any activities row", activityInsertsBefore,
      activityDAO.getInsertCount());
  }

  // --- Test 2: one-field edit propagates in place ----------------------------------------------------------

  @Test
  public void oneFieldEditUpdatesEachTargetPhaseCopyInPlace() {
    Deliverable d10 = deliverable(10L);
    Phase p1 = phase(200L, "Planning", null);
    Phase p2 = phase(201L, "Reporting", null);
    Phase p3 = phase(202L, "Reporting", null);
    p1.setNext(p2);
    p2.setNext(p3);
    registerChain(p1, p2, p3);

    Activity activity = newSubmittedActivity(p1, "v1", d10);
    Activity saved = manager.saveActivity(activity);
    String composeId = saved.getComposeID();

    Long p2CopyIdBefore = copyInPhase(composeId, p2).getId();
    Long p3CopyIdBefore = copyInPhase(composeId, p3).getId();

    for (Activity stored : activityDAO.all()) {
      syncLinks(stored, deliverableActivityDAO);
    }

    Activity resubmit = activityDAO.find(saved.getId());
    resubmit.setDescription("v2 - edited");
    resubmit.setDeliverables(Collections.singletonList(uiLink(d10)));
    manager.saveActivity(resubmit);

    Activity p2CopyAfter = copyInPhase(composeId, p2);
    Activity p3CopyAfter = copyInPhase(composeId, p3);

    assertEquals("the future copy keeps its row id", p2CopyIdBefore, p2CopyAfter.getId());
    assertEquals("the future copy keeps its row id", p3CopyIdBefore, p3CopyAfter.getId());
    assertEquals("the edit propagates to every later phase's copy", "v2 - edited", p2CopyAfter.getDescription());
    assertEquals("the edit propagates to every later phase's copy", "v2 - edited", p3CopyAfter.getDescription());
  }

  // --- Test 3: duplicates already present ------------------------------------------------------------------

  @Test
  public void threeExistingCopiesUpdatesTheHighestIdAndCreatesNoFourth() {
    Phase current = phase(300L, "Planning", null);
    Phase target = phase(301L, "Reporting", null);
    current.setNext(target);
    registerChain(current, target);

    String composeId = PROJECT_ID + "-777";
    Activity dup20 = duplicateCopy(composeId, 20L, target, "stale-20");
    Activity dup30 = duplicateCopy(composeId, 30L, target, "stale-30");
    Activity dup10 = duplicateCopy(composeId, 10L, target, "stale-10");
    // Disqualifier: the newest (30) is seeded in the middle, so a lookup that returns insertion order instead of
    // id-descending order would pick 20, not 30, and this test would still (wrongly) look plausible only if 30
    // happened to be first or last.
    activityDAO.seed(dup20);
    activityDAO.seed(dup30);
    activityDAO.seed(dup10);

    Activity source = new Activity();
    source.setProject(project);
    source.setPhase(current);
    source.setComposeID(composeId);
    source.setDescription("current phase edit");
    source.setDeliverables(Collections.emptyList());

    int insertsBefore = activityDAO.getInsertCount();
    manager.saveActvityPhase(target, PROJECT_ID, source);

    assertEquals("no fourth copy is created", insertsBefore, activityDAO.getInsertCount());
    assertEquals("the highest id is updated", "current phase edit", activityDAO.find(30L).getDescription());
    assertEquals("the lower ids are left alone", "stale-20", activityDAO.find(20L).getDescription());
    assertEquals("the lower ids are left alone", "stale-10", activityDAO.find(10L).getDescription());
  }

  private Activity duplicateCopy(String composeId, long id, Phase phase, String description) {
    Activity activity = new Activity();
    activity.setId(id);
    activity.setProject(project);
    activity.setPhase(phase);
    activity.setComposeID(composeId);
    activity.setDescription(description);
    activity.setActive(true);
    return activity;
  }

  // --- Test 4: target phase set (Planning vs Reporting) ----------------------------------------------------

  @Test
  public void planningReachesEveryLaterPhaseReportingSkipsTheImmediateNext() {
    Phase pl1 = phase(400L, "Planning", null);
    Phase pl2 = phase(401L, "Reporting", null);
    Phase pl3 = phase(402L, "Reporting", null);
    Phase pl4 = phase(403L, "Reporting", null);
    pl1.setNext(pl2);
    pl2.setNext(pl3);
    pl3.setNext(pl4);
    registerChain(pl1, pl2, pl3, pl4);

    Activity planningActivity = newSubmittedActivity(pl1, "planning save");
    Activity savedPlanning = manager.saveActivity(planningActivity);
    String planningComposeId = savedPlanning.getComposeID();

    assertTrue("Planning reaches next", copyInPhase(planningComposeId, pl2) != null);
    assertTrue("Planning reaches next.next", copyInPhase(planningComposeId, pl3) != null);
    assertTrue("Planning reaches every later phase", copyInPhase(planningComposeId, pl4) != null);

    Phase rp1 = phase(410L, "Reporting", null);
    Phase rp2 = phase(411L, "Planning", null);
    Phase rp3 = phase(412L, "Reporting", null);
    Phase rp4 = phase(413L, "Reporting", null);
    rp1.setNext(rp2);
    rp2.setNext(rp3);
    rp3.setNext(rp4);
    registerChain(rp1, rp2, rp3, rp4);

    Activity reportingActivity = newSubmittedActivity(rp1, "reporting save");
    Activity savedReporting = manager.saveActivity(reportingActivity);
    String reportingComposeId = savedReporting.getComposeID();

    assertNull("Reporting must not write the immediate next phase", copyInPhase(reportingComposeId, rp2));
    assertTrue("Reporting reaches next.next", copyInPhase(reportingComposeId, rp3) != null);
    assertTrue("Reporting reaches every phase after next.next", copyInPhase(reportingComposeId, rp4) != null);
  }

  // --- Test 5: no write to a phase earlier than the current one ------------------------------------------

  @Test
  public void noWriteToAPhaseBeforeTheCurrentOne() {
    Phase earlier = phase(500L, "Planning", null);
    Phase current = phase(501L, "Planning", null);
    Phase future = phase(502L, "Reporting", null);
    current.setNext(future);
    registerChain(earlier, current, future);

    String composeId = PROJECT_ID + "-earlier-copy";
    Activity earlierCopy = duplicateCopy(composeId, 999L, earlier, "earlier phase, do not touch");
    activityDAO.seed(earlierCopy);

    Activity activity = newSubmittedActivity(current, "current phase save");
    activity.setComposeID(composeId);
    manager.saveActivity(activity);

    // The current and future copies are both brand new rows (insert), so a correct walk never calls
    // activityDAO.save(...) on the earlier phase's pre-existing row (an update, since it already has an id).
    assertEquals("no row is ever updated: only the current phase and its future copy are created", 0,
      activityDAO.getUpdateCount());
    assertEquals("the earlier phase's copy keeps its description", "earlier phase, do not touch",
      activityDAO.find(999L).getDescription());
  }

  // --- Test 6: each link carries its own phase's copy --------------------------------------------------------

  @Test
  public void eachLinkWrittenCarriesItsOwnPhasesCopy() {
    Deliverable d10 = deliverable(10L);
    Phase p1 = phase(600L, "Planning", null);
    Phase p2 = phase(601L, "Reporting", null);
    p1.setNext(p2);
    registerChain(p1, p2);

    Activity activity = newSubmittedActivity(p1, "link ownership", d10);
    Activity saved = manager.saveActivity(activity);
    String composeId = saved.getComposeID();

    Activity p2Copy = copyInPhase(composeId, p2);

    DeliverableActivity linkOnP1 = onlyActiveLinkFor(saved.getId());
    DeliverableActivity linkOnP2 = onlyActiveLinkFor(p2Copy.getId());

    assertEquals("the current phase's link points at the current phase's copy", saved.getId(),
      linkOnP1.getActivity().getId());
    assertEquals("the current phase's link is stamped with the current phase", p1.getId(), linkOnP1.getPhase().getId());
    assertEquals("the future phase's link points at that phase's own copy", p2Copy.getId(),
      linkOnP2.getActivity().getId());
    assertEquals("the future phase's link is stamped with that phase", p2.getId(), linkOnP2.getPhase().getId());
  }

  private DeliverableActivity onlyActiveLinkFor(long activityId) {
    DeliverableActivity found = null;
    for (DeliverableActivity link : deliverableActivityDAO.allLinks()) {
      if (link.isActive() && link.getActivity() != null && link.getActivity().getId() == activityId) {
        found = link;
      }
    }
    return found;
  }

  // --- Test 7: DD-3, the walk never calls DeliverableActivityManager --------------------------------------

  @Test
  public void deliverableActivityManagerIsNeverCalledFromInsideTheWalk() {
    Deliverable d10 = deliverable(10L);
    Deliverable d20 = deliverable(20L);
    Phase p1 = phase(700L, "Planning", null);
    Phase p2 = phase(701L, "Reporting", null);
    Phase p3 = phase(702L, "Reporting", null);
    p1.setNext(p2);
    p2.setNext(p3);
    registerChain(p1, p2, p3);

    Activity activity = newSubmittedActivity(p1, "dd-3", d10, d20);
    manager.saveActivity(activity);

    assertEquals("saveActivity must never call DeliverableActivityManager (DD-3)", 0,
      deliverableActivityManager.getTotalCalls());
  }

  // --- Test 8: Scope item 3 -- two walks over the same future copy in one request -------------------------

  @Test
  public void twoWalksOverTheSameFutureCopyInOneRequestProduceExactlyOneActiveLinkPerDeliverable() {
    // Two current-phase activities sharing a composed_id (the pre-T09-cleanup duplicate scenario), both linked
    // to D1, saved in the same request. Their forward walk resolves the SAME future-phase copy both times
    // (composed_id + phase + project match), through the fake DAO's map -- the same managed instance a real
    // Hibernate session would also hand back within one request. The fake never updates that instance's
    // deliverableActivities itself (see FakeDeliverableActivityDAO.save), so only the production code's own
    // in-memory sync (Scope item 3) can make the second walk see the first walk's link.
    Deliverable d1 = deliverable(1L);
    Phase p1 = phase(800L, "Planning", null);
    Phase p2 = phase(801L, "Reporting", null);
    p1.setNext(p2);
    registerChain(p1, p2);

    String sharedComposeId = PROJECT_ID + "-duplicate-current-phase-copy";

    Activity cur1 = newSubmittedActivity(p1, "activity A", d1);
    cur1.setComposeID(sharedComposeId);
    manager.saveActivity(cur1);

    Activity cur2 = newSubmittedActivity(p1, "activity B", d1);
    cur2.setComposeID(sharedComposeId);
    manager.saveActivity(cur2);

    Activity futureCopy = copyInPhase(sharedComposeId, p2);
    long activeLinksForD1OnFutureCopy = deliverableActivityDAO.allLinks().stream()
      .filter(link -> link.isActive() && link.getActivity() != null
        && link.getActivity().getId().equals(futureCopy.getId()) && link.getDeliverable().getId().equals(1L))
      .count();

    assertEquals("exactly one active link per deliverable on the shared future copy (FN-004)", 1,
      activeLinksForD1OnFutureCopy);
  }

  // --- Fakes ------------------------------------------------------------------------------------------------

  private static final class FakeActivityDAO implements ActivityDAO {

    private final Map<Long, Activity> store = new LinkedHashMap<>();
    private long nextId = 1;
    private int insertCount;
    private int updateCount;

    @Override
    public void deleteActivity(long activityId) {
      Activity activity = store.get(activityId);
      if (activity != null) {
        activity.setActive(false);
      }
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
    public List<Activity> getActivitiesByComposedIDPhaseIDProjectID(String composedID, long phaseId,
      long projectId) {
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

  private static final class FakeDeliverableActivityDAO implements DeliverableActivityDAO {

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

  private static final class FakePhaseDAO implements PhaseDAO {

    private final Map<Long, Phase> phases = new LinkedHashMap<>();

    @Override
    public void deletePhase(long phaseId) {
      // not exercised by the save walk
    }

    @Override
    public boolean existPhase(long phaseID) {
      return phases.containsKey(phaseID);
    }

    @Override
    public Phase find(long id) {
      return phases.get(id);
    }

    @Override
    public List<Phase> findAll() {
      return new ArrayList<>(phases.values());
    }

    @Override
    public Phase findCycle(String cylce, int year, boolean upkeep, long crpId) {
      return null;
    }

    @Override
    public Phase findPreviousPhase(long phaseId) {
      return null;
    }

    @Override
    public Phase getActivePhase(long globalUnitId) {
      return null;
    }

    @Override
    public Phase save(Phase phase) {
      phases.put(phase.getId(), phase);
      return phase;
    }

    void register(Phase phase) {
      phases.put(phase.getId(), phase);
    }
  }

  private static final class FakeProjectDAO implements ProjectDAO {

    private final Project project;

    FakeProjectDAO(Project project) {
      this.project = project;
    }

    @Override
    public void deleteProject(Project project) {
      // not exercised by the save walk
    }

    @Override
    public boolean existProject(long projectID) {
      return true;
    }

    @Override
    public Project find(long id) {
      return project;
    }

    @Override
    public List<Project> findAll() {
      return Collections.emptyList();
    }

    @Override
    public Integer findAllQuantity() {
      return 0;
    }

    @Override
    public List<Project> getActiveProjectsByPhase(Phase phase, int year, String[] projectStatuses) {
      return Collections.emptyList();
    }

    @Override
    public List<Project> getCompletedProjects(long crpId, long idPhase) {
      return Collections.emptyList();
    }

    @Override
    public List<Project> getNoPhaseProjects(long crpId, Phase phase) {
      return Collections.emptyList();
    }

    @Override
    public List<CrpProgram> getPrograms(long projectID, int type, long idPhase) {
      return Collections.emptyList();
    }

    @Override
    public List<Project> getProjectWebPageList(Long globalunitId) {
      return Collections.emptyList();
    }

    @Override
    public List<Map<String, Object>> getUserProjects(long userId, String crp) {
      return Collections.emptyList();
    }

    @Override
    public Project save(Project project) {
      return project;
    }

    @Override
    public Project save(Project project, String section, List<String> relationsName) {
      return project;
    }

    @Override
    public Project save(Project project, String section, List<String> relationsName, Phase phase) {
      return project;
    }
  }

  private static final class FakeProjectPartnerPersonDAO implements ProjectPartnerPersonDAO {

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

  private static final class FakeDeliverableActivityManager implements DeliverableActivityManager {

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
}
