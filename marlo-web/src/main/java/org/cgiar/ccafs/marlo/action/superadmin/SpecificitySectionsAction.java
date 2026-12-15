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

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.data.manager.ParameterSectionManager;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.utils.APConfig;
import org.cgiar.ccafs.marlo.validation.superadmin.SpecificitySectionValidator;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

/**
 * The specificity sections catalog screen (CHG-SPECSECT-001 FN-004, FN-005, FN-006, DA-006, SEC-001). Modelled on
 * {@code CustomLocationsAdminAction}, but a section is never deleted: a row that is not posted is left untouched.
 */
public class SpecificitySectionsAction extends BaseAction {

  private static final long serialVersionUID = 6310462208579145372L;

  private final ParameterSectionManager parameterSectionManager;
  private final SpecificitySectionValidator validator;

  private List<ParameterSection> sections;

  /** Detached copies of the stored sections, loaded in prepare() so validate() reads no manager. */
  private List<ParameterSection> storedSections;

  @Inject
  public SpecificitySectionsAction(APConfig config, ParameterSectionManager parameterSectionManager,
    SpecificitySectionValidator validator) {
    super(config);
    this.parameterSectionManager = parameterSectionManager;
    this.validator = validator;
  }

  /**
   * Detached copies of the fields the view needs (id, code, name, description, active, sort order). The copies, not
   * the Hibernate-managed entities, are what request parameters may bind onto: a managed entity changed by the
   * params step would be flushed at commit.
   */
  static List<ParameterSection> copyForView(List<ParameterSection> stored) {
    List<ParameterSection> copies = new ArrayList<ParameterSection>();
    if (stored == null) {
      return copies;
    }
    for (ParameterSection section : stored) {
      if (section == null) {
        continue;
      }
      ParameterSection copy = new ParameterSection();
      copy.setId(section.getId());
      copy.setCode(section.getCode());
      copy.setName(section.getName());
      copy.setDescription(section.getDescription());
      copy.setActive(section.isActive());
      copy.setSortOrder(section.getSortOrder());
      copies.add(copy);
    }
    return copies;
  }

  /** A catalog write is accepted only from an HTTP POST: a GET (a link, an image tag) must never change data. */
  static boolean isWriteAllowed(String httpMethod) {
    return "POST".equalsIgnoreCase(httpMethod);
  }

  public List<ParameterSection> getSections() {
    return sections;
  }

  @Override
  public void prepare() throws Exception {
    List<ParameterSection> stored = parameterSectionManager.findAll();
    storedSections = copyForView(stored);

    if (!this.isHttpPost()) {
      sections = copyForView(stored);
    } else if (sections == null) {
      sections = new ArrayList<ParameterSection>();
    }
  }

  @Override
  public String save() {
    if (!this.canAccessSuperAdmin() || !isWriteAllowed(this.getRequest().getMethod())) {
      return NOT_AUTHORIZED;
    }
    List<ParameterSection> toSave = new ArrayList<ParameterSection>();
    for (ParameterSection row : sections) {
      if (row == null) {
        continue;
      }
      if (row.getName() != null) {
        row.setName(row.getName().trim());
      }
      if (row.getId() == null) {
        row.setActive(true);
      }
      toSave.add(row);
    }
    parameterSectionManager.saveCatalog(toSave, this.getCurrentUser());
    this.addActionMessage("message:" + this.getText("saving.saved"));
    return SUCCESS;
  }

  public void setSections(List<ParameterSection> sections) {
    this.sections = sections;
  }

  @Override
  public void validate() {
    if (save && !isWriteAllowed(this.getRequest().getMethod())) {
      this.addActionError(this.getText("specificitySections.error.post.required"));
    } else if (save) {
      validator.validate(this, sections, storedSections);
    }
  }
}
