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

import org.cgiar.ccafs.marlo.data.model.DeliverableActivity;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Computes the difference between an activity's existing active {@link DeliverableActivity} links
 * and the deliverable ids a save wants it linked to (BUG-ACTIVITIES-SAVE-001-T03 / DD-2). Pure,
 * no Hibernate or Spring dependency.
 * <p>
 * The classification key is always {@code link.getDeliverable().getId()}, never the link's own id
 * and never {@link DeliverableActivity#equals(Object)}: a freshly bound link (as produced by
 * {@code ProjectActivitiesAction.bindDeliverablesForActivity}) has a {@code null} id, and
 * {@code DeliverableActivity.equals} compares only the id, so two distinct fresh links would
 * otherwise be indistinguishable from one another. For the same reason, the {@code keep} and
 * {@code deactivate} output sets use reference identity ({@link IdentityHashMap}-backed), not
 * {@code equals()}/{@code hashCode()} -- a plain {@code HashSet} would silently collapse two
 * distinct null-id links into one entry.
 */
final class DeliverableActivityLinkReconciler {

  private DeliverableActivityLinkReconciler() {
  }

  static Result reconcile(Collection<DeliverableActivity> existingActiveLinks,
    Collection<Long> desiredDeliverableIds) {

    Set<Long> desired = new LinkedHashSet<>();
    if (desiredDeliverableIds != null) {
      for (Long deliverableId : desiredDeliverableIds) {
        if (deliverableId != null) {
          desired.add(deliverableId);
        }
      }
    }

    Set<DeliverableActivity> keep = Collections.newSetFromMap(new IdentityHashMap<>());
    Set<DeliverableActivity> deactivate = Collections.newSetFromMap(new IdentityHashMap<>());
    Set<Long> alreadyLinked = new HashSet<>();

    if (existingActiveLinks != null) {
      for (DeliverableActivity link : existingActiveLinks) {
        Long deliverableId = link.getDeliverable().getId();
        if (desired.contains(deliverableId) && !alreadyLinked.contains(deliverableId)) {
          keep.add(link);
          alreadyLinked.add(deliverableId);
        } else {
          deactivate.add(link);
        }
      }
    }

    Set<Long> add = new LinkedHashSet<>();
    for (Long deliverableId : desired) {
      if (!alreadyLinked.contains(deliverableId)) {
        add.add(deliverableId);
      }
    }

    return new Result(keep, deactivate, add);
  }

  static final class Result {

    private final Set<DeliverableActivity> keep;
    private final Set<DeliverableActivity> deactivate;
    private final Set<Long> add;

    private Result(Set<DeliverableActivity> keep, Set<DeliverableActivity> deactivate, Set<Long> add) {
      this.keep = Collections.unmodifiableSet(keep);
      this.deactivate = Collections.unmodifiableSet(deactivate);
      this.add = Collections.unmodifiableSet(add);
    }

    Set<Long> getAdd() {
      return add;
    }

    Set<DeliverableActivity> getDeactivate() {
      return deactivate;
    }

    Set<DeliverableActivity> getKeep() {
      return keep;
    }
  }
}
