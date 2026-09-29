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

import org.cgiar.ccafs.marlo.data.model.Activity;
import org.cgiar.ccafs.marlo.data.model.Deliverable;
import org.cgiar.ccafs.marlo.data.model.DeliverableActivity;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.Project;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Covers BUG-ACTIVITIES-SAVE-001-T05's 3 cases for {@link ActivityManagerImpl#deleteActivity} and
 * {@link ActivityManagerImpl#deletActivityPhase}.
 * <p>
 * Reuses the T04 fakes ({@link FakeActivityDAO}, {@link FakeDeliverableActivityDAO}, {@link FakePhaseDAO},
 * {@link FakeProjectDAO}, {@link FakeProjectPartnerPersonDAO}, {@link FakeDeliverableActivityManager}), extracted
 * to package-level classes so both this file and {@link ActivityManagerImplSaveTest} share one definition
 * (no mocking library, P-12).
 */
public class ActivityManagerImplDeleteTest {

  private static final long PROJECT_ID = 9000L;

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
   * Simulates re-loading the activity from the database: the active links the fake DAO actually holds for it.
   * Mirrors {@code ActivityManagerImplSaveTest#syncLinks}.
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

  private void syncAllLinks() {
    for (Activity stored : activityDAO.all()) {
      syncLinks(stored, deliverableActivityDAO);
    }
  }

  private long activeLinkCountFor(long activityId) {
    return deliverableActivityDAO.allLinks().stream()
      .filter(link -> link.isActive() && link.getActivity() != null && link.getActivity().getId() == activityId)
      .count();
  }

  // --- Test 1: Planning delete reaches the row, its links, and every future copy and its links (FN-007) ------

  @Test
  public void planningDeleteDeactivatesCurrentRowLinksAndEveryFutureCopyWithLinks() {
    Deliverable d10 = deliverable(10L);
    Deliverable d20 = deliverable(20L);
    Phase current = phase(100L, "Planning", null);
    Phase future1 = phase(101L, "Reporting", null);
    Phase future2 = phase(102L, "Reporting", null);
    current.setNext(future1);
    future1.setNext(future2);
    registerChain(current, future1, future2);

    Activity activity = newSubmittedActivity(current, "to be deleted", d10, d20);
    Activity saved = manager.saveActivity(activity);
    String composeId = saved.getComposeID();

    Activity future1CopyBefore = copyInPhase(composeId, future1);
    Activity future2CopyBefore = copyInPhase(composeId, future2);
    syncAllLinks();

    // Simulate ProjectActivitiesAction reloading the activity it is about to delete.
    Activity toDelete = activityDAO.find(saved.getId());
    manager.deleteActivity(toDelete.getId());

    assertFalse("the current row is deactivated", activityDAO.find(saved.getId()).isActive());
    assertEquals("the current row's own active links are deactivated", 0, activeLinkCountFor(saved.getId()));

    assertFalse("the immediate future copy is deactivated",
      activityDAO.find(future1CopyBefore.getId()).isActive());
    assertEquals("the immediate future copy's active links are deactivated", 0,
      activeLinkCountFor(future1CopyBefore.getId()));

    assertFalse("the second future copy is deactivated", activityDAO.find(future2CopyBefore.getId()).isActive());
    assertEquals("the second future copy's active links are deactivated", 0,
      activeLinkCountFor(future2CopyBefore.getId()));
  }

  // --- Test 2: an earlier-phase copy is untouched (AC-05, FN-008) ---------------------------------------------

  @Test
  public void earlierPhaseCopyIsUntouchedByAPlanningDelete() {
    Deliverable d10 = deliverable(10L);
    Phase earlier = phase(200L, "Planning", null);
    Phase current = phase(201L, "Planning", null);
    Phase future = phase(202L, "Reporting", null);
    // Chained into the same phase sequence (falsifier requirement): an unchained earlier phase would make this
    // assertion structurally true regardless of where the walk actually starts.
    earlier.setNext(current);
    current.setNext(future);
    registerChain(earlier, current, future);

    String composeId = PROJECT_ID + "-777";
    Activity earlierCopy = new Activity();
    earlierCopy.setId(999L);
    earlierCopy.setProject(project);
    earlierCopy.setPhase(earlier);
    earlierCopy.setComposeID(composeId);
    earlierCopy.setDescription("earlier phase, immutable");
    earlierCopy.setActive(true);
    activityDAO.seed(earlierCopy);

    DeliverableActivity earlierLink = uiLink(d10);
    earlierLink.setActivity(earlierCopy);
    earlierLink.setPhase(earlier);
    earlierLink.setActive(true);
    deliverableActivityDAO.save(earlierLink);

    Activity activity = newSubmittedActivity(current, "current phase copy", d10);
    activity.setComposeID(composeId);
    Activity saved = manager.saveActivity(activity);
    syncAllLinks();

    Activity toDelete = activityDAO.find(saved.getId());
    manager.deleteActivity(toDelete.getId());

    assertTrue("the earlier phase's copy is untouched (still active)", activityDAO.find(999L).isActive());
    assertEquals("the earlier phase's copy keeps its description", "earlier phase, immutable",
      activityDAO.find(999L).getDescription());
    assertTrue("the earlier phase's own link is untouched (still active)", deliverableActivityDAO.find(1L).isActive());

    assertFalse("the current row is still deactivated by this same delete", activityDAO.find(saved.getId()).isActive());
  }

  // --- Test 3: a Reporting delete touches only the current row and its links (today's target set) -------------

  @Test
  public void reportingDeleteTouchesOnlyTheCurrentRowAndItsLinks() {
    Deliverable d10 = deliverable(10L);
    Phase current = phase(300L, "Reporting", null);
    Phase future = phase(301L, "Reporting", null);
    current.setNext(future);
    registerChain(current, future);

    // A pre-existing future copy, as if an earlier Planning save had already replicated forward. The Reporting
    // delete walk stays commented out, so it must be left untouched.
    String composeId = PROJECT_ID + "-888";
    Activity futureCopy = new Activity();
    futureCopy.setId(555L);
    futureCopy.setProject(project);
    futureCopy.setPhase(future);
    futureCopy.setComposeID(composeId);
    futureCopy.setDescription("future copy, pre-existing");
    futureCopy.setActive(true);
    activityDAO.seed(futureCopy);

    DeliverableActivity futureLink = uiLink(d10);
    futureLink.setActivity(futureCopy);
    futureLink.setPhase(future);
    futureLink.setActive(true);
    deliverableActivityDAO.save(futureLink);

    Activity activity = newSubmittedActivity(current, "reporting phase activity", d10);
    activity.setComposeID(composeId);
    Activity saved = manager.saveActivity(activity);
    syncAllLinks();

    Activity toDelete = activityDAO.find(saved.getId());
    manager.deleteActivity(toDelete.getId());

    assertFalse("the current (Reporting) row is deactivated", activityDAO.find(saved.getId()).isActive());
    assertEquals("the current row's own active links are deactivated", 0, activeLinkCountFor(saved.getId()));

    assertTrue("the Reporting delete walk stays disabled: the future copy is untouched",
      activityDAO.find(555L).isActive());
    assertTrue("the Reporting delete walk stays disabled: the future copy's link is untouched",
      deliverableActivityDAO.find(1L).isActive());
  }

  // --- Regression guard for falsifier 2: the current row is deactivated exactly once per delete ---------------
  //
  // Falsifier 2, as run against this implementation (mutating the call site in deleteActivity to
  // `this.deletActivityPhase(activity.getPhase(), ...)` instead of `.getNext()`), did NOT turn any assertion
  // red: the direct `activityDAO.deleteActivity(activityId)` call runs first and sets the row inactive, so the
  // fixed lookup (DD-1) inside the misdirected `deletActivityPhase` call -- which filters by `isActive()` --
  // finds zero matches for that same row and never re-issues the call. The mutation degenerates into a no-op
  // for the current row and still reaches the real future phases through `phase.getNext()` inside that same
  // (misdirected) call, so it produces no observable difference under this fake. This test is kept as a
  // regression guard on the actual invariant (exactly one delete call per row per deletion), not as a
  // discriminator for that specific mutation; falsifier 1 (above) is the assertion that exercises DD-5's real
  // risk and was confirmed red when the current-phase link deactivation was removed.

  @Test
  public void currentRowIsDeactivatedExactlyOncePerDelete() {
    Phase current = phase(400L, "Planning", null);
    Phase future = phase(401L, "Reporting", null);
    current.setNext(future);
    registerChain(current, future);

    Activity activity = newSubmittedActivity(current, "single delete call", new Deliverable[0]);
    Activity saved = manager.saveActivity(activity);
    syncAllLinks();

    Activity toDelete = activityDAO.find(saved.getId());
    manager.deleteActivity(toDelete.getId());

    assertEquals("the current row is deactivated exactly once per delete (not double-deactivated by a "
      + "misdirected walk)", 1, activityDAO.getDeleteCallCount(saved.getId()));
  }
}
