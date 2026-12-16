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

package org.cgiar.ccafs.marlo.action.projects;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freemarker.core.HTMLOutputFormat;
import freemarker.core.ParseException;
import freemarker.template.Configuration;
import freemarker.template.Template;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * BUG-A2850-FN-004 (A2-2852), scenario FN-004-b: projectSubmission.ftl has no hard-coded English, every key it uses
 * exists in global.properties, the programme files that rename the page also carry the page strings, and the
 * template parses under the Struts-like FreeMarker configuration (T07 defect class).
 */
public class ProjectSubmissionTemplateTest {

  private static final Path RESOURCES = Paths.get("src/main/resources");
  private static final Path TEMPLATE = Paths.get("src/main/webapp/WEB-INF/crp/views/projects/projectSubmission.ftl");
  private static final String BREADCRUMB = "breadCrumb.menu.projectSubmission";

  private static Properties load(Path file) throws IOException {
    Properties properties = new Properties();
    try (InputStream in = Files.newInputStream(file)) {
      properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
    }
    return properties;
  }

  private static String template() throws IOException {
    assertTrue("the template must exist: " + TEMPLATE, Files.isRegularFile(TEMPLATE));
    return new String(Files.readAllBytes(TEMPLATE), StandardCharsets.UTF_8);
  }

  private static TreeSet<String> templateKeys() throws IOException {
    Matcher matcher = Pattern.compile("\\[@s\\.text\\s+name=\"([^\"]+)\"").matcher(template());
    TreeSet<String> keys = new TreeSet<>();
    while (matcher.find()) {
      keys.add(matcher.group(1));
    }
    return keys;
  }

  @Test
  public void everyTemplateKeyExistsInGlobalProperties() throws IOException {
    TreeSet<String> keys = templateKeys();
    keys.add(BREADCRUMB);
    assertTrue("the template must use keyed strings (parser sanity): " + keys, keys.size() > 3);
    Properties global = load(RESOURCES.resolve("global.properties"));
    List<String> missing = new ArrayList<>();
    for (String key : keys) {
      if (global.getProperty(key) == null) {
        missing.add(key);
      }
    }
    assertTrue("keys missing from global.properties: " + missing, missing.isEmpty());
  }

  @Test
  public void programmeFilesThatRenameThePageCarryEveryPageString() throws IOException {
    Properties global = load(RESOURCES.resolve("global.properties"));
    List<String> pageKeys = new ArrayList<>();
    for (String name : global.stringPropertyNames()) {
      if (name.startsWith("projectSubmission.")) {
        pageKeys.add(name);
      }
    }
    assertTrue("global must define the projectSubmission.* keys: " + pageKeys, pageKeys.size() >= 8);
    List<String> missing = new ArrayList<>();
    int checked = 0;
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(RESOURCES.resolve("custom"), "*.properties")) {
      for (Path file : stream) {
        Properties custom = load(file);
        if (custom.getProperty(BREADCRUMB) != null) {
          checked++;
          for (String key : pageKeys) {
            if (custom.getProperty(key) == null) {
              missing.add(file.getFileName() + ":" + key);
            }
          }
        }
      }
    }
    assertTrue("programme files overriding " + BREADCRUMB + " must be found (sanity): " + checked, checked >= 5);
    assertTrue("projectSubmission.* keys missing from programme files: " + missing, missing.isEmpty());
  }

  @Test
  public void theTemplateHasNoHardCodedEnglishFromTheOldPage() throws IOException {
    String source = template();
    assertFalse("old hard-coded sentence is back", source.contains("The cluster is still incomplete"));
    assertFalse("old hard-coded heading is back", source.contains("Cluster Submit<"));
  }

  @Test
  public void theTemplateParsesUnderTheStrutsLikeConfiguration() throws IOException {
    Configuration configuration = new Configuration(Configuration.VERSION_2_3_28);
    configuration.setDefaultEncoding(StandardCharsets.UTF_8.name());
    configuration.setLocalizedLookup(false);
    configuration.setWhitespaceStripping(true);
    configuration.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
    configuration.setOutputFormat(HTMLOutputFormat.INSTANCE);
    configuration.setTagSyntax(Configuration.SQUARE_BRACKET_TAG_SYNTAX);
    try {
      Template parsed = new Template("/WEB-INF/crp/views/projects/projectSubmission.ftl",
        new StringReader(template()), configuration);
      assertEquals(HTMLOutputFormat.INSTANCE, parsed.getOutputFormat());
    } catch (ParseException e) {
      fail("projectSubmission.ftl does not parse, so the screen cannot load: " + e.getMessage());
    }
  }
}
