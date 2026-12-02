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


package org.cgiar.ccafs.marlo.data.dao.mysql;

import org.cgiar.ccafs.marlo.data.dao.PartnerRequestDAO;
import org.cgiar.ccafs.marlo.data.model.PartnerRequest;
import org.cgiar.ccafs.marlo.data.model.ReviewerScope;

import java.util.Collections;
import java.util.List;

import javax.inject.Named;
import javax.inject.Inject;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

@Named
public class PartnerRequestMySQLDAO extends AbstractMarloDAO<PartnerRequest, Long> implements PartnerRequestDAO {

  /**
   * The rows the review screens list (CHG-PARTUNIT-001 FN-001): active partner copies (not an office, with a parent)
   * and active office requests (with an institution).
   */
  private static final String PENDING_FOR_REVIEW_WHERE = "FROM partner_requests pr WHERE pr.is_active = 1 "
    + "AND ((pr.is_office = 0 AND pr.partner_request_id IS NOT NULL) "
    + "OR (pr.is_office = 1 AND pr.institution_id IS NOT NULL)) ";

  static final String FIND_PENDING_ANY_SQL = "SELECT pr.* " + PENDING_FOR_REVIEW_WHERE + "ORDER BY pr.id";

  static final String FIND_PENDING_OF_UNITS_SQL =
    "SELECT pr.* " + PENDING_FOR_REVIEW_WHERE + "AND pr.global_unit_id IN (:unitIds) ORDER BY pr.id";

  @Inject
  public PartnerRequestMySQLDAO(SessionFactory sessionFactory) {
    super(sessionFactory);
  }

  @Override
  public void deletePartnerRequest(long partnerRequestId) {
    PartnerRequest partnerRequest = this.find(partnerRequestId);
    partnerRequest.setActive(false);
    this.save(partnerRequest);
  }

  @Override
  public boolean existPartnerRequest(long partnerRequestID) {
    PartnerRequest partnerRequest = this.find(partnerRequestID);
    if (partnerRequest == null) {
      return false;
    }
    return true;

  }

  @Override
  public PartnerRequest find(long id) {
    return super.find(PartnerRequest.class, id);

  }

  @Override
  public List<PartnerRequest> findAll() {
    String query = "from " + PartnerRequest.class.getName() + " where is_active=1";
    List<PartnerRequest> list = super.findAll(query);
    if (list.size() > 0) {
      return list;
    }
    return null;

  }

  @Override
  public PartnerRequest findForUpdate(long id) {
    Session session = this.getSessionFactory().getCurrentSession();
    PartnerRequest partnerRequest = session.get(PartnerRequest.class, id);
    if (partnerRequest == null) {
      return null;
    }
    // The session may already hold a stale copy (OpenSessionInView): re-read it under the row lock.
    session.refresh(partnerRequest, LockMode.PESSIMISTIC_WRITE);
    return partnerRequest;
  }

  @Override
  @SuppressWarnings("unchecked")
  public List<PartnerRequest> findPendingForReview(ReviewerScope scope) {
    if (scope == null) {
      throw new IllegalArgumentException("A review listing needs a scope.");
    }
    Session session = this.getSessionFactory().getCurrentSession();
    List<PartnerRequest> requests;
    if (scope.isAny()) {
      requests = session.createSQLQuery(FIND_PENDING_ANY_SQL).addEntity(PartnerRequest.class).list();
    } else if (scope.isEmpty()) {
      return Collections.emptyList();
    } else {
      requests = session.createSQLQuery(FIND_PENDING_OF_UNITS_SQL).addEntity(PartnerRequest.class)
        .setParameterList("unitIds", scope.getUnitIds()).list();
    }
    return requests == null ? Collections.<PartnerRequest>emptyList() : requests;
  }

  @Override
  public PartnerRequest save(PartnerRequest partnerRequest) {
    if (partnerRequest.getId() == null) {
      partnerRequest = super.saveEntity(partnerRequest);
    } else {
      partnerRequest = super.update(partnerRequest);
    }


    return partnerRequest;
  }


}