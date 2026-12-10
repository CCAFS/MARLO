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
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freemarker.core.HTMLOutputFormat;
import freemarker.core.ParseException;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Guards the saved locations of a program without {@code crp_other_locations}. On that path the Locations page does
 * not show the location list, and {@code ProjectLocationAction.projectLocationPreviousData()} deletes every saved
 * level that is missing from the posted {@code project.locationsData}, replicating the deletion forward. The
 * {@code preservedLocations} macro posts those levels as hidden inputs instead. Its input names are a copy of the
 * ones {@code locationGroup} and {@code locationRow} post, so this test renders both from the same data and requires
 * the same name and value pairs: a field renamed in one macro and not the other would delete locations again.
 */
public class ProjectLocationsPreservedInputsTest {

  private static final Path TEMPLATE = Paths.get("src/main/webapp/WEB-INF/crp/views/projects/projectLocations.ftl");

  private static final Pattern INPUT = Pattern.compile("<input\\b[^>]*>");

  private static final Pattern NAME = Pattern.compile("\\bname=\"([^\"]*)\"");

  private static final Pattern VALUE = Pattern.compile("\\bvalue=\"([^\"]*)\"");

  /** The view configuration as Struts 6.8 builds it, as in PartnerRequestReviewTemplatesParseTest. */
  private static Configuration strutsLikeConfiguration() {
    Configuration configuration = new Configuration(Configuration.VERSION_2_3_28);
    configuration.setDefaultEncoding(StandardCharsets.UTF_8.name());
    configuration.setLocalizedLookup(false);
    configuration.setWhitespaceStripping(true);
    configuration.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
    configuration.setOutputFormat(HTMLOutputFormat.INSTANCE);
    configuration.setTagSyntax(Configuration.SQUARE_BRACKET_TAG_SYNTAX);
    return configuration;
  }

  private static String source() throws IOException {
    assertTrue("the template must exist: " + TEMPLATE, Files.isRegularFile(TEMPLATE));
    return new String(Files.readAllBytes(TEMPLATE), StandardCharsets.UTF_8);
  }

  private static String macro(String source, String name) {
    Matcher matcher = Pattern.compile("\\[#macro " + name + "\\b[\\s\\S]*?\\[/#macro\\]").matcher(source);
    assertTrue("projectLocations.ftl must define the macro " + name, matcher.find());
    return matcher.group();
  }

  /** Renders the call with the three macros of projectLocations.ftl defined, in read-only mode. */
  private static String render(String call, Map<String, Object> project) throws IOException, TemplateException {
    String source = source();
    String harness = "[#ftl]\n" + macro(source, "locationGroup") + "\n" + macro(source, "locationRow") + "\n"
      + macro(source, "preservedLocations") + "\n" + call + "\n";
    Template template = new Template("projectLocations-harness", new StringReader(harness), strutsLikeConfiguration());
    Map<String, Object> model = new HashMap<>();
    model.put("project", project);
    model.put("editable", Boolean.FALSE);
    model.put("otherLocations", Boolean.FALSE);
    StringWriter out = new StringWriter();
    template.process(model, out);
    return out.toString();
  }

  /** Name and value of every input that is posted with the form, sorted by name. */
  private static Map<String, String> postedInputs(String html) {
    Map<String, String> posted = new TreeMap<>();
    Matcher input = INPUT.matcher(html);
    while (input.find()) {
      Matcher name = NAME.matcher(input.group());
      if (name.find()) {
        Matcher value = VALUE.matcher(input.group());
        String previous = posted.put(name.group(1), value.find() ? value.group(1) : "");
        assertEquals("an input name is posted twice: " + name.group(1), null, previous);
      }
    }
    return posted;
  }

  private static Map<String, Object> location(long id, String name, String iso, Long geoId, Double lat, Double lon) {
    Map<String, Object> location = new HashMap<>();
    location.put("id", id);
    location.put("name", name);
    location.put("isoAlpha2", iso);
    if (geoId != null) {
      Map<String, Object> geoposition = new HashMap<>();
      geoposition.put("id", geoId);
      geoposition.put("latitude", lat);
      geoposition.put("longitude", lon);
      location.put("locGeoposition", geoposition);
    }
    return location;
  }

  private static Map<String, Object> level(long id, String name, boolean list, List<Map<String, Object>> rows) {
    Map<String, Object> level = new HashMap<>();
    level.put("id", id);
    level.put("name", name);
    level.put("list", list);
    level.put("locElements", rows);
    return level;
  }

  /** Two levels: countries (a list level) and sites, with and without coordinates, the second with a 0 point. */
  private static Map<String, Object> savedProject() {
    List<Map<String, Object>> levels = new ArrayList<>();
    levels.add(level(2, "Country", true,
      Arrays.asList(location(31, "Kenya", "KE", null, null, null), location(52, "Ethiopia", "ET", null, null, null))));
    levels.add(level(1203, "Site", false, Arrays.asList(location(991, "Field <station>", "KE", 1341L, 0.5236, 36.8),
      location(992, "Unmapped site", "ET", 1342L, 0.0, 0.0))));
    Map<String, Object> project = new HashMap<>();
    project.put("locationsData", levels);
    return project;
  }

  @Test
  public void theTemplateParses() throws IOException {
    try {
      new Template("/WEB-INF/crp/views/projects/projectLocations.ftl", new StringReader(source()),
        strutsLikeConfiguration());
    } catch (ParseException e) {
      fail("projectLocations.ftl does not parse, so the Locations screen cannot load: " + e.getMessage());
    }
  }

  @Test
  public void thePreservedInputsPostWhatTheLocationListPosts() throws IOException, TemplateException {
    Map<String, Object> project = savedProject();
    Map<String, String> listed = postedInputs(
      render("[#list project.locationsData as l][@locationGroup element=l index=l_index /][/#list]", project));
    Map<String, String> preserved = postedInputs(render("[@preservedLocations /]", project));

    assertEquals("6 level inputs and 4 x 6 location inputs", 30, listed.size());
    assertEquals(listed, preserved);
  }

  @Test
  public void thePreservedInputsCarryTheSavedIdsThatSaveMatchesOn() throws IOException, TemplateException {
    Map<String, String> preserved = postedInputs(render("[@preservedLocations /]", savedProject()));

    assertEquals("2", preserved.get("project.locationsData[0].id"));
    assertEquals("true", preserved.get("project.locationsData[0].isList"));
    assertEquals("52", preserved.get("project.locationsData[0].locElements[1].id"));
    assertEquals("1203", preserved.get("project.locationsData[1].id"));
    assertEquals("false", preserved.get("project.locationsData[1].isList"));
    assertEquals("Field &lt;station&gt;", preserved.get("project.locationsData[1].locElements[0].name"));
    assertEquals("0.5236", preserved.get("project.locationsData[1].locElements[0].locGeoposition.latitude"));
    assertEquals("a 0 point posts empty", "",
      preserved.get("project.locationsData[1].locElements[1].locGeoposition.latitude"));
  }

  @Test
  public void thePageFallsBackToThePreservedInputsWhenTheListIsNotShown() throws IOException {
    String normalized = source().replaceAll("\\s+", " ");
    assertTrue("without crp_other_locations an editable page must post the saved locations",
      normalized.matches(".*\\[#elseif editable && project\\.locationsData\\?has_content\\]"
        + " \\[#--.*?--\\] \\[@preservedLocations /\\] \\[/#if\\].*"));
  }
}
