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

package org.cgiar.ccafs.marlo.action.json.project;

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.ProjectSectionStatusEnum;
import org.cgiar.ccafs.marlo.validation.projects.ProjectSectionValidator;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * Opening a project for its leaders validates every section but a hidden Locations section, and each other section is
 * validated exactly as when Locations is shown.
 */
public class ProjectLeaderEditActionLocationsHiddenTest {

  /** Records which validators ran; every collaborator of the real validator stays null. */
  private static class RecordingValidator extends ProjectSectionValidator<ProjectLeaderEditAction> {

    private final List<String> calls = new ArrayList<>();

    RecordingValidator() {
    super(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
      null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
      null, null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public void validateProjectLocations(BaseAction action, Long projectID) {
      this.calls.add("validateProjectLocations");
    }

    @Override
    public void validateProjectDescription(BaseAction action, Long projectID) {
      this.calls.add("validateProjectDescription");
    }

    @Override
    public void validateProjectActivities(BaseAction action, Long projectID) {
      this.calls.add("validateProjectActivities");
    }

    @Override
    public void validateProjectParnters(BaseAction action, Long projectID, GlobalUnit crp) {
      this.calls.add("validateProjectParnters");
    }

    @Override
    public void validateProjectDeliverables(BaseAction action, Long projectID) {
      this.calls.add("validateProjectDeliverables");
    }

    @Override
    public void validateProjectOutcomes(BaseAction action, Long projectID) {
      this.calls.add("validateProjectOutcomes");
    }
  }

  /** Drives the validation of every section, as the action does, and returns what ran. */
  private static List<String> validateEverySection(boolean hidden) {
    RecordingValidator validator = new RecordingValidator();
    ProjectLeaderEditAction action = new ProjectLeaderEditAction(null, null, null, null, validator, null) {

      private static final long serialVersionUID = 1L;

      @Override
      public boolean isProjectLocationsSectionHidden() {
        return hidden;
      }
    };
    for (ProjectSectionStatusEnum section : ProjectSectionStatusEnum.values()) {
      action.validateSection(section);
    }
    return validator.calls;
  }

  @Test
  public void aHiddenLocationsSectionIsNotValidated() {
    List<String> calls = validateEverySection(true);
    assertFalse(calls.contains("validateProjectLocations"));
  }

  @Test
  public void everyOtherSectionIsValidatedAsWhenLocationsIsShown() {
    List<String> shown = validateEverySection(false);
    List<String> hiddenCalls = validateEverySection(true);
    List<String> expected = new ArrayList<>(shown);
    expected.remove("validateProjectLocations");
    assertEquals(expected, hiddenCalls);
    assertEquals(5, expected.size());
  }

  @Test
  public void aShownLocationsSectionIsValidatedOnce() {
    List<String> shown = validateEverySection(false);
    assertEquals(1, shown.stream().filter("validateProjectLocations"::equals).count());
  }
}
