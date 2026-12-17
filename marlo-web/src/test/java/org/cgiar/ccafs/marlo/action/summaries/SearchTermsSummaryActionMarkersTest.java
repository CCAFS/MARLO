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

package org.cgiar.ccafs.marlo.action.summaries;

import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.model.CgiarCrossCuttingMarker;
import org.cgiar.ccafs.marlo.data.model.Deliverable;
import org.cgiar.ccafs.marlo.data.model.DeliverableCrossCuttingMarker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * The Search Terms report reads the gender, youth and capacity development markers of every deliverable from one
 * map loaded per phase. These tests cover how that map is built from the list of markers. That the list comes
 * oldest first is up to the DAO query (ordered by id), which needs a database and is not checked here.
 */
public class SearchTermsSummaryActionMarkersTest {

  private static DeliverableCrossCuttingMarker marker(long id, Long deliverableId, Long cgiarMarkerId) {
    DeliverableCrossCuttingMarker marker = new DeliverableCrossCuttingMarker();
    marker.setId(id);
    if (deliverableId != null) {
      Deliverable deliverable = new Deliverable();
      deliverable.setId(deliverableId);
      marker.setDeliverable(deliverable);
    }
    if (cgiarMarkerId != null) {
      CgiarCrossCuttingMarker cgiarMarker = new CgiarCrossCuttingMarker();
      cgiarMarker.setId(cgiarMarkerId);
      marker.setCgiarCrossCuttingMarker(cgiarMarker);
    }
    return marker;
  }

  @Test
  public void eachMarkerOfADeliverableIsFoundByItsCgiarMarker() {
    DeliverableCrossCuttingMarker gender = marker(10L, 7L, 1L);
    DeliverableCrossCuttingMarker youth = marker(11L, 7L, 2L);
    DeliverableCrossCuttingMarker capDev = marker(12L, 7L, 3L);
    DeliverableCrossCuttingMarker otherDeliverable = marker(13L, 8L, 1L);

    Map<Long, Map<Long, DeliverableCrossCuttingMarker>> byDeliverable = SearchTermsSummaryAction
      .groupMarkersByDeliverable(Arrays.asList(gender, youth, capDev, otherDeliverable));

    assertEquals(2, byDeliverable.size());
    assertSame(gender, byDeliverable.get(7L).get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_GENDER));
    assertSame(youth, byDeliverable.get(7L).get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_YOUTH));
    assertSame(capDev, byDeliverable.get(7L).get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_CAPDEV));
    assertSame(otherDeliverable, byDeliverable.get(8L).get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_GENDER));
    assertNull(byDeliverable.get(8L).get(APConstants.CGIAR_CROSS_CUTTING_MARKERS_YOUTH));
  }

  @Test
  public void aRepeatedMarkerKeepsTheFirstRow() {
    DeliverableCrossCuttingMarker first = marker(20L, 7L, 1L);
    DeliverableCrossCuttingMarker second = marker(21L, 7L, 1L);

    Map<Long, Map<Long, DeliverableCrossCuttingMarker>> byDeliverable =
      SearchTermsSummaryAction.groupMarkersByDeliverable(Arrays.asList(first, second));

    assertSame(first, byDeliverable.get(7L).get(1L));
  }

  @Test
  public void rowsWithoutADeliverableOrAMarkerAreSkipped() {
    List<DeliverableCrossCuttingMarker> markers = new ArrayList<>();
    markers.add(null);
    markers.add(marker(30L, null, 1L));
    markers.add(marker(31L, 7L, null));

    assertTrue(SearchTermsSummaryAction.groupMarkersByDeliverable(markers).isEmpty());
  }

  @Test
  public void noMarkersGiveAnEmptyMap() {
    assertTrue(SearchTermsSummaryAction.groupMarkersByDeliverable(null).isEmpty());
    assertTrue(SearchTermsSummaryAction.groupMarkersByDeliverable(Collections.emptyList()).isEmpty());
  }
}
