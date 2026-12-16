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

package org.cgiar.ccafs.marlo.action.superadmin;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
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
 * CHG-SPECPREV-001-T03 (FreeMarker parse-only gate, requirements section 7): the parameters screen is parsed by
 * FreeMarker's own parser, configured as Struts 6.8 configures it for every MARLO view (incompatible improvements
 * 2.3.28, HTML output format, auto-escaping enabled if the format defaults to it) with the square-bracket tag syntax
 * every MARLO view declares with {@code [#ftl]}. Nothing is rendered, so a red test here means the template cannot be
 * loaded at all and the screen fails for every user. Precedent: {@code PartnerRequestReviewTemplatesParseTest}.
 * <p>
 * One extra check reads the source text: every {@code parameterMacro} call must keep
 * {@code index=crpParameter_index}, the position of the row in the Global Unit's full parameter list, because the
 * form field names {@code crps[i].parameters[j]} derive from it (DA-002, design P-1). A per-group counter would
 * renumber the rows and a save would write the wrong values.
 */
public class MarloParametersTemplateParseTest {

  private static final Path TEMPLATE = Paths.get("src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl");

  private static final Pattern MACRO_CALL = Pattern.compile("\\[@parameterMacro\\s[^\\]]*\\]");

  /** The configuration of the views as far as parsing goes; the template loader is not needed to parse. */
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

  private static Template parse(String name, Reader source) throws IOException {
    return new Template(name, source, strutsLikeConfiguration());
  }

  private static String readTemplate() throws IOException {
    assertTrue("the template must exist: " + TEMPLATE, Files.isRegularFile(TEMPLATE));
    return new String(Files.readAllBytes(TEMPLATE), StandardCharsets.UTF_8);
  }

  // ---- The harness is the one that rejects what the application rejects ---------------------------------------

  @Test
  public void theHarnessRejectsAnUnclosedIf() throws IOException {
    try {
      parse("inline-unclosed-if", new StringReader("[#ftl]\n[#if x == 2]\n<p>open</p>\n"));
      fail("an [#if] with no [/#if] must not parse");
    } catch (ParseException e) {
      assertTrue(e.getMessage(), e.getMessage().length() > 0);
    }
  }

  @Test
  public void theHarnessRejectsALegacyHtmlEscapeAsTheApplicationDoes() throws IOException {
    try {
      parse("inline-html-escape", new StringReader("[#ftl]\n<p>${message?html}</p>\n"));
      fail("?html must be a parse error under the HTML output format with auto-escaping");
    } catch (ParseException e) {
      assertTrue(e.getMessage(), e.getMessage().contains("?html"));
    }
  }

  // ---- The parameters screen parses ---------------------------------------------------------------------------

  @Test
  public void theParametersScreenParses() throws IOException {
    try {
      Template template =
        parse("/WEB-INF/global/views/superadmin/marloParameters.ftl", new StringReader(readTemplate()));
      assertEquals("the parsed template is HTML output", HTMLOutputFormat.INSTANCE, template.getOutputFormat());
    } catch (ParseException e) {
      fail("marloParameters.ftl does not parse, so the screen cannot load: " + e.getMessage());
    }
  }

  // ---- DA-002: every row keeps the index of the full parameter list ---------------------------------------------

  @Test
  public void everyRowKeepsTheIndexOfTheFullParameterList() throws IOException {
    Matcher calls = MACRO_CALL.matcher(readTemplate());
    int found = 0;
    while (calls.find()) {
      found++;
      assertTrue("parameterMacro must keep index=crpParameter_index, the form field names derive from it: "
        + calls.group(), calls.group().contains("index=crpParameter_index "));
    }
    assertTrue("the Settings, Roles and Specificities rows are rendered through parameterMacro, found " + found,
      found >= 2);
  }

  // ---- CHG-SPECSECT-001-T07: groups come from the database, the row select, the escaping ---------------------------

  /** The template without its comments, so the checks read what FreeMarker evaluates. */
  private static String withoutComments() throws IOException {
    return readTemplate().replaceAll("(?s)\\[#--.*?--\\]", "");
  }

  @Test
  public void theGroupsComeFromTheSectionCatalogAndNoLongerFromTheMetadataArea() throws IOException {
    String source = withoutComments();
    assertTrue("the groups loop over action.sectionGroups",
      source.contains("[#list action.sectionGroups as sectionGroup]"));
    assertTrue("each group carries data-section", source.contains("data-section=\"${sectionCode}\""));
    for (String retired : new String[] {"data-area", "areaOrder", "areaByIndex", "marloParameters.area."}) {
      assertFalse("the template must not use " + retired + " any more (FN-002, DD-8)", source.contains(retired));
    }
  }

  @Test
  public void theRowSelectIsOnlyForSpecificitiesAndSubmitsNothingByItself() throws IOException {
    String source = withoutComments();
    Matcher select = Pattern.compile("<select class=\"spec-section-select\"[^>]*>").matcher(source);
    assertTrue("a row select with the spec-section-select class must exist", select.find());
    String guard = source.substring(source.lastIndexOf("[#if", select.start()), select.start());
    assertTrue("the select sits directly under the isSpecificity guard: " + guard,
      guard.startsWith("[#if isSpecificity]"));
    assertTrue("the select carries the stored key", select.group().contains("data-key=\"${storedKey}\""));
    assertFalse("the select has no name: only the script's hidden sectionAssignments input is posted (DD-5): "
      + select.group(), Pattern.compile("\\sname=").matcher(select.group()).find());
    assertFalse("only one select per row", select.find());
    assertTrue("the inactive section is a disabled option", source.contains("disabled=\"disabled\""));
    assertTrue("the select has a label[for]",
      source.contains("<label class=\"spec-section-label\" for=\"spec-section-"));
  }

  @Test
  public void everySectionNameInterpolationKeepsTheAutoEscaping() throws IOException {
    String source = withoutComments();
    List<String> names = new ArrayList<String>();
    Matcher interpolation = Pattern.compile("\\$\\{[^}]*\\}").matcher(source);
    while (interpolation.find()) {
      String expression = interpolation.group();
      if (expression.contains("sectionGroup.name") || expression.contains("optionGroup.name")
        || expression.contains("inactiveSection.name")) {
        names.add(expression);
      }
    }
    assertEquals("the section name is interpolated in the group heading, the filter chip, the select option and the "
      + "inactive option: " + names, 4, names.size());
    for (String forbidden : new String[] {"?html", "?no_esc", "?noEsc", "noautoesc", "output_format"}) {
      assertFalse("the template must not use " + forbidden + ": it opts out of, or breaks, the auto-escaping (SEC-002)",
        source.contains(forbidden));
    }
  }

  @Test
  public void theSectionKeysThatTheTemplateReadsExistInTheMessages() throws IOException {
    String properties = new String(Files.readAllBytes(Paths.get("src/main/resources/global.properties")),
      StandardCharsets.UTF_8);
    Matcher keys = Pattern.compile("marloParameters\\.section\\.[A-Za-z.]+").matcher(withoutComments());
    int found = 0;
    while (keys.find()) {
      found++;
      assertTrue("missing message " + keys.group(), properties.contains("\n" + keys.group() + "="));
    }
    assertTrue("the template reads the section messages", found >= 4);
  }

  // ---- CHG-SPECSECT-001-T08: filter bar markup -----------------------------------------------------------------

  @Test
  public void theFilterBarUsesPressedButtonsAndASwitchInsteadOfCheckboxes() throws IOException {
    String source = withoutComments();
    assertFalse("the effect and Only enabled checkboxes are retired (FN-012)", source.contains("type=\"checkbox\""));
    Matcher effect = Pattern.compile("<button[^>]*spec-filter-effect[^>]*>").matcher(source);
    assertTrue("the effect chip is a button", effect.find());
    assertTrue("the effect chip exposes aria-pressed: " + effect.group(), effect.group().contains("aria-pressed=\""));
    assertTrue("the effect chip is a plain button, not a submit", effect.group().contains("type=\"button\""));
    Matcher toggle = Pattern.compile("<button[^>]*spec-filter-only-enabled[^>]*>").matcher(source);
    assertTrue("Only enabled is a button", toggle.find());
    assertTrue("Only enabled is a switch: " + toggle.group(), toggle.group().contains("role=\"switch\""));
    assertTrue("the switch exposes aria-checked: " + toggle.group(), toggle.group().contains("aria-checked=\""));
    Matcher section = Pattern.compile("<button[^>]*spec-filter-section[^>]*>").matcher(source);
    assertTrue("a section chip exists", section.find());
    assertTrue("the section chip carries data-section and aria-pressed: " + section.group(),
      section.group().contains("data-section=\"${sectionGroup.code}\"")
        && section.group().contains("aria-pressed=\""));
  }

  @Test
  public void theSummaryIsALiveRegionAndTheEmptyStateStartsHidden() throws IOException {
    String source = withoutComments();
    assertTrue("the summary is an aria-live=polite region",
      source.contains("class=\"spec-filter-summary\" aria-live=\"polite\""));
    assertTrue("the summary has a Clear all button", source.contains("spec-filter-clear"));
    assertTrue("the empty state is rendered hidden",
      Pattern.compile("<div class=\"spec-empty\"[^>]* hidden>").matcher(source).find());
    assertTrue("Expand all and Collapse all exist",
      source.contains("spec-expand-all") && source.contains("spec-collapse-all"));
  }

  @Test
  public void theFilterBarKeysExistInTheMessages() throws IOException {
    String properties = new String(Files.readAllBytes(Paths.get("src/main/resources/global.properties")),
      StandardCharsets.UTF_8);
    Matcher keys = Pattern.compile("marloParameters\\.filter\\.[A-Za-z.]+").matcher(withoutComments());
    int found = 0;
    while (keys.find()) {
      found++;
      assertTrue("missing message " + keys.group(), properties.contains("\n" + keys.group() + "="));
    }
    assertTrue("the template reads the filter messages", found >= 8);
  }
}
