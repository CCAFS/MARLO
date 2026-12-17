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
import org.cgiar.ccafs.marlo.data.manager.CustomParameterManager;
import org.cgiar.ccafs.marlo.data.manager.GlobalUnitManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterManager;
import org.cgiar.ccafs.marlo.data.manager.ParameterSectionManager;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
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

import javax.servlet.http.HttpServletRequest;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECSECT-001-T07 (SEC-001, owner decision 2026-12-15): {@code save()} as a whole is POST-only. A non-POST call
 * hands nothing to any manager, whatever it carries (values, reassignments); a POST still applies. Every manager is a
 * recording stand-in, and the globalUnit and custom-parameter managers fail the test if they are reached at all.
 */
public class CrpParametersActionPostOnlyTest {

  /** Every call that reached the parameter manager, in order. */
  private final List<String> parameterManagerCalls = new ArrayList<String>();

  private final List<Parameter> catalogOfParameters = new ArrayList<Parameter>();

  private String httpMethod;

  private boolean superAdmin;

  private CrpParametersAction action;

  private static Object stub(Class<?> type, InvocationHandler handler) {
    return Proxy.newProxyInstance(CrpParametersActionPostOnlyTest.class.getClassLoader(), new Class<?>[] {type},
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
          parameterManagerCalls.add("findAll");
          return catalogOfParameters;
        }
        if ("reassignSection".equals(method.getName())) {
          parameterManagerCalls.add("reassignSection " + args[0] + "=" + args[1]);
          return null;
        }
        parameterManagerCalls.add(method.getName());
        throw new AssertionError("this test must not reach ParameterManager." + method.getName());
      }
    });
    final HttpServletRequest fakeRequest =
      (HttpServletRequest) stub(HttpServletRequest.class, new InvocationHandler() {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
          if ("getMethod".equals(method.getName())) {
            return httpMethod;
          }
          throw new AssertionError("this test must not reach HttpServletRequest." + method.getName());
        }
      });
    action = new CrpParametersAction(new APConfig() {
    }, (GlobalUnitManager) unusable(GlobalUnitManager.class),
      (CustomParameterManager) unusable(CustomParameterManager.class), parameters,
      (ParameterSectionManager) unusable(ParameterSectionManager.class)) {

      private static final long serialVersionUID = 1L;

      @Override
      public boolean canAccessSuperAdmin() {
        return superAdmin;
      }

      @Override
      public User getCurrentUser() {
        return new User();
      }

      @Override
      public HttpServletRequest getRequest() {
        return fakeRequest;
      }

      @Override
      public String getText(String aTextName) {
        return aTextName;
      }
    };
    superAdmin = true;
    catalogOfParameters.add(new Parameter());
    catalogOfParameters.get(0).setKey("crp_lp6_active");
    catalogOfParameters.get(0).setCategory(ParameterCategoryEnum.Specificities.getId());
    action.indexSections(Arrays.asList(section(1L, "projects", "Projects", true)));
    Map<String, String> posted = new LinkedHashMap<String, String>();
    posted.put("crp_lp6_active", "1");
    action.setSectionAssignments(posted);
    action.setCrps(new ArrayList<GlobalUnit>());
  }

  private static ParameterSection section(Long id, String code, String name, boolean active) {
    ParameterSection section = new ParameterSection();
    section.setId(id);
    section.setCode(code);
    section.setName(name);
    section.setActive(active);
    return section;
  }

  @Test
  public void aNonPostSaveHandsNothingToAnyManager() {
    for (String method : new String[] {"GET", "HEAD", "PUT", "DELETE", "", null}) {
      httpMethod = method;
      assertEquals("method " + method, BaseAction.NOT_AUTHORIZED, action.save());
      assertTrue("method " + method + ": " + parameterManagerCalls, parameterManagerCalls.isEmpty());
    }
  }

  @Test
  public void aPostFromANonSuperAdminHandsNothingToAnyManager() {
    superAdmin = false;
    httpMethod = "POST";
    assertEquals(BaseAction.NOT_AUTHORIZED, action.save());
    assertTrue(parameterManagerCalls.toString(), parameterManagerCalls.isEmpty());
  }

  @Test
  public void aPostFromASuperAdminStillAppliesTheReassignment() {
    httpMethod = "POST";
    assertEquals(BaseAction.SUCCESS, action.save());
    assertEquals(Arrays.asList("findAll", "reassignSection crp_lp6_active=1"), parameterManagerCalls);
  }

  @Test
  public void thePostCheckIsCaseInsensitive() {
    httpMethod = "post";
    assertEquals(BaseAction.SUCCESS, action.save());
    assertEquals(2, parameterManagerCalls.size());
  }
}
