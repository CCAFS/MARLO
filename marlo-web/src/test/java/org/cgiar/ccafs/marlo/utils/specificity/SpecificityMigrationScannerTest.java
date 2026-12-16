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

package org.cgiar.ccafs.marlo.utils.specificity;

import org.cgiar.ccafs.marlo.utils.specificity.SpecificityMigrationScanner.Finding;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECGATE-001-T01 (FN-002, FN-003, FN-007): one fixture per insert shape and per fail-closed case (a to o, each
 * a string written from the SQL it contains), plus the five 2026 migrations that carry the shapes people really write
 * (DD-6). The expected keys of the real files were read from the files, not taken from the scanner.
 */
public class SpecificityMigrationScannerTest {

  private static final String COLS = "(global_unit_type_id, `key`, `description`, `format`, default_value, category)";

  private static final String HEAD = "INSERT INTO parameters " + COLS + " ";

  private static void assertKeys(String sql, String... keys) {
    List<Finding> expected = new ArrayList<>();
    for (String key : keys) {
      expected.add(Finding.category2Insert(key));
    }
    assertEquals(expected, SpecificityMigrationScanner.scan(sql));
  }

  private static void assertUnreadable(String sql, String reasonPart) {
    List<Finding> findings = SpecificityMigrationScanner.scan(sql);
    assertEquals(findings.toString(), 1, findings.size());
    assertTrue(findings.toString(), findings.get(0).isUnreadable() && findings.get(0).getReason().contains(reasonPart));
  }

  private static void assertMigration(String name, String... keys) throws IOException {
    Path file = Paths.get("src/main/resources/database/migrations", name);
    assertTrue("the held-out migration is missing: " + file.toAbsolutePath(), Files.exists(file));
    assertKeys(new String(Files.readAllBytes(file), StandardCharsets.UTF_8), keys);
  }

  @Test
  public void caseASingleRowValuesWithQuotedCategory() {
    assertKeys(HEAD + "VALUES (1, 'k_single', 'A description.', 1, 'false', '2');", "k_single");
  }

  @Test
  public void caseAQuotedAndUnquotedCategoryAreBothRead() {
    assertKeys(HEAD + "VALUES (1, 'k_quoted', 'd', 1, 'x', '2'), (1, 'k_bare', 'd', 1, 'x', 2);", "k_quoted", "k_bare");
  }

  @Test
  public void caseBMultiRowValuesYieldsOnlyCategory2Rows() {
    assertKeys(HEAD + "VALUES (1, 'x_one', 'd', 1, 'x', 1), (1, 'x_two', 'd', 1, 'x', 2),"
      + " (1, 'x_three', 'd', 1, 'x', 1);", "x_two");
  }

  @Test
  public void caseBEveryCategory2RowOfAMultiRowInsertIsReported() {
    assertKeys(HEAD + "VALUES (1, 'k_a', 'd', 1, 'x', 2),\n (3, 'k_b', 'd', 1, 'x', 2),\n (4, 'k_c', 'd', 1, 'x', 0);",
      "k_a", "k_b");
  }

  @Test
  public void caseCAnyColumnOrderWithBackticks() {
    assertKeys("INSERT INTO `parameters` (category, `key`, `format`, `description`, global_unit_type_id, default_value)"
      + " VALUES ('2', 'k_reordered', 1, 'd', 1, 'x');", "k_reordered");
  }

  @Test
  public void caseDStringsWithCommasParenthesesAndEscapedQuotes() {
    String sql = HEAD + "VALUES (1, 'it''s_key', 'On, then (check) the user''s list; it doesn''t -- stop # here"
      + " /* ok */ and don\\'t worry', 1, 'x', 2);\n" + HEAD + "VALUES (1, 'after', 'd', 1, 'x', 2);";
    assertKeys(sql, "it's_key", "after");
  }

  @Test
  public void caseEInsertSelectWithFromAndNotExists() {
    assertKeys(HEAD + "SELECT gut.id, 'k_select', 'Domains, comma separated', 4, '', 2 FROM global_unit_types gut"
      + " WHERE gut.id IN (1, 2) AND NOT EXISTS (SELECT 1 FROM parameters p WHERE p.`key` = 'k_select');", "k_select");
  }

  @Test
  public void caseEInsertSelectWithoutFrom() {
    assertKeys(HEAD + "SELECT '1', 'k_nofrom', 'd', '1', 'true', '2'"
      + " WHERE NOT EXISTS (SELECT 1 FROM parameters WHERE `key` = 'k_nofrom');", "k_nofrom");
  }

  @Test
  public void caseFOneRowPerSelectOfAUnion() {
    assertKeys(HEAD + "SELECT 1, 'k_top_a', 'd', 1, 'x', 2 UNION ALL SELECT 1, 'k_top_b', 'd', 1, 'x', 1"
      + " UNION SELECT 1, 'k_top_c', 'd', 1, 'x', '2';", "k_top_a", "k_top_c");
  }

  @Test
  public void caseFUnionInsideADerivedTableIsOneRow() {
    assertKeys(HEAD + "SELECT t.type_id, 'k_derived', 'd', '1', 'true', '2'"
      + " FROM (SELECT '1' AS type_id UNION ALL SELECT '3' UNION ALL SELECT '4') AS t WHERE NOT EXISTS (SELECT 1);",
      "k_derived");
  }

  @Test
  public void caseGCommentedOutInsertsAreIgnored() {
    String insert = "INSERT INTO parameters " + COLS + " VALUES (1, 'k_commented', 'd', 1, 'x', 2);";
    assertKeys("-- disabled; " + insert + "\n# disabled; " + insert + "\n/* disabled;\n" + insert + "\n*/\n"
      + HEAD + "VALUES (1, 'k_real', 'd', 1, 'x', 2); -- don't count this one\n" + HEAD
      + "VALUES (1, 'k_after', 'd', 1, 'x', 2);", "k_real", "k_after");
  }

  @Test
  public void caseHOtherTablesAreIgnored() {
    assertKeys("INSERT INTO custom_parameters (parameter_id, `value`, global_unit_id) SELECT p.id, 'false', g.id"
      + " FROM global_units g INNER JOIN parameters p ON p.global_unit_type_id = g.global_unit_type_id;\n"
      + "INSERT INTO tip_parameters " + COLS + " VALUES (1, 'k_tip', 'd', 1, 'x', 2);\n"
      + "INSERT INTO parameters_x " + COLS + " VALUES (1, 'k_other', 'd', 1, 'x', 2);");
  }

  @Test
  public void caseIDeleteAndHarmlessUpdatesAreIgnored() {
    assertKeys("DELETE FROM parameters WHERE `key` = 'k_gone' AND category = 2;\n"
      + "UPDATE parameters SET description = 'now category = 2, key = 1' WHERE `key` = 'k_x';\n"
      + "UPDATE custom_parameters cp INNER JOIN parameters p ON p.id = cp.parameter_id SET cp.`value` = 'true'"
      + " WHERE p.`key` = 'k_x';\n" + HEAD + "VALUES (1, 'k_one', 'd', 1, 'x', 1);");
  }

  @Test
  public void caseJUpdateThatSetsCategoryIsUnreadable() {
    assertUnreadable("UPDATE parameters SET category = 2 WHERE id = 99;", "UPDATE sets category or key");
    assertUnreadable("UPDATE parameters p SET p.description = 'd', p.category = '2' WHERE p.id = 99;", "UPDATE sets");
    assertUnreadable("UPDATE parameters SET category := 2 WHERE id = 99;", "UPDATE sets category or key");
    assertUnreadable("UPDATE parameters p SET p.description = 'd', p.category:='2' WHERE p.id = 99;", "UPDATE sets");
  }

  @Test
  public void caseKUpdateThatSetsKeyIsUnreadable() {
    assertUnreadable("UPDATE parameters SET `key` = 'x' WHERE id = 99;", "UPDATE sets category or key");
    assertUnreadable("UPDATE parameters SET `key` := 'x' WHERE id = 99;", "UPDATE sets category or key");
  }

  @Test
  public void caseLKeyFromAColumnIsUnreadable() {
    assertUnreadable(HEAD + "SELECT p.global_unit_type_id, p.`key`, 'd', 1, 'x', 2 FROM parameters p;", "key is not");
  }

  @Test
  public void caseMNonLiteralCategoryIsUnreadable() {
    assertUnreadable(HEAD + "VALUES (1, 'k_expr', 'd', 1, 'x', 1 + 1);", "category of 'k_expr'");
    assertUnreadable(HEAD + "SELECT 1, 'k_col', 'd', 1, 'x', c.category FROM parameters c;", "category of 'k_col'");
  }

  @Test
  public void caseNNoColumnListIsUnreadable() {
    assertUnreadable("INSERT INTO parameters VALUES (1, 'k', 'd', 1, 'x', 2);", "no explicit column list");
    assertUnreadable("INSERT INTO parameters SELECT 1, 'k', 'd', 1, 'x', 2;", "no explicit column list");
    assertUnreadable("INSERT INTO parameters (`key`, description) VALUES ('k', 'd');", "lacks key or category");
  }

  @Test
  public void caseOInsertSetFormIsUnreadable() {
    assertUnreadable("INSERT INTO parameters SET `key` = 'k_set', category = 2;", "SET form");
  }

  @Test
  public void casePSchemaQualifiedAndOtherInsertHeadsAreStillRecognised() {
    assertKeys("INSERT INTO marlo.parameters " + COLS + " VALUES (1, 'k_qualified', 'd', 1, 'x', 2);\n"
      + "REPLACE INTO parameters " + COLS + " VALUES (1, 'k_replace', 'd', 1, 'x', 2);\n"
      + "INSERT IGNORE INTO parameters " + COLS + " VALUES (1, 'k_ignore', 'd', 1, 'x', 2);",
      "k_qualified", "k_replace", "k_ignore");
  }

  @Test
  public void caseQOnDuplicateKeyUpdateAfterValuesIsUnreadable() {
    assertUnreadable(HEAD + "VALUES (1, 'k_upsert', 'd', 1, 'x', 1) ON DUPLICATE KEY UPDATE category = 2;",
      "ON DUPLICATE KEY UPDATE");
  }

  @Test
  public void caseQOnDuplicateKeyUpdateAfterSelectFromIsUnreadable() {
    assertUnreadable(HEAD + "SELECT gut.id, 'k_upsert', 'd', 1, 'x', 1 FROM global_unit_types gut WHERE gut.id = 1"
      + " ON DUPLICATE KEY UPDATE category = 2;", "ON DUPLICATE KEY UPDATE");
  }

  @Test
  public void caseQOnDuplicateKeyUpdateAfterSelectWithoutFromIsUnreadableInAnyCaseAndSpacing() {
    assertUnreadable(HEAD + "SELECT 1, 'k_upsert', 'd', 1, 'x', 1 WHERE 1 = 1\n  on duplicate\n  key update"
      + " category = 2;", "ON DUPLICATE KEY UPDATE");
  }

  @Test
  public void caseQOnDuplicateKeyUpdateTextInStringsCommentsAndOtherTablesIsNotFlagged() {
    assertKeys(HEAD + "VALUES (1, 'k_text', 'Never ON DUPLICATE KEY UPDATE here', 1, 'x', 2);"
      + " -- ON DUPLICATE KEY UPDATE\n/* ON DUPLICATE KEY UPDATE */\n"
      + "INSERT INTO custom_parameters (parameter_id, `value`, global_unit_id) VALUES (1, 'true', 1)"
      + " ON DUPLICATE KEY UPDATE `value` = 'true';", "k_text");
  }

  @Test
  public void caseRDynamicSqlInAStringIsUnreadable() {
    assertUnreadable("SET @s = 'INSERT INTO parameters (global_unit_type_id, `key`, category)"
      + " VALUES (1, ''k_dyn'', 2)';\nPREPARE stmt FROM @s;\nEXECUTE stmt;\n"
      + "DEALLOCATE PREPARE stmt;", "string literal");
    assertUnreadable("SET @s = 'REPLACE INTO marlo.parameters (`key`, category) VALUES (''k'', 2)';", "string literal");
    assertUnreadable("SET @s = 'update `parameters` SET category = 2';", "string literal");
  }

  @Test
  public void caseSProcedureBodyAfterDelimiterIsUnreadable() {
    assertUnreadable("DELIMITER $$\nCREATE PROCEDURE add_flag()\nBEGIN\n"
      + "  INSERT INTO parameters " + COLS + " VALUES (1, 'k_proc', 'd', 1, 'x', 2);\nEND$$\nDELIMITER ;",
      "outside its head");
  }

  @Test
  public void caseTWriteInsideAnIfBlockIsUnreadable() {
    assertUnreadable("IF (SELECT COUNT(*) FROM parameters WHERE `key` = 'k') = 0 THEN UPDATE parameters"
      + " SET category = 2 WHERE id = 7;", "outside its head");
  }

  @Test
  public void caseUPrepareForAlterAndReadingMentionsAreNotFlagged() {
    assertKeys("SET @s = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_name = 'parameters') = 0,"
      + " 'ALTER TABLE parameters ADD COLUMN extra INT', 'SELECT 1');\nPREPARE stmt FROM @s;\nEXECUTE stmt;\n"
      + "SET @t = 'UPDATE custom_parameters SET `value` = 1; SELECT id FROM parameters; INSERT INTO tip_parameters"
      + " (`key`) VALUES (1)';");
  }

  // CHG-SPECSECT-001-T10 (MIG-001 to MIG-003): the section of a category 2 row, the UPDATE of a section, and the
  // codes a migration creates. Each expectation is written from the SQL in the string.

  private static final String SCOLS = "(global_unit_type_id, `key`, `description`, `format`, default_value, category,"
    + " section_id)";

  private static final String SHEAD = "INSERT INTO parameters " + SCOLS + " VALUES ";

  private static String values(String section) {
    return SHEAD + "(1, 'k_s', 'd', 1, 'x', 2, " + section + ");";
  }

  private static void assertSectionCodes(String sql, String... codes) {
    List<Finding> expected = new ArrayList<>();
    for (String code : codes) {
      expected.add(Finding.sectionCreated(code));
    }
    assertEquals(expected, SpecificityMigrationScanner.scanSections(sql));
  }

  private static void assertSectionUnreadable(String sql) {
    List<Finding> findings = SpecificityMigrationScanner.scanSections(sql);
    assertEquals(findings.toString(), 1, findings.size());
    assertTrue(findings.toString(), findings.get(0).isUnreadable());
  }

  @Test
  public void caseVSectionByCodeSubSelectIsReadWithOrWithoutAliasAndQuoting() {
    assertEquals(Collections.singletonList(Finding.category2Insert("k_s", "projects")), SpecificityMigrationScanner
      .scan(values("(SELECT id FROM parameter_sections WHERE code = 'projects')")));
    List<Finding> read = SpecificityMigrationScanner.scan(values("(SELECT s.`id` FROM parameter_sections AS s"
      + " WHERE s.`code` = 'oicrs')"));
    assertEquals(Collections.singletonList(Finding.category2Insert("k_s", "oicrs")), read);
    assertEquals(Collections.singletonList(Finding.category2Insert("k_s", "fundingSources")),
      SpecificityMigrationScanner.scan(values("(select id from parameter_sections s where code = 'fundingSources')")));
  }

  @Test
  public void caseWSectionByIdOrAbsentOrNullIsClassified() {
    assertEquals(Collections.singletonList(Finding.category2InsertWithSectionId("k_s")),
      SpecificityMigrationScanner.scan(values("7")));
    assertEquals(Collections.singletonList(Finding.category2InsertWithSectionId("k_s")),
      SpecificityMigrationScanner.scan(values("'7'")));
    assertKeys(values("NULL"), "k_s");
    assertKeys(HEAD + "VALUES (1, 'k_s', 'd', 1, 'x', 2);", "k_s");
  }

  @Test
  public void caseXAnyOtherSectionExpressionIsUnreadable() {
    for (String section : new String[] {"(SELECT id FROM parameter_sections WHERE id = 5)",
      "(SELECT id FROM parameter_sections WHERE name = 'Projects')",
      "(SELECT id FROM parameter_sections WHERE code = 'a' AND is_active = 1)",
      "(SELECT id FROM parameter_sections WHERE code = c.code)", "(SELECT id FROM sections WHERE code = 'a')",
      "(SELECT code FROM parameter_sections WHERE code = 'a')", "s.id", "1 + 1", "(7)"}) {
      assertUnreadable(values(section), "section of 'k_s'");
    }
  }

  @Test
  public void caseYTheSectionOfACategoryOneRowIsNotRead() {
    assertKeys(SHEAD + "(1, 'k_one', 'd', 1, 'x', 1, 7);");
  }

  @Test
  public void caseZSectionInsideAnInsertSelectKeepsItsCode() {
    assertEquals(Collections.singletonList(Finding.category2Insert("k_sel", "home")),
      SpecificityMigrationScanner.scan("INSERT INTO parameters " + SCOLS + " SELECT t.type_id, 'k_sel', 'd', '1', 'x',"
        + " '2', (SELECT id FROM parameter_sections WHERE code = 'home') FROM (SELECT '1' AS type_id UNION ALL"
        + " SELECT '3') AS t WHERE NOT EXISTS (SELECT 1 FROM parameters WHERE `key` = 'k_sel');"));
  }

  @Test
  public void caseAAUpdateThatSetsSectionIdIsASectionUpdateInEveryForm() {
    for (String update : new String[] {"UPDATE parameters SET section_id = 3 WHERE id = 9;",
      "UPDATE parameters p SET p.description = 'd', p.section_id := NULL WHERE p.id = 9;",
      "UPDATE parameters p JOIN parameter_sections s ON s.code = 'home' SET p.section_id = s.id WHERE p.id = 9;",
      "UPDATE `parameters` SET `section_id` = (SELECT id FROM parameter_sections WHERE code = 'home');"}) {
      assertEquals(update, Collections.singletonList(Finding.sectionUpdate(null)),
        SpecificityMigrationScanner.scan(update));
    }
    assertKeys("UPDATE parameter_sections SET sort_order = 2 WHERE code = 'home';\n"
      + "UPDATE parameters SET description = 'section_id = 3' WHERE id = 9;");
  }

  @Test
  public void caseABSectionCodesFromValuesAndFromSelectListLiterals() {
    String head = "INSERT INTO parameter_sections (code, name, sort_order) ";
    assertSectionCodes(head + "VALUES ('a', 'A', 1), ('b', 'B', 2);", "a", "b");
    assertSectionCodes(head + "SELECT 'c', 'C', 3 WHERE NOT EXISTS (SELECT 1 FROM parameter_sections);", "c");
    assertSectionCodes("INSERT INTO marlo.parameter_sections (sort_order, name, `code`) VALUES (1, 'D', 'd');", "d");
    assertSectionCodes(head + "SELECT 'e', 'E', 1 UNION ALL SELECT 'f', 'F', 2;", "e", "f");
  }

  @Test
  public void caseACSectionCodesFromADerivedTableAndTheirPositions() {
    String seed = "INSERT INTO parameter_sections (code, name, sort_order) SELECT v.code, v.name, v.sort_order"
      + " FROM (SELECT 'g' AS code, 'G' AS name, 1 AS sort_order) v WHERE NOT EXISTS (SELECT 1 FROM x ps WHERE"
      + " ps.code = v.code);";
    assertSectionCodes(seed, "g");
    assertSectionCodes("INSERT INTO parameter_sections (name, code) SELECT x.n, x.c FROM (SELECT 'H' AS n, 'h' AS c"
      + " UNION ALL SELECT 'I', 'i') AS x;", "h", "i");
    List<Finding> found =
      SpecificityMigrationScanner.scanSections("SELECT 1;\n" + seed + "\n" + seed.replace("'g'", "'j'"));
    assertEquals(Arrays.asList(1, 2), Arrays.asList(found.get(0).getPosition(), found.get(1).getPosition()));
  }

  @Test
  public void caseADSectionInsertsTheScannerCannotReadAreUnreadable() {
    assertSectionUnreadable("INSERT INTO parameter_sections VALUES (1, 'a', 'A', 1);");
    assertSectionUnreadable("INSERT INTO parameter_sections (name, sort_order) VALUES ('A', 1);");
    assertSectionUnreadable("INSERT INTO parameter_sections (code) VALUES (UPPER('a'));");
    assertSectionUnreadable("INSERT INTO parameter_sections (code) SELECT s.code FROM sections s;");
    assertSectionUnreadable("INSERT INTO parameter_sections (code, name) VALUES ('a', 'A') ON DUPLICATE KEY UPDATE"
      + " name = 'B';");
    assertSectionUnreadable("INSERT INTO parameter_sections (code, name) VALUES ('a');");
    assertSectionUnreadable("INSERT INTO parameter_sections (code) SELECT v.code FROM (SELECT UPPER('a') AS code) v;");
    assertSectionUnreadable("INSERT INTO parameter_sections (code) SELECT w.code FROM (SELECT 'a' AS code) v;");
  }

  @Test
  public void caseAEOtherTablesAndCommentedSectionInsertsCreateNoCode() {
    assertSectionCodes("-- INSERT INTO parameter_sections (code) VALUES ('a');\n"
      + "INSERT INTO parameter_section_history (event) VALUES ('x');\n"
      + "INSERT INTO parameters " + COLS + " VALUES (1, 'k', 'd', 1, 'x', 2);");
  }

  // Held-out real files (DD-6). Keys read from each file: every insert into parameters is category 2 or '2'.

  @Test
  public void realAddEmailOtpLogin() throws IOException {
    assertMigration("V2_6_0_20261009_1025__AddEmailOtpLogin.sql", "crp_otp_allowed_email_domains");
  }

  @Test
  public void realAddPasswordLoginSwitchIgnoresTheTwoDescriptionUpdates() throws IOException {
    assertMigration("V2_6_0_20261016_1525__AddPasswordLoginSwitch.sql", "system_password_login_active");
  }

  @Test
  public void realAddPartnerRequestsToClarisaSpecificity() throws IOException {
    assertMigration("V2_6_0_20261120_1306__AddPartnerRequestsToClarisaSpecificity.sql", "partner_requests_to_clarisa");
  }

  @Test
  public void realAddLocalPdfReportEngineSpecificityHasOneInsertPerGlobalUnitType() throws IOException {
    assertMigration("V2_6_0_20261120_2222__AddLocalPdfReportEngineSpecificity.sql", "local_pdf_report_engine_active",
      "local_pdf_report_engine_active", "local_pdf_report_engine_active");
  }

  @Test
  public void realCreateOicrAlignmentSpecificities() throws IOException {
    assertMigration("V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql", "oicr_alliance_alignment_active",
      "oicr_cross_cutting_alignment_active");
  }
}
