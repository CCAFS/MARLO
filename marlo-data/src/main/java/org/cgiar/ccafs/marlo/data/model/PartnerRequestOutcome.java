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
package org.cgiar.ccafs.marlo.data.model;

/**
 * The result of one decision on one partner request (accept, reject, edit or an office decision). It is a plain value
 * for the caller and is never serialised: the JSON actions publish {@link #getStatus()} as a string only.
 */
public class PartnerRequestOutcome {

  /**
   * What happened to the request.
   */
  public enum Status {
    /** The decision was applied. */
    DONE,
    /** The request is no longer pending, so nothing was written. */
    ALREADY_HANDLED,
    /** No request has that id, so nothing was written. */
    NOT_FOUND,
    /** The request is not the kind of row this decision applies to, so nothing was written. */
    WRONG_KIND,
    /** An office request whose country is already a location of the institution: closed as not accepted. */
    SKIPPED_EXISTING,
    /** The reviewer does not administer the unit of the request, so nothing was written and nothing is returned. */
    NOT_AUTHORIZED,
    /** An active institution with the same name already has its headquarters in the country, so nothing was written. */
    DUPLICATE
  }

  /**
   * The outcome of a decision the reviewer is not allowed to make. It carries no request and no institution, so a
   * caller cannot publish what the reviewer must not see (SEC-002); the unit of the request is kept only for the log.
   * 
   * @param requestId the id the caller asked for.
   * @param requestUnitId the id of the unit of the request; null when the request has no unit.
   * @return a NOT_AUTHORIZED outcome.
   */
  public static PartnerRequestOutcome notAuthorized(long requestId, Long requestUnitId) {
    return new PartnerRequestOutcome(requestId, Status.NOT_AUTHORIZED, null, null, requestUnitId);
  }


  private final long requestId;
  private final Status status;
  private final PartnerRequest request;
  private final Institution institution;
  private final Long requestUnitId;

  public PartnerRequestOutcome(long requestId, Status status, PartnerRequest request, Institution institution) {
    this(requestId, status, request, institution, null);
  }

  private PartnerRequestOutcome(long requestId, Status status, PartnerRequest request, Institution institution,
    Long requestUnitId) {
    this.requestId = requestId;
    this.status = status;
    this.request = request;
    this.institution = institution;
    this.requestUnitId = requestUnitId;
  }

  /**
   * @return the institution created (partner accept) or extended (office accept); null when there is none.
   */
  public Institution getInstitution() {
    return this.institution;
  }

  /**
   * @return the request the decision was applied to; null when the status is NOT_FOUND or NOT_AUTHORIZED.
   */
  public PartnerRequest getRequest() {
    return this.request;
  }

  /**
   * @return the id the caller asked for, which is the only handle left when the status is NOT_FOUND.
   */
  public long getRequestId() {
    return this.requestId;
  }

  /**
   * Not published by any action: it exists for the log line of a refused decision.
   * 
   * @return the id of the unit of the refused request; null unless the status is NOT_AUTHORIZED, or when that
   *         request has no unit.
   */
  public Long getRequestUnitId() {
    return this.requestUnitId;
  }

  public Status getStatus() {
    return this.status;
  }

  /**
   * @return true when the requester must be notified: the decision was applied, or the office country was already
   *         there (AC FN-008).
   */
  public boolean isNotifiable() {
    return this.status == Status.DONE || this.status == Status.SKIPPED_EXISTING;
  }

}
