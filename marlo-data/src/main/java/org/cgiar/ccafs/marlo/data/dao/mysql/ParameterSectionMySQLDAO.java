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

import org.cgiar.ccafs.marlo.data.dao.ParameterSectionDAO;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Named;

import org.hibernate.SessionFactory;
import org.hibernate.query.Query;

@Named
public class ParameterSectionMySQLDAO extends AbstractMarloDAO<ParameterSection, Long> implements ParameterSectionDAO {

  @Inject
  public ParameterSectionMySQLDAO(SessionFactory sessionFactory) {
    super(sessionFactory);
  }

  @Override
  public ParameterSection find(long id) {
    return super.find(ParameterSection.class, id);
  }

  @Override
  public List<ParameterSection> findAll() {
    String query = "from " + ParameterSection.class.getName() + " order by sortOrder, id";
    return super.findAll(query);
  }

  @Override
  public ParameterSection findByCode(String code) {
    String queryString = "SELECT s FROM ParameterSection s WHERE s.code = :code";
    Query<ParameterSection> query =
      this.getSessionFactory().getCurrentSession().createQuery(queryString, ParameterSection.class);
    query.setParameter("code", code);
    List<ParameterSection> list = super.findAll(query);
    if (!list.isEmpty()) {
      return list.get(0);
    }
    return null;
  }

  @Override
  public ParameterSection save(ParameterSection section) {
    if (section.getId() == null) {
      super.saveEntity(section);
    } else {
      section = super.update(section);
    }
    return section;
  }

}
