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

import org.cgiar.ccafs.marlo.data.dao.mysql.InstitutionLocationMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.InstitutionMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.InstitutionTypeMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.LocElementMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.PartnerRequestMySQLDAO;
import org.cgiar.ccafs.marlo.data.manager.impl.PartnerRequestManagerImpl;
import org.cgiar.ccafs.marlo.data.model.Institution;
import org.cgiar.ccafs.marlo.data.model.PartnerRequestOutcome;
import org.cgiar.ccafs.marlo.data.model.ReviewerScope;
import org.cgiar.ccafs.marlo.data.model.User;

import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Properties;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;

/**
 * CHG-PARTUNIT-001 /akili-test G5 -- the filters of the duplicate guard's HQL on the real database. For each request id
 * it runs the REAL PartnerRequestManagerImpl.acceptPartnerRequest (real DAOs, compiled marlo-data classes, one
 * Hibernate session and transaction per request) and ROLLS THE TRANSACTION BACK, so an accepted request writes
 * nothing that outlives the call: only the outcome is reported. It also prints what the real InstitutionMySQLDAO
 * findActiveHeadquarteredIn returns for the country, so the filter that dropped a row is visible.
 * Usage: java -cp ... G5DaoProbe <marlo-dev.properties> <user id> <country id> <request id>...
 * Credentials come from the properties file (mysql.user / mysql.password) and are never printed. Refuses any database
 * other than partunit_probe.
 */
public class G5DaoProbe {

  // The probe reports on standard output, as a command line tool does.
  private static final PrintStream OUT = new PrintStream(new FileOutputStream(FileDescriptor.out), true);

  public static void main(String[] args) throws Exception {
    Properties props = new Properties();
    try (FileInputStream in = new FileInputStream(args[0])) {
      props.load(in);
    }
    final long userId = Long.parseLong(args[1]);
    final long countryId = Long.parseLong(args[2]);
    Configuration cfg = new Configuration().configure("hibernate.cfg.xml");
    cfg.setProperty("hibernate.dialect", "org.hibernate.dialect.MySQL8Dialect");
    cfg.setProperty("hibernate.connection.driver_class", "com.mysql.cj.jdbc.Driver");
    cfg.setProperty("hibernate.connection.url", "jdbc:mysql://localhost:3306/partunit_probe"
      + "?allowPublicKeyRetrieval=true&useSSL=false&autoReconnect=true&useServerPrepStmts=true&cachePrepStmts=true");
    cfg.setProperty("hibernate.connection.username", props.getProperty("mysql.user"));
    cfg.setProperty("hibernate.connection.password", props.getProperty("mysql.password"));
    cfg.setProperty("hibernate.current_session_context_class", "thread");
    cfg.setProperty("hibernate.show_sql", "false");
    final SessionFactory factory = cfg.buildSessionFactory();
    try {
      Session check = factory.getCurrentSession();
      Transaction checkTx = check.beginTransaction();
      Object db = check.createSQLQuery("SELECT DATABASE()").uniqueResult();
      if (!"partunit_probe".equals(db)) {
        OUT.println("REFUSED database=" + db);
        System.exit(2);
      }
      InstitutionMySQLDAO institutionDAO = new InstitutionMySQLDAO(factory);
      List<Institution> candidates = institutionDAO.findActiveHeadquarteredIn(countryId);
      StringBuilder ids = new StringBuilder();
      for (Institution candidate : candidates) {
        ids.append(candidate.getId()).append(',');
      }
      OUT.println("CANDIDATES country=" + countryId + " ids=," + ids);
      checkTx.rollback();

      PartnerRequestManagerImpl manager = new PartnerRequestManagerImpl(new PartnerRequestMySQLDAO(factory),
        institutionDAO, new InstitutionLocationMySQLDAO(factory), new InstitutionTypeMySQLDAO(factory),
        new LocElementMySQLDAO(factory));
      User approver = new User();
      approver.setId(userId);
      for (int i = 3; i < args.length; i++) {
        long requestId = Long.parseLong(args[i]);
        Session session = factory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
          PartnerRequestOutcome outcome = manager.acceptPartnerRequest(requestId, approver, ReviewerScope.any());
          Long matched = outcome.getInstitution() == null ? null : outcome.getInstitution().getId();
          OUT.println("OUTCOME request=" + requestId + " status=" + outcome.getStatus() + " institution=" + matched);
        } catch (RuntimeException e) {
          OUT.println("OUTCOME request=" + requestId + " error=" + e.getClass().getSimpleName());
        } finally {
          // Nothing an accept wrote survives: the probe observes the decision, not its effect.
          tx.rollback();
        }
      }
    } finally {
      factory.close();
    }
  }
}
