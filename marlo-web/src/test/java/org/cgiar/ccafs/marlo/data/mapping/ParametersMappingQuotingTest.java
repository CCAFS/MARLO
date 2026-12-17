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


package org.cgiar.ccafs.marlo.data.mapping;

import org.cgiar.ccafs.marlo.data.model.Parameter;
import org.cgiar.ccafs.marlo.data.model.ParameterSection;
import org.cgiar.ccafs.marlo.data.model.ParameterSectionHistory;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.persister.entity.AbstractEntityPersister;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECSECT-001-T07: {@code parameters.key} is a MySQL reserved word. {@code Parameters.hbm.xml} mapped it
 * unquoted, so Hibernate emitted {@code update parameters set key=?, ...} and MySQL rejected the statement
 * (HTTP 500 on the first section reassignment). Selects survived only because Hibernate alias-qualifies them
 * ({@code parameters0_.key}). The test builds the real mappings (the same {@code hibernate.cfg.xml} the application
 * uses) with no database, and reads the SQL Hibernate generates for the entities this spec writes.
 */
public class ParametersMappingQuotingTest {

  /** The subset of MySQL reserved words that could plausibly name a column in this schema. */
  private static final Set<String> RESERVED = new HashSet<String>(Arrays.asList("key", "keys", "order", "group",
    "index", "condition", "desc", "range", "rank", "read", "write", "procedure", "usage", "grant", "check", "match",
    "option", "primary", "references", "regexp", "rows"));

  private static SessionFactory sessionFactory;

  @BeforeClass
  public static void buildSessionFactory() {
    StandardServiceRegistry registry =
      new StandardServiceRegistryBuilder().configure("hibernate.cfg.xml").applySetting("hibernate.show_sql", "false")
        .applySetting("hibernate.dialect", "org.hibernate.dialect.MySQLDialect")
        .applySetting("hibernate.temp.use_jdbc_metadata_defaults", "false")
        .applySetting("hibernate.cache.use_second_level_cache", "false")
        .applySetting("hibernate.cache.use_query_cache", "false").build();
    Metadata metadata = new MetadataSources(registry).buildMetadata();
    sessionFactory = metadata.buildSessionFactory();
  }

  @AfterClass
  public static void closeSessionFactory() {
    if (sessionFactory != null) {
      sessionFactory.close();
    }
  }

  private static AbstractEntityPersister persister(Class<?> entity) {
    SessionFactoryImplementor implementor = sessionFactory.unwrap(SessionFactoryImplementor.class);
    AbstractEntityPersister persister = (AbstractEntityPersister) implementor.getMetamodel().entityPersister(entity);
    assertNotNull(persister);
    return persister;
  }

  @Test
  public void everyWrittenColumnOfTheSectionEntitiesIsQuotedWhenReserved() {
    for (Class<?> entity : new Class<?>[] {Parameter.class, ParameterSection.class, ParameterSectionHistory.class}) {
      AbstractEntityPersister persister = persister(entity);
      for (String sql : persister.getSQLInsertStrings()) {
        this.assertNoBareReservedColumn(entity, sql);
      }
      for (String sql : persister.getSQLUpdateStrings()) {
        this.assertNoBareReservedColumn(entity, sql);
      }
    }
  }

  @Test
  public void parameterInsertQuotesTheKeyColumn() {
    String[] inserts = persister(Parameter.class).getSQLInsertStrings();
    assertEquals(1, inserts.length);
    assertTrue("INSERT must quote the reserved column: " + inserts[0], inserts[0].contains("`key`"));
  }

  @Test
  public void parameterUpdateQuotesTheKeyColumn() {
    String[] updates = persister(Parameter.class).getSQLUpdateStrings();
    assertEquals(1, updates.length);
    assertTrue("UPDATE must quote the reserved column: " + updates[0], updates[0].contains("`key`=?"));
    assertFalse("UPDATE must not carry a bare key column: " + updates[0], updates[0].matches(".*[ ,]key=.*"));
  }

  private void assertNoBareReservedColumn(Class<?> entity, String sql) {
    // Only the column list of the write statements matters: the part before "where" for UPDATE, before "values" for
    // INSERT.
    String lower = sql.toLowerCase();
    int cut = lower.indexOf(" where ");
    if (cut < 0) {
      cut = lower.indexOf(" values ");
    }
    String columns = cut < 0 ? lower : lower.substring(0, cut);
    for (String token : columns.split("[^a-z0-9_`]+")) {
      assertFalse(entity.getSimpleName() + " writes the reserved word '" + token + "' unquoted: " + sql,
        RESERVED.contains(token));
    }
  }
}
