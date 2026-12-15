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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECGATE-001-T02 (FN-001, FN-002, FN-004 to FN-006, NF-001, NF-002): every category 2 row a gated migration
 * inserts into {@code parameters} needs an entry in the real {@code specificity-metadata.json}. The real run reads
 * the real folder and file (AC-009); cases A to I run the same gate on a {@link TemporaryFolder}.
 */
public class SpecificityMetadataGateTest {

  /** Migrations at or before this one are not read. Move it forward only in a reviewed change. */
  private static final String BASELINE = "V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql";

  /** Gated migrations skipped on purpose: file name to the reason. Every entry needs a reason. */
  private static final Map<String, String> EXEMPTIONS = Collections.emptyMap();

  private static final Path MIGRATIONS = Paths.get("src/main/resources/database/migrations");

  private static final Path REAL_JSON = Paths.get("src/main/resources/specificities/specificity-metadata.json");

  private static final String BASE = "V2_6_0_20260101_0000__Baseline.sql";

  private static final String GATED = "V2_6_0_20260102_0000__Gated.sql";

  private static final String INSERT = "INSERT INTO parameters (global_unit_type_id, `key`, `description`, `format`,"
    + " default_value, category) VALUES ";

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  private static Set<String> keys(String... keys) {
    return new HashSet<>(Arrays.asList(keys));
  }

  private static Set<String> realKeys() throws IOException {
    try (InputStream in = Files.newInputStream(REAL_JSON)) {
      return new HashSet<>(SpecificityMetadataLoader.load(in, REAL_JSON.toString()).getKeys());
    }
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

  private List<String> gate(Set<String> keys) throws IOException {
    return SpecificityMigrationScanner.gate(folder.getRoot().toPath(), BASE,
      Collections.<String, String>emptyMap(), keys);
  }

  @Test
  public void realRunPassesOnTheRealFolderAndTheRealMetadata() throws IOException {
    Set<String> keys = realKeys();
    assertFalse("the real metadata file has no specificities", keys.isEmpty());
    assertTrue("the baseline is not in " + MIGRATIONS.toAbsolutePath(), Files.exists(MIGRATIONS.resolve(BASELINE)));
    assertEquals(Collections.<String>emptyList(),
      SpecificityMigrationScanner.gate(MIGRATIONS, BASELINE, EXEMPTIONS, keys));
  }

  @Test
  public void realRunCanFailWhenAKeyIsMissingFromTheMetadata() throws IOException {
    Set<String> keys = realKeys();
    keys.remove("oicr_alliance_alignment_active");
    String older = "V2_6_0_20261120_2222__AddLocalPdfReportEngineSpecificity.sql";
    assertTrue("the gate read no real file to fail on", SpecificityMigrationScanner.gatedFiles(MIGRATIONS, older)
      .contains(BASELINE));
    assertOneFailure(SpecificityMigrationScanner.gate(MIGRATIONS, older, EXEMPTIONS, keys),
      "oicr_alliance_alignment_active", BASELINE, "add it");
  }

  @Test
  public void caseAANewCategory2KeyNeedsAMetadataEntry() throws IOException {
    write(BASE, "");
    write(GATED, INSERT + "(1, 'new_flag', 'd', 1, 'x', 2);");
    assertOneFailure(gate(keys("other")), "new_flag", GATED, "add it");
    assertEquals(Collections.<String>emptyList(), gate(keys("new_flag")));
  }

  @Test
  public void caseBEveryRowOfAMultiRowInsertIsChecked() throws IOException {
    write(BASE, "");
    write(GATED, INSERT + "(1, 'flag_a', 'd', 1, 'x', 2), (1, 'flag_b', 'd', 1, 'x', 2);");
    List<String> failures = gate(keys("flag_a"));
    assertOneFailure(failures, "flag_b");
    assertFalse(failures.toString(), failures.get(0).contains("flag_a"));
  }

  @Test
  public void caseCAnUpdateThatSetsCategoryNamesBothFixes() throws IOException {
    write(BASE, "");
    write(GATED, "UPDATE parameters SET category = 2 WHERE id = 99;");
    assertOneFailure(gate(keys()), GATED, "cannot read a statement", "rewrite it", "add an exemption with a reason");
  }

  @Test
  public void caseDAKeyFromAColumnIsUnreadable() throws IOException {
    write(BASE, "");
    write(GATED, INSERT.replace("VALUES ", "SELECT p.global_unit_type_id, p.`key`, 'd', 1, 'x', 2 FROM parameters p;"));
    assertOneFailure(gate(keys()), GATED, "cannot read a statement", "key is not");
  }

  @Test
  public void caseEHarmlessStatementsPass() throws IOException {
    write(BASE, "");
    write(GATED, "DELETE FROM parameters WHERE `key` = 'k';\nUPDATE parameters SET description = 'd' WHERE id = 1;\n"
      + INSERT + "(1, 'k_one', 'd', 1, 'x', 1);\n"
      + "INSERT INTO custom_parameters (parameter_id, `value`) VALUES (1, 'x');\n"
      + "-- " + INSERT + "(1, 'k_two', 'd', 1, 'x', 2);");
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
    write(before, INSERT + "(1, 'old_before', 'd', 1, 'x', 2);");
    write(base, INSERT + "(1, 'old_at', 'd', 1, 'x', 2);");
    write(after, INSERT + "(1, 'new_after', 'd', 1, 'x', 2);");
    Path path = folder.getRoot().toPath();
    assertEquals(Collections.singletonList(after), SpecificityMigrationScanner.gatedFiles(path, base));
    assertOneFailure(SpecificityMigrationScanner.gate(path, base, Collections.<String, String>emptyMap(), keys()),
      after, "new_after");
  }

  @Test
  public void caseHAnExemptionWithAReasonSkipsTheFile() throws IOException {
    write(BASE, "");
    write(GATED, "UPDATE parameters SET category = 2 WHERE id = 99;");
    Map<String, String> exemptions = Collections.singletonMap(GATED, "reviewed: one-off data fix, no new key");
    assertEquals(Collections.<String>emptyList(),
      SpecificityMigrationScanner.gate(folder.getRoot().toPath(), BASE, exemptions, keys()));
  }

  @Test
  public void caseIABadExemptionFailsOnceEach() throws IOException {
    String early = "V2_5_0_20251231_0000__Early.sql";
    String missing = "V2_6_0_20260103_0000__Missing.sql";
    write(early, "");
    write(BASE, "");
    write(GATED, "");
    Map<String, String> exemptions = new LinkedHashMap<>();
    exemptions.put(GATED, "  ");
    exemptions.put(missing, "reviewed");
    exemptions.put(early, "reviewed");
    List<String> failures = SpecificityMigrationScanner.gate(folder.getRoot().toPath(), BASE, exemptions, keys());
    assertEquals(failures.toString(), 3, failures.size());
    assertTrue(failures.toString(), failures.get(0).contains(GATED) && failures.get(0).contains("reason"));
    assertTrue(failures.toString(), failures.get(1).contains(missing) && failures.get(1).contains("no such"));
    assertTrue(failures.toString(), failures.get(2).contains(early) && failures.get(2).contains("not gated"));
  }

  @Test
  public void aSqlFileWithANonVersionNameFailsInsteadOfBeingSkipped() throws IOException {
    write(BASE, "");
    write("notes.sql", INSERT + "(1, 'hidden', 'd', 1, 'x', 2);");
    assertOneFailure(gate(keys()), "notes.sql", "not a Flyway version");
  }

  @Test
  public void theStagingMigrationsThatDeleteAndDropDoNotFail() throws IOException {
    write(BASE, "");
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
}
