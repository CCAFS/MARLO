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

package org.cgiar.ccafs.marlo.security;

import org.cgiar.ccafs.marlo.config.APConstants;
import org.cgiar.ccafs.marlo.data.model.User;

import org.apache.shiro.session.Session;
import org.apache.shiro.session.SessionListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class MarloSessionListener implements SessionListener {

  private static final Logger LOG = LoggerFactory.getLogger(MarloSessionListener.class);

  @Override
  public void onStart(Session session) {
    try {
      LOG.debug("Session created: id={}", session.getId());
    } catch (Exception e) {
      LOG.error("Error in session onStart listener", e);
    }
  }

  @Override
  public void onStop(Session session) {
    try {
      String userId = "unknown";
      String userEmail = "unknown";
      try {
        Object userObj = session.getAttribute(APConstants.SESSION_USER);
        if (userObj instanceof User) {
          User user = (User) userObj;
          userId = String.valueOf(user.getId());
          userEmail = user.getEmail();
        }
      } catch (Exception ignored) {
      }
      MDC.put("user_id", userId);
      MDC.put("user_email", userEmail);
      try {
        LOG.info("Session stopped: id={}, user_id={}, user_email={}", session.getId(), userId, userEmail);
      } finally {
        MDC.remove("user_id");
        MDC.remove("user_email");
      }
    } catch (Exception e) {
      LOG.error("Error in session onStop listener", e);
    }
  }

  @Override
  public void onExpiration(Session session) {
    try {
      String userId = "unknown";
      String userEmail = "unknown";
      long timeoutMs = session.getTimeout();
      try {
        Object userObj = session.getAttribute(APConstants.SESSION_USER);
        if (userObj instanceof User) {
          User user = (User) userObj;
          userId = String.valueOf(user.getId());
          userEmail = user.getEmail();
        }
      } catch (Exception ignored) {
      }
      MDC.put("user_id", userId);
      MDC.put("user_email", userEmail);
      try {
        LOG.warn("Session expired: id={}, user_id={}, user_email={}, timeout_ms={}",
          session.getId(), userId, userEmail, timeoutMs);
      } finally {
        MDC.remove("user_id");
        MDC.remove("user_email");
      }
    } catch (Exception e) {
      LOG.error("Error in session onExpiration listener", e);
    }
  }
}
