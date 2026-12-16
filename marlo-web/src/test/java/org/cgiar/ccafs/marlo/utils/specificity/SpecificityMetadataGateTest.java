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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECGATE-001-T02 (FN-001, FN-002, FN-004 to FN-006, NF-001, NF-002) and CHG-SPECSECT-001-T10 (MIG-001 to
 * MIG-005): every category 2 row a gated migration inserts into {@code parameters} needs an effects entry in the real
 * {@code specificity-metadata.json} and a section set by the code of an earlier-created section. The real run reads
 * the real folder and file; cases A to I and the AC-008 cases run the same gate on a {@link TemporaryFolder}.
 */
public class SpecificityMetadataGateTest {

  /** Migrations at or before this one are not read. Move it forward only in a reviewed change. */
  private static final String BASELINE = "V2_6_0_20261215_1512__SeedParameterSections.sql";

  /** The baseline before the sections spec (I-8): only the DDL and the seed may lie between it and BASELINE. */
  private static final String OLD_BASELINE = "V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql";

  private static final String SECTIONS_DDL = "V2_6_0_20261215_1502__CreateParameterSections.sql";

  /** Gated migrations skipped on purpose: file name to the reason. Every entry needs a reason. */
  private static final Map<String, String> EXEMPTIONS = Collections.emptyMap();

  private static final Path MIGRATIONS = Paths.get("src/main/resources/database/migrations");

  private static final Path REAL_JSON = Paths.get("src/main/resources/specificities/specificity-metadata.json");

  private static final String BASE = "V2_6_0_20260101_0000__Baseline.sql";

  private static final String GATED = "V2_6_0_20260102_0000__Gated.sql";

  private static final String INSERT = "INSERT INTO parameters (global_unit_type_id, `key`, `description`, `format`,"
    + " default_value, category, section_id) VALUES ";

  /** The section sub-select MIG-001 requires, on the code created by {@link #SECTIONS}. */
  private static final String SEC = "(SELECT id FROM parameter_sections WHERE code = 'projects')";

  /** A migration that creates the section code {@code projects}, in the shape the seed uses. */
  private static final String SECTIONS = "INSERT INTO parameter_sections (code, name, sort_order)"
    + " SELECT v.code, v.name, v.sort_order FROM (SELECT 'projects' AS code, 'Projects' AS name, 1 AS sort_order) v"
    + " WHERE NOT EXISTS (SELECT 1 FROM parameter_sections ps WHERE ps.code = v.code);";

  private static final String LATER = "V2_6_0_20260103_0000__Later.sql";

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  private static Set<String> keys(String... keys) {
    return new HashSet<>(Arrays.asList(keys));
  }

  private static Map<String, List<String>> declaring(Set<String> keys) {
    Map<String, List<String>> declared = new LinkedHashMap<>();
    for (String key : keys) {
      declared.put(key, Collections.singletonList("screen"));
    }
    return declared;
  }

  /** The real metadata file, read here until the file is removed (CHG-SPECSIMP-001 T03). */
  private static JsonNode realMetadata() throws IOException {
    try (InputStream in = Files.newInputStream(REAL_JSON)) {
      return new ObjectMapper().readTree(in);
    }
  }

  private static List<String> texts(JsonNode array) {
    List<String> values = new ArrayList<>();
    for (JsonNode item : array) {
      values.add(item.asText());
    }
    return values;
  }

  /** The allowed effect codes of the real metadata. */
  private static Set<String> realEffects(JsonNode metadata) {
    return new LinkedHashSet<>(texts(metadata.path("effects")));
  }

  /** The declared effects of the real metadata, key by key, unknown values included. */
  private static Map<String, List<String>> realDeclared(JsonNode metadata) {
    Map<String, List<String>> declared = new LinkedHashMap<>();
    Iterator<Map.Entry<String, JsonNode>> fields = metadata.path("specificities").fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      declared.put(field.getKey(), texts(field.getValue().path("effects")));
    }
    return declared;
  }

  private static Set<String> codes(String sql) {
    Set<String> codes = new LinkedHashSet<>();
    for (SpecificityMigrationScanner.Finding finding : SpecificityMigrationScanner.scanSections(sql)) {
      assertTrue(finding.toString(), finding.isSectionCreated());
      codes.add(finding.getSectionCode());
    }
    return codes;
  }

  private static void assertOneFailure(List<String> failures, String... parts) {
    assertEquals(failures.toString(), 1, failures.size());
    for (String part : parts) {
      assertTrue(failures.toString() + " should contain " + part, failures.get(0).contains(part));
    }
  }

  private void write(String name, String sql) throws IOException {
    Files.write(folder.getRoot().toPath().resolve(name), sql.getBytes(StandardCharsets.UTF_8));
  }

  private static List<String> gateIn(Path path, String baseline, Map<String, String> exemptions, Set<String> keys)
    throws IOException {
    return SpecificityMigrationScanner.gate(path, baseline, exemptions, declaring(keys),
      Collections.singleton("screen"));
  }

  private List<String> gate(Set<String> keys) throws IOException {
    return gate(Collections.<String, String>emptyMap(), keys);
  }

  private List<String> gate(Map<String, String> exemptions, Set<String> keys) throws IOException {
    return gateIn(folder.getRoot().toPath(), BASE, exemptions, keys);
  }

  @Test
  public void realRunPassesOnTheRealFolderAndTheRealMetadata() throws IOException {
    JsonNode metadata = realMetadata();
    assertFalse("the real metadata file has no specificities", realDeclared(metadata).isEmpty());
    assertTrue("the baseline is not in " + MIGRATIONS.toAbsolutePath(), Files.exists(MIGRATIONS.resolve(BASELINE)));
    assertEquals(Collections.<String>emptyList(), SpecificityMigrationScanner.gate(MIGRATIONS, BASELINE, EXEMPTIONS,
      realDeclared(metadata), realEffects(metadata)));
  }

  /** I-8: a migration merged from staging between the old baseline and the seed would otherwise go ungated. */
  @Test
  public void onlyTheSectionsDdlAndTheSeedLieBetweenTheOldBaselineAndTheSeed() throws IOException {
    List<String> after = SpecificityMigrationScanner.gatedFiles(MIGRATIONS, OLD_BASELINE);
    assertTrue(BASELINE + " is not after " + OLD_BASELINE, after.contains(BASELINE));
    assertEquals(Arrays.asList(SECTIONS_DDL, BASELINE), after.subList(0, after.indexOf(BASELINE) + 1));
  }

  /** The seed is the one file allowed to move sections (MIG-002), and only because it is the baseline. */
  @Test
  public void theSeedWouldFailTheGateWereItGatedBecauseItUpdatesSections() throws IOException {
    JsonNode metadata = realMetadata();
    List<String> failures = SpecificityMigrationScanner.gate(MIGRATIONS, SECTIONS_DDL, EXEMPTIONS,
      realDeclared(metadata), realEffects(metadata));
    assertFalse("the seed gates clean, so its UPDATEs are no longer seen", failures.isEmpty());
    for (String failure : failures) {
      assertTrue(failure, failure.startsWith(BASELINE + ": an UPDATE on parameters sets section_id for '"));
    }
    assertTrue(failures.toString(), failures.toString().contains("'crp_activities_module'"));
  }

  @Test
  public void theSeedCreatesTheTwelveSectionCodesTheSpecNames() throws IOException {
    String seed = new String(Files.readAllBytes(MIGRATIONS.resolve(BASELINE)), StandardCharsets.UTF_8);
    assertEquals(keys("projects", "deliverables", "innovations", "oicrs", "fundingSources", "impactPathway",
      "feedback", "home", "login", "emails", "reports", "system"), codes(seed));
  }

  /**
   * P-25: gated from a fixture file named after the real baseline, so the real tree is read but the seed is not gated.
   * The same fixture passes with its key declared and fails without it.
   */
  @Test
  public void realRunCanFailWhenAKeyIsMissingFromTheMetadata() throws IOException {
    JsonNode metadata = realMetadata();
    String fixture = "V2_6_0_20261215_1600__Fixture.sql";
    String key = "oicr_alliance_alignment_active";
    Path copy = folder.newFolder("real").toPath();
    try (DirectoryStream<Path> files = Files.newDirectoryStream(MIGRATIONS, "*.sql")) {
      for (Path file : files) {
        Files.copy(file, copy.resolve(file.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
      }
    }
    Files.write(copy.resolve(fixture), (INSERT + "(1, '" + key + "', 'd', 1, 'x', 2, " + SEC + ");")
      .getBytes(StandardCharsets.UTF_8));
    Map<String, List<String>> declared = realDeclared(metadata);
    assertEquals(Collections.<String>emptyList(),
      SpecificityMigrationScanner.gate(copy, BASELINE, EXEMPTIONS, declared, realEffects(metadata)));
    declared.remove(key);
    assertOneFailure(SpecificityMigrationScanner.gate(copy, BASELINE, EXEMPTIONS, declared, realEffects(metadata)),
      key, fixture, "add it");
  }

  @Test
  public void caseAANewCategory2KeyNeedsAMetadataEntry() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, INSERT + "(1, 'new_flag', 'd', 1, 'x', 2, " + SEC + ");");
    assertOneFailure(gate(keys("other")), "new_flag", GATED, "add it");
    assertEquals(Collections.<String>emptyList(), gate(keys("new_flag")));
  }

  @Test
  public void caseBEveryRowOfAMultiRowInsertIsChecked() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, INSERT + "(1, 'flag_a', 'd', 1, 'x', 2, " + SEC + "), (1, 'flag_b', 'd', 1, 'x', 2, " + SEC + ");");
    List<String> failures = gate(keys("flag_a"));
    assertOneFailure(failures, "flag_b");
    assertFalse(failures.toString(), failures.get(0).contains("flag_a"));
  }

  @Test
  public void caseCAnUpdateThatSetsCategoryNamesBothFixes() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, "UPDATE parameters SET category = 2 WHERE id = 99;");
    assertOneFailure(gate(keys()), GATED, "cannot read a statement", "rewrite it", "add an exemption with a reason");
  }

  @Test
  public void caseDAKeyFromAColumnIsUnreadable() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, INSERT.replace("VALUES ", "SELECT p.global_unit_type_id, p.`key`, 'd', 1, 'x', 2, NULL"
      + " FROM parameters p;"));
    assertOneFailure(gate(keys()), GATED, "cannot read a statement", "key is not");
  }

  @Test
  public void caseEHarmlessStatementsPass() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, "DELETE FROM parameters WHERE `key` = 'k';\nUPDATE parameters SET description = 'd' WHERE id = 1;\n"
      + INSERT + "(1, 'k_one', 'd', 1, 'x', 1, NULL);\n"
      + "INSERT INTO custom_parameters (parameter_id, `value`) VALUES (1, 'x');\n"
      + "-- " + INSERT + "(1, 'k_two', 'd', 1, 'x', 2, " + SEC + ");");
    assertEquals(Collections.<String>emptyList(), gate(keys()));
  }

  @Test
  public void caseFABaselineThatMatchesNoFileFails() throws IOException {
    write(GATED, "");
    assertOneFailure(gate(keys()), BASE, "not a file in");
  }

  @Test
  public void caseGOnlyMigrationsAfterTheBaselineAreReadAndVersionsCompareNumerically() throws IOException {
    String before = "V2_8_0_20260101_0000__Before.sql";
    String base = "V2_9_0_20260101_0000__Baseline.sql";
    String after = "V2_10_0_20260101_0000__After.sql";
    write(before, SECTIONS + INSERT + "(1, 'old_before', 'd', 1, 'x', 2, " + SEC + ");");
    write(base, INSERT + "(1, 'old_at', 'd', 1, 'x', 2, " + SEC + ");");
    write(after, INSERT + "(1, 'new_after', 'd', 1, 'x', 2, " + SEC + ");");
    Path path = folder.getRoot().toPath();
    assertEquals(Collections.singletonList(after), SpecificityMigrationScanner.gatedFiles(path, base));
    assertOneFailure(gateIn(path, base, Collections.<String, String>emptyMap(), keys()),
      after, "new_after");
  }

  @Test
  public void caseHAnExemptionWithAReasonSkipsTheFile() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, "UPDATE parameters SET category = 2 WHERE id = 99;");
    Map<String, String> exemptions = Collections.singletonMap(GATED, "reviewed: one-off data fix, no new key");
    assertEquals(Collections.<String>emptyList(),
      gateIn(folder.getRoot().toPath(), BASE, exemptions, keys()));
  }

  @Test
  public void caseIABadExemptionFailsOnceEach() throws IOException {
    String early = "V2_5_0_20251231_0000__Early.sql";
    String missing = "V2_6_0_20260103_0000__Missing.sql";
    write(early, "");
    write(BASE, SECTIONS);
    write(GATED, "");
    Map<String, String> exemptions = new LinkedHashMap<>();
    exemptions.put(GATED, "  ");
    exemptions.put(missing, "reviewed");
    exemptions.put(early, "reviewed");
    List<String> failures = gateIn(folder.getRoot().toPath(), BASE, exemptions, keys());
    assertEquals(failures.toString(), 3, failures.size());
    assertTrue(failures.toString(), failures.get(0).contains(GATED) && failures.get(0).contains("reason"));
    assertTrue(failures.toString(), failures.get(1).contains(missing) && failures.get(1).contains("no such"));
    assertTrue(failures.toString(), failures.get(2).contains(early) && failures.get(2).contains("not gated"));
  }

  @Test
  public void aSqlFileWithANonVersionNameFailsInsteadOfBeingSkipped() throws IOException {
    write(BASE, SECTIONS);
    write("notes.sql", INSERT + "(1, 'hidden', 'd', 1, 'x', 2, " + SEC + ");");
    assertOneFailure(gate(keys()), "notes.sql", "not a Flyway version");
  }

  @Test
  public void theStagingMigrationsThatDeleteAndDropDoNotFail() throws IOException {
    write(BASE, SECTIONS);
    write("V2_6_0_20261214_1533__RemoveTipSpecificities.sql",
      "-- Spec changes/remove-tip-module: remove the three TIP specificities (tip_section_active,\n"
      + "-- tip_security_active, tip_notification_email_active). DML-only and idempotent.\n\n"
      + "-- Children first: custom_parameters.parameter_id references parameters.id.\n"
      + "DELETE FROM custom_parameters\nWHERE parameter_id IN (\n  SELECT p.id FROM (\n"
      + "    SELECT id FROM parameters\n    WHERE `key` IN ('tip_section_active', 'tip_security_active',"
      + " 'tip_notification_email_active')\n  ) p\n);\n\nDELETE FROM parameters\n"
      + "WHERE `key` IN ('tip_section_active', 'tip_security_active', 'tip_notification_email_active');\n");
    write("V2_6_0_20261214_1534__DropTipParametersTable.sql",
      "-- Spec changes/remove-tip-module: drop the tip_parameters table. DDL-only and idempotent:\n"
      + "-- IF EXISTS makes it a no-op where the table is absent.\nDROP TABLE IF EXISTS tip_parameters;\n");
    assertEquals(Collections.<String>emptyList(), gate(keys()));
  }

  // AC-008 (MIG-001 to MIG-005): one gated fixture per case. Each asserts the requirement (file, key and a word of the
  // fix) and then the reverted fixture, which must pass.

  private static String row(String key, String section) {
    return INSERT + "(1, '" + key + "', 'd', 1, 'x', 2, " + section + ");";
  }

  @Test
  public void ac008aAnInsertWithNoSectionFails() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, INSERT.replace(", section_id", "") + "(1, 'k_a', 'd', 1, 'x', 2);");
    assertOneFailure(gate(keys("k_a")), GATED, "k_a", "section_id");
    write(GATED, INSERT + "(1, 'k_a', 'd', 1, 'x', 2, NULL);");
    assertOneFailure(gate(keys("k_a")), GATED, "k_a", "section_id");
    write(GATED, row("k_a", SEC));
    assertEquals(Collections.<String>emptyList(), gate(keys("k_a")));
  }

  @Test
  public void ac008bASectionSetByNumericIdFails() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, row("k_b", "7"));
    assertOneFailure(gate(keys("k_b")), GATED, "k_b", "numeric id", "code");
    write(GATED, row("k_b", "'7'"));
    assertOneFailure(gate(keys("k_b")), GATED, "k_b", "numeric id", "code");
    write(GATED, row("k_b", SEC));
    assertEquals(Collections.<String>emptyList(), gate(keys("k_b")));
  }

  @Test
  public void ac008cAnUpdateThatSetsTheSectionFails() throws IOException {
    write(BASE, SECTIONS);
    for (String update : new String[] {"UPDATE parameters SET section_id = 5 WHERE `key` = 'k_c';",
      "UPDATE parameters p JOIN parameter_sections s ON s.code = 'projects' SET p.section_id = s.id"
        + " WHERE p.`key` = 'k_c';", "UPDATE parameters SET section_id := NULL WHERE `key` = 'k_c';"}) {
      write(GATED, update);
      assertOneFailure(gate(keys()), GATED, "UPDATE", "section_id", "'k_c'", "Specificities screen");
    }
    write(GATED, "UPDATE parameters SET description = 'section_id = 5' WHERE `key` = 'k_c';");
    assertEquals(Collections.<String>emptyList(), gate(keys()));
  }

  @Test
  public void ac008cAnUpdateOfSeveralKeysNamesEachOne() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, "UPDATE parameters SET section_id = 5 WHERE `key` IN ('k_c1', 'k_c2');");
    List<String> failures = gate(keys());
    assertEquals(failures.toString(), 2, failures.size());
    assertTrue(failures.toString(), failures.get(0).contains(GATED) && failures.get(0).contains("'k_c1'"));
    assertTrue(failures.toString(), failures.get(1).contains(GATED) && failures.get(1).contains("'k_c2'"));
  }

  @Test
  public void ac008cAnUpdateWhoseWhereNamesNoKeyStillFails() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, "UPDATE parameters SET section_id = 5 WHERE id > 3;");
    assertOneFailure(gate(keys()), GATED, "section_id", "the key(s) its WHERE selects", "Specificities screen");
  }

  @Test
  public void ac008dAnUnknownSectionCodeFails() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, row("k_d", "(SELECT id FROM parameter_sections WHERE code = 'nowhere')"));
    assertOneFailure(gate(keys("k_d")), GATED, "k_d", "nowhere", "parameter_sections");
    write(GATED, row("k_d", SEC));
    assertEquals(Collections.<String>emptyList(), gate(keys("k_d")));
  }

  @Test
  public void ac008eAKeyWithNoEffectsEntryFails() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, row("k_e", SEC));
    assertOneFailure(gate(keys("other")), GATED, "k_e", "effects");
    Map<String, List<String>> declared = new LinkedHashMap<>();
    declared.put("k_e", Collections.<String>emptyList());
    assertOneFailure(SpecificityMigrationScanner.gate(folder.getRoot().toPath(), BASE,
      Collections.<String, String>emptyMap(), declared, Collections.singleton("screen")), GATED, "k_e", "effects");
    declared.put("k_e", Arrays.asList("screen", "teleport"));
    assertOneFailure(SpecificityMigrationScanner.gate(folder.getRoot().toPath(), BASE,
      Collections.<String, String>emptyMap(), declared, Collections.singleton("screen")), GATED, "k_e", "teleport");
    assertEquals(Collections.<String>emptyList(), gate(keys("k_e")));
  }

  @Test
  public void ac008fASectionCodeCreatedOnlyByALaterMigrationFails() throws IOException {
    write(BASE, "");
    write(GATED, row("k_f", SEC));
    write(LATER, SECTIONS);
    assertOneFailure(gate(keys("k_f")), GATED, "k_f", "projects", "earlier");
    write(BASE, SECTIONS);
    write(LATER, "");
    assertEquals(Collections.<String>emptyList(), gate(keys("k_f")));
  }

  @Test
  public void ac008gTheOrderInsideOneFileCountsAndCodesCompareWithoutCase() throws IOException {
    write(BASE, "");
    write(GATED, row("k_g", SEC) + "\n" + SECTIONS);
    assertOneFailure(gate(keys("k_g")), GATED, "k_g", "projects", "earlier");
    write(GATED, SECTIONS + "\n" + row("k_g", SEC.replace("'projects'", "'PROJECTS'")));
    assertEquals(Collections.<String>emptyList(), gate(keys("k_g")));
  }

  @Test
  public void ac008hAnInsertWithAValidCodeAndAnEffectsEntryPasses() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, row("k_h", SEC));
    assertEquals(Collections.<String>emptyList(), gate(keys("k_h")));
  }

  @Test
  public void aSectionInsertTheGateCannotReadFailsInsteadOfBeingSkipped() throws IOException {
    write(BASE, "INSERT INTO parameter_sections (name, sort_order) VALUES ('Projects', 1);");
    assertOneFailure(gate(keys()), BASE, "parameter_sections", "literal code");
  }

  @Test
  public void anUnreadableSectionExpressionFailsWithTheSubSelectToWrite() throws IOException {
    write(BASE, SECTIONS);
    write(GATED, row("k_i", "(SELECT id FROM parameter_sections WHERE name = 'Projects')"));
    assertOneFailure(gate(keys("k_i")), GATED, "cannot read a statement", "section_id", "k_i");
  }
}
