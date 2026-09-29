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

import org.cgiar.ccafs.marlo.data.dao.PhaseDAO;
import org.cgiar.ccafs.marlo.data.model.Phase;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-written in-memory fake of {@link PhaseDAO} (P-12: no mocking library). Shared by
 * {@link ActivityManagerImplSaveTest} (BUG-ACTIVITIES-SAVE-001-T04) and
 * {@link ActivityManagerImplDeleteTest} (BUG-ACTIVITIES-SAVE-001-T05).
 */
class FakePhaseDAO implements PhaseDAO {

  private final Map<Long, Phase> phases = new LinkedHashMap<>();

  @Override
  public void deletePhase(long phaseId) {
    // not exercised by the save/delete walks
  }

  @Override
  public boolean existPhase(long phaseID) {
    return phases.containsKey(phaseID);
  }

  @Override
  public Phase find(long id) {
    return phases.get(id);
  }

  @Override
  public List<Phase> findAll() {
    return new ArrayList<>(phases.values());
  }

  @Override
  public Phase findCycle(String cylce, int year, boolean upkeep, long crpId) {
    return null;
  }

  @Override
  public Phase findPreviousPhase(long phaseId) {
    return null;
  }

  @Override
  public Phase getActivePhase(long globalUnitId) {
    return null;
  }

  @Override
  public Phase save(Phase phase) {
    phases.put(phase.getId(), phase);
    return phase;
  }

  void register(Phase phase) {
    phases.put(phase.getId(), phase);
  }
}
