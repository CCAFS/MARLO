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

package org.cgiar.ccafs.marlo.action.projects;

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.Project;
import org.cgiar.ccafs.marlo.data.model.ProjectInfo;
import org.cgiar.ccafs.marlo.validation.projects.ProjectLocationValidator;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Reaching the Locations section directly changes nothing when it is hidden: the save is not dispatched and not
 * validated, and the shown section behaves as before.
 */
public class ProjectLocationActionHiddenSectionTest {

  /** Counts the validations; the real validator's collaborator stays null. */
  private static class RecordingValidator extends ProjectLocationValidator {

    private int calls;

    RecordingValidator() {
      super(null);
    }

    @Override
    public void validate(BaseAction action, Project project, boolean saving) {
      this.calls++;
    }
  }

  /** Builds the action with null collaborators, the resolver fixed and, optionally, the save flag raised. */
  private static ProjectLocationAction buildAction(RecordingValidator validator, boolean hidden, boolean saving) {
    ProjectLocationAction action = new ProjectLocationAction(null, null, null, null, null, null, null, null,
      validator, null, null, null, null, null) {

      private static final long serialVersionUID = 1L;

      {
        this.save = saving;
      }

      @Override
      public Phase getActualPhase() {
        return new Phase();
      }

      @Override
      public boolean isProjectLocationsSectionHidden() {
        return hidden;
      }
    };
    Map<String, Object> session = new HashMap<>();
    session.put(APConstants.CRP_LOCATION_CSV_ACTIVITIES, "true");
    action.setSession(session);
    Project project = new Project();
    project.setProjectInfo(new ProjectInfo());
    action.setProject(project);
    return action;
  }

  @Test
  public void aHiddenSectionIsNotValidatedOnSave() throws Exception {
    RecordingValidator validator = new RecordingValidator();
    ProjectLocationAction action = buildAction(validator, true, true);
    action.validate();
    assertEquals(0, validator.calls);
    assertEquals(BaseAction.NOT_AUTHORIZED, action.execute());
  }

  @Test
  public void aHiddenSectionRefusesWithoutFlags() throws Exception {
    ProjectLocationAction action = buildAction(new RecordingValidator(), true, false);
    assertEquals(BaseAction.NOT_AUTHORIZED, action.execute());
  }

  @Test
  public void aShownSectionIsValidatedOnSave() {
    RecordingValidator validator = new RecordingValidator();
    ProjectLocationAction action = buildAction(validator, false, true);
    action.validate();
    assertEquals(1, validator.calls);
  }

  @Test
  public void aShownSectionWithoutFlagsReturnsInput() throws Exception {
    ProjectLocationAction action = buildAction(new RecordingValidator(), false, false);
    assertEquals(BaseAction.INPUT, action.execute());
  }
}
