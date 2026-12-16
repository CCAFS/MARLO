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

import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.CustomParameterManager;
import org.cgiar.ccafs.marlo.data.manager.SectionStatusManager;
import org.cgiar.ccafs.marlo.data.model.CustomParameter;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.SectionStatus;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The project_locations_section_hidden specificity is read from the active custom parameter of the Global Unit, never
 * from the session, and a hidden Locations section counts as complete without consulting any stored status.
 */
public class BaseActionProjectLocationsSectionHiddenTest {

  private static final long PROJECT_ID = 102076L;

  private static final String KEY = "project_locations_section_hidden";

  private BaseAction action;

  private Map<String, Object> session;

  /** Answer of the custom parameter manager fake; null means the unit has no row. */
  private String rowValue;

  private int sectionStatusCalls;

  private SectionStatus storedStatus;

  private static void inject(Object target, String fieldName, Object value) throws ReflectiveOperationException {
    Field field = BaseAction.class.getDeclaredField(fieldName);
    field.setAccessible(true);
    field.set(target, value);
  }

  private void putUnit() {
    GlobalUnit unit = new GlobalUnit();
    unit.setId(Long.valueOf(45L));
    this.session.put(APConstants.SESSION_CRP, unit);
  }

  @Before
  public void setUp() throws ReflectiveOperationException {
    this.action = new BaseAction() {

      private static final long serialVersionUID = 1L;

      @Override
      public String getCurrentCycle() {
        return APConstants.PLANNING;
      }

      @Override
      public int getCurrentCycleYear() {
        return 2026;
      }

      @Override
      public boolean isUpKeepActive() {
        return false;
      }
    };
    this.session = new HashMap<>();
    this.action.setSession(this.session);
    this.rowValue = null;
    this.sectionStatusCalls = 0;

    CustomParameterManager customParameterManager = (CustomParameterManager) Proxy.newProxyInstance(
      CustomParameterManager.class.getClassLoader(), new Class<?>[] {CustomParameterManager.class},
      (proxy, method, args) -> {
        if ("getCustomParameterByParameterKeyAndGlobalUnitId".equals(method.getName())) {
          if (this.rowValue == null || !KEY.equals(args[0])) {
            return null;
          }
          CustomParameter row = new CustomParameter();
          row.setValue(this.rowValue);
          return row;
        }
        throw new UnsupportedOperationException(method.getName());
      });
    SectionStatusManager sectionStatusManager = (SectionStatusManager) Proxy.newProxyInstance(
      SectionStatusManager.class.getClassLoader(), new Class<?>[] {SectionStatusManager.class},
      (proxy, method, args) -> {
        if ("getSectionStatusByProject".equals(method.getName())) {
          this.sectionStatusCalls++;
          return this.storedStatus;
        }
        throw new UnsupportedOperationException(method.getName());
      });
    inject(this.action, "customParameterManager", customParameterManager);
    inject(this.action, "sectionStatusManager", sectionStatusManager);
    this.storedStatus = new SectionStatus();
    this.storedStatus.setMissingFields("x");
  }

  @Test
  public void withoutAUnitIdTheSectionIsShown() {
    this.rowValue = "true";
    assertFalse(this.action.isProjectLocationsSectionHidden());
  }

  @Test
  public void withoutARowTheSectionIsShown() {
    this.putUnit();
    this.rowValue = null;
    assertFalse(this.action.isProjectLocationsSectionHidden());
  }

  @Test
  public void aTrueRowHidesTheSection() {
    this.putUnit();
    this.rowValue = "true";
    assertTrue(this.action.isProjectLocationsSectionHidden());
  }

  @Test
  public void aFalseRowShowsTheSection() {
    this.putUnit();
    this.rowValue = "false";
    assertFalse(this.action.isProjectLocationsSectionHidden());
  }

  @Test
  public void aValueThatIsNotTrueShowsTheSection() {
    this.putUnit();
    this.rowValue = "yes";
    assertFalse(this.action.isProjectLocationsSectionHidden());
  }

  @Test
  public void theSessionIsNeverTheSourceOfTheAnswer() {
    this.putUnit();
    this.session.put(KEY, "true");
    this.rowValue = null;
    assertFalse(this.action.isProjectLocationsSectionHidden());
  }

  @Test
  public void aHiddenSectionIsCompleteWithoutConsultingTheStoredStatus() {
    this.putUnit();
    this.rowValue = "true";
    assertTrue(this.action.getProjectSectionStatus("locations", PROJECT_ID));
    assertEquals(0, this.sectionStatusCalls);
  }

  @Test
  public void aShownSectionStillFollowsTheStoredStatus() {
    this.putUnit();
    this.rowValue = "false";
    assertFalse(this.action.getProjectSectionStatus("locations", PROJECT_ID));
    assertEquals(1, this.sectionStatusCalls);
  }

  /**
   * Both modules declare org.cgiar.ccafs.marlo.config.APConstants, so only one of them is on the classpath: the other
   * is read from its source file.
   */
  @Test
  public void bothConstantsEqualTheParameterKey() throws IOException {
    assertEquals(KEY, APConstants.PROJECT_LOCATIONS_SECTION_HIDDEN);
    String declaration = "String PROJECT_LOCATIONS_SECTION_HIDDEN = \"" + KEY + "\";";
    for (String module : new String[] {"marlo-data", "marlo-web"}) {
      Path source = Paths.get("..", module, "src/main/java/org/cgiar/ccafs/marlo/config/APConstants.java");
      String content = new String(Files.readAllBytes(source), StandardCharsets.UTF_8);
      assertTrue(module + " declares the constant with the key as its value", content.contains(declaration));
    }
  }
}
