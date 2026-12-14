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
package org.cgiar.ccafs.marlo.data.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-PARTUNIT-001 SEC-004: the scope decides a request by its unit; a request without a unit is for
 * {@code any()} only.
 */
public class ReviewerScopeTest {

  private static GlobalUnit unit(Long id) {
    GlobalUnit unit = new GlobalUnit();
    unit.setId(id);
    return unit;
  }

  @Test
  public void anyPermitsARequestWithoutAUnit() {
    assertTrue(ReviewerScope.any().permits(null));
    assertFalse(ReviewerScope.any().isEmpty());
  }

  @Test
  public void anyPermitsEveryUnit() {
    assertTrue(ReviewerScope.any().permits(unit(45L)));
    assertTrue(ReviewerScope.any().permits(unit(47L)));
  }

  @Test
  public void aUnitScopeNeverPermitsARequestWithoutAUnit() {
    assertFalse(ReviewerScope.units(Collections.singleton(45L)).permits(null));
  }

  @Test
  public void aUnitScopePermitsOnlyItsUnits() {
    ReviewerScope scope = ReviewerScope.units(Collections.singleton(45L));
    assertTrue(scope.permits(unit(45L)));
    assertFalse(scope.permits(unit(47L)));
    assertFalse(scope.isEmpty());
  }

  @Test
  public void aUnitWithoutAnIdIsNeverPermittedByAUnitScope() {
    assertFalse(ReviewerScope.units(Collections.singleton(45L)).permits(unit(null)));
  }

  @Test
  public void nullAndEmptySetsPermitNothingAndAreEmpty() {
    ReviewerScope fromNull = ReviewerScope.units(null);
    ReviewerScope fromEmpty = ReviewerScope.units(new HashSet<Long>());
    assertTrue(fromNull.isEmpty());
    assertTrue(fromEmpty.isEmpty());
    assertFalse(fromNull.permits(unit(45L)));
    assertFalse(fromEmpty.permits(unit(45L)));
    assertFalse(fromNull.permits(null));
    assertFalse(fromEmpty.permits(null));
  }

  @Test
  public void theScopeKeepsACopyOfTheSetItWasBuiltFrom() {
    Set<Long> ids = new HashSet<>();
    ids.add(45L);
    ReviewerScope scope = ReviewerScope.units(ids);
    ids.add(47L);
    ids.remove(45L);
    assertTrue(scope.permits(unit(45L)));
    assertFalse(scope.permits(unit(47L)));
  }

  @Test
  public void theDaoReadsTheScopeThroughIsAnyAndGetUnitIds() {
    assertTrue(ReviewerScope.any().isAny());
    assertTrue(ReviewerScope.any().getUnitIds().isEmpty());
    ReviewerScope scope = ReviewerScope.units(new HashSet<>(Arrays.asList(45L, 47L, null)));
    assertFalse(scope.isAny());
    assertEquals(new HashSet<>(Arrays.asList(45L, 47L)), scope.getUnitIds());
  }

}
