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
import org.cgiar.ccafs.marlo.data.manager.ParameterManager;
import org.cgiar.ccafs.marlo.data.model.Parameter;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.ParameterSectionHistory;
import org.cgiar.ccafs.marlo.data.model.User;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import javax.inject.Named;
import javax.inject.Inject;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Christian Garcia
 */
@Named
public class ParameterManagerImpl implements ParameterManager {


  public static final String EVENT_KEY_REASSIGNED = "KEY_REASSIGNED";
  public static final String NO_SECTION = "none";
  public static final String MIXED_SECTIONS = "mixed";

  private ParameterDAO parameterDAO;
  private ParameterSectionDAO parameterSectionDAO;
  private ParameterSectionHistoryDAO parameterSectionHistoryDAO;
  // Managers


  @Inject
  public ParameterManagerImpl(ParameterDAO parameterDAO, ParameterSectionDAO parameterSectionDAO,
    ParameterSectionHistoryDAO parameterSectionHistoryDAO) {
    this.parameterDAO = parameterDAO;
    this.parameterSectionDAO = parameterSectionDAO;
    this.parameterSectionHistoryDAO = parameterSectionHistoryDAO;


  }

  @Override
  @Transactional
  public void deleteParameter(long parameterId) {

    parameterDAO.deleteParameter(parameterId);
  }

  @Override
  public boolean existParameter(long parameterID) {

    return parameterDAO.existParameter(parameterID);
  }

  @Override
  public List<Parameter> findAll() {

    return parameterDAO.findAll();

  }

  @Override
  public Parameter getParameterById(long parameterID) {

    return parameterDAO.find(parameterID);
  }

  @Override
  public Parameter getParameterByKey(String key, long globalUnitId) {
    return parameterDAO.getParameterByKey(key, globalUnitId);
  }

  @Override
  public Parameter saveParameter(Parameter parameter) {

    return parameterDAO.save(parameter);
  }

  @Override
  @Transactional
  public void reassignSection(String key, Long sectionId, User user) {
    if (key == null || user == null) {
      throw new IllegalArgumentException("A reassignment needs the stored key and the acting user.");
    }
    ParameterSection target = null;
    if (sectionId != null) {
      target = parameterSectionDAO.find(sectionId);
      if (target == null) {
        throw new IllegalArgumentException("The target section does not exist: " + sectionId);
      }
    }

    List<Parameter> rows = parameterDAO.findAllByKey(key);
    if (rows == null || rows.isEmpty()) {
      return;
    }

    Set<String> oldCodes = new HashSet<String>();
    boolean changed = false;
    for (Parameter row : rows) {
      ParameterSection current = row.getSection();
      oldCodes.add(current == null ? NO_SECTION : current.getCode());
      if (!Objects.equals(current == null ? null : current.getId(), sectionId)) {
        changed = true;
      }
    }
    if (!changed) {
      return;
    }

    String oldValue = oldCodes.size() > 1 ? MIXED_SECTIONS : oldCodes.iterator().next();
    for (Parameter row : rows) {
      row.setSection(target);
      parameterDAO.save(row);
    }

    ParameterSectionHistory history = new ParameterSectionHistory();
    history.setEvent(EVENT_KEY_REASSIGNED);
    history.setSection(target);
    history.setParameterKey(key);
    history.setOldValue(oldValue);
    history.setNewValue(target == null ? NO_SECTION : target.getCode());
    history.setUser(user);
    history.setCreatedAt(new Date());
    parameterSectionHistoryDAO.save(history);
  }

}
