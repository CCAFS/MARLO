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
import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.ProjectManager;
import org.cgiar.ccafs.marlo.data.manager.SectionStatusManager;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.Project;
import org.cgiar.ccafs.marlo.data.model.ProjectInfo;
import org.cgiar.ccafs.marlo.validation.projects.ProjectSectionValidator;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A hidden Locations section is reported as complete without running its validator or reading a stored status, and
 * every other section is validated as before.
 */
public class ValidateProjectSectionActionLocationsHiddenTest {

  /** Records which validators ran; every collaborator of the real validator stays null. */
  private static class RecordingValidator extends ProjectSectionValidator<ValidateProjectSectionAction> {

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
    public void validateProjectParnters(BaseAction action, Long projectID, GlobalUnit crp) {
      this.calls.add("validateProjectParnters");
    }
  }

  private RecordingValidator validator;

  private boolean hidden;

  private int statusReads;

  private ValidateProjectSectionAction action;

  @Before
  public void setUp() {
    this.validator = new RecordingValidator();
    this.hidden = false;
    this.statusReads = 0;
    Project project = new Project();
    project.setProjectInfo(new ProjectInfo());
    ProjectManager projectManager = (ProjectManager) Proxy.newProxyInstance(ProjectManager.class.getClassLoader(),
      new Class<?>[] {ProjectManager.class}, (proxy, method, args) -> project);
    SectionStatusManager statusManager = (SectionStatusManager) Proxy.newProxyInstance(
      SectionStatusManager.class.getClassLoader(), new Class<?>[] {SectionStatusManager.class},
      (proxy, method, args) -> {
        this.statusReads++;
        return null;
      });
    Phase phase = new Phase();
    phase.setId(Long.valueOf(1L));
    phase.setYear(2026);
    phase.setUpkeep(Boolean.FALSE);
    phase.setDescription(APConstants.PLANNING);
    this.action = new ValidateProjectSectionAction(null, null, projectManager, statusManager, this.validator, null,
      null, null, null) {

      private static final long serialVersionUID = 1L;

      @Override
      public Phase getActualPhase() {
        return phase;
      }

      @Override
      public boolean isProjectLocationsSectionHidden() {
        return ValidateProjectSectionActionLocationsHiddenTest.this.hidden;
      }

      @Override
      public void loadProvider(Map<String, Object> session) {
      }
    };
    this.action.setExistProject(true);
    this.action.setValidSection(true);
    this.action.setProjectID(Long.valueOf(1L));
  }

  private Map<String, Object> run(String sectionName) throws Exception {
    this.action.setSectionName(sectionName);
    assertEquals("success", this.action.execute());
    return this.action.getSection();
  }

  @Test
  public void aHiddenLocationsSectionIsCompleteWithoutValidatingOrReadingTheStatus() throws Exception {
    this.hidden = true;
    Map<String, Object> section = this.run("locations");
    assertEquals("locations", section.get("sectionName"));
    assertEquals("", section.get("missingFields"));
    assertTrue(this.validator.calls.isEmpty());
    assertEquals(0, this.statusReads);
  }

  @Test
  public void aHiddenLocationsSectionIsMatchedRegardlessOfTheSectionNameCase() throws Exception {
    this.hidden = true;
    Map<String, Object> section = this.run("Locations");
    assertEquals("Locations", section.get("sectionName"));
    assertEquals("", section.get("missingFields"));
    assertTrue(this.validator.calls.isEmpty());
    assertEquals(0, this.statusReads);
  }

  @Test
  public void aShownLocationsSectionIsStillValidated() throws Exception {
    this.run("locations");
    assertEquals(1, this.validator.calls.size());
    assertEquals("validateProjectLocations", this.validator.calls.get(0));
  }

  @Test
  public void aHiddenLocationsFlagDoesNotAffectAnotherSection() throws Exception {
    this.hidden = true;
    this.run("partners");
    assertEquals(1, this.validator.calls.size());
    assertEquals("validateProjectParnters", this.validator.calls.get(0));
  }
}
