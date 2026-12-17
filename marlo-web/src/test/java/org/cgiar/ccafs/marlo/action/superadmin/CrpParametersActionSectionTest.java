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

import org.cgiar.ccafs.marlo.data.manager.CustomParameterManager;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterSectionManager;
import org.cgiar.ccafs.marlo.data.model.Parameter;
import org.cgiar.ccafs.marlo.data.model.ParameterCategoryEnum;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.User;
import org.cgiar.ccafs.marlo.utils.APConfig;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECSECT-001-T07 (FN-002, FN-003, FN-008...FN-010, SEC-001; design 7.1): the groups the Parameters screen is
 * built from, and the checks that run before a posted reassignment reaches the manager. The manager is a recording
 * stand-in: the assertion is on what the action hands to it, and on what it never hands to it.
 */
public class CrpParametersActionSectionTest {

  /** What the stand-in manager was asked to do, in order: {@code key=sectionId}. */
  private final List<String> reassigned = new ArrayList<String>();

  private final List<Parameter> catalogOfParameters = new ArrayList<Parameter>();

  private CrpParametersAction action;

  private final User user = new User();

  private static ParameterSection section(Long id, String code, String name, boolean active) {
    ParameterSection section = new ParameterSection();
    section.setId(id);
    section.setCode(code);
    section.setName(name);
    section.setActive(active);
    return section;
  }

  private static Parameter parameter(String key, Integer category, ParameterSection section) {
    Parameter parameter = new Parameter();
    parameter.setKey(key);
    parameter.setCategory(category);
    parameter.setSection(section);
    return parameter;
  }

  private static Object stub(Class<?> type, InvocationHandler handler) {
    return Proxy.newProxyInstance(CrpParametersActionSectionTest.class.getClassLoader(), new Class<?>[] {type},
      handler);
  }

  private static Object unusable(Class<?> type) {
    return stub(type, new InvocationHandler() {

      @Override
      public Object invoke(Object proxy, Method method, Object[] args) {
        throw new AssertionError("this test must not reach " + type.getSimpleName() + "." + method.getName());
      }
    });
  }

  @Before
  public void buildAction() {
    ParameterManager parameters = (ParameterManager) stub(ParameterManager.class, new InvocationHandler() {

      @Override
      public Object invoke(Object proxy, Method method, Object[] args) {
        if ("findAll".equals(method.getName())) {
          return catalogOfParameters;
        }
        if ("reassignSection".equals(method.getName())) {
          reassigned.add(args[0] + "=" + args[1]);
          return null;
        }
        throw new AssertionError("this test must not reach ParameterManager." + method.getName());
      }
    });
    ParameterSectionManager sections = (ParameterSectionManager) unusable(ParameterSectionManager.class);
    action = new CrpParametersAction(new APConfig() {
    }, (GlobalUnitManager) unusable(GlobalUnitManager.class),
      (CustomParameterManager) unusable(CustomParameterManager.class), parameters, sections);

    catalogOfParameters.add(parameter("crp_lp6_active", ParameterCategoryEnum.Specificities.getId(), null));
    catalogOfParameters.add(parameter("crp_has_contact_point", ParameterCategoryEnum.Specificities.getId(), null));
    catalogOfParameters.add(parameter("crp_a_setting", ParameterCategoryEnum.Settings.getId(), null));

    action.indexSections(Arrays.asList(section(1L, "projects", "Projects", true),
      section(2L, "home", "Home", true), section(3L, "old", "Old", false)));
  }

  private static Map<String, String> posted(String... keysAndValues) {
    Map<String, String> map = new LinkedHashMap<String, String>();
    for (int i = 0; i < keysAndValues.length; i += 2) {
      map.put(keysAndValues[i], keysAndValues[i + 1]);
    }
    return map;
  }

  private int apply(String... keysAndValues) {
    action.setSectionAssignments(posted(keysAndValues));
    return action.applySectionAssignments(user);
  }

  // ---- groups (FN-002, FN-003) ---------------------------------------------------------------------------------

  @Test
  public void theGroupsAreTheActiveSectionsInOrderThenOther() {
    List<CrpParametersAction.SectionGroup> groups = action.getSectionGroups();
    assertEquals(3, groups.size());
    assertEquals("projects", groups.get(0).getCode());
    assertEquals("home", groups.get(1).getCode());
    assertEquals("other", groups.get(2).getCode());
    assertTrue(groups.get(2).isOther());
    assertNull("the Other group has no section id", groups.get(2).getId());
  }

  @Test
  public void aRowShowsUnderItsActiveSectionAndUnderOtherWhenItHasNoneOrAnInactiveOne() {
    ParameterSection projects = section(1L, null, null, true);
    ParameterSection old = section(3L, null, null, true);
    assertEquals("projects", action.getSectionCodeOf(parameter("k", 2, projects)));
    assertEquals("other", action.getSectionCodeOf(parameter("k", 2, null)));
    assertEquals("an inactive section's rows fall to Other (FN-003)", "other",
      action.getSectionCodeOf(parameter("k", 2, old)));
    assertEquals("other", action.getSectionCodeOf(null));
  }

  @Test
  public void theInactiveSectionOfARowIsOfferedAsItsOwnDisabledOption() {
    ParameterSection old = section(3L, null, null, true);
    assertEquals("the catalog's section is returned, not the row's proxy", "Old",
      action.getInactiveSectionOf(parameter("k", 2, old)).getName());
    assertNull(action.getInactiveSectionOf(parameter("k", 2, section(1L, null, null, true))));
    assertNull(action.getInactiveSectionOf(parameter("k", 2, null)));
  }

  // ---- assignment checks (FN-008...FN-010, SEC-001) ------------------------------------------------------------

  @Test
  public void anActiveSectionIsHandedToTheManager() {
    assertEquals(1, apply("crp_lp6_active", "2"));
    assertEquals(Arrays.asList("crp_lp6_active=2"), reassigned);
  }

  @Test
  public void aBlankValueMeansNoSection() {
    assertEquals(2, apply("crp_lp6_active", "", "crp_has_contact_point", "   "));
    assertEquals(Arrays.asList("crp_lp6_active=null", "crp_has_contact_point=null"), reassigned);
  }

  @Test
  public void aNullValueMeansNoSection() {
    assertEquals(1, apply("crp_lp6_active", null));
    assertEquals(Arrays.asList("crp_lp6_active=null"), reassigned);
  }

  @Test
  public void aKeyThatIsNotASpecificityIsSkippedWithNoManagerCall() {
    assertEquals(0, apply("crp_a_setting", "1", "crp_unknown_key", "1"));
    assertTrue(reassigned.toString(), reassigned.isEmpty());
  }

  @Test
  public void anInactiveOrUnknownSectionIdIsSkippedWithNoManagerCall() {
    assertEquals(0, apply("crp_lp6_active", "3", "crp_has_contact_point", "999"));
    assertTrue(reassigned.toString(), reassigned.isEmpty());
  }

  @Test
  public void aNonNumericOrOutOfRangeValueIsSkippedWithNoManagerCall() {
    assertEquals(0, apply("crp_lp6_active", "abc", "crp_has_contact_point", "1.5"));
    assertEquals(0, apply("crp_lp6_active", "99999999999999999999", "crp_has_contact_point", "-1"));
    assertTrue(reassigned.toString(), reassigned.isEmpty());
  }

  @Test
  public void aSkippedEntryDoesNotStopTheOthers() {
    assertEquals(1, apply("crp_a_setting", "1", "crp_lp6_active", "x", "crp_has_contact_point", " 1 "));
    assertEquals(Arrays.asList("crp_has_contact_point=1"), reassigned);
  }

  @Test
  public void withoutAUserNothingIsWritten() {
    action.setSectionAssignments(posted("crp_lp6_active", "1"));
    assertEquals(0, action.applySectionAssignments(null));
    assertTrue(reassigned.toString(), reassigned.isEmpty());
  }

  @Test
  public void anEmptyPostCostsNoQueryAndNoCall() {
    action.setSectionAssignments(null);
    assertEquals(0, action.applySectionAssignments(user));
    assertTrue(action.getSectionAssignments().isEmpty());
    assertTrue(reassigned.isEmpty());
  }
}
