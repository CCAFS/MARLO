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

package org.cgiar.ccafs.marlo.data.model;

import com.google.gson.annotations.Expose;

/**
 * A section of the Specificities tab (CHG-SPECSECT-001). The catalog is curated by Super Admin; every specificity key
 * points to at most one section and a key without section is shown under "Other".
 * <p>
 * It deliberately does not take part in the audit-log listener: the trail of catalog changes lives in
 * {@link ParameterSectionHistory}, and the audit columns are filled by {@code AuditColumnHibernateListener}.
 */
public class ParameterSection extends MarloAuditableEntity implements java.io.Serializable {

  private static final long serialVersionUID = 4172266836135921046L;

  @Expose
  private String code;

  @Expose
  private String name;

  @Expose
  private String description;

  @Expose
  private int sortOrder;


  public String getCode() {
    return code;
  }

  public String getDescription() {
    return description;
  }

  public String getName() {
    return name;
  }

  public int getSortOrder() {
    return sortOrder;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public void setName(String name) {
    this.name = name;
  }

  public void setSortOrder(int sortOrder) {
    this.sortOrder = sortOrder;
  }

  @Override
  public String toString() {
    return "ParameterSection [id=" + this.getId() + ", code=" + code + ", name=" + name + ", sortOrder=" + sortOrder
      + ", active=" + this.isActive() + "]";
  }

}
