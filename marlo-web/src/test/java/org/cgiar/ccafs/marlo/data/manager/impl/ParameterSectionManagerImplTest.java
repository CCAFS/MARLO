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

import org.cgiar.ccafs.marlo.data.dao.ParameterSectionDAO;
import org.cgiar.ccafs.marlo.data.dao.ParameterSectionHistoryDAO;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.ParameterSectionHistory;
import org.cgiar.ccafs.marlo.data.model.User;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * CHG-SPECSECT-001-T04: {@link ParameterSectionManagerImpl#saveCatalog} against hand-written fake DAOs (the repository
 * has no mocking library). The fakes stand for the persistence layer; the queries themselves are proven by the
 * scripted run on the throwaway database and the later tasks, not here.
 */
public class ParameterSectionManagerImplTest {

  private FakeSectionDao sectionDao;
  private FakeHistoryDao historyDao;
  private ParameterSectionManagerImpl manager;
  private User admin;

  @Before
  public void setUp() {
    this.sectionDao = new FakeSectionDao();
    this.historyDao = new FakeHistoryDao();
    this.manager = new ParameterSectionManagerImpl(this.sectionDao, this.historyDao);
    this.admin = new User();
    this.admin.setId(77L);
    this.sectionDao.put(section(1L, "projects", "Projects", "Projects tab", 1, true));
    this.sectionDao.put(section(2L, "deliverables", "Deliverables", "Deliverables tab", 2, true));
    this.sectionDao.put(section(3L, "innovations", "Innovations", "Innovations tab", 3, true));
  }

  // FN-004: a new row copies the whitelist and nothing else; the order is the position.
  @Test
  public void createCopiesOnlyTheWhitelistedFieldsAndTakesTheOrderFromThePosition() {
    User intruder = new User();
    intruder.setId(5L);
    ParameterSection posted = section(null, "newsec", "New section", "New description", 99, false);
    posted.setCreatedBy(intruder);
    posted.setModifiedBy(intruder);
    posted.setActiveSince(new Date(0L));
    posted.setModificationJustification("injected");

    this.manager.saveCatalog(Arrays.asList(posted), this.admin);

    assertEquals(1, this.sectionDao.saved.size());
    ParameterSection created = this.sectionDao.saved.get(0);
    assertNotSame("the posted object must never be persisted itself", posted, created);
    assertEquals("newsec", created.getCode());
    assertEquals("New section", created.getName());
    assertEquals("New description", created.getDescription());
    assertFalse(created.isActive());
    assertEquals("order comes from the position, not from the posted value", 1, created.getSortOrder());
    assertNull(created.getCreatedBy());
    assertNull(created.getModifiedBy());
    assertNull(created.getActiveSince());
    assertNull(created.getModificationJustification());

    assertEquals(1, this.historyDao.rows.size());
    ParameterSectionHistory row = this.historyDao.rows.get(0);
    assertEquals("SECTION_CREATED", row.getEvent());
    assertSame(created, row.getSection());
    assertEquals("", row.getOldValue());
    assertEquals("newsec|New section", row.getNewValue());
    assertSame(this.admin, row.getUser());
    assertNull(row.getParameterKey());
  }

  // FN-005, OPS-001: rename + move writes a rename row and exactly one reorder row.
  @Test
  public void renameAndReorderWriteOneRenameRowAndOneReorderRow() {
    List<ParameterSection> posted = Arrays.asList(
      section(2L, "deliverables", "Deliverables renamed", "Deliverables tab", 0, true),
      section(1L, "projects", "Projects", "Projects tab", 0, true),
      section(3L, "innovations", "Innovations", "Innovations tab", 0, true));

    this.manager.saveCatalog(posted, this.admin);

    assertEquals(1, this.sectionDao.stored(2L).getSortOrder());
    assertEquals(2, this.sectionDao.stored(1L).getSortOrder());
    assertEquals(3, this.sectionDao.stored(3L).getSortOrder());
    assertEquals("Deliverables renamed", this.sectionDao.stored(2L).getName());

    assertEquals(2, this.historyDao.rows.size());
    ParameterSectionHistory renamed = this.historyDao.rows.get(0);
    assertEquals("SECTION_RENAMED", renamed.getEvent());
    assertSame(this.sectionDao.stored(2L), renamed.getSection());
    assertEquals("Deliverables", renamed.getOldValue());
    assertEquals("Deliverables renamed", renamed.getNewValue());
    assertSame(this.admin, renamed.getUser());

    ParameterSectionHistory reordered = this.historyDao.rows.get(1);
    assertEquals("CATALOG_REORDERED", reordered.getEvent());
    assertNull(reordered.getSection());
    assertEquals("projects,deliverables,innovations", reordered.getOldValue());
    assertEquals("deliverables,projects,innovations", reordered.getNewValue());
    assertSame(this.admin, reordered.getUser());
  }

  // FN-005: the code of an existing section is immutable.
  @Test
  public void aCodeChangeOnAnExistingRowIsIgnored() {
    List<ParameterSection> posted = Arrays.asList(
      section(1L, "hacked", "Projects", "Projects tab", 0, true),
      section(2L, "deliverables", "Deliverables", "Deliverables tab", 0, true),
      section(3L, "innovations", "Innovations", "Innovations tab", 0, true));

    this.manager.saveCatalog(posted, this.admin);

    assertEquals("projects", this.sectionDao.stored(1L).getCode());
    assertEquals("deliverables", this.sectionDao.stored(2L).getCode());
    assertTrue("nothing else changed, so nothing is audited", this.historyDao.rows.isEmpty());
  }

  // FN-006: a section that is not posted is neither deleted nor touched.
  @Test
  public void anUnpostedRowIsNotDeletedNorTouched() {
    this.manager.saveCatalog(Arrays.asList(
      section(1L, "projects", "Projects", "Projects tab", 0, true)), this.admin);

    assertEquals(3, this.sectionDao.findAll().size());
    ParameterSection untouched = this.sectionDao.stored(2L);
    assertTrue(untouched.isActive());
    assertEquals("Deliverables", untouched.getName());
    assertEquals(2, untouched.getSortOrder());
    assertEquals("innovations", this.sectionDao.stored(3L).getCode());
    assertTrue(this.sectionDao.stored(3L).isActive());
    assertEquals(3, this.sectionDao.stored(3L).getSortOrder());
    for (ParameterSection saved : this.sectionDao.saved) {
      assertEquals("only the posted section may be written", Long.valueOf(1L), saved.getId());
    }
    assertTrue(this.historyDao.rows.isEmpty());
  }

  // FN-006: deactivation is the only removal and writes one row.
  @Test
  public void deactivatingASectionWritesOneDeactivatedRowAndKeepsTheSection() {
    List<ParameterSection> posted = Arrays.asList(
      section(1L, "projects", "Projects", "Projects tab", 0, false),
      section(2L, "deliverables", "Deliverables", "Deliverables tab", 0, true),
      section(3L, "innovations", "Innovations", "Innovations tab", 0, true));

    this.manager.saveCatalog(posted, this.admin);

    assertFalse(this.sectionDao.stored(1L).isActive());
    assertEquals(3, this.sectionDao.findAll().size());
    assertEquals(1, this.historyDao.rows.size());
    ParameterSectionHistory row = this.historyDao.rows.get(0);
    assertEquals("SECTION_DEACTIVATED", row.getEvent());
    assertSame(this.sectionDao.stored(1L), row.getSection());
    assertEquals("1", row.getOldValue());
    assertEquals("0", row.getNewValue());
    assertSame(this.admin, row.getUser());
  }

  // OPS-001: description change and reactivation each write their own row.
  @Test
  public void descriptionChangeAndReactivationWriteTheirOwnRows() {
    this.sectionDao.stored(3L).setActive(false);

    List<ParameterSection> posted = Arrays.asList(
      section(1L, "projects", "Projects", "New text", 0, true),
      section(2L, "deliverables", "Deliverables", "Deliverables tab", 0, true),
      section(3L, "innovations", "Innovations", "Innovations tab", 0, true));

    this.manager.saveCatalog(posted, this.admin);

    assertEquals(2, this.historyDao.rows.size());
    assertEquals("SECTION_DESCRIPTION_CHANGED", this.historyDao.rows.get(0).getEvent());
    assertEquals("Projects tab", this.historyDao.rows.get(0).getOldValue());
    assertEquals("New text", this.historyDao.rows.get(0).getNewValue());
    assertEquals("SECTION_ACTIVATED", this.historyDao.rows.get(1).getEvent());
    assertEquals("0", this.historyDao.rows.get(1).getOldValue());
    assertEquals("1", this.historyDao.rows.get(1).getNewValue());
  }

  // OPS-001, FN-004: the seed leaves description NULL and the screen posts "" for it: that is not a change.
  @Test
  public void aNullDescriptionPostedAsEmptyWritesNoRowAndStaysNull() {
    this.sectionDao.stored(1L).setDescription(null);

    this.manager.saveCatalog(this.catalogWithDescriptionOfFirst(""), this.admin);

    assertTrue("NULL to empty is not a change, so nothing is audited", this.historyDao.rows.isEmpty());
    assertNull(this.sectionDao.stored(1L).getDescription());
  }

  @Test
  public void aNullDescriptionPostedAsWhitespaceWritesNoRowAndStaysNull() {
    this.sectionDao.stored(1L).setDescription(null);

    this.manager.saveCatalog(this.catalogWithDescriptionOfFirst("   "), this.admin);

    assertTrue("NULL to blank is not a change, so nothing is audited", this.historyDao.rows.isEmpty());
    assertNull(this.sectionDao.stored(1L).getDescription());
  }

  @Test
  public void aNullDescriptionPostedWithTextWritesOneRowAndStoresTheTextAsPosted() {
    this.sectionDao.stored(1L).setDescription(null);

    this.manager.saveCatalog(this.catalogWithDescriptionOfFirst(" text "), this.admin);

    assertEquals(1, this.historyDao.rows.size());
    ParameterSectionHistory row = this.historyDao.rows.get(0);
    assertEquals("SECTION_DESCRIPTION_CHANGED", row.getEvent());
    assertNull(row.getOldValue());
    assertEquals(" text ", row.getNewValue());
    assertEquals(" text ", this.sectionDao.stored(1L).getDescription());
  }

  @Test
  public void aDescriptionClearedToEmptyWritesOneRowAndIsStoredAsNull() {
    this.manager.saveCatalog(this.catalogWithDescriptionOfFirst(""), this.admin);

    assertEquals(1, this.historyDao.rows.size());
    ParameterSectionHistory row = this.historyDao.rows.get(0);
    assertEquals("SECTION_DESCRIPTION_CHANGED", row.getEvent());
    assertEquals("Projects tab", row.getOldValue());
    assertNull(row.getNewValue());
    assertNull(this.sectionDao.stored(1L).getDescription());
  }

  @Test
  public void aNewSectionWithAnEmptyDescriptionIsStoredWithNull() {
    ParameterSection posted = section(null, "newsec", "New section", "", 0, true);

    this.manager.saveCatalog(Arrays.asList(posted), this.admin);

    assertEquals(1, this.sectionDao.saved.size());
    assertNull(this.sectionDao.saved.get(0).getDescription());
  }

  private List<ParameterSection> catalogWithDescriptionOfFirst(String description) {
    return Arrays.asList(
      section(1L, "projects", "Projects", description, 0, true),
      section(2L, "deliverables", "Deliverables", "Deliverables tab", 0, true),
      section(3L, "innovations", "Innovations", "Innovations tab", 0, true));
  }

  // P-20: every history row is signed, so no user means no write at all.
  @Test
  public void aSaveWithoutUserWritesNothing() {
    try {
      this.manager.saveCatalog(Arrays.asList(
        section(1L, "projects", "Renamed", "Projects tab", 0, true)), null);
      fail("a null user must be rejected");
    } catch (IllegalArgumentException expected) {
      assertTrue(this.sectionDao.saved.isEmpty());
      assertTrue(this.historyDao.rows.isEmpty());
      assertEquals("Projects", this.sectionDao.stored(1L).getName());
    }
  }

  private static ParameterSection section(Long id, String code, String name, String description, int order,
    boolean active) {
    ParameterSection section = new ParameterSection();
    section.setId(id);
    section.setCode(code);
    section.setName(name);
    section.setDescription(description);
    section.setSortOrder(order);
    section.setActive(active);
    return section;
  }

  /** In-memory stand-in of the section DAO: save inserts or returns the stored instance, like a session would. */
  private static final class FakeSectionDao implements ParameterSectionDAO {

    private final Map<Long, ParameterSection> byId = new HashMap<>();
    private final List<ParameterSection> saved = new ArrayList<>();
    private long nextId = 100L;

    void put(ParameterSection section) {
      this.byId.put(section.getId(), section);
    }

    ParameterSection stored(long id) {
      return this.byId.get(id);
    }

    @Override
    public ParameterSection find(long id) {
      return this.byId.get(id);
    }

    @Override
    public List<ParameterSection> findAll() {
      List<ParameterSection> all = new ArrayList<>(this.byId.values());
      Collections.sort(all, new Comparator<ParameterSection>() {

        @Override
        public int compare(ParameterSection a, ParameterSection b) {
          return a.getSortOrder() != b.getSortOrder() ? Integer.compare(a.getSortOrder(), b.getSortOrder())
            : Long.compare(a.getId(), b.getId());
        }
      });
      return all;
    }

    @Override
    public ParameterSection findByCode(String code) {
      for (ParameterSection section : this.byId.values()) {
        if (section.getCode().equalsIgnoreCase(code)) {
          return section;
        }
      }
      return null;
    }

    @Override
    public ParameterSection save(ParameterSection section) {
      if (section.getId() == null) {
        section.setId(this.nextId++);
        this.byId.put(section.getId(), section);
      }
      this.saved.add(section);
      return section;
    }
  }

  private static final class FakeHistoryDao implements ParameterSectionHistoryDAO {

    private final List<ParameterSectionHistory> rows = new ArrayList<>();

    @Override
    public ParameterSectionHistory save(ParameterSectionHistory history) {
      this.rows.add(history);
      return history;
    }
  }
}
