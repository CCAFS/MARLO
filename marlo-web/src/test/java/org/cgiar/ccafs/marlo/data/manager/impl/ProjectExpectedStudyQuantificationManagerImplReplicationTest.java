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
import org.cgiar.ccafs.marlo.data.dao.PhaseDAO;
import org.cgiar.ccafs.marlo.data.dao.ProjectExpectedStudyQuantificationDAO;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.ProjectExpectedStudy;
import org.cgiar.ccafs.marlo.data.model.ProjectExpectedStudyQuantification;
import org.cgiar.ccafs.marlo.data.model.QuantificationType;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Forward replication of the quantifications of an OICR (project expected study). Saving or deleting a quantification
 * in a Planning phase walks every later phase (a Reporting phase skips the next one) and decides whether the phase
 * already holds the value by reading Phase.projectExpectedStudyQuantifications. The suite runs every case against two
 * DAOs, because the Hibernate session behavior is only proven by the live check: a stale DAO saves and deletes in its
 * own store and never touches the phase's collection (loaded once, as Hibernate does), and a refreshing DAO also
 * keeps the phase's collection up to date. Rows are always counted from the DAO store.
 */
@RunWith(Parameterized.class)
public class ProjectExpectedStudyQuantificationManagerImplReplicationTest {

  private static final long STUDY_ID = 3600L;
  private static final String KIND = "A";
  private static final String UNIT = "trained";
  private static final String COMMENTS = "Comment";

  @Parameters(name = "{0} DAO")
  public static Collection<Object[]> daoVariants() {
    return Arrays.asList(new Object[][] {{"stale", false}, {"refreshing", true}});
  }

  private final boolean refreshing;

  private final Map<Long, Phase> phases = new HashMap<>();
  /** The rows of the DAO, whatever phase they belong to. */
  private final List<ProjectExpectedStudyQuantification> store = new ArrayList<>();
  private long nextId = 1000L;

  private ProjectExpectedStudyQuantificationManagerImpl manager;
  /** Planning phase P (id 1), then 2 (Planning), 3 (Reporting), 4 (Planning), 5 (Reporting). */
  private Phase planning;
  private ProjectExpectedStudy study;
  private List<Long> laterPhaseIds = Arrays.asList(2L, 3L, 4L, 5L);

  public ProjectExpectedStudyQuantificationManagerImplReplicationTest(String name, boolean refreshing) {
    this.refreshing = refreshing;
  }

  private Phase phase(long id, String description) {
    Phase phase = new Phase();
    phase.setId(id);
    phase.setDescription(description);
    phases.put(id, phase);
    return phase;
  }

  @SuppressWarnings("unchecked")
  private <T> T stub(Class<T> type, java.util.function.BiFunction<String, Object[], Object> answer) {
    // A list method the test does not answer returns an empty list, as the real DAOs do, instead of null.
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> {
      Object result = answer.apply(method.getName(), args);
      return result == null && List.class.isAssignableFrom(method.getReturnType()) ? new ArrayList<>() : result;
    });
  }

  private ProjectExpectedStudyQuantification row(Phase phase, String kind, Long number, String unit, String comments,
    QuantificationType quantificationType) {
    ProjectExpectedStudyQuantification row = new ProjectExpectedStudyQuantification();
    row.setProjectExpectedStudy(study);
    row.setPhase(phase);
    row.setTypeQuantification(kind);
    // Every row gets its own Long instance, as rows loaded from the database do: outside -128..127 two rows holding
    // the same value never share the boxed object, which is what a reference comparison of two numbers trips on.
    row.setNumber(number == null ? null : Long.valueOf(number.longValue()));
    row.setTargetUnit(unit);
    row.setComments(comments);
    row.setQuantificationType(quantificationType);
    return row;
  }

  /** A row that already exists in the database when the request starts: in the store and in the loaded collection. */
  private ProjectExpectedStudyQuantification seed(Phase phase, String kind, Long number, String unit, String comments,
    QuantificationType quantificationType) {
    ProjectExpectedStudyQuantification row = this.row(phase, kind, number, unit, comments, quantificationType);
    row.setId(nextId++);
    store.add(row);
    phase.getProjectExpectedStudyQuantifications().add(row);
    return row;
  }

  private QuantificationType quantificationType(long id) {
    QuantificationType quantificationType = new QuantificationType();
    quantificationType.setId(id);
    return quantificationType;
  }

  private List<ProjectExpectedStudyQuantification> rowsIn(long phaseId) {
    return store.stream().filter(r -> r.getPhase().getId() == phaseId).collect(Collectors.toList());
  }

  private void assertRowsPerLaterPhase(int expected) {
    for (long phaseId : laterPhaseIds) {
      assertEquals("phase " + phaseId + " rows", expected, this.rowsIn(phaseId).size());
    }
  }

  private void assertNoLaterPhaseRowWith(Long number) {
    for (long phaseId : laterPhaseIds) {
      for (ProjectExpectedStudyQuantification row : this.rowsIn(phaseId)) {
        assertTrue("phase " + phaseId + " still holds number " + row.getNumber(),
          row.getNumber() == null || row.getNumber().longValue() != number.longValue());
      }
    }
  }

  @Before
  public void setUp() {
    planning = this.phase(1L, APConstants.PLANNING);
    Phase second = this.phase(2L, APConstants.PLANNING);
    Phase third = this.phase(3L, APConstants.REPORTING);
    Phase fourth = this.phase(4L, APConstants.PLANNING);
    Phase fifth = this.phase(5L, APConstants.REPORTING);
    planning.setNext(second);
    second.setNext(third);
    third.setNext(fourth);
    fourth.setNext(fifth);
    study = new ProjectExpectedStudy();
    study.setId(STUDY_ID);

    ProjectExpectedStudyQuantificationDAO dao = this.stub(ProjectExpectedStudyQuantificationDAO.class, (name, args) -> {
      if ("save".equals(name)) {
        ProjectExpectedStudyQuantification row = (ProjectExpectedStudyQuantification) args[0];
        if (row.getId() == null) {
          row.setId(nextId++);
          store.add(row);
          if (refreshing) {
            row.getPhase().getProjectExpectedStudyQuantifications().add(row);
          }
        }
        return row;
      }
      if ("find".equals(name)) {
        return store.stream().filter(r -> r.getId().equals(args[0])).findFirst().orElse(null);
      }
      if ("deleteProjectExpectedStudyQuantification".equals(name)) {
        ProjectExpectedStudyQuantification row =
          store.stream().filter(r -> r.getId().equals(args[0])).findFirst().orElse(null);
        if (row != null) {
          store.remove(row);
          if (refreshing) {
            row.getPhase().getProjectExpectedStudyQuantifications().remove(row);
          }
        }
        return null;
      }
      return null;
    });
    PhaseDAO phaseDAO = this.stub(PhaseDAO.class, (name, args) -> "find".equals(name) ? phases.get(args[0]) : null);
    manager = new ProjectExpectedStudyQuantificationManagerImpl(dao, phaseDAO);
  }

  /** FN-001: a row already copied once into every later phase is saved twice unchanged. */
  private void assertUnchangedSaveAddsNothing(String kind, Long number, String comments, String unit) {
    ProjectExpectedStudyQuantification source = this.seed(planning, kind, number, unit, comments, null);
    for (long phaseId : laterPhaseIds) {
      this.seed(phases.get(phaseId), kind, number, unit, comments, null);
    }

    manager.saveProjectExpectedStudyQuantification(source);
    manager.saveProjectExpectedStudyQuantification(source);

    assertEquals("planning phase rows", 1, this.rowsIn(1L).size());
    this.assertRowsPerLaterPhase(1);
  }

  @Test
  public void savingTwiceAnUnchangedRowWithNumber569AddsNoRow() {
    this.assertUnchangedSaveAddsNothing(KIND, Long.valueOf(569L), COMMENTS, UNIT);
  }

  @Test
  public void savingTwiceAnUnchangedRowWithNumber44AddsNoRow() {
    this.assertUnchangedSaveAddsNothing(KIND, Long.valueOf(44L), COMMENTS, UNIT);
  }

  @Test
  public void savingTwiceAnUnchangedRowWithNumber0AddsNoRow() {
    this.assertUnchangedSaveAddsNothing(KIND, Long.valueOf(0L), COMMENTS, UNIT);
  }

  @Test
  public void savingTwiceAnUnchangedRowWithoutNumberAddsNoRow() {
    this.assertUnchangedSaveAddsNothing(KIND, null, COMMENTS, UNIT);
  }

  @Test
  public void savingTwiceAnUnchangedRowWithoutKindAddsNoRow() {
    this.assertUnchangedSaveAddsNothing(null, Long.valueOf(569L), COMMENTS, UNIT);
  }

  @Test
  public void savingTwiceAnUnchangedRowWithoutCommentsAddsNoRow() {
    this.assertUnchangedSaveAddsNothing(KIND, Long.valueOf(569L), null, UNIT);
  }

  @Test
  public void savingTwiceAnUnchangedRowWithoutTargetUnitAddsNoRow() {
    this.assertUnchangedSaveAddsNothing(KIND, Long.valueOf(569L), COMMENTS, null);
  }

  /** FN-002: a value only phase P holds is copied once into every later phase. */
  @Test
  public void aNewValueIsCopiedOnceIntoEveryLaterPhase() {
    ProjectExpectedStudyQuantification source =
      this.seed(planning, KIND, Long.valueOf(1500L), UNIT, COMMENTS, null);

    manager.saveProjectExpectedStudyQuantification(source);

    this.assertRowsPerLaterPhase(1);
    for (long phaseId : laterPhaseIds) {
      assertEquals("phase " + phaseId + " number", Long.valueOf(1500L), this.rowsIn(phaseId).get(0).getNumber());
    }
  }

  /** FN-002: two identical rows in phase P are one value, so each later phase holds one row, not two. */
  @Test
  public void twoIdenticalNewValuesInPlanningGiveOneRowPerLaterPhase() {
    ProjectExpectedStudyQuantification first = this.seed(planning, KIND, Long.valueOf(1500L), UNIT, COMMENTS, null);
    ProjectExpectedStudyQuantification second = this.seed(planning, KIND, Long.valueOf(1500L), UNIT, COMMENTS, null);

    manager.saveProjectExpectedStudyQuantification(first);
    manager.saveProjectExpectedStudyQuantification(second);

    this.assertRowsPerLaterPhase(1);
  }

  /** A separate object holding the row's values before the edit, as the action builds it. */
  private ProjectExpectedStudyQuantification snapshotOf(ProjectExpectedStudyQuantification row) {
    ProjectExpectedStudyQuantification snapshot = new ProjectExpectedStudyQuantification();
    snapshot.setProjectExpectedStudy(row.getProjectExpectedStudy());
    snapshot.setTypeQuantification(row.getTypeQuantification());
    snapshot.setNumber(row.getNumber());
    snapshot.setTargetUnit(row.getTargetUnit());
    snapshot.setComments(row.getComments());
    return snapshot;
  }

  /** FN-003 edit: the source row and its copies in the later phases; each case snapshots, mutates, then saves. */
  private ProjectExpectedStudyQuantification editedSource() {
    ProjectExpectedStudyQuantification source =
      this.seed(planning, KIND, Long.valueOf(569L), UNIT, COMMENTS, null);
    for (long phaseId : laterPhaseIds) {
      this.seed(phases.get(phaseId), KIND, Long.valueOf(569L), UNIT, COMMENTS, null);
    }
    return source;
  }

  @Test
  public void editingTheNumberReplacesTheOldValueInLaterPhases() {
    ProjectExpectedStudyQuantification source = this.editedSource();

    ProjectExpectedStudyQuantification previousValues = this.snapshotOf(source);
    source.setNumber(Long.valueOf(600L));
    manager.saveProjectExpectedStudyQuantification(source, previousValues);

    this.assertRowsPerLaterPhase(1);
    this.assertNoLaterPhaseRowWith(Long.valueOf(569L));
    for (long phaseId : laterPhaseIds) {
      assertEquals("phase " + phaseId + " number", Long.valueOf(600L), this.rowsIn(phaseId).get(0).getNumber());
    }
  }

  @Test
  public void editingTheCommentsReplacesTheOldValueInLaterPhases() {
    ProjectExpectedStudyQuantification source = this.editedSource();

    ProjectExpectedStudyQuantification previousValues = this.snapshotOf(source);
    source.setComments("Edited comment");
    manager.saveProjectExpectedStudyQuantification(source, previousValues);

    this.assertRowsPerLaterPhase(1);
    for (long phaseId : laterPhaseIds) {
      assertEquals("phase " + phaseId + " comments", "Edited comment", this.rowsIn(phaseId).get(0).getComments());
    }
  }

  @Test
  public void editingTheTargetUnitReplacesTheOldValueInLaterPhases() {
    ProjectExpectedStudyQuantification source = this.editedSource();

    ProjectExpectedStudyQuantification previousValues = this.snapshotOf(source);
    source.setTargetUnit("farmers");
    manager.saveProjectExpectedStudyQuantification(source, previousValues);

    this.assertRowsPerLaterPhase(1);
    for (long phaseId : laterPhaseIds) {
      assertEquals("phase " + phaseId + " unit", "farmers", this.rowsIn(phaseId).get(0).getTargetUnit());
    }
  }

  @Test
  public void editingTheKindReplacesTheOldValueInLaterPhases() {
    ProjectExpectedStudyQuantification source = this.editedSource();

    ProjectExpectedStudyQuantification previousValues = this.snapshotOf(source);
    source.setTypeQuantification("B");
    manager.saveProjectExpectedStudyQuantification(source, previousValues);

    this.assertRowsPerLaterPhase(1);
    for (long phaseId : laterPhaseIds) {
      assertEquals("phase " + phaseId + " kind", "B", this.rowsIn(phaseId).get(0).getTypeQuantification());
    }
  }

  /**
   * FN-003 edit through the overload: a later phase that already holds the new value keeps exactly one row of it. The
   * previous values are a separate object copied before the row is mutated, as the action must pass them.
   */
  @Test
  public void editingToAValueALaterPhaseAlreadyHoldsLeavesOneRow() {
    ProjectExpectedStudyQuantification source = this.editedSource();
    this.seed(phases.get(2L), KIND, Long.valueOf(600L), UNIT, COMMENTS, null);

    ProjectExpectedStudyQuantification previousValues = this.snapshotOf(source);
    source.setNumber(Long.valueOf(600L));
    manager.saveProjectExpectedStudyQuantification(source, previousValues);

    this.assertRowsPerLaterPhase(1);
    this.assertNoLaterPhaseRowWith(Long.valueOf(569L));
    for (long phaseId : laterPhaseIds) {
      assertEquals("phase " + phaseId + " number", Long.valueOf(600L), this.rowsIn(phaseId).get(0).getNumber());
    }
  }

  /** FN-004: a row with number 0 and no comments is removed from every later phase. */
  @Test
  public void deletingARowWithNumber0AndNoCommentsRemovesItFromLaterPhases() {
    ProjectExpectedStudyQuantification source = this.seed(planning, KIND, Long.valueOf(0L), UNIT, null, null);
    for (long phaseId : laterPhaseIds) {
      this.seed(phases.get(phaseId), KIND, Long.valueOf(0L), UNIT, null, null);
    }

    manager.deleteProjectExpectedStudyQuantification(source.getId());

    assertEquals("planning phase rows", 0, this.rowsIn(1L).size());
    this.assertRowsPerLaterPhase(0);
  }

  /** FN-005: the copy carries the quantification type of its source row. */
  @Test
  public void aReplicatedRowCarriesTheQuantificationTypeOfItsSource() {
    QuantificationType type = this.quantificationType(7L);
    ProjectExpectedStudyQuantification source =
      this.seed(planning, KIND, Long.valueOf(569L), UNIT, COMMENTS, type);

    manager.saveProjectExpectedStudyQuantification(source);

    this.assertRowsPerLaterPhase(1);
    for (long phaseId : laterPhaseIds) {
      assertSame("phase " + phaseId + " quantification type", type,
        this.rowsIn(phaseId).get(0).getQuantificationType());
    }
  }

  /** FN-006: a row that exists only in a later phase and matches nothing saved is left alone. */
  @Test
  public void aRowOnlyInALaterPhaseIsLeftUntouched() {
    ProjectExpectedStudyQuantification source =
      this.seed(planning, KIND, Long.valueOf(1500L), UNIT, COMMENTS, null);
    ProjectExpectedStudyQuantification lonely =
      this.seed(phases.get(2L), "B", Long.valueOf(7L), "farmers", "Only here", null);

    manager.saveProjectExpectedStudyQuantification(source);

    assertEquals("phase 2 rows", 2, this.rowsIn(2L).size());
    assertTrue("the later-phase-only row is still stored", store.contains(lonely));
    assertEquals(Long.valueOf(7L), lonely.getNumber());
    assertEquals("farmers", lonely.getTargetUnit());
    assertEquals("Only here", lonely.getComments());
    assertEquals("B", lonely.getTypeQuantification());
  }

  /** FN-006: a save from a Reporting phase skips the next phase and starts at the one after it. */
  @Test
  public void aSaveFromReportingSkipsTheNextPhaseAndReplicatesFromTheUpkeepPhase() {
    ProjectExpectedStudyQuantification source =
      this.seed(phases.get(3L), KIND, Long.valueOf(1500L), UNIT, COMMENTS, null);

    manager.saveProjectExpectedStudyQuantification(source);

    assertEquals("phase 1 rows", 0, this.rowsIn(1L).size());
    assertEquals("phase 2 rows", 0, this.rowsIn(2L).size());
    assertEquals("phase 4 rows (the skipped next phase)", 0, this.rowsIn(4L).size());
    assertEquals("phase 5 rows", 1, this.rowsIn(5L).size());
    assertEquals(Long.valueOf(1500L), this.rowsIn(5L).get(0).getNumber());
  }

  /** Rows of a later phase that differ only by quantification type are one value: saving it leaves one row. */
  @Test
  public void rowsDifferingOnlyByQuantificationTypeCollapseToOneOnSave() {
    QuantificationType typeOne = this.quantificationType(1L);
    QuantificationType typeTwo = this.quantificationType(2L);
    ProjectExpectedStudyQuantification source =
      this.seed(planning, KIND, Long.valueOf(569L), UNIT, COMMENTS, typeOne);
    this.seed(phases.get(2L), KIND, Long.valueOf(569L), UNIT, COMMENTS, typeOne);
    this.seed(phases.get(2L), KIND, Long.valueOf(569L), UNIT, COMMENTS, typeTwo);

    manager.saveProjectExpectedStudyQuantification(source);

    assertEquals("phase 2 rows", 1, this.rowsIn(2L).size());
    assertSame("phase 2 quantification type", typeOne, this.rowsIn(2L).get(0).getQuantificationType());
  }
}
