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

package org.cgiar.ccafs.marlo.interceptor.admin;

import org.cgiar.ccafs.marlo.action.BaseAction;
import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.manager.RoleManager;
import org.cgiar.ccafs.marlo.data.model.User;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.opensymphony.xwork2.Action;
import com.opensymphony.xwork2.ActionContext;
import com.opensymphony.xwork2.ActionInvocation;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-PARTUNIT-001-T05 (SEC-001): the coarse gate of the partner request JSON routes. The session user is only in the
 * invocation context's session, never on the action: the interceptor must hand it over before asking who the user is.
 * The role manager is a recording double, so a test asserts which user id the interceptor asked about.
 */
public class PartnerRequestReviewerInterceptorTest {

  private static final long USER_ID = 7341L;

  /** The action as Struts hands it over before {@code defaultStack}: no session; the superadmin flag by scenario. */
  private static final class BareAction extends BaseAction {

    private static final long serialVersionUID = 1L;
    private final boolean superAdmin;

    BareAction(boolean superAdmin) {
      this.superAdmin = superAdmin;
    }

    @Override
    public boolean canAccessSuperAdmin() {
      return this.superAdmin;
    }
  }

  private final List<Long> askedAbout = new ArrayList<>();
  private Set<Long> administered = new HashSet<>();
  private RuntimeException queryFailure;
  private boolean invoked;

  private PartnerRequestReviewerInterceptor interceptor;

  private String run(boolean superAdmin, boolean userInSession) throws Exception {
    BareAction action = new BareAction(superAdmin);
    Map<String, Object> session = new HashMap<>();
    if (userInSession) {
      User user = new User();
      user.setId(USER_ID);
      session.put(APConstants.SESSION_USER, user);
    }
    ActionContext.of(new HashMap<String, Object>()).withSession(session).bind();
    return this.interceptor.intercept(this.invocation(action));
  }

  private ActionInvocation invocation(BaseAction action) {
    return (ActionInvocation) Proxy.newProxyInstance(this.getClass().getClassLoader(),
      new Class<?>[] {ActionInvocation.class}, (proxy, method, args) -> {
        if ("getInvocationContext".equals(method.getName())) {
          return ActionContext.getContext();
        }
        if ("getAction".equals(method.getName())) {
          return action;
        }
        if ("invoke".equals(method.getName())) {
          this.invoked = true;
          return Action.SUCCESS;
        }
        return null;
      });
  }

  private void assertRefused(String result) {
    assertEquals(BaseAction.NOT_AUTHORIZED, result);
    assertEquals("403", result);
    assertFalse("the action must not run", this.invoked);
  }

  @Before
  public void setUp() {
    RoleManager roles = (RoleManager) Proxy.newProxyInstance(this.getClass().getClassLoader(),
      new Class<?>[] {RoleManager.class}, (proxy, method, args) -> {
        if ("findAdministeredUnitIds".equals(method.getName())) {
          this.askedAbout.add((Long) args[0]);
          if (this.queryFailure != null) {
            throw this.queryFailure;
          }
          return this.administered;
        }
        return null;
      });
    this.interceptor = new PartnerRequestReviewerInterceptor(roles);
  }

  @Test
  public void testSuperAdminReachesTheActionWithoutAskingWhoAdministersWhat() throws Exception {
    assertEquals(Action.SUCCESS, this.run(true, true));
    assertTrue(this.invoked);
    assertTrue("a superadmin needs no query", this.askedAbout.isEmpty());
  }

  @Test
  public void testAdministratorOfOneUnitReachesTheActionAndTheSessionUserIdIsWhatWasAsked() throws Exception {
    this.administered = new HashSet<>(Collections.singleton(45L));
    assertEquals(Action.SUCCESS, this.run(false, true));
    assertTrue(this.invoked);
    assertEquals(Collections.singletonList(USER_ID), this.askedAbout);
  }

  @Test
  public void testAdministratorOfNoUnitIsRefusedAndTheActionNeverRuns() throws Exception {
    this.administered = new HashSet<>();
    this.assertRefused(this.run(false, true));
    assertEquals(Collections.singletonList(USER_ID), this.askedAbout);
  }

  @Test
  public void testNullAnswerIsRefused() throws Exception {
    this.administered = null;
    this.assertRefused(this.run(false, true));
  }

  @Test
  public void testFailedQueryIsRefused() throws Exception {
    this.queryFailure = new IllegalStateException("database down");
    this.assertRefused(this.run(false, true));
    assertEquals("the query was attempted", 1, this.askedAbout.size());
  }

  @Test
  public void testRequestWithoutSessionUserIsRefusedWithoutQuery() throws Exception {
    this.administered = new HashSet<>(Collections.singleton(45L));
    this.assertRefused(this.run(false, false));
    assertTrue("nobody to ask about", this.askedAbout.isEmpty());
  }

}
