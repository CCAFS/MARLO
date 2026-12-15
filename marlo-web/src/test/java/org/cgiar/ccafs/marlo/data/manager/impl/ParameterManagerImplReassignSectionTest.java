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

import org.cgiar.ccafs.marlo.data.dao.ParameterDAO;
import org.cgiar.ccafs.marlo.data.dao.ParameterSectionDAO;
import org.cgiar.ccafs.marlo.data.dao.ParameterSectionHistoryDAO;
import org.cgiar.ccafs.marlo.data.model.Parameter;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.ParameterSectionHistory;
import org.cgiar.ccafs.marlo.data.model.User;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * CHG-SPECSECT-001-T04: {@link ParameterManagerImpl#reassignSection} against fake DAOs. {@code findAllByKey} is
 * faked: its real HQL (which filters {@code category = 2} across the unit types) stays covered by T07 and T12.
 */
public class ParameterManagerImplReassignSectionTest {

  private static final String KEY = "crp_lp6_active";

  private ParameterSection projects;
  private ParameterSection deliverables;
  private User admin;
  private FakeParameterDao parameterDao;
  private List<ParameterSectionHistory> history;
  private ParameterManagerImpl manager;

  @Before
  public void setUp() {
    this.projects = section(1L, "projects");
    this.deliverables = section(2L, "deliverables");
    this.admin = new User();
    this.admin.setId(77L);
    this.parameterDao = new FakeParameterDao();
    this.history = new ArrayList<>();

    ParameterSectionDAO sectionDao = (ParameterSectionDAO) Proxy.newProxyInstance(getClass().getClassLoader(),
      new Class<?>[] {ParameterSectionDAO.class}, new InvocationHandler() {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
          if ("find".equals(method.getName())) {
            long id = (Long) args[0];
            return id == 1L ? ParameterManagerImplReassignSectionTest.this.projects
              : id == 2L ? ParameterManagerImplReassignSectionTest.this.deliverables : null;
          }
          throw new UnsupportedOperationException(method.getName());
        }
      });
    ParameterSectionHistoryDAO historyDao = new ParameterSectionHistoryDAO() {

      @Override
      public ParameterSectionHistory save(ParameterSectionHistory row) {
        ParameterManagerImplReassignSectionTest.this.history.add(row);
        return row;
      }
    };
    this.manager = new ParameterManagerImpl(this.parameterDao.proxy(), sectionDao, historyDao);
  }

  // FN-009: every row of the key moves, with one audit row.
  @Test
  public void allThreeRowsOfTheKeyAreUpdatedAndOneHistoryRowIsWritten() {
    Parameter a = this.parameter(10L, null);
    Parameter b = this.parameter(11L, null);
    Parameter c = this.parameter(12L, null);
    this.parameterDao.rows = Arrays.asList(a, b, c);

    this.manager.reassignSection(KEY, 1L, this.admin);

    assertEquals(KEY, this.parameterDao.requestedKey);
    assertSame(this.projects, a.getSection());
    assertSame(this.projects, b.getSection());
    assertSame(this.projects, c.getSection());
    assertEquals(Arrays.asList(a, b, c), this.parameterDao.saved);

    assertEquals(1, this.history.size());
    ParameterSectionHistory row = this.history.get(0);
    assertEquals("KEY_REASSIGNED", row.getEvent());
    assertSame(this.projects, row.getSection());
    assertEquals(KEY, row.getParameterKey());
    assertEquals("none", row.getOldValue());
    assertEquals("projects", row.getNewValue());
    assertSame(this.admin, row.getUser());
  }

  // FN-009: same target means no write at all.
  @Test
  public void sameTargetWritesNothing() {
    Parameter a = this.parameter(10L, this.projects);
    Parameter b = this.parameter(11L, this.projects);
    this.parameterDao.rows = Arrays.asList(a, b);

    this.manager.reassignSection(KEY, 1L, this.admin);

    assertTrue(this.parameterDao.saved.isEmpty());
    assertTrue(this.history.isEmpty());
    assertSame(this.projects, a.getSection());
    assertSame(this.projects, b.getSection());
  }

  // DA-004: a split key is unified, and the audit row says the rows disagreed.
  @Test
  public void mixedRowsAreUnifiedAndTheOldValueIsMixed() {
    Parameter a = this.parameter(10L, this.projects);
    Parameter b = this.parameter(11L, this.deliverables);
    Parameter c = this.parameter(12L, null);
    this.parameterDao.rows = Arrays.asList(a, b, c);

    this.manager.reassignSection(KEY, 2L, this.admin);

    assertSame(this.deliverables, a.getSection());
    assertSame(this.deliverables, b.getSection());
    assertSame(this.deliverables, c.getSection());
    assertEquals(1, this.history.size());
    assertEquals("mixed", this.history.get(0).getOldValue());
    assertEquals("deliverables", this.history.get(0).getNewValue());
    assertSame(this.deliverables, this.history.get(0).getSection());
  }

  // FN-009: no target clears the section and records the none sentinel.
  @Test
  public void aNullTargetClearsTheSectionAndRecordsNone() {
    Parameter a = this.parameter(10L, this.projects);
    Parameter b = this.parameter(11L, this.projects);
    this.parameterDao.rows = Arrays.asList(a, b);

    this.manager.reassignSection(KEY, null, this.admin);

    assertNull(a.getSection());
    assertNull(b.getSection());
    assertEquals(2, this.parameterDao.saved.size());
    assertEquals(1, this.history.size());
    ParameterSectionHistory row = this.history.get(0);
    assertEquals("KEY_REASSIGNED", row.getEvent());
    assertNull(row.getSection());
    assertEquals("projects", row.getOldValue());
    assertEquals("none", row.getNewValue());
    assertEquals(KEY, row.getParameterKey());
  }

  @Test
  public void aKeyWithoutRowsAndAnUnknownSectionWriteNothing() {
    this.parameterDao.rows = new ArrayList<>();
    this.manager.reassignSection(KEY, 1L, this.admin);
    assertTrue(this.history.isEmpty());

    this.parameterDao.rows = Arrays.asList(this.parameter(10L, null));
    try {
      this.manager.reassignSection(KEY, 999L, this.admin);
      fail("an unknown target section must be rejected");
    } catch (IllegalArgumentException expected) {
      assertTrue(this.parameterDao.saved.isEmpty());
      assertTrue(this.history.isEmpty());
    }
  }

  private Parameter parameter(long id, ParameterSection section) {
    Parameter parameter = new Parameter();
    parameter.setId(id);
    parameter.setKey(KEY);
    parameter.setCategory(2);
    parameter.setSection(section);
    return parameter;
  }

  private static ParameterSection section(long id, String code) {
    ParameterSection section = new ParameterSection();
    section.setId(id);
    section.setCode(code);
    return section;
  }

  /** Answers findAllByKey and save only; any other call is a test error. */
  private static final class FakeParameterDao implements InvocationHandler {

    private List<Parameter> rows = new ArrayList<>();
    private final List<Parameter> saved = new ArrayList<>();
    private String requestedKey;

    ParameterDAO proxy() {
      return (ParameterDAO) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {ParameterDAO.class},
        this);
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) {
      if ("findAllByKey".equals(method.getName())) {
        this.requestedKey = (String) args[0];
        return this.rows;
      }
      if ("save".equals(method.getName())) {
        this.saved.add((Parameter) args[0]);
        return args[0];
      }
      throw new UnsupportedOperationException(method.getName());
    }
  }
}
