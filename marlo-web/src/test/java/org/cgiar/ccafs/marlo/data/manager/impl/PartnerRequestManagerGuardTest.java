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
package org.cgiar.ccafs.marlo.data.manager.impl;

import org.cgiar.ccafs.marlo.data.dao.InstitutionDAO;
import org.cgiar.ccafs.marlo.data.dao.InstitutionLocationDAO;
import org.cgiar.ccafs.marlo.data.dao.InstitutionTypeDAO;
import org.cgiar.ccafs.marlo.data.dao.LocElementDAO;
import org.cgiar.ccafs.marlo.data.dao.PartnerRequestDAO;
import org.cgiar.ccafs.marlo.data.model.GlobalUnit;
import org.cgiar.ccafs.marlo.data.model.Institution;
import org.cgiar.ccafs.marlo.data.model.InstitutionLocation;
import org.cgiar.ccafs.marlo.data.model.InstitutionType;
import org.cgiar.ccafs.marlo.data.model.LocElement;
import org.cgiar.ccafs.marlo.data.model.PartnerRequest;
import org.cgiar.ccafs.marlo.data.model.PartnerRequestOutcome;
import org.cgiar.ccafs.marlo.data.model.PartnerRequestOutcome.Status;
import org.cgiar.ccafs.marlo.data.model.ReviewerScope;
import org.cgiar.ccafs.marlo.data.model.User;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * CHG-PARTREQ-001-T01: the refusal rules and the write set of the six {@code @Transactional} methods of
 * {@link PartnerRequestManagerImpl} (FN-004 to FN-008, DA-001). The DAOs are hand-written doubles over an in-memory
 * table of requests: a lookup answers the fixture row, never the argument, and every double fails on a call or an
 * argument it does not expect. This suite does not prove the row lock or the rollback; the live probe does (T04).
 */
public class PartnerRequestManagerGuardTest {

  private static final long COPY_ID = 20L;
  private static final long ORIGINAL_ID = 10L;
  private static final long OFFICE_INSTITUTION_ID = 500L;
  private static final long OTHER_INSTITUTION_ID = 501L;
  private static final User APPROVER = user(88L);
  private static final ReviewerScope ANY = ReviewerScope.any();

  private Map<Long, PartnerRequest> table;
  private List<Long> locks;
  private List<String> calls;
  private List<Long> countryLocks;
  private List<Long> headquartersQueries;
  private List<ExistingInstitution> existingInstitutions;
  private List<PartnerRequest> savedRequests;
  private List<Institution> savedInstitutions;
  private List<InstitutionLocation> savedLocations;
  private List<String> lookups;
  private Map<String, InstitutionLocation> existingLocations;
  private List<ReviewerScope> listedScopes;
  private List<PartnerRequest> listedRows;
  private PartnerRequestManagerImpl manager;

  private PartnerRequest original;
  private PartnerRequest copy;
  private LocElement kenya;
  private LocElement ghana;
  private InstitutionType university;
  private Institution officeInstitution;

  /** An institution already in the database: its headquarters countries and its is_active flag are the fixture. */
  private static final class ExistingInstitution {

    private final Institution institution;
    private final boolean active;
    private final Set<Long> headquartersCountryIds;

    private ExistingInstitution(Institution institution, boolean active, Set<Long> headquartersCountryIds) {
      this.institution = institution;
      this.active = active;
      this.headquartersCountryIds = headquartersCountryIds;
    }
  }

  private static <T> T answering(Class<T> type, Map<String, Function<Object[], Object>> answers) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> {
      Function<Object[], Object> answer = answers.get(method.getName());
      if (answer != null) {
        return answer.apply(args);
      }
      if (method.getName().equals("toString")) {
        return type.getSimpleName() + " double";
      }
      throw new UnsupportedOperationException(type.getSimpleName() + "." + method.getName());
    }));
  }

  private static PartnerRequest request(long id, boolean office) {
    PartnerRequest request = new PartnerRequest();
    request.setId(id);
    request.setOffice(office);
    return request;
  }

  /** A copy with everything an accept needs, so a missing guard shows up as a write and not as missing data. */
  private PartnerRequest completeCopy(long id) {
    PartnerRequest decided = request(id, false);
    decided.setPartnerRequest(this.original);
    decided.setPartnerName("Decided Name " + id);
    decided.setInstitutionType(this.university);
    decided.setLocElement(this.kenya);
    this.table.put(id, decided);
    return decided;
  }

  private PartnerRequest officeRequest(long id, Institution institution, LocElement country) {
    PartnerRequest request = request(id, true);
    request.setInstitution(institution);
    request.setLocElement(country);
    this.table.put(id, request);
    return request;
  }

  private static Institution institution(long id) {
    Institution institution = new Institution();
    institution.setId(id);
    return institution;
  }

  private static LocElement country(long id, String iso) {
    LocElement country = new LocElement();
    country.setId(id);
    country.setIsoAlpha2(iso);
    return country;
  }

  private static GlobalUnit unit(long id) {
    GlobalUnit unit = new GlobalUnit();
    unit.setId(id);
    return unit;
  }

  private static ReviewerScope units(long... ids) {
    Set<Long> unitIds = new HashSet<>();
    for (long id : ids) {
      unitIds.add(id);
    }
    return ReviewerScope.units(unitIds);
  }

  private static User user(long id) {
    User user = new User();
    user.setId(id);
    return user;
  }

  private void assertNothingWritten() {
    assertTrue("a request was saved", this.savedRequests.isEmpty());
    assertTrue("an institution was saved", this.savedInstitutions.isEmpty());
    assertTrue("a location was saved", this.savedLocations.isEmpty());
  }

  @Before
  public void setUp() {
    this.table = new HashMap<>();
    this.locks = new ArrayList<>();
    this.calls = new ArrayList<>();
    this.countryLocks = new ArrayList<>();
    this.headquartersQueries = new ArrayList<>();
    this.existingInstitutions = new ArrayList<>();
    this.savedRequests = new ArrayList<>();
    this.savedInstitutions = new ArrayList<>();
    this.savedLocations = new ArrayList<>();
    this.lookups = new ArrayList<>();
    this.existingLocations = new HashMap<>();
    this.listedScopes = new ArrayList<>();
    this.listedRows = new ArrayList<>();

    this.kenya = country(110L, "KE");
    this.ghana = country(111L, "GH");
    this.university = new InstitutionType();
    this.university.setId(7L);
    this.officeInstitution = institution(OFFICE_INSTITUTION_ID);

    // The original keeps what the requester typed; the copy is what the superadmin reviewed and edited.
    this.original = request(ORIGINAL_ID, false);
    this.original.setPartnerName("Original Name");
    this.original.setAcronym("ORG");
    this.original.setWebPage("http://original.example");
    this.original.setInstitutionType(null);
    this.original.setLocElement(this.ghana);
    this.copy = request(COPY_ID, false);
    this.copy.setPartnerRequest(this.original);
    this.copy.setPartnerName("Edited Name");
    this.copy.setAcronym("EDT");
    this.copy.setWebPage("http://edited.example");
    this.copy.setInstitutionType(this.university);
    this.copy.setLocElement(this.kenya);
    this.table.put(ORIGINAL_ID, this.original);
    this.table.put(COPY_ID, this.copy);

    Map<String, Function<Object[], Object>> requestDao = new HashMap<>();
    requestDao.put("findForUpdate", args -> {
      this.locks.add((Long) args[0]);
      this.calls.add("findForUpdate:" + args[0]);
      return this.table.get(args[0]);
    });
    requestDao.put("findPendingForReview", args -> {
      this.listedScopes.add((ReviewerScope) args[0]);
      return this.listedRows;
    });
    requestDao.put("save", args -> {
      this.savedRequests.add((PartnerRequest) args[0]);
      return args[0];
    });
    Map<String, Function<Object[], Object>> institutionDao = new HashMap<>();
    institutionDao.put("save", args -> {
      this.calls.add("saveInstitution");
      this.savedInstitutions.add((Institution) args[0]);
      return args[0];
    });
    // The query contract of InstitutionDAO.findActiveHeadquarteredIn: active institutions with a headquarters row in
    // the asked country. The double filters the fixture by the argument it receives.
    institutionDao.put("findActiveHeadquarteredIn", args -> {
      this.calls.add("findActiveHeadquarteredIn:" + args[0]);
      this.headquartersQueries.add((Long) args[0]);
      List<Institution> found = new ArrayList<>();
      for (ExistingInstitution existing : this.existingInstitutions) {
        if (existing.active && existing.headquartersCountryIds.contains(args[0])) {
          found.add(existing.institution);
        }
      }
      return found;
    });
    Map<String, Function<Object[], Object>> locationDao = new HashMap<>();
    locationDao.put("save", args -> {
      this.savedLocations.add((InstitutionLocation) args[0]);
      return args[0];
    });
    locationDao.put("findByLocation", args -> {
      String key = args[0] + "@" + args[1];
      this.lookups.add(key);
      return this.existingLocations.get(key);
    });
    Map<String, Function<Object[], Object>> typeDao = new HashMap<>();
    typeDao.put("find", args -> {
      assertEquals("the type id the manager looked up", 8L, args[0]);
      InstitutionType type = new InstitutionType();
      type.setId(8L);
      return type;
    });
    Map<String, Function<Object[], Object>> locDao = new HashMap<>();
    locDao.put("lockForUpdate", args -> {
      this.calls.add("lockForUpdate:" + args[0]);
      this.countryLocks.add((Long) args[0]);
      return null;
    });
    locDao.put("findISOCode", args -> {
      assertEquals("the ISO code the manager looked up", "GH", args[0]);
      return this.ghana;
    });

    this.manager = new PartnerRequestManagerImpl(answering(PartnerRequestDAO.class, requestDao),
      answering(InstitutionDAO.class, institutionDao), answering(InstitutionLocationDAO.class, locationDao),
      answering(InstitutionTypeDAO.class, typeDao), answering(LocElementDAO.class, locDao));
  }

  // ---- accept partner (FN-004, FN-005, DA-001) ----

  @Test
  public void acceptBuildsTheInstitutionFromTheCopyAndClosesBothRows() {
    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DONE, outcome.getStatus());
    assertEquals(1, this.savedInstitutions.size());
    Institution created = this.savedInstitutions.get(0);
    assertEquals("Edited Name", created.getName());
    assertEquals("EDT", created.getAcronym());
    assertEquals("http://edited.example", created.getWebsiteLink());
    assertSame(this.university, created.getInstitutionType());
    assertNotNull(created.getAdded());
    assertEquals("the approver is recorded as the creator", Long.valueOf(88L), created.getCreatedBy());
    assertSame(created, outcome.getInstitution());

    assertEquals(1, this.savedLocations.size());
    InstitutionLocation headquarters = this.savedLocations.get(0);
    assertSame(created, headquarters.getInstitution());
    assertSame(this.kenya, headquarters.getLocElement());
    assertTrue(headquarters.isHeadquater());

    assertEquals(Boolean.TRUE, this.copy.getAcepted());
    assertNotNull(this.copy.getAceptedDate());
    assertFalse(this.copy.isActive());
    assertSame(created, this.copy.getInstitution());
    assertFalse(this.original.isActive());
    assertNull("the original keeps no decision", this.original.getAcepted());
    assertEquals(Arrays.asList(this.copy, this.original), this.savedRequests);
    assertEquals(Arrays.asList(COPY_ID), this.locks);
  }

  @Test
  public void acceptRefusesWithoutWritingAnything() {
    this.completeCopy(31L).setAcepted(Boolean.TRUE);
    this.completeCopy(32L).setAcepted(Boolean.FALSE);
    this.completeCopy(33L).setActive(false);
    PartnerRequest office = officeRequest(34L, this.officeInstitution, this.kenya);

    assertEquals(Status.NOT_FOUND, this.manager.acceptPartnerRequest(99L, APPROVER, ANY).getStatus());
    assertEquals(Status.WRONG_KIND, this.manager.acceptPartnerRequest(ORIGINAL_ID, APPROVER, ANY).getStatus());
    assertEquals(Status.WRONG_KIND, this.manager.acceptPartnerRequest(34L, APPROVER, ANY).getStatus());
    assertEquals(Status.ALREADY_HANDLED, this.manager.acceptPartnerRequest(31L, APPROVER, ANY).getStatus());
    assertEquals(Status.ALREADY_HANDLED, this.manager.acceptPartnerRequest(32L, APPROVER, ANY).getStatus());
    assertEquals(Status.ALREADY_HANDLED, this.manager.acceptPartnerRequest(33L, APPROVER, ANY).getStatus());

    assertNothingWritten();
    assertTrue("the original row was changed", this.original.isActive());
    assertTrue("the office row was changed", office.isActive());
    assertNull(office.getAcepted());
    assertEquals(Arrays.asList(99L, ORIGINAL_ID, 34L, 31L, 32L, 33L), this.locks);
    assertTrue("a refused request locks no country", this.countryLocks.isEmpty());
    assertTrue("a refused request reads no institution", this.headquartersQueries.isEmpty());
  }

  @Test
  public void acceptTwiceCreatesOneInstitution() {
    PartnerRequestOutcome first = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);
    PartnerRequestOutcome replay = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DONE, first.getStatus());
    assertEquals(Status.ALREADY_HANDLED, replay.getStatus());
    assertEquals(1, this.savedInstitutions.size());
    assertEquals(1, this.savedLocations.size());
  }

  @Test
  public void acceptWithoutATypeFailsBeforeWritingAnything() {
    this.copy.setInstitutionType(null);
    try {
      this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);
      fail("an IllegalStateException was expected");
    } catch (IllegalStateException expected) {
      assertNothingWritten();
      assertTrue(this.copy.isActive());
      assertNull(this.copy.getAcepted());
      assertTrue("no country is locked", this.countryLocks.isEmpty());
    }
  }

  @Test
  public void acceptWithoutAnApproverFailsBeforeWritingAnything() {
    // institutions.created_by is NOT NULL: an accept that cannot name its creator must not start writing
    for (User approver : Arrays.asList(null, new User())) {
      try {
        this.manager.acceptPartnerRequest(COPY_ID, approver, ANY);
        fail("an IllegalArgumentException was expected");
      } catch (IllegalArgumentException expected) {
        assertNothingWritten();
        assertTrue("no lock is taken", this.locks.isEmpty());
        assertTrue(this.copy.isActive());
        assertNull(this.copy.getAcepted());
      }
    }
  }

  // ---- accept partner: duplicate guard (CHG-PARTUNIT-001 FN-006, FN-007, OPS-002, NF-002, design 7.3) ----

  private ExistingInstitution existing(long id, String name, boolean active, long... headquartersCountryIds) {
    Institution institution = institution(id);
    institution.setName(name);
    Set<Long> countries = new HashSet<>();
    for (long countryId : headquartersCountryIds) {
      countries.add(countryId);
    }
    ExistingInstitution existing = new ExistingInstitution(institution, active, countries);
    this.existingInstitutions.add(existing);
    return existing;
  }

  @Test
  public void acceptLocksTheCountryThenReadsThenWrites() {
    this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Arrays.asList("findForUpdate:" + COPY_ID, "lockForUpdate:110", "findActiveHeadquarteredIn:110",
      "saveInstitution"), this.calls);
  }

  @Test
  public void aSameNameInTheSameCountryIsRefusedAndNothingIsWritten() {
    ExistingInstitution match = this.existing(700L, "EDITED  name ", true, 110L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DUPLICATE, outcome.getStatus());
    assertSame("the outcome names the existing institution", match.institution, outcome.getInstitution());
    assertSame(this.copy, outcome.getRequest());
    assertFalse("a refusal is not notified", outcome.isNotifiable());
    assertNothingWritten();
    assertTrue("the copy stays pending", this.copy.isActive());
    assertNull(this.copy.getAcepted());
    assertNull(this.copy.getInstitution());
    assertTrue("the original is untouched", this.original.isActive());
    assertEquals(Arrays.asList("findForUpdate:" + COPY_ID, "lockForUpdate:110", "findActiveHeadquarteredIn:110"),
      this.calls);
  }

  @Test
  public void aSameNameInAnotherCountryIsAccepted() {
    // The original request names Ghana (111), the copy Kenya (110): the guard must ask about the copy's country.
    this.existing(700L, "Edited Name", true, 111L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DONE, outcome.getStatus());
    assertEquals(Arrays.asList(110L), this.headquartersQueries);
    assertEquals(Arrays.asList(110L), this.countryLocks);
    assertEquals(1, this.savedInstitutions.size());
  }

  @Test
  public void anInactiveMatchIsNotAnObstacle() {
    this.existing(700L, "Edited Name", false, 110L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DONE, outcome.getStatus());
    assertEquals("the query is asked for the request's country", Arrays.asList(110L), this.headquartersQueries);
    assertEquals(1, this.savedInstitutions.size());
  }

  @Test
  public void aSecondHeadquartersRowOfTheInstitutionMatches() {
    ExistingInstitution match = this.existing(700L, "Edited Name", true, 111L, 110L);
    this.existing(701L, "Edited Name", true, 111L, 112L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DUPLICATE, outcome.getStatus());
    assertSame(match.institution, outcome.getInstitution());
    assertNothingWritten();
  }

  @Test
  public void aDifferentSpellingOrAccentIsNotADuplicate() {
    this.copy.setPartnerName("Asociaci" + String.valueOf((char) 0x00F3) + "n Nacional");
    this.existing(700L, "Asociacion Nacional", true, 110L);
    this.existing(701L, "Edited Name", true, 110L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DONE, outcome.getStatus());
    assertEquals(1, this.savedInstitutions.size());
  }

  @Test
  public void theLowestIdIsNamedWhenSeveralMatch() {
    this.existing(705L, "Edited Name", true, 110L);
    ExistingInstitution lowest = this.existing(702L, "edited name", true, 110L);
    this.existing(709L, "Edited Name", true, 110L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DUPLICATE, outcome.getStatus());
    assertSame(lowest.institution, outcome.getInstitution());
  }

  @Test
  public void aBlankNameMatchesNothingAndRaisesNothing() {
    this.copy.setPartnerName(null);
    this.existing(700L, null, true, 110L);
    this.existing(701L, "   ", true, 110L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(COPY_ID, APPROVER, ANY);

    assertEquals(Status.DONE, outcome.getStatus());
  }

  // ---- reject partner (FN-006) ----

  @Test
  public void rejectRecordsTheDecisionOnTheCopyAndClosesBothRows() {
    User rejecter = user(77L);

    PartnerRequestOutcome outcome =
      this.manager.rejectPartnerRequest(COPY_ID, "Duplicate of an existing partner", rejecter, ANY);

    assertEquals(Status.DONE, outcome.getStatus());
    assertSame(this.copy, outcome.getRequest());
    assertEquals(Boolean.FALSE, this.copy.getAcepted());
    assertEquals("Duplicate of an existing partner", this.copy.getRejectJustification());
    assertSame(rejecter, this.copy.getRejectedBy());
    assertNotNull(this.copy.getRejectedDate());
    assertFalse(this.copy.isActive());
    assertFalse(this.original.isActive());
    assertTrue(this.savedInstitutions.isEmpty());
    assertEquals(Arrays.asList(this.copy, this.original), this.savedRequests);
  }

  @Test
  public void rejectRefusesWithoutWritingAnything() {
    PartnerRequest decided = request(31L, false);
    decided.setPartnerRequest(this.original);
    decided.setAcepted(Boolean.TRUE);
    this.table.put(31L, decided);
    PartnerRequest office = officeRequest(34L, this.officeInstitution, this.kenya);

    assertEquals(Status.NOT_FOUND, this.manager.rejectPartnerRequest(99L, "no", user(1L), ANY).getStatus());
    assertEquals(Status.WRONG_KIND, this.manager.rejectPartnerRequest(ORIGINAL_ID, "no", user(1L), ANY).getStatus());
    assertEquals(Status.WRONG_KIND, this.manager.rejectPartnerRequest(34L, "no", user(1L), ANY).getStatus());
    assertEquals(Status.ALREADY_HANDLED, this.manager.rejectPartnerRequest(31L, "no", user(1L), ANY).getStatus());

    assertNothingWritten();
    assertTrue(this.original.isActive());
    assertTrue(office.isActive());
    assertNull(office.getRejectJustification());
    assertNull(this.original.getRejectJustification());
  }

  // ---- edit (FN-007) ----

  @Test
  public void editChangesTheCopyAndLeavesTheOriginalAlone() {
    PartnerRequestOutcome outcome = this.manager.editPartnerRequest(COPY_ID, "Renamed", "RNM",
      "http://renamed.example", 8L, "GH", "Typo in the name", ANY);

    assertEquals(Status.DONE, outcome.getStatus());
    assertEquals("Renamed", this.copy.getPartnerName());
    assertEquals("RNM", this.copy.getAcronym());
    assertEquals("http://renamed.example", this.copy.getWebPage());
    assertEquals(Long.valueOf(8L), this.copy.getInstitutionType().getId());
    assertSame(this.ghana, this.copy.getLocElement());
    assertEquals("Typo in the name", this.copy.getModificationJustification());
    assertEquals(Boolean.TRUE, this.copy.getModified());
    assertEquals(Arrays.asList(this.copy), this.savedRequests);
    assertEquals("Original Name", this.original.getPartnerName());
    assertEquals("ORG", this.original.getAcronym());
    assertNull(this.original.getModificationJustification());
    assertTrue(this.original.isActive());
  }

  @Test
  public void editRefusesWithoutWritingAnything() {
    PartnerRequest decided = request(31L, false);
    decided.setPartnerRequest(this.original);
    decided.setPartnerName("Decided Name");
    decided.setAcepted(Boolean.TRUE);
    decided.setActive(false);
    this.table.put(31L, decided);
    PartnerRequest office = officeRequest(34L, this.officeInstitution, this.kenya);

    assertEquals(Status.NOT_FOUND,
      this.manager.editPartnerRequest(99L, "X", "X", "X", null, null, "x", ANY).getStatus());
    assertEquals(Status.WRONG_KIND,
      this.manager.editPartnerRequest(ORIGINAL_ID, "X", "X", "X", null, null, "x", ANY).getStatus());
    assertEquals(Status.WRONG_KIND,
      this.manager.editPartnerRequest(34L, "X", "X", "X", null, null, "x", ANY).getStatus());
    assertEquals(Status.ALREADY_HANDLED,
      this.manager.editPartnerRequest(31L, "X", "X", "X", null, null, "x", ANY).getStatus());

    assertNothingWritten();
    assertEquals("Decided Name", decided.getPartnerName());
    assertEquals("Original Name", this.original.getPartnerName());
    assertNull(office.getPartnerName());
    assertNull(decided.getModified());
  }

  @Test
  public void editWithNothingGivenWritesNothing() {
    PartnerRequestOutcome outcome = this.manager.editPartnerRequest(COPY_ID, null, "", null, null, null, "", ANY);

    assertEquals(Status.DONE, outcome.getStatus());
    assertNothingWritten();
    assertEquals("Edited Name", this.copy.getPartnerName());
    assertEquals("EDT", this.copy.getAcronym());
    assertNull(this.copy.getModified());
  }

  // ---- offices (FN-008) ----

  @Test
  public void officeLocksAreTakenInAscendingIdOrder() {
    officeRequest(9L, this.officeInstitution, this.kenya);
    officeRequest(3L, this.officeInstitution, this.ghana);

    this.manager.acceptOfficeRequests(Arrays.asList(9L, 3L), OFFICE_INSTITUTION_ID, ANY);
    assertEquals(Arrays.asList(3L, 9L), this.locks);

    this.locks.clear();
    officeRequest(9L, this.officeInstitution, this.kenya);
    officeRequest(3L, this.officeInstitution, this.ghana);
    this.manager.rejectOfficeRequests(Arrays.asList(9L, 3L, 9L), OFFICE_INSTITUTION_ID, "Not needed", user(1L), ANY);
    assertEquals("a repeated id is decided once", Arrays.asList(3L, 9L), this.locks);
  }

  @Test
  public void officeAcceptAddsOnlyTheCountriesThatAreNotThereYet() {
    PartnerRequest ghanaRequest = officeRequest(3L, this.officeInstitution, this.ghana);
    PartnerRequest kenyaRequest = officeRequest(9L, this.officeInstitution, this.kenya);
    InstitutionLocation present = new InstitutionLocation(this.officeInstitution, this.ghana, false);
    present.setId(61L);
    this.existingLocations.put("111@500", present);

    List<PartnerRequestOutcome> outcomes =
      this.manager.acceptOfficeRequests(Arrays.asList(9L, 3L), OFFICE_INSTITUTION_ID, ANY);

    assertEquals(2, outcomes.size());
    assertEquals(3L, outcomes.get(0).getRequestId());
    assertEquals(Status.SKIPPED_EXISTING, outcomes.get(0).getStatus());
    assertEquals(9L, outcomes.get(1).getRequestId());
    assertEquals(Status.DONE, outcomes.get(1).getStatus());
    assertTrue(outcomes.get(0).isNotifiable());
    assertTrue(outcomes.get(1).isNotifiable());
    assertEquals(Arrays.asList("111@500", "110@500"), this.lookups);

    assertEquals(1, this.savedLocations.size());
    InstitutionLocation added = this.savedLocations.get(0);
    assertSame(this.kenya, added.getLocElement());
    assertSame(this.officeInstitution, added.getInstitution());
    assertFalse("an office is never the headquarters", added.isHeadquater());

    assertEquals(Boolean.FALSE, ghanaRequest.getAcepted());
    assertEquals("The InstitutionLocation ID:61 already exist in the system.",
      ghanaRequest.getModificationJustification());
    assertFalse(ghanaRequest.isActive());
    assertEquals(Boolean.TRUE, kenyaRequest.getAcepted());
    assertNotNull(kenyaRequest.getAceptedDate());
    assertFalse(kenyaRequest.isActive());
    assertTrue(this.savedInstitutions.isEmpty());
  }

  @Test
  public void officeMethodsRefuseEachIdThatIsNotAPendingOfficeOfTheInstitution() {
    PartnerRequest pending = officeRequest(3L, this.officeInstitution, this.kenya);
    PartnerRequest otherInstitution = officeRequest(4L, institution(OTHER_INSTITUTION_ID), this.ghana);
    PartnerRequest handled = officeRequest(5L, this.officeInstitution, this.ghana);
    handled.setAcepted(Boolean.TRUE);
    handled.setActive(false);
    PartnerRequest noCountry = officeRequest(6L, this.officeInstitution, null);
    List<Long> ids = Arrays.asList(COPY_ID, 99L, 6L, 5L, 4L, 3L);

    List<PartnerRequestOutcome> accepted = this.manager.acceptOfficeRequests(ids, OFFICE_INSTITUTION_ID, ANY);

    assertEquals(Arrays.asList(3L, 4L, 5L, 6L, COPY_ID, 99L), this.locks);
    assertEquals(Status.DONE, accepted.get(0).getStatus());
    assertEquals(Status.WRONG_KIND, accepted.get(1).getStatus());
    assertEquals(Status.ALREADY_HANDLED, accepted.get(2).getStatus());
    assertEquals(Status.WRONG_KIND, accepted.get(3).getStatus());
    assertEquals("a partner copy is not an office row", Status.WRONG_KIND, accepted.get(4).getStatus());
    assertEquals(Status.NOT_FOUND, accepted.get(5).getStatus());
    assertNull(accepted.get(5).getRequest());
    assertEquals(99L, accepted.get(5).getRequestId());
    assertFalse(accepted.get(1).isNotifiable());
    assertEquals("only the pending office got a location", 1, this.savedLocations.size());
    assertSame(this.kenya, this.savedLocations.get(0).getLocElement());
    assertEquals(Arrays.asList(pending), this.savedRequests);
    assertTrue(otherInstitution.isActive());
    assertNull(otherInstitution.getAcepted());
    assertTrue(noCountry.isActive());
    assertTrue("the partner copy was changed", this.copy.isActive());
    assertEquals("only the accepted office was looked up", Arrays.asList("110@500"), this.lookups);

    this.savedRequests.clear();
    PartnerRequest pendingAgain = officeRequest(7L, this.officeInstitution, this.kenya);
    List<PartnerRequestOutcome> rejected =
      this.manager.rejectOfficeRequests(Arrays.asList(7L, 4L, 5L, 99L, COPY_ID), OFFICE_INSTITUTION_ID, "Not needed",
        user(1L), ANY);
    assertEquals(Status.WRONG_KIND, rejected.get(0).getStatus());
    assertEquals(4L, rejected.get(0).getRequestId());
    assertEquals(Status.ALREADY_HANDLED, rejected.get(1).getStatus());
    assertEquals(Status.DONE, rejected.get(2).getStatus());
    assertEquals(7L, rejected.get(2).getRequestId());
    assertEquals(Status.WRONG_KIND, rejected.get(3).getStatus());
    assertEquals(COPY_ID, rejected.get(3).getRequestId());
    assertEquals(Status.NOT_FOUND, rejected.get(4).getStatus());
    assertEquals(Arrays.asList(pendingAgain), this.savedRequests);
    assertNull(otherInstitution.getRejectJustification());
    assertNull(this.copy.getRejectJustification());
  }

  @Test
  public void officeRejectRecordsTheDecisionOnEveryPendingRequest() {
    PartnerRequest first = officeRequest(3L, this.officeInstitution, this.kenya);
    PartnerRequest second = officeRequest(9L, this.officeInstitution, this.ghana);
    User rejecter = user(77L);

    List<PartnerRequestOutcome> outcomes = this.manager.rejectOfficeRequests(Arrays.asList(3L, 9L),
      OFFICE_INSTITUTION_ID, "Country not served", rejecter, ANY);

    assertEquals(Status.DONE, outcomes.get(0).getStatus());
    assertEquals(Status.DONE, outcomes.get(1).getStatus());
    for (PartnerRequest request : Arrays.asList(first, second)) {
      assertEquals(Boolean.FALSE, request.getAcepted());
      assertEquals("Country not served", request.getRejectJustification());
      assertSame(rejecter, request.getRejectedBy());
      assertNotNull(request.getRejectedDate());
      assertFalse(request.isActive());
    }
    assertTrue(this.savedLocations.isEmpty());
  }

  // ---- scope: the unit of the request (CHG-PARTUNIT-001 SEC-001, SEC-002, SEC-004, FN-008, DD-3) ----

  /** The reviewer administers unit 45 only; the requests below belong to unit 47, or to no unit. */
  private PartnerRequest foreignCopy(long id) {
    PartnerRequest foreign = this.completeCopy(id);
    foreign.setCrp(unit(47L));
    return foreign;
  }

  private PartnerRequest foreignOffice(long id) {
    PartnerRequest foreign = this.officeRequest(id, this.officeInstitution, this.kenya);
    foreign.setCrp(unit(47L));
    return foreign;
  }

  private void assertRefusedAsForeign(PartnerRequestOutcome outcome, long requestId, Long unitId) {
    assertEquals(Status.NOT_AUTHORIZED, outcome.getStatus());
    assertEquals(requestId, outcome.getRequestId());
    assertNull("the refusal must not hand the request back", outcome.getRequest());
    assertNull("the refusal must not hand an institution back", outcome.getInstitution());
    assertEquals(unitId, outcome.getRequestUnitId());
    assertFalse("the requester is not notified of a refusal", outcome.isNotifiable());
    assertNothingWritten();
  }

  @Test
  public void acceptRefusesARequestOfAnotherUnit() {
    PartnerRequest foreign = this.foreignCopy(51L);

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(51L, APPROVER, units(45L));

    this.assertRefusedAsForeign(outcome, 51L, 47L);
    assertTrue(foreign.isActive());
    assertNull(foreign.getAcepted());
    assertTrue("the original of a foreign request was changed", this.original.isActive());
    assertEquals(Arrays.asList(51L), this.locks);
  }

  @Test
  public void rejectRefusesARequestOfAnotherUnit() {
    PartnerRequest foreign = this.foreignCopy(51L);

    PartnerRequestOutcome outcome = this.manager.rejectPartnerRequest(51L, "no", user(1L), units(45L));

    this.assertRefusedAsForeign(outcome, 51L, 47L);
    assertTrue(foreign.isActive());
    assertNull(foreign.getAcepted());
    assertNull(foreign.getRejectJustification());
    assertNull(foreign.getRejectedBy());
  }

  @Test
  public void editRefusesARequestOfAnotherUnit() {
    PartnerRequest foreign = this.foreignCopy(51L);

    PartnerRequestOutcome outcome =
      this.manager.editPartnerRequest(51L, "Renamed", "RNM", "http://renamed.example", 8L, "GH", "why", units(45L));

    this.assertRefusedAsForeign(outcome, 51L, 47L);
    assertEquals("Decided Name 51", foreign.getPartnerName());
    assertNull(foreign.getModified());
    assertNull(foreign.getModificationJustification());
  }

  @Test
  public void officeAcceptRefusesARequestOfAnotherUnit() {
    PartnerRequest foreign = this.foreignOffice(52L);

    List<PartnerRequestOutcome> outcomes =
      this.manager.acceptOfficeRequests(Arrays.asList(52L), OFFICE_INSTITUTION_ID, units(45L));

    assertEquals(1, outcomes.size());
    this.assertRefusedAsForeign(outcomes.get(0), 52L, 47L);
    assertTrue(foreign.isActive());
    assertNull(foreign.getAcepted());
    assertTrue("no location is looked up for a refused row", this.lookups.isEmpty());
  }

  @Test
  public void officeRejectRefusesARequestOfAnotherUnit() {
    PartnerRequest foreign = this.foreignOffice(52L);

    List<PartnerRequestOutcome> outcomes =
      this.manager.rejectOfficeRequests(Arrays.asList(52L), OFFICE_INSTITUTION_ID, "no", user(1L), units(45L));

    assertEquals(1, outcomes.size());
    this.assertRefusedAsForeign(outcomes.get(0), 52L, 47L);
    assertTrue(foreign.isActive());
    assertNull(foreign.getRejectJustification());
  }

  @Test
  public void aRequestOfAPermittedUnitIsDecided() {
    this.completeCopy(53L).setCrp(unit(45L));

    PartnerRequestOutcome outcome = this.manager.acceptPartnerRequest(53L, APPROVER, units(45L, 46L));

    assertEquals(Status.DONE, outcome.getStatus());
    assertNull(outcome.getRequestUnitId());
    assertEquals(1, this.savedInstitutions.size());
  }

  @Test
  public void aRequestWithoutAUnitIsRefusedToAUnitScopeAndDecidedUnderAnyScope() {
    this.completeCopy(54L);
    this.completeCopy(55L);
    PartnerRequest office = this.officeRequest(56L, this.officeInstitution, this.kenya);

    this.assertRefusedAsForeign(this.manager.acceptPartnerRequest(54L, APPROVER, units(45L)), 54L, null);
    this.assertRefusedAsForeign(this.manager.rejectPartnerRequest(54L, "no", user(1L), units(45L)), 54L, null);
    this.assertRefusedAsForeign(
      this.manager.editPartnerRequest(54L, "X", "X", "X", null, null, "x", units(45L)), 54L, null);
    this.assertRefusedAsForeign(
      this.manager.acceptOfficeRequests(Arrays.asList(56L), OFFICE_INSTITUTION_ID, units(45L)).get(0), 56L, null);
    assertTrue(office.isActive());

    assertEquals(Status.DONE, this.manager.acceptPartnerRequest(55L, APPROVER, ANY).getStatus());
    assertEquals(Status.DONE,
      this.manager.rejectOfficeRequests(Arrays.asList(56L), OFFICE_INSTITUTION_ID, "no", user(1L), ANY).get(0)
        .getStatus());
  }

  @Test
  public void anEmptyOrMissingScopePermitsNothing() {
    this.completeCopy(57L).setCrp(unit(45L));

    this.assertRefusedAsForeign(this.manager.acceptPartnerRequest(57L, APPROVER, units()), 57L, 45L);
    this.assertRefusedAsForeign(this.manager.rejectPartnerRequest(57L, "no", user(1L), null), 57L, 45L);
    assertEquals(Status.NOT_FOUND, this.manager.rejectPartnerRequest(99L, "no", user(1L), units()).getStatus());
  }

  @Test
  public void theUnitIsCheckedBeforeTheKindAndBeforeThePendingState() {
    PartnerRequest handled = this.foreignCopy(51L);
    handled.setAcepted(Boolean.TRUE);
    handled.setActive(false);
    this.foreignOffice(52L);

    // a missing id is NOT_FOUND whatever the scope
    assertEquals(Status.NOT_FOUND, this.manager.acceptPartnerRequest(99L, APPROVER, units(45L)).getStatus());
    // already handled and of another unit: the unit wins
    this.assertRefusedAsForeign(this.manager.acceptPartnerRequest(51L, APPROVER, units(45L)), 51L, 47L);
    // not a partner copy and of another unit: the unit wins over WRONG_KIND
    this.assertRefusedAsForeign(this.manager.rejectPartnerRequest(52L, "no", user(1L), units(45L)), 52L, 47L);
    this.assertRefusedAsForeign(this.manager.rejectPartnerRequest(ORIGINAL_ID, "no", user(1L), units()), ORIGINAL_ID,
      null);
    // the same rows under a scope that permits them show their real state
    handled.setCrp(unit(45L));
    assertEquals(Status.ALREADY_HANDLED, this.manager.acceptPartnerRequest(51L, APPROVER, units(45L)).getStatus());
    assertEquals(Status.WRONG_KIND, this.manager.acceptPartnerRequest(52L, APPROVER, ANY).getStatus());
  }

  @Test
  public void aMixedOfficeBatchAppliesTheRowsOfTheUnitAndRefusesTheOthers() {
    PartnerRequest own = this.officeRequest(3L, this.officeInstitution, this.kenya);
    own.setCrp(unit(45L));
    PartnerRequest foreign = this.officeRequest(9L, this.officeInstitution, this.ghana);
    foreign.setCrp(unit(47L));

    List<PartnerRequestOutcome> outcomes =
      this.manager.acceptOfficeRequests(Arrays.asList(9L, 3L), OFFICE_INSTITUTION_ID, units(45L));

    assertEquals(2, outcomes.size());
    assertEquals(3L, outcomes.get(0).getRequestId());
    assertEquals(Status.DONE, outcomes.get(0).getStatus());
    assertEquals(9L, outcomes.get(1).getRequestId());
    assertEquals(Status.NOT_AUTHORIZED, outcomes.get(1).getStatus());
    assertNull(outcomes.get(1).getRequest());
    assertEquals(Long.valueOf(47L), outcomes.get(1).getRequestUnitId());
    assertEquals("only the row of the unit was saved", Arrays.asList(own), this.savedRequests);
    assertEquals(1, this.savedLocations.size());
    assertSame(this.kenya, this.savedLocations.get(0).getLocElement());
    assertTrue(foreign.isActive());
    assertNull(foreign.getAcepted());

    this.savedRequests.clear();
    this.savedLocations.clear();
    PartnerRequest ownAgain = this.officeRequest(4L, this.officeInstitution, this.kenya);
    ownAgain.setCrp(unit(45L));
    List<PartnerRequestOutcome> rejected =
      this.manager.rejectOfficeRequests(Arrays.asList(9L, 4L), OFFICE_INSTITUTION_ID, "no", user(1L), units(45L));
    assertEquals(Status.DONE, rejected.get(0).getStatus());
    assertEquals(4L, rejected.get(0).getRequestId());
    assertEquals(Status.NOT_AUTHORIZED, rejected.get(1).getStatus());
    assertEquals(Arrays.asList(ownAgain), this.savedRequests);
    assertNull(foreign.getRejectJustification());
  }

  // ---- listing (FN-001, FN-004) ----

  @Test
  public void listingForReviewPassesTheScopeToTheDaoAndReturnsItsRows() {
    PartnerRequest listed = this.completeCopy(59L);
    this.listedRows.add(listed);
    ReviewerScope scope = units(45L);

    List<PartnerRequest> rows = this.manager.findPendingForReview(scope);

    assertEquals(Arrays.asList(listed), rows);
    assertEquals(1, this.listedScopes.size());
    assertSame(scope, this.listedScopes.get(0));
  }

  // ---- create ----

  @Test
  public void createSavesTheOriginalThenTheLinkedCopy() {
    PartnerRequest newOriginal = request(40L, false);
    PartnerRequest newCopy = request(41L, false);
    newCopy.setModified(Boolean.TRUE);
    this.table.clear();

    PartnerRequest saved = this.manager.createPartnerRequest(newOriginal, newCopy);

    assertSame(newCopy, saved);
    assertSame(newOriginal, newCopy.getPartnerRequest());
    assertEquals(Boolean.FALSE, newCopy.getModified());
    assertEquals(Arrays.asList(newOriginal, newCopy), this.savedRequests);
    assertNull(newOriginal.getPartnerRequest());
    assertTrue(this.locks.isEmpty());
  }
}
