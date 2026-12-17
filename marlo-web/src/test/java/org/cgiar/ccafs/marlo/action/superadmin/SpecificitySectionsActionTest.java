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

package org.cgiar.ccafs.marlo.action.superadmin;

import org.cgiar.ccafs.marlo.data.model.ParameterSection;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

/**
 * The two guards that keep a GET from changing the catalog (CHG-SPECSECT-001 FN-005, DA-006): the view list holds
 * copies, never the managed entities, and a write is accepted only from a POST. That a GET with save parameters
 * leaves the stored rows and the history untouched is checked live (T12).
 */
public class SpecificitySectionsActionTest {

  private static ParameterSection section(Long id, String code, String name) {
    ParameterSection section = new ParameterSection();
    section.setId(id);
    section.setCode(code);
    section.setName(name);
    section.setDescription("Description of " + name);
    section.setSortOrder(3);
    return section;
  }

  @Test
  public void theViewListHoldsCopiesAndNeverTheManagedEntities() {
    List<ParameterSection> managed = new ArrayList<ParameterSection>();
    managed.add(section(1L, "projects", "Projects"));
    managed.add(section(2L, "reporting", "Reporting"));

    List<ParameterSection> copies = SpecificitySectionsAction.copyForView(managed);

    assertEquals(managed.size(), copies.size());
    for (int i = 0; i < managed.size(); i++) {
      assertNotSame(managed.get(i), copies.get(i));
      assertEquals(managed.get(i).getId(), copies.get(i).getId());
      assertEquals(managed.get(i).getCode(), copies.get(i).getCode());
      assertEquals(managed.get(i).getName(), copies.get(i).getName());
      assertEquals(managed.get(i).getDescription(), copies.get(i).getDescription());
      assertEquals(managed.get(i).isActive(), copies.get(i).isActive());
      assertEquals(managed.get(i).getSortOrder(), copies.get(i).getSortOrder());
    }
  }

  @Test
  public void changingACopyLeavesTheManagedEntityUntouched() {
    List<ParameterSection> managed = new ArrayList<ParameterSection>();
    managed.add(section(1L, "projects", "Projects"));

    SpecificitySectionsAction.copyForView(managed).get(0).setCode("other");

    assertEquals("projects", managed.get(0).getCode());
  }

  @Test
  public void aNullOrEmptyStoredListGivesAnEmptyCopy() {
    assertTrue(SpecificitySectionsAction.copyForView(null).isEmpty());
    assertTrue(SpecificitySectionsAction.copyForView(new ArrayList<ParameterSection>()).isEmpty());
  }

  @Test
  public void onlyAPostMayWrite() {
    assertTrue(SpecificitySectionsAction.isWriteAllowed("POST"));
    assertTrue(SpecificitySectionsAction.isWriteAllowed("post"));
    assertFalse(SpecificitySectionsAction.isWriteAllowed("GET"));
    assertFalse(SpecificitySectionsAction.isWriteAllowed("HEAD"));
    assertFalse(SpecificitySectionsAction.isWriteAllowed(""));
    assertFalse(SpecificitySectionsAction.isWriteAllowed(null));
  }
}
