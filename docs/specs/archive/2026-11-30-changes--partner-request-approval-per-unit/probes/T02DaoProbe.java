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

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.cgiar.ccafs.marlo.data.dao.mysql.PartnerRequestMySQLDAO;
import org.cgiar.ccafs.marlo.data.model.PartnerRequest;
import org.cgiar.ccafs.marlo.data.model.ReviewerScope;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.hibernate.resource.jdbc.spi.StatementInspector;

/**
 * CHG-PARTUNIT-001 T02 -- runs the REAL PartnerRequestMySQLDAO.findPendingForReview through a real Hibernate session
 * against the throwaway database and prints, per scope, the ids it returned and the number of SQL statements it
 * issued.  Read-only: the transaction is rolled back.  Credentials are read from the properties file given as the
 * first argument (mysql.user / mysql.password) and are never printed.  Refuses any database other than partunit_probe.
 * Usage: java -cp <marlo-data classes>:<marlo-data dependencies>:<this class dir> T02DaoProbe <marlo-dev.properties>
 */
public class T02DaoProbe implements StatementInspector {

  private static final long serialVersionUID = 1L;
  static final AtomicInteger STATEMENTS = new AtomicInteger();

  @Override
  public String inspect(String sql) {
    STATEMENTS.incrementAndGet();
    return sql;
  }

  private static Set<Long> set(Long... ids) {
    return new HashSet<>(Arrays.asList(ids));
  }

  public static void main(String[] args) throws Exception {
    Properties props = new Properties();
    try (FileInputStream in = new FileInputStream(args[0])) {
      props.load(in);
    }
    Configuration cfg = new Configuration().configure("hibernate.cfg.xml");
    cfg.setProperty("hibernate.connection.driver_class", "com.mysql.cj.jdbc.Driver");
    cfg.setProperty("hibernate.connection.url",
      "jdbc:mysql://localhost:3306/partunit_probe?allowPublicKeyRetrieval=true&useSSL=false");
    cfg.setProperty("hibernate.connection.username", props.getProperty("mysql.user"));
    cfg.setProperty("hibernate.connection.password", props.getProperty("mysql.password"));
    cfg.setProperty("hibernate.current_session_context_class", "thread");
    cfg.setProperty("hibernate.show_sql", "false");
    cfg.setProperty("hibernate.session_factory.statement_inspector", T02DaoProbe.class.getName());
    SessionFactory factory = cfg.buildSessionFactory();
    Session session = factory.getCurrentSession();
    Transaction tx = session.beginTransaction();
    try {
      Object db = session.createSQLQuery("SELECT DATABASE()").uniqueResult();
      if (!"partunit_probe".equals(db)) {
        System.out.println("REFUSED database=" + db);
        System.exit(2);
      }
      PartnerRequestMySQLDAO dao = new PartnerRequestMySQLDAO(factory);
      Map<String, ReviewerScope> scopes = new LinkedHashMap<>();
      scopes.put("any", ReviewerScope.any());
      scopes.put("u45", ReviewerScope.units(set(45L)));
      scopes.put("u47", ReviewerScope.units(set(47L)));
      scopes.put("u45_47", ReviewerScope.units(set(45L, 47L)));
      scopes.put("empty", ReviewerScope.units(Collections.<Long>emptySet()));
      scopes.put("null", null);
      for (Map.Entry<String, ReviewerScope> scope : scopes.entrySet()) {
        STATEMENTS.set(0);
        String result;
        try {
          List<Long> ids = new ArrayList<>();
          for (PartnerRequest request : dao.findPendingForReview(scope.getValue())) {
            ids.add(request.getId());
          }
          result = "ids=" + ids.toString().replace("[", "").replace("]", "").replace(" ", "");
        } catch (IllegalArgumentException e) {
          result = "error=IllegalArgumentException";
        }
        System.out.println("SCOPE " + scope.getKey() + " " + result + " statements=" + STATEMENTS.get());
      }
    } finally {
      tx.rollback();
      factory.close();
    }
  }
}
