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
import java.util.Arrays;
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

  // ---- CHG-SUPREDES-001-T01c: the Global Unit head is a keyboard-operable disclosure -----------------------------

  @Test
  public void theGlobalUnitHeadIsAKeyboardOperableDisclosureWiredToItsBody() throws IOException {
    String source = withoutComments();
    Matcher head = Pattern.compile("<div class=\"blockTitle closed\"[^>]*>").matcher(source);
    assertTrue("the Global Unit head keeps the blockTitle closed hooks", head.find());
    for (String attribute : new String[] {"tabindex=\"0\"", "role=\"button\"", "aria-expanded=\"false\""}) {
      assertTrue("the head carries " + attribute + ": " + head.group(), head.group().contains(attribute));
    }
    Matcher controls = Pattern.compile("aria-controls=\"([^\"]+)\"").matcher(head.group());
    assertTrue("the head carries aria-controls: " + head.group(), controls.find());
    Matcher body = Pattern.compile("<div class=\"blockContent\"[^>]*>").matcher(source);
    assertTrue("the body keeps the blockContent hook", body.find());
    assertTrue("the body carries the id the head controls (" + controls.group(1) + "): " + body.group(),
      body.group().contains("id=\"" + controls.group(1) + "\""));
    assertTrue("the body still starts closed: " + body.group(), body.group().contains("display:none"));
    assertFalse("only one head per block", head.find());
  }

  // ---- CHG-SPECSECT-001-T07: groups come from the database, the row select, the escaping ---------------------------

  /** Whether the tag has a name attribute. Its FreeMarker directives are dropped first: their name is not HTML. */
  private static boolean hasNameAttribute(String tag) {
    return Pattern.compile("\\sname=").matcher(tag.replaceAll("\\[/?@[^\\]]*\\]", "")).find();
  }

  private static int countOccurrences(String text, String part) {
    int count = 0;
    int from = text.indexOf(part);
    while (from >= 0) {
      count++;
      from = text.indexOf(part, from + part.length());
    }
    return count;
  }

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
    String guard = source.substring(source.lastIndexOf("[#if isSpecificity]", select.start()), select.start());
    assertEquals("the select sits inside the isSpecificity guard (every inner #if is closed before it): " + guard,
      1, countOccurrences(guard, "[#if") - countOccurrences(guard, "[/#if]"));
    assertTrue("the select carries the stored key", select.group().contains("data-key=\"${storedKey}\""));
    assertFalse("the select has no name: only the script's hidden sectionAssignments input is posted (DD-5): "
      + select.group(), hasNameAttribute(select.group()));
    assertFalse("only one select per row", select.find());
    assertTrue("the inactive section is a disabled option", source.contains("disabled=\"disabled\""));
    assertTrue("the select has a label[for]",
      source.contains("<label class=\"spec-section-label\" for=\"spec-section-"));
  }

  @Test
  public void theSectionCellHasAPencilAndACancelButtonAndTheTextOutsideStrongAndSmall() throws IOException {
    String source = withoutComments();
    Matcher edit = Pattern.compile("<button[^>]*class=\"spec-section-edit\"[^>]*>").matcher(source);
    assertTrue("the pencil button must exist", edit.find());
    assertTrue("the pencil is type=button: " + edit.group(), edit.group().contains("type=\"button\""));
    assertFalse("the pencil has no name: " + edit.group(), hasNameAttribute(edit.group()));
    assertTrue("the pencil has an accessible name: " + edit.group(), edit.group().contains("aria-label=\""));
    Matcher cancel = Pattern.compile("<button[^>]*class=\"spec-section-cancel\"[^>]*>").matcher(source);
    assertTrue("the Cancel button must exist", cancel.find());
    assertTrue("Cancel is type=button: " + cancel.group(), cancel.group().contains("type=\"button\""));
    assertFalse("Cancel has no name: " + cancel.group(), hasNameAttribute(cancel.group()));
    assertTrue("the select carries the saved value", source.contains("data-saved=\"${savedValue}\""));
    int name = source.indexOf("class=\"spec-section-name\"");
    assertTrue("the section text span must exist", name > 0);
    assertTrue("the section text is not inside strong (the row search reads it)",
      source.lastIndexOf("<strong>", name) < source.lastIndexOf("</strong>", name)
        || source.lastIndexOf("<strong>", name) < 0);
    int smallOpen = source.lastIndexOf("<small>", name);
    assertTrue("the section text is not inside small (the row search reads small i)",
      smallOpen < 0 || smallOpen < source.lastIndexOf("</small>", name));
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
    assertFalse("the Only enabled checkbox is retired (FN-012)", source.contains("type=\"checkbox\""));
    assertFalse("no effect filter button remains (CHG-SPECSIMP-001 FN-001)", source.contains("spec-filter-effect"));
    assertFalse("no effect message is read by the template (FN-003)", source.contains("marloParameters.effect."));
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
    assertTrue("Clear all exists in the bar", source.contains("spec-filter-clear"));
    assertTrue("the empty state is rendered hidden",
      Pattern.compile("<div class=\"spec-empty\"[^>]* hidden>").matcher(source).find());
    assertTrue("Expand all and Collapse all exist",
      source.contains("spec-expand-all") && source.contains("spec-collapse-all"));
  }

  @Test
  public void theFilterBarIsATwoRowPanelWithAVisibleCountAndNoSummaryText() throws IOException {
    String source = withoutComments();
    assertTrue("row 1 holds the visible count", source.contains("spec-filter-count"));
    assertTrue("row 2 holds the Section label", source.contains("spec-filterbar-sections-label"));
    assertTrue("a section chip carries a decorative check icon",
      Pattern.compile("<svg[^>]*class=\"spec-chip-check\"[^>]*aria-hidden=\"true\"").matcher(source).find());
    assertTrue("a divider follows All sections", source.contains("spec-filter-divider"));
    assertFalse("no visible summary text remains (FN-004)", source.contains("spec-filter-summary-text"));
    Matcher clear = Pattern.compile("<button[^>]*spec-filter-clear[^>]*>").matcher(source);
    assertTrue("Clear all exists", clear.find());
    assertTrue("Clear all is rendered hidden: " + clear.group(), clear.group().contains(" hidden"));
    int summary = source.indexOf("class=\"spec-filter-summary\"");
    assertTrue("the summary live region exists", summary >= 0);
    String summaryBlock = source.substring(summary, source.indexOf("</div>", summary));
    assertFalse("Clear all sits outside the summary live region", summaryBlock.contains("spec-filter-clear"));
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

  // ---- CHG-SPECVIEW-001-T01: every thumbnail is a link, and the viewer is rendered once, after the form -------------

  @Test
  public void everyThumbnailIsALinkToItsFileAndTheViewerIsRenderedOnceAfterTheForm() throws IOException {
    String source = withoutComments();
    Matcher image = Pattern.compile("<img class=\"spec-preview-img\"").matcher(source);
    int images = 0;
    while (image.find()) {
      images++;
      int link = source.lastIndexOf("<a ", image.start());
      assertTrue("each thumbnail must sit inside an a.spec-preview-zoom link (FN-003)", link >= 0
        && source.lastIndexOf("</a>", image.start()) < link);
      String tag = source.substring(link, source.indexOf('>', link) + 1);
      assertTrue("the thumbnail link carries the spec-preview-zoom class: " + tag,
        tag.contains("class=\"spec-preview-zoom\""));
      assertTrue("the thumbnail link opens the file in a new tab: " + tag, tag.contains("target=\"_blank\""));
      assertTrue("the thumbnail link has an href: " + tag, tag.contains("href=\""));
    }
    assertEquals("the OFF and the ON thumbnail are the only preview images", 2, images);
    String viewer = "<dialog class=\"spec-preview-viewer\"";
    assertEquals("the viewer is rendered exactly once (DD-2)", 1, countOccurrences(source, viewer));
    assertTrue("the viewer sits after the form, never inside it (FN-004)",
      source.indexOf(viewer) > source.indexOf("[/@s.form]") && source.indexOf("[/@s.form]") > 0);
  }

  // ---- CHG-SUPREDES-001-T01d: sticky save bar ------------------------------------------------------------------

  /** The class attribute of every HTML element still open at the end of the given text, outermost first. */
  private static List<String> openElementClasses(String html) {
    List<String> open = new ArrayList<String>();
    Matcher tag = Pattern.compile("<(/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*)>").matcher(html);
    Pattern classAttribute = Pattern.compile("class=\"([^\"]*)\"");
    while (tag.find()) {
      String name = tag.group(2).toLowerCase();
      if (" hr br input img meta link ".contains(" " + name + " ") || tag.group(3).endsWith("/")) {
        continue;
      }
      if (tag.group(1).isEmpty()) {
        Matcher cls = classAttribute.matcher(tag.group(3));
        open.add(cls.find() ? cls.group(1) : "");
      } else if (!open.isEmpty()) {
        open.remove(open.size() - 1);
      }
    }
    return open;
  }

  @Test
  public void theSaveBarIsADirectChildOfTheFormAndNotInsideAButtonsWrapper() throws IOException {
    String source = withoutComments();
    assertTrue("the form carries the crpParametersForm class",
      Pattern.compile("\\[@s\\.form[^\\]]*cssClass=\"crpParametersForm\"").matcher(source).find());
    int bar = source.indexOf("class=\"crpp-saveBar\"");
    assertTrue("the save bar must exist", bar >= 0);
    int barTag = source.lastIndexOf('<', bar);
    for (String classes : openElementClasses(source.substring(0, barTag))) {
      assertFalse("the save bar must not sit inside an element with class buttons (global.js would float it): "
        + classes, Arrays.asList(classes.trim().split("\\s+")).contains("buttons"));
    }
    int formOpen = source.lastIndexOf("[@s.form", barTag);
    int formClose = source.indexOf("[/@s.form]", barTag);
    assertTrue("the save bar must be inside the form", formOpen >= 0 && formClose > barTag);
    assertEquals("the save bar must be a direct child of the form, but these elements are still open around it", 0,
      openElementClasses(source.substring(formOpen, barTag)).size());
    assertFalse("no div.buttons is left in the template", source.contains("class=\"buttons\""));
  }

  @Test
  public void theSaveControlKeepsItsNameAndIsTheOnlyOne() throws IOException {
    String source = withoutComments();
    Matcher save = Pattern.compile("\\[@s\\.submit[^\\]]*\\]").matcher(source);
    assertTrue("the Save control must be a s.submit", save.find());
    assertTrue("Save keeps name=\"save\" and button-save: " + save.group(),
      save.group().contains("name=\"save\"") && save.group().contains("cssClass=\"button-save\""));
    assertFalse("there is one Save control only", save.find());
  }

  @Test
  public void theLiveRegionAndTheSaveStateTextsAreInTheTemplateAndTheMessages() throws IOException {
    String source = withoutComments();
    assertTrue("the polite live region must exist",
      Pattern.compile("class=\"crpp-live[^\"]*\"[^>]*aria-live=\"polite\"").matcher(source).find());
    assertTrue("the state element must carry data-crpp-save-state=\"clean\"",
      source.contains("data-crpp-save-state=\"clean\""));
    String properties = new String(Files.readAllBytes(Paths.get("src/main/resources/global.properties")),
      StandardCharsets.UTF_8);
    for (String key : new String[] { "marloParameters.saveState.clean", "marloParameters.saveState.dirty" }) {
      assertTrue("the template reads " + key, source.contains("name=\"" + key + "\""));
      assertTrue("missing message " + key, properties.contains("\n" + key + "="));
    }
  }
}
