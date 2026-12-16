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

package org.cgiar.ccafs.marlo.action;

import org.cgiar.ccafs.marlo.action.json.project.ProjectLeaderEditAction;
import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.CustomParameterManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectInfoManager;
import org.cgiar.ccafs.marlo.data.manager.ProjectManager;
import org.cgiar.ccafs.marlo.data.model.CustomParameter;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.Phase;
import org.cgiar.ccafs.marlo.data.model.Project;
import org.cgiar.ccafs.marlo.data.model.ProjectInfo;
import org.cgiar.ccafs.marlo.validation.projects.ProjectSectionValidator;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Clauses of CHG-LOCSPEC-001 the author tests leave unproved: the resolver asks for the row of the unit in the session
 * (NF-003, AC-9), "Open for Project Leaders" goes through the Locations guard from its entry point (FN-004, AC-4), and
 * the migration adds only parameters rows (DA-002).
 */
public class ProjectLocationsSpecificityGapTest {

  private static final long UNIT_A = 45L;

  private static final long UNIT_B = 46L;

  /** Records which validators ran; every collaborator of the real validator stays null. */
  private static class RecordingValidator extends ProjectSectionValidator<ProjectLeaderEditAction> {

    private final List<String> calls = new ArrayList<>();

    RecordingValidator() {
      super(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public void validateProjectActivities(BaseAction action, Long projectID) {
      this.calls.add("activities");
    }

    @Override
    public void validateProjectDeliverables(BaseAction action, Long projectID) {
      this.calls.add("deliverables");
    }

    @Override
    public void validateProjectDescription(BaseAction action, Long projectID) {
      this.calls.add("description");
    }

    @Override
    public void validateProjectLocations(BaseAction action, Long projectID) {
      this.calls.add("locations");
    }

    @Override
    public void validateProjectOutcomes(BaseAction action, Long projectID) {
      this.calls.add("outcomes");
    }

    @Override
    public void validateProjectParnters(BaseAction action, Long projectID, GlobalUnit crp) {
      this.calls.add("partners");
    }
  }

  private static void inject(Object target, String fieldName, Object value) throws ReflectiveOperationException {
    Field field = BaseAction.class.getDeclaredField(fieldName);
    field.setAccessible(true);
    field.set(target, value);
  }

  /** A custom parameter manager holding a {@code true} row for unit A only; it records the unit id of every read. */
  private static CustomParameterManager rowsForUnitAOnly(List<Object> askedUnits) {
    return (CustomParameterManager) Proxy.newProxyInstance(CustomParameterManager.class.getClassLoader(),
      new Class<?>[] {CustomParameterManager.class}, (proxy, method, args) -> {
        if ("getCustomParameterByParameterKeyAndGlobalUnitId".equals(method.getName())) {
          askedUnits.add(args[1]);
          if (APConstants.PROJECT_LOCATIONS_SECTION_HIDDEN.equals(args[0])
            && Long.valueOf(UNIT_A).equals(args[1])) {
            CustomParameter row = new CustomParameter();
            row.setValue("true");
            return row;
          }
          return null;
        }
        throw new UnsupportedOperationException(method.getName());
      });
  }

  private static void putUnit(Map<String, Object> session, long unitId) {
    GlobalUnit unit = new GlobalUnit();
    unit.setId(Long.valueOf(unitId));
    session.put(APConstants.SESSION_CRP, unit);
  }

  /** A fresh action per request, as Struts builds them, sharing the user's session. */
  private static BaseAction requestIn(Map<String, Object> session, CustomParameterManager manager)
    throws ReflectiveOperationException {
    BaseAction action = new BaseAction();
    action.setSession(session);
    inject(action, "customParameterManager", manager);
    return action;
  }

  private static List<String> openForProjectLeaders(boolean hidden) throws Exception {
    RecordingValidator validator = new RecordingValidator();
    Phase phase = new Phase();
    phase.setId(Long.valueOf(1L));
    ProjectInfo info = new ProjectInfo();
    Project project = new Project() {

      private static final long serialVersionUID = 1L;

      @Override
      public ProjectInfo getProjecInfoPhase(Phase requested) {
        return info;
      }
    };
    ProjectManager projectManager = (ProjectManager) Proxy.newProxyInstance(ProjectManager.class.getClassLoader(),
      new Class<?>[] {ProjectManager.class}, (proxy, method, args) -> {
        if ("getProjectById".equals(method.getName())) {
          return project;
        }
        throw new UnsupportedOperationException(method.getName());
      });
    ProjectInfoManager infoManager = (ProjectInfoManager) Proxy.newProxyInstance(
      ProjectInfoManager.class.getClassLoader(), new Class<?>[] {ProjectInfoManager.class}, (proxy, method, args) -> {
        if ("saveProjectInfo".equals(method.getName())) {
          return args[0];
        }
        throw new UnsupportedOperationException(method.getName());
      });
    ProjectLeaderEditAction action =
      new ProjectLeaderEditAction(null, projectManager, infoManager, null, validator, null) {

        private static final long serialVersionUID = 1L;

        @Override
        public Phase getActualPhase() {
          return phase;
        }

        @Override
        public boolean isProjectLocationsSectionHidden() {
          return hidden;
        }

        @Override
        public void loadProvider(Map<String, Object> session) {
        }
      };
    action.setSession(new HashMap<>());
    action.setProjectId(102077L);
    action.setProjectStatus(true);
    assertEquals("success", action.execute());
    assertEquals(Boolean.TRUE, action.getStatus().get("ok"));
    return validator.calls;
  }

  /** NF-003 / AC-9: the row read is the one of the unit in the session, passed by its id. */
  @Test
  public void theResolverReadsTheRowOfTheUnitInTheSession() throws ReflectiveOperationException {
    List<Object> askedUnits = new ArrayList<>();
    Map<String, Object> session = new HashMap<>();
    putUnit(session, UNIT_B);
    assertFalse(requestIn(session, rowsForUnitAOnly(askedUnits)).isProjectLocationsSectionHidden());
    assertEquals(Arrays.asList(Long.valueOf(UNIT_B)), askedUnits);
  }

  /** NF-003 / AC-9: after a unit switch in the same session, the flag of the previous unit does not carry over. */
  @Test
  public void switchingFromAHidingUnitToAnotherShowsTheSectionThere() throws ReflectiveOperationException {
    List<Object> askedUnits = new ArrayList<>();
    CustomParameterManager manager = rowsForUnitAOnly(askedUnits);
    Map<String, Object> session = new HashMap<>();
    putUnit(session, UNIT_A);
    session.put(APConstants.PROJECT_LOCATIONS_SECTION_HIDDEN, "true");
    assertTrue("unit A hides the section", requestIn(session, manager).isProjectLocationsSectionHidden());

    putUnit(session, UNIT_B);
    assertFalse("unit B shows it, although the session still holds unit A's value",
      requestIn(session, manager).isProjectLocationsSectionHidden());
    assertEquals(Arrays.asList(Long.valueOf(UNIT_A), Long.valueOf(UNIT_B)), askedUnits);
  }

  /** FN-004 / AC-4 through execute(): the hidden Locations section is skipped, every other section validated. */
  @Test
  public void openingForProjectLeadersSkipsOnlyAHiddenLocationsSection() throws Exception {
    List<String> hiddenCalls = openForProjectLeaders(true);
    assertFalse("Locations must not be validated: " + hiddenCalls, hiddenCalls.contains("locations"));
    assertTrue("the other sections are validated: " + hiddenCalls,
      hiddenCalls.containsAll(Arrays.asList("description", "partners", "activities", "deliverables", "outcomes")));
  }

  /** NF-001 / AC-4 through execute(): with the flag off, Locations is validated as before. */
  @Test
  public void openingForProjectLeadersStillValidatesAShownLocationsSection() throws Exception {
    List<String> shownCalls = openForProjectLeaders(false);
    assertEquals("Locations is validated once: " + shownCalls, 1,
      shownCalls.stream().filter("locations"::equals).count());
  }

  /** DA-002: the migration inserts only parameters rows, for types 1, 3 and 4, guarded and defaulting to false. */
  @Test
  public void theMigrationAddsOnlyGuardedParameterRows() throws IOException {
    Path folder = Paths.get("src/main/resources/database/migrations");
    List<Path> matches = new ArrayList<>();
    try (DirectoryStream<Path> stream =
      Files.newDirectoryStream(folder, "V*__CreateProjectLocationsSectionHiddenSpecificity.sql")) {
      stream.forEach(matches::add);
    }
    assertEquals("exactly one migration ships the specificity", 1, matches.size());
    String sql = Files.readAllLines(matches.get(0), StandardCharsets.UTF_8).stream()
      .filter(line -> !line.trim().startsWith("--")).collect(Collectors.joining("\n")).toLowerCase(Locale.ROOT);

    assertFalse("no custom_parameters row is created", sql.contains("custom_parameters"));
    assertFalse("DML insert only", sql.matches("(?s).*\\b(update|delete|drop|alter|truncate)\\b.*"));
    assertEquals("a single insert statement", 1, sql.split("insert into", -1).length - 1);
    assertTrue("the insert targets parameters", sql.contains("insert into parameters ("));
    assertTrue("the key equals the constant",
      sql.contains("'" + APConstants.PROJECT_LOCATIONS_SECTION_HIDDEN + "'"));
    assertTrue("types 1, 3 and 4 only",
      sql.contains("select '1' as type_id union all select '3' union all select '4') as t"));
    assertTrue("the default is false", sql.contains("'1', 'false', '2'"));
    assertTrue("the insert is guarded per type",
      sql.contains("where not exists (select 1 from parameters where `key` = '"
        + APConstants.PROJECT_LOCATIONS_SECTION_HIDDEN + "' and global_unit_type_id = t.type_id)"));
  }
}
