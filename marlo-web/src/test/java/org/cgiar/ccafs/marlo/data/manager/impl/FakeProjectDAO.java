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

import org.cgiar.ccafs.marlo.data.dao.ProjectDAO;
import org.cgiar.ccafs.marlo.data.model.CrpProgram;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.Project;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Hand-written in-memory fake of {@link ProjectDAO} (P-12: no mocking library). Shared by
 * {@link ActivityManagerImplSaveTest} (BUG-ACTIVITIES-SAVE-001-T04) and
 * {@link ActivityManagerImplDeleteTest} (BUG-ACTIVITIES-SAVE-001-T05).
 */
class FakeProjectDAO implements ProjectDAO {

  private final Project project;

  FakeProjectDAO(Project project) {
    this.project = project;
  }

  @Override
  public void deleteProject(Project project) {
    // not exercised by the save/delete walks
  }

  @Override
  public boolean existProject(long projectID) {
    return true;
  }

  @Override
  public Project find(long id) {
    return project;
  }

  @Override
  public List<Project> findAll() {
    return Collections.emptyList();
  }

  @Override
  public Integer findAllQuantity() {
    return 0;
  }

  @Override
  public List<Project> getActiveProjectsByPhase(Phase phase, int year, String[] projectStatuses) {
    return Collections.emptyList();
  }

  @Override
  public List<Project> getCompletedProjects(long crpId, long idPhase) {
    return Collections.emptyList();
  }

  @Override
  public List<Project> getNoPhaseProjects(long crpId, Phase phase) {
    return Collections.emptyList();
  }

  @Override
  public List<CrpProgram> getPrograms(long projectID, int type, long idPhase) {
    return Collections.emptyList();
  }

  @Override
  public List<Project> getProjectWebPageList(Long globalunitId) {
    return Collections.emptyList();
  }

  @Override
  public List<Map<String, Object>> getUserProjects(long userId, String crp) {
    return Collections.emptyList();
  }

  @Override
  public Project save(Project project) {
    return project;
  }

  @Override
  public Project save(Project project, String section, List<String> relationsName) {
    return project;
  }

  @Override
  public Project save(Project project, String section, List<String> relationsName, Phase phase) {
    return project;
  }
}
