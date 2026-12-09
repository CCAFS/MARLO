/**
 * ***************************************************************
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
 * ***************************************************************
 */
package org.cgiar.ccafs.marlo.result;

import org.cgiar.ccafs.marlo.action.BaseAction;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.opensymphony.xwork2.ActionInvocation;
import org.apache.struts2.ServletActionContext;
import org.apache.struts2.result.ServletActionRedirectResult;

/**
 * Redirect result that answers AJAX save requests (header X-Requested-With: XMLHttpRequest) with a JSON payload
 * instead of a 302 redirect. Any other request keeps the standard redirect behavior.
 * Message values are returned verbatim; the client is responsible for escaping them before rendering as HTML.
 */
public class AjaxAwareRedirectResult extends ServletActionRedirectResult {

  private static final long serialVersionUID = 1L;
  private static final String AJAX_HEADER = "X-Requested-With";
  private static final String AJAX_VALUE = "XMLHttpRequest";
  private static final String CONCURRENCY_SESSION_KEY = "concurrenceMessage";
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override
  public void execute(ActionInvocation invocation) throws Exception {
    HttpServletRequest request = ServletActionContext.getRequest();
    Object action = invocation.getAction();
    if (request == null || !AJAX_VALUE.equals(request.getHeader(AJAX_HEADER)) || !(action instanceof BaseAction)) {
      super.execute(invocation);
      return;
    }
    BaseAction baseAction = (BaseAction) action;
    this.writeJson(invocation, baseAction);
    // The JSON already delivered the messages and no redirect follows. RedirectMessageInterceptor sees a
    // ServletActionRedirectResult and would otherwise keep them in the session for the next page the user opens
    baseAction.clearErrorsAndMessages();
  }

  private Map<String, Object> buildPayload(ActionInvocation invocation, BaseAction action) {
    Map<String, Object> payload = new HashMap<String, Object>();
    HashMap<String, String> invalidFields = action.getInvalidFields();
    boolean valid = (invalidFields == null || invalidFields.isEmpty()) && !action.hasActionErrors();
    Map<String, Object> session = invocation.getInvocationContext().getSession();
    payload.put("success", valid);
    payload.put("messages", new ArrayList<String>(action.getActionMessages()));
    payload.put("errors", invalidFields != null ? invalidFields : new HashMap<String, String>());
    payload.put("fieldErrors", action.getFieldErrors());
    payload.put("updatedFields", action.getAjaxUpdatedFields());
    payload.put("concurrency", session != null && session.get(CONCURRENCY_SESSION_KEY) != null);
    return payload;
  }

  private void writeJson(ActionInvocation invocation, BaseAction action) throws IOException {
    HttpServletResponse response = ServletActionContext.getResponse();
    response.setStatus(HttpServletResponse.SC_OK);
    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");
    response.getWriter().write(MAPPER.writeValueAsString(this.buildPayload(invocation, action)));
    response.getWriter().flush();
  }
}
