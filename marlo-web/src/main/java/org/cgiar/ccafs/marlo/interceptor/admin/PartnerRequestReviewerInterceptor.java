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
import org.cgiar.ccafs.marlo.data.manager.RoleManager;
import org.cgiar.ccafs.marlo.data.model.User;

import java.util.Map;
import java.util.Set;

import javax.inject.Inject;

import com.opensymphony.xwork2.ActionInvocation;
import com.opensymphony.xwork2.interceptor.AbstractInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Coarse gate of the partner request JSON routes (CHG-PARTUNIT-001 SEC-001): a superadmin, or a user who administers at
 * least one Global Unit, reaches the action; everybody else is answered 403 before the action runs. The per-request
 * unit check stays in the action and the manager. It runs before {@code defaultStack}, so it hands the session to the
 * action first: {@code getCurrentUser()} reads the action's own session. A failure of the query refuses the request.
 */
public class PartnerRequestReviewerInterceptor extends AbstractInterceptor {

  private static final long serialVersionUID = 6840153276439114062L;

  private static final Logger LOG = LoggerFactory.getLogger(PartnerRequestReviewerInterceptor.class);

  private final RoleManager roleManager;

  @Inject
  public PartnerRequestReviewerInterceptor(RoleManager roleManager) {
    this.roleManager = roleManager;
  }

  @Override
  public String intercept(ActionInvocation invocation) throws Exception {
    BaseAction baseAction = (BaseAction) invocation.getAction();
    Map<String, Object> session = invocation.getInvocationContext().getSession();
    baseAction.setSession(session);
    if (baseAction.canAccessSuperAdmin()) {
      return invocation.invoke();
    }
    User user = baseAction.getCurrentUser();
    Long userId = user == null ? null : user.getId();
    if (userId == null) {
      return BaseAction.NOT_AUTHORIZED;
    }
    Set<Long> administered;
    try {
      administered = this.roleManager.findAdministeredUnitIds(userId);
    } catch (Exception e) {
      LOG.error("Could not read the Global Units administered by user {}", userId, e);
      return BaseAction.NOT_AUTHORIZED;
    }
    if (administered == null || administered.isEmpty()) {
      return BaseAction.NOT_AUTHORIZED;
    }
    return invocation.invoke();
  }

}
