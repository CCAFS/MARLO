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

package org.cgiar.ccafs.marlo.validation.projects;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * BUG-A2850-FN-002 (A2-2851), scenario FN-002-a: every milestone "requeried" key that ProjectOutcomeValidator passes
 * to getText must resolve, so the raw key is never stored as a missing field. The programme files that override the
 * value-labelled siblings must also override the achieved-value key, or the global wording would replace theirs.
 */
public class MilestoneMessageKeysTest {

  private static final Path RESOURCES = Paths.get("src/main/resources");
  private static final Path VALIDATOR =
    Paths.get("src/main/java/org/cgiar/ccafs/marlo/validation/projects/ProjectOutcomeValidator.java");
  private static final String PREFIX = "projectOutcomeMilestone.requeried.";
  private static final String ACHIEVED = PREFIX + "achievedValue";

  private static Properties load(Path file) throws IOException {
    Properties properties = new Properties();
    try (InputStream in = Files.newInputStream(file)) {
      properties.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
    }
    return properties;
  }

  private static List<Path> customFiles() throws IOException {
    List<Path> files = new ArrayList<>();
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(RESOURCES.resolve("custom"), "*.properties")) {
      for (Path path : stream) {
        files.add(path);
      }
    }
    return files;
  }

  private static TreeSet<String> validatorMilestoneKeys() throws IOException {
    String source = new String(Files.readAllBytes(VALIDATOR), StandardCharsets.UTF_8);
    Matcher matcher = Pattern.compile("getText\\(\\s*\"(" + Pattern.quote(PREFIX) + "[^\"]+)\"").matcher(source);
    TreeSet<String> keys = new TreeSet<>();
    while (matcher.find()) {
      keys.add(matcher.group(1));
    }
    return keys;
  }

  @Test
  public void everyMilestoneKeyTheValidatorUsesExistsInGlobalProperties() throws IOException {
    TreeSet<String> keys = validatorMilestoneKeys();
    assertTrue("the validator must use the achieved-value key (parser sanity): " + keys, keys.contains(ACHIEVED));
    Properties global = load(RESOURCES.resolve("global.properties"));
    List<String> missing = new ArrayList<>();
    for (String key : keys) {
      if (global.getProperty(key) == null) {
        missing.add(key);
      }
    }
    assertTrue("keys used by ProjectOutcomeValidator but missing from global.properties: " + missing,
      missing.isEmpty());
  }

  @Test
  public void programmeFilesOverridingTheValueSiblingsAlsoOverrideTheAchievedValue() throws IOException {
    List<String> offenders = new ArrayList<>();
    int checked = 0;
    for (Path file : customFiles()) {
      Properties custom = load(file);
      boolean overridesSiblings = custom.getProperty(PREFIX + "expectedValue") != null
        || custom.getProperty(PREFIX + "expectedUnit") != null
        || custom.getProperty(PREFIX + "expectedGenderSocialNarrative") != null;
      if (overridesSiblings) {
        checked++;
        if (custom.getProperty(ACHIEVED) == null) {
          offenders.add(file.getFileName().toString());
        }
      }
    }
    assertTrue("the programme files that override the milestone siblings must be found (sanity): " + checked,
      checked >= 5);
    assertTrue("programme files overriding requeried.* siblings without requeried.achievedValue: " + offenders,
      offenders.isEmpty());
  }

  @Test
  public void theAchievedValueMessageFormatsTheMilestoneNumberAndIsNotTheRawKey() throws IOException {
    Properties global = load(RESOURCES.resolve("global.properties"));
    String text = global.getProperty(ACHIEVED);
    assertTrue("global.properties must define " + ACHIEVED, text != null);
    String formatted = new MessageFormat(text).format(new Object[] {"1"});
    assertTrue(formatted, formatted.contains("1 Achieved value"));
    assertFalse(formatted, formatted.contains(ACHIEVED));
    assertFalse(formatted, formatted.contains("{0}"));
  }
}
