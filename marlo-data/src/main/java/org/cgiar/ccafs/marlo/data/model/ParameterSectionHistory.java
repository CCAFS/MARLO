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

import java.util.Date;

/**
 * One row of the insert-only trail of the sections catalog (CHG-SPECSECT-001): section created, renamed, described,
 * reordered, activated or deactivated, and specificity key reassigned. No code updates or deletes a row.
 */
public class ParameterSectionHistory extends MarloBaseEntity implements java.io.Serializable {

  private static final long serialVersionUID = -2904187311762340057L;

  private String event;

  private ParameterSection section;

  private String parameterKey;

  private String oldValue;

  private String newValue;

  private User user;

  private Date createdAt = new Date();


  public Date getCreatedAt() {
    return createdAt;
  }

  public String getEvent() {
    return event;
  }

  public String getNewValue() {
    return newValue;
  }

  public String getOldValue() {
    return oldValue;
  }

  public String getParameterKey() {
    return parameterKey;
  }

  public ParameterSection getSection() {
    return section;
  }

  public User getUser() {
    return user;
  }

  public void setCreatedAt(Date createdAt) {
    this.createdAt = createdAt;
  }

  public void setEvent(String event) {
    this.event = event;
  }

  public void setNewValue(String newValue) {
    this.newValue = newValue;
  }

  public void setOldValue(String oldValue) {
    this.oldValue = oldValue;
  }

  public void setParameterKey(String parameterKey) {
    this.parameterKey = parameterKey;
  }

  public void setSection(ParameterSection section) {
    this.section = section;
  }

  public void setUser(User user) {
    this.user = user;
  }

}
