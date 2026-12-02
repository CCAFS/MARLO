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

import org.cgiar.ccafs.marlo.data.dao.InstitutionDAO;
import org.cgiar.ccafs.marlo.data.dao.LocElementDAO;
import org.cgiar.ccafs.marlo.data.dao.PartnerRequestDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.InstitutionLocationMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.InstitutionMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.InstitutionTypeMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.LocElementMySQLDAO;
import org.cgiar.ccafs.marlo.data.dao.mysql.PartnerRequestMySQLDAO;
import org.cgiar.ccafs.marlo.data.manager.impl.PartnerRequestManagerImpl;
import org.cgiar.ccafs.marlo.data.model.PartnerRequestOutcome;
import org.cgiar.ccafs.marlo.data.model.ReviewerScope;
import org.cgiar.ccafs.marlo.data.model.User;

import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.hibernate.resource.jdbc.spi.StatementInspector;

/**
 * CHG-PARTUNIT-001 T03 -- two concurrent accepts through the REAL PartnerRequestManagerImpl.acceptPartnerRequest, the
 * real DAOs and two separate Hibernate sessions / transactions (one per thread) against the throwaway database.
 * Nothing of the design 7.3 sequence is re-implemented here: the manager runs it (lock the request copy, lock the
 * country, locking read of the headquartered institutions, insert the institution and its headquarters).
 * The DAO calls are wrapped only to log timestamps and, after the guard read, to hold each session at a barrier for at
 * most {@code BARRIER_MS} so that both sessions have read before either writes when the code allows it.
 * Usage: java -cp ... T03DaoProbe <marlo-dev.properties> <user id> <request id A> <request id B>
 * Credentials come from the properties file (mysql.user / mysql.password) and are never printed. Refuses any database
 * other than partunit_probe.
 */
public class T03DaoProbe implements StatementInspector {

  private static final long serialVersionUID = 1L;
  private static final long BARRIER_MS = 3000;
  // The probe reports on standard output, as a command line tool does; the project rule against System.out is for the
  // application, so the stream is opened on the file descriptor.
  private static final PrintStream OUT = new PrintStream(new FileOutputStream(FileDescriptor.out), true);
  private static final SimpleDateFormat CLOCK = new SimpleDateFormat("HH:mm:ss.SSS");
  private static final List<String> SQL = new ArrayList<>();
  private static final CyclicBarrier BARRIER = new CyclicBarrier(2);

  @Override
  public String inspect(String sql) {
    String lower = sql.toLowerCase();
    boolean guardRead = lower.contains("institutions_locations") && lower.contains("select");
    boolean countryLock = lower.contains("from loc_elements") && lower.contains("for update");
    if (guardRead || countryLock) {
      synchronized (SQL) {
        SQL.add(Thread.currentThread().getName() + " " + sql);
      }
    }
    return sql;
  }

  private static synchronized void log(String event) {
    OUT.println("EVENT " + CLOCK.format(new Date()) + " " + Thread.currentThread().getName() + " " + event);
  }

  private static Object call(Object target, java.lang.reflect.Method method, Object[] args) throws Throwable {
    try {
      return method.invoke(target, args);
    } catch (InvocationTargetException e) {
      throw e.getCause();
    }
  }

  private static <T> T wrap(Class<T> type, T target, String guardedMethod) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> {
      String name = method.getName();
      if (name.equals(guardedMethod)) {
        log(name + " start arg=" + args[0]);
        Object result = call(target, method, args);
        log(name + " done" + (result instanceof List ? " rows=" + ((List<?>) result).size() : ""));
        if (name.equals("findActiveHeadquarteredIn")) {
          try {
            BARRIER.await(BARRIER_MS, TimeUnit.MILLISECONDS);
            log("barrier passed: both sessions have read before either writes");
          } catch (TimeoutException e) {
            log("barrier timeout after " + BARRIER_MS + " ms: the other session is not at the barrier");
          } catch (java.util.concurrent.BrokenBarrierException e) {
            log("barrier broken: the other session did not reach it");
          }
        }
        return result;
      }
      return call(target, method, args);
    }));
  }

  public static void main(String[] args) throws Exception {
    Properties props = new Properties();
    try (FileInputStream in = new FileInputStream(args[0])) {
      props.load(in);
    }
    final long userId = Long.parseLong(args[1]);
    final long[] requests = {Long.parseLong(args[2]), Long.parseLong(args[3])};
    Configuration cfg = new Configuration().configure("hibernate.cfg.xml");
    // The dialect the application applies after hibernate.cfg.xml (MarloDatabaseConfiguration.hibernateProperties).
    cfg.setProperty("hibernate.dialect", "org.hibernate.dialect.MySQL8Dialect");
    cfg.setProperty("hibernate.connection.driver_class", "com.mysql.cj.jdbc.Driver");
    cfg.setProperty("hibernate.connection.url", "jdbc:mysql://localhost:3306/partunit_probe"
      + "?allowPublicKeyRetrieval=true&useSSL=false&autoReconnect=true&useServerPrepStmts=true&cachePrepStmts=true");
    cfg.setProperty("hibernate.connection.username", props.getProperty("mysql.user"));
    cfg.setProperty("hibernate.connection.password", props.getProperty("mysql.password"));
    cfg.setProperty("hibernate.current_session_context_class", "thread");
    cfg.setProperty("hibernate.show_sql", "false");
    cfg.setProperty("hibernate.session_factory.statement_inspector", T03DaoProbe.class.getName());
    final SessionFactory factory = cfg.buildSessionFactory();
    try {
      Session check = factory.getCurrentSession();
      Transaction checkTx = check.beginTransaction();
      Object db = check.createSQLQuery("SELECT DATABASE()").uniqueResult();
      if (!"partunit_probe".equals(db)) {
        OUT.println("REFUSED database=" + db);
        System.exit(2);
      }
      OUT.println("ISOLATION " + check.createSQLQuery("SELECT @@transaction_isolation").uniqueResult()
        + " dialect=" + ((org.hibernate.engine.spi.SessionFactoryImplementor) factory).getJdbcServices().getDialect()
          .getClass().getSimpleName());
      checkTx.rollback();

      final PartnerRequestManagerImpl manager = new PartnerRequestManagerImpl(
        wrap(PartnerRequestDAO.class, new PartnerRequestMySQLDAO(factory), "findForUpdate"),
        wrap(InstitutionDAO.class, new InstitutionMySQLDAO(factory), "findActiveHeadquarteredIn"),
        new InstitutionLocationMySQLDAO(factory), new InstitutionTypeMySQLDAO(factory),
        wrap(LocElementDAO.class, new LocElementMySQLDAO(factory), "lockForUpdate"));
      final User approver = new User();
      approver.setId(userId);
      final CountDownLatch start = new CountDownLatch(1);
      final List<String> results = new ArrayList<>();
      List<Thread> threads = new ArrayList<>();
      for (int i = 0; i < 2; i++) {
        final long requestId = requests[i];
        Thread thread = new Thread(() -> {
          Session session = factory.getCurrentSession();
          Transaction tx = session.beginTransaction();
          try {
            start.await();
            log("transaction begin request=" + requestId);
            PartnerRequestOutcome outcome = manager.acceptPartnerRequest(requestId, approver, ReviewerScope.any());
            Long matched = outcome.getInstitution() == null ? null : outcome.getInstitution().getId();
            log("accept returned status=" + outcome.getStatus() + " institution=" + matched);
            tx.commit();
            log("commit done");
            synchronized (results) {
              results.add("OUTCOME " + Thread.currentThread().getName() + " request=" + requestId + " status="
                + outcome.getStatus() + " institution=" + matched);
            }
          } catch (Throwable t) {
            log("failed " + t.getClass().getName());
            try {
              tx.rollback();
            } catch (RuntimeException e) {
              log("rollback failed " + e.getClass().getSimpleName());
            }
            synchronized (results) {
              results.add("OUTCOME " + Thread.currentThread().getName() + " request=" + requestId + " error="
                + t.getClass().getSimpleName());
            }
          }
        }, "S" + (i + 1));
        threads.add(thread);
        thread.start();
      }
      start.countDown();
      for (Thread thread : threads) {
        thread.join();
      }
      for (String result : results) {
        OUT.println(result);
      }
      synchronized (SQL) {
        for (String sql : SQL) {
          OUT.println("SQL " + sql.replace("\n", " "));
        }
      }
    } finally {
      factory.close();
    }
  }
}
