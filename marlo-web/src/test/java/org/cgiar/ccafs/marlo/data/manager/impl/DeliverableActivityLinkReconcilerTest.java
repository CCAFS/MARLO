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

import org.cgiar.ccafs.marlo.data.model.Deliverable;
import org.cgiar.ccafs.marlo.data.model.DeliverableActivity;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Covers BUG-ACTIVITIES-SAVE-001-T03's 8 cases for {@link DeliverableActivityLinkReconciler#reconcile}.
 * <p>
 * Every fixture link is a fresh {@code DeliverableActivity} with a {@code null} id, mirroring
 * {@code ProjectActivitiesAction.bindDeliverablesForActivity} (T03 falsifier note): the entities the
 * caller actually hands the manager on a save never carry a persisted id. A fixture that instead gave
 * "unchanged" links the same ids as the desired side would let an entity-id comparison pass by
 * accident, which is exactly the disqualifier this task names.
 */
public class DeliverableActivityLinkReconcilerTest {

  private static DeliverableActivity linkTo(long deliverableId) {
    Deliverable deliverable = new Deliverable();
    deliverable.setId(deliverableId);

    DeliverableActivity link = new DeliverableActivity();
    link.setDeliverable(deliverable);
    return link;
  }

  @Test
  public void unchangedSetOnlyKeeps() {
    DeliverableActivity linkToD10 = linkTo(10L);
    DeliverableActivity linkToD20 = linkTo(20L);
    List<DeliverableActivity> existing = Arrays.asList(linkToD10, linkToD20);

    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(existing, Arrays.asList(10L, 20L));

    assertEquals("no link should be deactivated when the desired set matches exactly",
      Collections.emptySet(), result.getDeactivate());
    assertEquals("no link should be added when the desired set matches exactly", Collections.emptySet(),
      result.getAdd());
    assertEquals("both existing links must be kept", 2, result.getKeep().size());
    assertTrue("linkToD10 must be in keep", result.getKeep().contains(linkToD10));
    assertTrue("linkToD20 must be in keep", result.getKeep().contains(linkToD20));
  }

  @Test
  public void addOne() {
    DeliverableActivity linkToD10 = linkTo(10L);
    List<DeliverableActivity> existing = Collections.singletonList(linkToD10);

    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(existing, Arrays.asList(10L, 20L));

    assertEquals(1, result.getKeep().size());
    assertTrue(result.getKeep().contains(linkToD10));
    assertEquals(Collections.emptySet(), result.getDeactivate());
    assertEquals(Collections.singleton(20L), result.getAdd());
  }

  @Test
  public void removeOne() {
    DeliverableActivity linkToD10 = linkTo(10L);
    DeliverableActivity linkToD20 = linkTo(20L);
    List<DeliverableActivity> existing = Arrays.asList(linkToD10, linkToD20);

    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(existing, Collections.singletonList(10L));

    assertEquals(1, result.getKeep().size());
    assertTrue("D1's link (10) must be kept", result.getKeep().contains(linkToD10));
    assertEquals(1, result.getDeactivate().size());
    assertTrue("D2's link (20) must be deactivated", result.getDeactivate().contains(linkToD20));
    assertEquals(Collections.emptySet(), result.getAdd());
  }

  @Test
  public void swap() {
    // AC-04: D1 and D2 linked; D2 removed, D3 added. D1 and D2's links both carry a null id
    // (fresh, unpersisted, per bindDeliverablesForActivity), so DeliverableActivity#equals cannot
    // tell them apart -- only the reconciler's deliverable-id key and the result sets' identity
    // semantics can. Asserting membership by reference (not by singleton-equals) is what makes
    // this assertion able to catch the T03 falsifier (comparing by entity id instead).
    DeliverableActivity linkToD1 = linkTo(1L);
    DeliverableActivity linkToD2 = linkTo(2L);
    List<DeliverableActivity> existing = Arrays.asList(linkToD1, linkToD2);

    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(existing, Arrays.asList(1L, 3L));

    assertEquals(1, result.getKeep().size());
    assertTrue("D1's link keeps its identity (AC-04)", result.getKeep().contains(linkToD1));
    assertEquals(1, result.getDeactivate().size());
    assertTrue("D2's link is deactivated, never re-inserted", result.getDeactivate().contains(linkToD2));
    assertEquals("D3 is added", Collections.singleton(3L), result.getAdd());
  }

  @Test
  public void duplicateExistingLinksForOneDeliverableKeepsOneAndDeactivatesTheRest() {
    DeliverableActivity firstLinkToD10 = linkTo(10L);
    DeliverableActivity secondLinkToD10 = linkTo(10L);
    List<DeliverableActivity> existing = Arrays.asList(firstLinkToD10, secondLinkToD10);

    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(existing, Collections.singletonList(10L));

    assertEquals("exactly one of the two duplicate links must be kept", 1, result.getKeep().size());
    assertEquals("exactly one of the two duplicate links must be deactivated", 1, result.getDeactivate().size());
    assertTrue("the kept link must be one of the two originals",
      result.getKeep().contains(firstLinkToD10) || result.getKeep().contains(secondLinkToD10));
    assertTrue("the deactivated link must be the other original",
      result.getDeactivate().contains(firstLinkToD10) || result.getDeactivate().contains(secondLinkToD10));
    assertTrue("no link is both kept and deactivated", Collections.disjoint(result.getKeep(), result.getDeactivate()));
    assertEquals(Collections.emptySet(), result.getAdd());
  }

  @Test
  public void desiredIdsRepeatedProduceASingleAdd() {
    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(Collections.emptyList(), Arrays.asList(30L, 30L, 30L));

    assertEquals(Collections.singleton(30L), result.getAdd());
    assertEquals(Collections.emptySet(), result.getKeep());
    assertEquals(Collections.emptySet(), result.getDeactivate());
  }

  @Test
  public void emptyDesiredSetDeactivatesAll() {
    DeliverableActivity linkToD10 = linkTo(10L);
    DeliverableActivity linkToD20 = linkTo(20L);
    List<DeliverableActivity> existing = Arrays.asList(linkToD10, linkToD20);

    DeliverableActivityLinkReconciler.Result result =
      DeliverableActivityLinkReconciler.reconcile(existing, Collections.emptyList());

    assertEquals(Collections.emptySet(), result.getKeep());
    assertEquals(Collections.emptySet(), result.getAdd());
    assertEquals(2, result.getDeactivate().size());
    assertTrue(result.getDeactivate().contains(linkToD10));
    assertTrue(result.getDeactivate().contains(linkToD20));
  }

  @Test
  public void nullDesiredSetDeactivatesAll() {
    // Matches today's rule at ActivityManagerImpl.java:352-358: ProjectActivitiesAction only sets
    // deliverables when the list is non-empty, so null is how "all deliverables removed" arrives.
    DeliverableActivity linkToD10 = linkTo(10L);
    DeliverableActivity linkToD20 = linkTo(20L);
    List<DeliverableActivity> existing = Arrays.asList(linkToD10, linkToD20);

    DeliverableActivityLinkReconciler.Result result = DeliverableActivityLinkReconciler.reconcile(existing, null);

    assertEquals(Collections.emptySet(), result.getKeep());
    assertEquals(Collections.emptySet(), result.getAdd());
    assertEquals(2, result.getDeactivate().size());
    assertTrue(result.getDeactivate().contains(linkToD10));
    assertTrue(result.getDeactivate().contains(linkToD20));
  }
}
