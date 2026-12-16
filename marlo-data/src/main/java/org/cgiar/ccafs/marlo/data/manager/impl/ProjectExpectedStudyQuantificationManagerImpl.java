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
import org.cgiar.ccafs.marlo.data.manager.ProjectExpectedStudyQuantificationManager;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.ProjectExpectedStudyQuantification;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Named;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author CCAFS
 */
@Named
public class ProjectExpectedStudyQuantificationManagerImpl implements ProjectExpectedStudyQuantificationManager {


  private ProjectExpectedStudyQuantificationDAO projectExpectedStudyQuantificationDAO;
  // Managers
  private PhaseDAO phaseDAO;


  @Inject
  public ProjectExpectedStudyQuantificationManagerImpl(
    ProjectExpectedStudyQuantificationDAO projectExpectedStudyQuantificationDAO, PhaseDAO phaseDAO) {
    this.projectExpectedStudyQuantificationDAO = projectExpectedStudyQuantificationDAO;
    this.phaseDAO = phaseDAO;
  }

  @Override
  @Transactional
  public void deleteProjectExpectedStudyQuantification(long projectExpectedStudyQuantificationId) {

    ProjectExpectedStudyQuantification projectExpectedStudyQuantification =
      this.getProjectExpectedStudyQuantificationById(projectExpectedStudyQuantificationId);
    Phase currentPhase = projectExpectedStudyQuantification.getPhase();


    if (currentPhase.getDescription().equals(APConstants.PLANNING)) {
      if (currentPhase.getNext() != null) {
        this.deleteProjectExpectedStudyQuiantificationPhase(currentPhase.getNext(),
          projectExpectedStudyQuantification.getProjectExpectedStudy().getId(), projectExpectedStudyQuantification);
      }
    }

    if (currentPhase.getDescription().equals(APConstants.REPORTING)) {
      if (currentPhase.getNext() != null && currentPhase.getNext().getNext() != null) {
        Phase upkeepPhase = currentPhase.getNext().getNext();
        if (upkeepPhase != null) {
          this.deleteProjectExpectedStudyQuiantificationPhase(upkeepPhase,
            projectExpectedStudyQuantification.getProjectExpectedStudy().getId(), projectExpectedStudyQuantification);
        }
      }
    }

    projectExpectedStudyQuantificationDAO
      .deleteProjectExpectedStudyQuantification(projectExpectedStudyQuantificationId);
  }

  @Transactional
  public void deleteProjectExpectedStudyQuiantificationPhase(Phase next, long expectedID,
    ProjectExpectedStudyQuantification projectExpectedStudyQuantification) {
    Phase phase = phaseDAO.find(next.getId());

    List<ProjectExpectedStudyQuantification> projectExpectedStudyQuantifications =
      phase.getProjectExpectedStudyQuantifications().stream()
        .filter(c -> this.isSameQuantification(c, expectedID, projectExpectedStudyQuantification))
        .collect(Collectors.toList());

    for (ProjectExpectedStudyQuantification projectExpectedStudyQuantificationDB : projectExpectedStudyQuantifications) {
      projectExpectedStudyQuantificationDAO
        .deleteProjectExpectedStudyQuantification(projectExpectedStudyQuantificationDB.getId());
      // Keep the phase's in-memory set in step with the delete (inverse set, no cascade: no SQL).
      phase.getProjectExpectedStudyQuantifications().remove(projectExpectedStudyQuantificationDB);
    }

    if (phase.getNext() != null) {
      this.deleteProjectExpectedStudyQuiantificationPhase(phase.getNext(), expectedID,
        projectExpectedStudyQuantification);
    }
  }

  @Override
  public boolean existProjectExpectedStudyQuantification(long projectExpectedStudyQuantificationID) {

    return projectExpectedStudyQuantificationDAO
      .existProjectExpectedStudyQuantification(projectExpectedStudyQuantificationID);
  }

  @Override
  public List<ProjectExpectedStudyQuantification> findAll() {

    return projectExpectedStudyQuantificationDAO.findAll();

  }

  @Override
  public ProjectExpectedStudyQuantification
    getProjectExpectedStudyQuantificationById(long projectExpectedStudyQuantificationID) {

    return projectExpectedStudyQuantificationDAO.find(projectExpectedStudyQuantificationID);
  }

  @Override
  public ProjectExpectedStudyQuantification getProjectExpectedStudyQuantificationByPhase(Long expectedID,
    String typeQuantification, Long number, String targetUnit, Long phaseID) {

    return projectExpectedStudyQuantificationDAO.getProjectExpectedStudyQuantificationByPhase(expectedID,
      typeQuantification, number, targetUnit, phaseID);
  }

  public void saveExpectedStudyQuantificationPhase(Phase next, long expectedID,
    ProjectExpectedStudyQuantification projectExpectedStudyQuantification,
    ProjectExpectedStudyQuantification matchValues) {
    Phase phase = phaseDAO.find(next.getId());

    // Collect first: deleting while iterating the live set fails when the DAO refreshes it. One pass over the phase
    // matches the previous values and the row's own (new) values, so a row is collected, and deleted, once.
    List<ProjectExpectedStudyQuantification> projectExpectedStudyQuantifications =
      phase.getProjectExpectedStudyQuantifications().stream()
        .filter(c -> this.isSameQuantification(c, expectedID, matchValues)
          || this.isSameQuantification(c, expectedID, projectExpectedStudyQuantification))
        .collect(Collectors.toList());

    for (ProjectExpectedStudyQuantification projectExpectedStudyQuantificationDel : projectExpectedStudyQuantifications) {
      try {
        projectExpectedStudyQuantificationDAO
          .deleteProjectExpectedStudyQuantification(projectExpectedStudyQuantificationDel.getId());
        // Keep the phase's in-memory set in step with the delete (inverse set, no cascade: no SQL).
        phase.getProjectExpectedStudyQuantifications().remove(projectExpectedStudyQuantificationDel);
      } catch (Exception e) {
        // The row stays in the phase; the walk goes on with the add below, as before.
      }
    }

    ProjectExpectedStudyQuantification projectExpectedStudyQuantificationAdd =
      new ProjectExpectedStudyQuantification();
    projectExpectedStudyQuantificationAdd
      .setProjectExpectedStudy(projectExpectedStudyQuantification.getProjectExpectedStudy());
    projectExpectedStudyQuantificationAdd.setPhase(phase);
    projectExpectedStudyQuantificationAdd.setNumber(projectExpectedStudyQuantification.getNumber());
    projectExpectedStudyQuantificationAdd.setComments(projectExpectedStudyQuantification.getComments());
    projectExpectedStudyQuantificationAdd.setTargetUnit(projectExpectedStudyQuantification.getTargetUnit());
    projectExpectedStudyQuantificationAdd
      .setTypeQuantification(projectExpectedStudyQuantification.getTypeQuantification());
    projectExpectedStudyQuantificationAdd
      .setQuantificationType(projectExpectedStudyQuantification.getQuantificationType());
    ProjectExpectedStudyQuantification saved =
      projectExpectedStudyQuantificationDAO.save(projectExpectedStudyQuantificationAdd);
    // Keep the phase's in-memory set in step with the add, after the id exists (equals/hashCode use the id).
    phase.getProjectExpectedStudyQuantifications().add(saved != null ? saved : projectExpectedStudyQuantificationAdd);

    if (phase.getNext() != null) {
      this.saveExpectedStudyQuantificationPhase(phase.getNext(), expectedID, projectExpectedStudyQuantification,
        matchValues);
    }
  }

  @Override
  public ProjectExpectedStudyQuantification
    saveProjectExpectedStudyQuantification(ProjectExpectedStudyQuantification projectExpectedStudyQuantification) {
    return this.saveProjectExpectedStudyQuantification(projectExpectedStudyQuantification,
      projectExpectedStudyQuantification);
  }

  @Override
  public ProjectExpectedStudyQuantification saveProjectExpectedStudyQuantification(
    ProjectExpectedStudyQuantification projectExpectedStudyQuantification,
    ProjectExpectedStudyQuantification previousValues) {

    ProjectExpectedStudyQuantification matchValues =
      previousValues != null ? previousValues : projectExpectedStudyQuantification;
    ProjectExpectedStudyQuantification projectExpectedStudyQuantificationResult =
      projectExpectedStudyQuantificationDAO.save(projectExpectedStudyQuantification);
    Phase currentPhase = projectExpectedStudyQuantificationResult.getPhase();

    if (currentPhase.getDescription().equals(APConstants.PLANNING)) {
      if (currentPhase.getNext() != null) {
        this.saveExpectedStudyQuantificationPhase(currentPhase.getNext(),
          projectExpectedStudyQuantification.getProjectExpectedStudy().getId(), projectExpectedStudyQuantification,
          matchValues);
      }
    }

    if (currentPhase.getDescription().equals(APConstants.REPORTING)) {
      if (currentPhase.getNext() != null && currentPhase.getNext().getNext() != null) {
        Phase upkeepPhase = currentPhase.getNext().getNext();
        if (upkeepPhase != null) {
          this.saveExpectedStudyQuantificationPhase(upkeepPhase,
            projectExpectedStudyQuantification.getProjectExpectedStudy().getId(), projectExpectedStudyQuantification,
            matchValues);
        }
      }
    }

    return projectExpectedStudyQuantificationResult;
  }

  // @akili-spec bugfix/oicr-quantification-duplicates
  /**
   * The single definition of "same quantification" for the save and delete walks: a row of the same OICR with equal
   * quantification kind, number, target unit and comments. Null-safe and without exclusions: a 0 or an empty value
   * is a value. The quantification type is copied by the save walk, never matched.
   */
  private boolean isSameQuantification(ProjectExpectedStudyQuantification candidate, long expectedID,
    ProjectExpectedStudyQuantification values) {
    return candidate != null && candidate.isActive() && values != null && candidate.getProjectExpectedStudy() != null
      && candidate.getProjectExpectedStudy().getId() != null
      && candidate.getProjectExpectedStudy().getId().longValue() == expectedID
      && Objects.equals(candidate.getTypeQuantification(), values.getTypeQuantification())
      && Objects.equals(candidate.getNumber(), values.getNumber())
      && Objects.equals(candidate.getTargetUnit(), values.getTargetUnit())
      && Objects.equals(candidate.getComments(), values.getComments());
  }

}
