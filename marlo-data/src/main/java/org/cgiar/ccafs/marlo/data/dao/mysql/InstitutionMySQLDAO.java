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

import org.cgiar.ccafs.marlo.data.dao.InstitutionDAO;
import org.cgiar.ccafs.marlo.data.model.Institution;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Named;

import org.hibernate.LockMode;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;


/**
 * @author Hermes Jiménez - CIAT/CCAFS
 */
@Named
public class InstitutionMySQLDAO extends AbstractMarloDAO<Institution, Long> implements InstitutionDAO {


  @Inject
  public InstitutionMySQLDAO(SessionFactory sessionFactory) {
    super(sessionFactory);
  }

  @Override
  public void deleteInstitution(long institutionId) {
    Institution institution = this.find(institutionId);
    super.delete(institution);
  }

  @Override
  public boolean existInstitution(long institutionId) {
    Institution institution = this.find(institutionId);
    if (institution == null) {
      return false;
    }
    return true;
  }

  @Override
  public Institution find(long id) {
    return super.find(Institution.class, id);
  }

  @Override
  public Institution findActive(long id) {
    StringBuilder query = new StringBuilder();
    query.append("SELECT i.id AS id FROM institutions i WHERE i.id = ");
    query.append(id);
    query.append(" AND i.is_active = 1");

    List<Map<String, Object>> result = super.findCustomQuery(query.toString());
    if (result == null || result.isEmpty()) {
      return null;
    }
    return this.find(id);
  }

  @Override
  public List<Institution> findActiveHeadquarteredIn(long locElementId) {
    // One statement over both tables, no subquery and no DISTINCT: the lock clause of the dialect ("for share") is
    // appended to the whole statement, so every row read is the latest committed one and is share-locked (P-18, J-15).
    String hql = "select i from InstitutionLocation l join l.institution i where l.locElement.id = :locElementId"
      + " and l.headquater = true and i.active = true";
    Query<Institution> query = this.getSessionFactory().getCurrentSession().createQuery(hql, Institution.class);
    query.setParameter("locElementId", locElementId);
    query.setLockMode("i", LockMode.PESSIMISTIC_READ);
    return query.list();
  }

  @Override
  public List<Institution> findAll() {
    String query = "from " + Institution.class.getName() + " where is_active=1";
    List<Institution> list = super.findAll(query);
    return list;
  }

  @Override

  public List<Institution> findPPAInstitutions(long crpID) {
    StringBuilder query = new StringBuilder();
    query.append(
      "select DISTINCT(inst.id) from institutions inst INNER JOIN crp_ppa_partners ppa on ppa.institution_id=inst.id");
    query.append(" where ppa.global_unit_id=");
    query.append(crpID);
    query.append("  and ppa.is_active=1");
    List<Institution> institutions = new ArrayList<>();
    List<Map<String, Object>> queryValue = super.findCustomQuery(query.toString());
    for (Map<String, Object> map : queryValue) {
      institutions.add(this.find(Long.parseLong(map.get("id").toString())));
    }
    return institutions;
  }

  @Override
  public int getQuantityInstitutionByCrpAndPhase(long institutionId, long phaseId, long crpId) {
    StringBuilder query = new StringBuilder();
    query.append("SELECT count(*) as count from crp_ppa_partners cpp ");
    query.append(" where institution_id =" + institutionId);
    query.append(" and id_phase =" + phaseId);
    query.append(" and global_unit_id =" + crpId);


    List<Map<String, Object>> rList = super.findCustomQuery(query.toString());
    int institution = 0;

    if (rList != null) {
      for (Map<String, Object> map : rList) {
        institution = Integer.parseInt(map.get("count").toString());
      }
    }

    return institution;
  }

  @Override
  public Institution save(Institution institution) {

    if (institution.getId() == null) {
      super.saveEntity(institution);
    } else {
      institution = super.update(institution);
    }
    return institution;
  }

  @Override
  public List<Institution> searchInstitution(String searchValue, int ppaPartner, int onlyPPA, long crpID) {
    StringBuilder query = new StringBuilder();
    query.append("select distinct i from Institution i left join fetch i.institutionType it where ");
    query.append("i.active = true and ");
    query.append("(i.name like concat('%', :institutionName, '%') ");
    query.append("or i.acronym like concat('%', :institutionName, '%') ");
    query.append("or i.websiteLink like concat('%', :institutionName, '%')) ");

    if (onlyPPA == 1) {
      query.append("and exists (select 1 from CrpPpaPartner cpp ");
      query.append("where cpp.institution = i and cpp.active = true and cpp.crp.id = :crpID) ");
    } else if (ppaPartner == 0) {
      query.append("and not exists (select 1 from CrpPpaPartner cpp ");
      query.append("where cpp.institution = i and cpp.active = true and cpp.crp.id = :crpID) ");
    }

    query.append("order by (case when i.name like concat(:institutionName, '%') then 0 ");
    query.append("when i.name like concat('% %', :institutionName, '% %') then 3 ");
    query.append("when i.name like concat('%', :institutionName) then 6 ");
    query.append("when i.acronym like concat(:institutionName, '%') then 1 ");
    query.append("when i.acronym like concat('% %', :institutionName, '% %') then 4 ");
    query.append("when i.acronym like concat('%', :institutionName) then 7 ");
    query.append("when i.websiteLink like concat(:institutionName, '%') then 2 ");
    query.append("when i.websiteLink like concat('% %', :institutionName, '% %') then 5 ");
    query.append("when i.websiteLink like concat('%', :institutionName) then 8 ");
    query.append("else 12 end), i.name, i.acronym, i.websiteLink");

    Query<Institution> createQuery =
      this.getSessionFactory().getCurrentSession().createQuery(query.toString(), Institution.class);
    createQuery.setParameter("institutionName", searchValue);

    if (onlyPPA == 1 || ppaPartner == 0) {
      createQuery.setParameter("crpID", crpID);
    }

    createQuery.setMaxResults(100);
    return super.findAll(createQuery);
  }

}
