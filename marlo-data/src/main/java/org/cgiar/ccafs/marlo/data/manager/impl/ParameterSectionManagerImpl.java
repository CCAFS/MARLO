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
import org.cgiar.ccafs.marlo.data.manager.ParameterSectionManager;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.ParameterSectionHistory;
import org.cgiar.ccafs.marlo.data.model.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import javax.inject.Inject;
import javax.inject.Named;

import org.springframework.transaction.annotation.Transactional;

@Named
public class ParameterSectionManagerImpl implements ParameterSectionManager {

  public static final String EVENT_CREATED = "SECTION_CREATED";
  public static final String EVENT_RENAMED = "SECTION_RENAMED";
  public static final String EVENT_DESCRIPTION_CHANGED = "SECTION_DESCRIPTION_CHANGED";
  public static final String EVENT_REORDERED = "CATALOG_REORDERED";
  public static final String EVENT_ACTIVATED = "SECTION_ACTIVATED";
  public static final String EVENT_DEACTIVATED = "SECTION_DEACTIVATED";

  private final ParameterSectionDAO parameterSectionDAO;
  private final ParameterSectionHistoryDAO parameterSectionHistoryDAO;

  @Inject
  public ParameterSectionManagerImpl(ParameterSectionDAO parameterSectionDAO,
    ParameterSectionHistoryDAO parameterSectionHistoryDAO) {
    this.parameterSectionDAO = parameterSectionDAO;
    this.parameterSectionHistoryDAO = parameterSectionHistoryDAO;
  }

  @Override
  public List<ParameterSection> findAll() {
    List<ParameterSection> sections = parameterSectionDAO.findAll();
    if (sections == null) {
      return new ArrayList<ParameterSection>();
    }
    return sections;
  }

  @Override
  public ParameterSection findByCode(String code) {
    return parameterSectionDAO.findByCode(code);
  }

  @Override
  @Transactional
  public void saveCatalog(List<ParameterSection> posted, User user) {
    if (posted == null || posted.isEmpty()) {
      return;
    }
    if (user == null) {
      throw new IllegalArgumentException("The catalog save needs the acting user: every history row is signed.");
    }

    List<ParameterSection> existingBefore = new ArrayList<ParameterSection>();
    List<ParameterSection> existingTouched = new ArrayList<ParameterSection>();
    int position = 0;
    for (ParameterSection row : posted) {
      position++;
      if (row == null) {
        continue;
      }
      if (row.getId() == null) {
        this.createSection(row, position, user);
        continue;
      }
      ParameterSection stored = parameterSectionDAO.find(row.getId());
      if (stored == null) {
        continue;
      }
      existingBefore.add(this.snapshot(stored));
      existingTouched.add(this.updateSection(stored, row, position, user));
    }

    this.writeReorderIfChanged(existingBefore, existingTouched, user);
  }

  /**
   * Creates a section copying only the whitelisted fields (code, name, description, active) and the order from the
   * position. Nothing else of the posted object reaches the database.
   */
  private void createSection(ParameterSection posted, int position, User user) {
    ParameterSection created = new ParameterSection();
    created.setCode(posted.getCode());
    created.setName(posted.getName());
    created.setDescription(this.blankToNull(posted.getDescription()));
    created.setActive(posted.isActive());
    created.setSortOrder(position);
    ParameterSection saved = parameterSectionDAO.save(created);
    this.writeHistory(EVENT_CREATED, saved, "", saved.getCode() + "|" + saved.getName(), user);
  }

  /** A blank description (null, empty or whitespace only) is stored as NULL; real text is kept exactly as posted. */
  private String blankToNull(String description) {
    if (description == null || description.trim().isEmpty()) {
      return null;
    }
    return description;
  }

  /** A detached copy of the fields the reorder comparison needs, taken before the update changes them. */
  private ParameterSection snapshot(ParameterSection stored) {
    ParameterSection copy = new ParameterSection();
    copy.setId(stored.getId());
    copy.setCode(stored.getCode());
    copy.setSortOrder(stored.getSortOrder());
    return copy;
  }

  /** Updates name, description, active flag and order. The code is never copied (FN-005). */
  private ParameterSection updateSection(ParameterSection stored, ParameterSection posted, int position, User user) {
    String oldName = stored.getName();
    String oldDescription = this.blankToNull(stored.getDescription());
    String newDescription = this.blankToNull(posted.getDescription());
    boolean oldActive = stored.isActive();

    stored.setName(posted.getName());
    stored.setDescription(newDescription);
    stored.setActive(posted.isActive());
    stored.setSortOrder(position);
    ParameterSection saved = parameterSectionDAO.save(stored);

    if (!Objects.equals(oldName, saved.getName())) {
      this.writeHistory(EVENT_RENAMED, saved, oldName, saved.getName(), user);
    }
    if (!Objects.equals(oldDescription, newDescription)) {
      this.writeHistory(EVENT_DESCRIPTION_CHANGED, saved, oldDescription, newDescription, user);
    }
    if (oldActive != saved.isActive()) {
      this.writeHistory(saved.isActive() ? EVENT_ACTIVATED : EVENT_DEACTIVATED, saved, oldActive ? "1" : "0",
        saved.isActive() ? "1" : "0", user);
    }
    return saved;
  }

  /**
   * One CATALOG_REORDERED row per save, only when the relative order of the saved sections changed.
   */
  private void writeReorderIfChanged(List<ParameterSection> before, List<ParameterSection> after, User user) {
    String oldOrder = this.codeOrder(before);
    String newOrder = this.codeOrder(after);
    if (!oldOrder.equals(newOrder)) {
      this.writeHistory(EVENT_REORDERED, null, oldOrder, newOrder, user);
    }
  }

  private String codeOrder(List<ParameterSection> sections) {
    List<ParameterSection> sorted = new ArrayList<ParameterSection>(sections);
    Collections.sort(sorted, new Comparator<ParameterSection>() {

      @Override
      public int compare(ParameterSection a, ParameterSection b) {
        if (a.getSortOrder() != b.getSortOrder()) {
          return Integer.compare(a.getSortOrder(), b.getSortOrder());
        }
        return Long.compare(a.getId(), b.getId());
      }
    });
    StringBuilder order = new StringBuilder();
    for (ParameterSection section : sorted) {
      if (order.length() > 0) {
        order.append(",");
      }
      order.append(section.getCode());
    }
    return order.toString();
  }

  private void writeHistory(String event, ParameterSection section, String oldValue, String newValue, User user) {
    ParameterSectionHistory history = new ParameterSectionHistory();
    history.setEvent(event);
    history.setSection(section);
    history.setOldValue(oldValue);
    history.setNewValue(newValue);
    history.setUser(user);
    history.setCreatedAt(new Date());
    parameterSectionHistoryDAO.save(history);
  }
}
