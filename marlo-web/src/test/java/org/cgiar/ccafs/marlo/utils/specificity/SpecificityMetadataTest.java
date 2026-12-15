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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CHG-SPECPREV-001-T01 (OPS-001, FN-003, FN-007, FN-008): the metadata consistency gate and the loader fallbacks.
 * <p>
 * {@link #check} is the gate. It runs on the real files (case a, relative paths as in {@code CognitoI18nKeysTest})
 * and on fixtures that each differ from {@link #VALID_JSON} in exactly the one defect they name (cases b to f), so
 * the real files stay clean.
 */
public class SpecificityMetadataTest {

  private static final Path REAL_JSON = Paths.get("src/main/resources/specificities/specificity-metadata.json");

  private static final Path REAL_PROPERTIES = Paths.get("src/main/resources/global.properties");

  private static final Path REAL_IMAGES = Paths.get("src/main/webapp/global/images/specificities");

  private static final Pattern IMAGE_NAME = Pattern.compile("^(.+)-(off|on)\\.png$");

  private static final String VALID_JSON = "{\"areas\":[\"projects\",\"home\"],\"effects\":[\"screen\",\"email\"],"
    + "\"specificities\":{\"k_one\":{\"area\":\"projects\",\"effects\":[\"screen\"]}}}";

  private static final String VALID_PROPERTIES = "marloParameters.area.projects=Projects\n"
    + "marloParameters.area.home=Home\nmarloParameters.area.other=Other\n"
    + "marloParameters.effect.screen=Screen\nmarloParameters.effect.email=Email\n";

  private static final String[] VALID_IMAGES = {"k_one-off.png", "k_one-on.png"};

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  /**
   * The OPS-001 gate: every problem the metadata, the i18n file and the images have, each naming the key.
   */
  private static List<String> check(Path json, Path properties, Path images) throws IOException {
    List<String> problems = new ArrayList<>();
    SpecificityMetadata metadata;
    try (InputStream in = Files.newInputStream(json)) {
      metadata = SpecificityMetadataLoader.load(in, json.toString());
    }
    if (metadata.getEffects().isEmpty()) {
      problems.add("metadata is empty or unreadable: " + json);
    }
    for (String key : metadata.getKeysWithUnknownArea()) {
      problems.add("unknown area for key " + key + ": " + metadata.find(key).get().getDeclaredArea());
    }
    for (String key : metadata.getKeysWithUnknownEffects()) {
      problems.add("unknown effect for key " + key + ": " + metadata.find(key).get().getDeclaredEffects());
    }
    Properties labels = new Properties();
    try (Reader reader = Files.newBufferedReader(properties, StandardCharsets.UTF_8)) {
      labels.load(reader);
    }
    for (String area : metadata.getAreaOrder()) {
      if (!labels.containsKey("marloParameters.area." + area)) {
        problems.add("missing i18n key marloParameters.area." + area);
      }
    }
    for (String effect : metadata.getEffects()) {
      if (!labels.containsKey("marloParameters.effect." + effect)) {
        problems.add("missing i18n key marloParameters.effect." + effect);
      }
    }
    if (Files.isDirectory(images)) {
      List<String> previewKeys = new ArrayList<>(metadata.previewKeys(name -> Files.exists(images.resolve(name))));
      List<String> reported = new ArrayList<>();
      try (DirectoryStream<Path> files = Files.newDirectoryStream(images)) {
        for (Path file : files) {
          Matcher matcher = IMAGE_NAME.matcher(file.getFileName().toString());
          if (!matcher.matches() || reported.contains(matcher.group(1))) {
            continue;
          }
          String key = matcher.group(1);
          if (!metadata.find(key).isPresent()) {
            problems.add("image for key with no metadata entry: " + key);
            reported.add(key);
          } else if (!previewKeys.contains(key)) {
            problems.add("key " + key + " has only one of its two preview images");
            reported.add(key);
          }
        }
      }
    }
    return problems;
  }

  private static void assertOneProblemNaming(List<String> problems, String expected) {
    assertEquals("problems: " + problems, 1, problems.size());
    assertTrue("problem should name '" + expected + "': " + problems, problems.get(0).contains(expected));
  }

  private static SpecificityMetadata parse(String json) {
    return SpecificityMetadataLoader.load(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)),
      "fixture");
  }

  private List<String> checkFixture(String json, String properties, String... images) throws IOException {
    Path root = folder.newFolder().toPath();
    Files.write(root.resolve("metadata.json"), json.getBytes(StandardCharsets.UTF_8));
    Files.write(root.resolve("global.properties"), properties.getBytes(StandardCharsets.UTF_8));
    Path imageDir = Files.createDirectory(root.resolve("images"));
    for (String image : images) {
      Files.write(imageDir.resolve(image), new byte[] {1});
    }
    return check(root.resolve("metadata.json"), root.resolve("global.properties"), imageDir);
  }

  @Test
  public void caseARealFilesPass() throws IOException {
    List<String> problems = check(REAL_JSON, REAL_PROPERTIES, REAL_IMAGES);
    assertTrue("real metadata, global.properties and images are inconsistent: " + problems, problems.isEmpty());
  }

  @Test
  public void validFixturePasses() throws IOException {
    List<String> problems = checkFixture(VALID_JSON, VALID_PROPERTIES, VALID_IMAGES);
    assertTrue("the baseline fixture must be clean: " + problems, problems.isEmpty());
  }

  @Test
  public void caseBUnknownAreaFailsNamingTheKey() throws IOException {
    String json = VALID_JSON.replace("\"area\":\"projects\"", "\"area\":\"nowhere\"");
    assertOneProblemNaming(checkFixture(json, VALID_PROPERTIES, VALID_IMAGES), "k_one");
  }

  @Test
  public void caseCUnknownEffectFails() throws IOException {
    String json = VALID_JSON.replace("[\"screen\"]}}", "[\"screen\",\"bogus\"]}}");
    assertOneProblemNaming(checkFixture(json, VALID_PROPERTIES, VALID_IMAGES), "bogus");
  }

  @Test
  public void caseDLoneOnImageFails() throws IOException {
    assertOneProblemNaming(checkFixture(VALID_JSON, VALID_PROPERTIES, "k_one-on.png"), "k_one");
  }

  @Test
  public void caseEImageForKeyWithoutEntryFails() throws IOException {
    assertOneProblemNaming(
      checkFixture(VALID_JSON, VALID_PROPERTIES, "k_one-off.png", "k_one-on.png", "k_two-off.png", "k_two-on.png"),
      "k_two");
  }

  @Test
  public void caseFMissingAreaLabelFails() throws IOException {
    String properties = VALID_PROPERTIES.replace("marloParameters.area.home=Home\n", "");
    assertOneProblemNaming(checkFixture(VALID_JSON, properties, VALID_IMAGES), "marloParameters.area.home");
  }

  @Test
  public void caseGMissingResourceGivesEmptyMetadata() {
    SpecificityMetadata metadata = SpecificityMetadataLoader.load("/specificities/does-not-exist.json");
    assertTrue(metadata.getKeys().isEmpty());
    assertEquals(1, metadata.getAreaOrder().size());
  }

  @Test
  public void caseHMalformedJsonGivesEmptyMetadata() {
    SpecificityMetadata metadata = parse("{\"areas\": [");
    assertTrue(metadata.getKeys().isEmpty());
    assertEquals(1, metadata.getAreaOrder().size());
  }

  @Test
  public void caseIUnknownAreaResolvesToOtherAtRuntime() {
    String json = VALID_JSON.replace("\"area\":\"projects\"", "\"area\":\"nowhere\"")
      .replace("[\"screen\"]}}", "[\"screen\",\"bogus\"]}}");
    SpecificityMetadata.Entry entry = parse(json).find("k_one").get();
    assertEquals(SpecificityMetadata.OTHER, entry.getArea());
    assertEquals(1, entry.getEffects().size());
    assertEquals("screen", entry.getEffects().get(0));
  }

  @Test
  public void caseJLookupIsByStoredKey() {
    String json = VALID_JSON.replace("k_one", "crp_has_contact_point");
    SpecificityMetadata metadata = parse(json);
    assertFalse(metadata.find("system_has_contact_point").isPresent());
    assertTrue("crp_has_contact_point must find its entry", metadata.find("crp_has_contact_point").isPresent());
    assertEquals("projects", metadata.find("crp_has_contact_point").get().getArea());
  }

  @Test
  public void caseKPreviewNeedsBothImages() {
    SpecificityMetadata metadata = parse(VALID_JSON);
    assertTrue("both images present must be included",
      metadata.previewKeys(name -> name.equals("k_one-off.png") || name.equals("k_one-on.png")).contains("k_one"));
    assertFalse("only OFF present must be excluded", metadata.previewKeys(name -> name.equals("k_one-off.png"))
      .contains("k_one"));
    assertFalse("only ON present must be excluded", metadata.previewKeys(name -> name.equals("k_one-on.png"))
      .contains("k_one"));
    assertFalse("no image present must be excluded", metadata.previewKeys(name -> false).contains("k_one"));
  }

  @Test
  public void caseLKeyWithoutMetadataIsNeverAPreviewKey() {
    SpecificityMetadata metadata = parse(VALID_JSON);
    assertEquals(1, metadata.previewKeys(name -> true).size());
    assertFalse(metadata.previewKeys(name -> true).contains("k_without_metadata"));
    assertTrue(SpecificityMetadata.empty().previewKeys(name -> true).isEmpty());
  }

  @Test
  public void caseMKeysWithoutEntryAreReportedSortedAndDistinct() {
    SpecificityMetadata metadata = parse(VALID_JSON);
    assertEquals("[a_missing, z_missing]", metadata
      .keysWithoutEntry(Arrays.asList("z_missing", "k_one", null, "a_missing", "z_missing")).toString());
    assertTrue(metadata.keysWithoutEntry(Arrays.asList("k_one")).isEmpty());
    assertTrue(metadata.keysWithoutEntry(null).isEmpty());
    assertEquals("[k_one]", SpecificityMetadata.empty().keysWithoutEntry(Arrays.asList("k_one")).toString());
  }
}
