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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freemarker.core.HTMLOutputFormat;
import freemarker.core.ParseException;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * CHG-SPECSECT-001-T06 (FreeMarker parse-only gate): the sections screen is parsed by FreeMarker's own parser,
 * configured as Struts 6.8 configures it for every MARLO view (incompatible improvements 2.3.28, HTML output format,
 * auto-escaping enabled if the format defaults to it) with the square-bracket tag syntax. Nothing of the screen is
 * rendered, so a red test here means the template cannot be loaded at all (the CHG-PARTUNIT-001 T07 defect class).
 * <p>
 * Escaping (SEC-002, design section 7.3): under that policy FreeMarker escapes every interpolation, in text and in
 * attribute values, and the explicit {@code ?html} the design names is itself a parse error. The source checks below
 * therefore guard the real mechanism: no interpolation of a section name or description may opt out of the
 * auto-escaping, and none may use the rejected built-in. Rendering is proven in T12.
 */
public class SpecificitySectionsTemplateParseTest {

  private static final Path TEMPLATE =
    Paths.get("src/main/webapp/WEB-INF/global/views/superadmin/specificitySections.ftl");

  private static final Path FORMS = Paths.get("src/main/webapp/WEB-INF/global/macros/forms.ftl");

  private static final Pattern INTERPOLATION = Pattern.compile("\\$\\{[^}]*\\}");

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

  private static String readTemplate() throws IOException {
    assertTrue("the template must exist: " + TEMPLATE, Files.isRegularFile(TEMPLATE));
    return new String(Files.readAllBytes(TEMPLATE), StandardCharsets.UTF_8);
  }

  /** The text of every interpolation, comments removed, so the checks read what FreeMarker would evaluate. */
  private static List<String> interpolations(String source) {
    String withoutComments = source.replaceAll("(?s)\\[#--.*?--\\]", "");
    List<String> found = new ArrayList<String>();
    Matcher matcher = INTERPOLATION.matcher(withoutComments);
    while (matcher.find()) {
      found.add(matcher.group());
    }
    return found;
  }

  @Test
  public void theSectionsScreenParses() throws IOException {
    try {
      Template template = new Template("/WEB-INF/global/views/superadmin/specificitySections.ftl",
        new StringReader(readTemplate()), strutsLikeConfiguration());
      assertEquals("the parsed template is HTML output", HTMLOutputFormat.INSTANCE, template.getOutputFormat());
    } catch (ParseException e) {
      fail("specificitySections.ftl does not parse, so the screen cannot load: " + e.getMessage());
    }
  }

  @Test
  public void theHarnessEscapesAnInterpolationInTextAndInAnAttribute() throws IOException, TemplateException {
    Template template = new Template("inline", new StringReader("[#ftl]\n<i title=\"${v}\">${v}</i>"),
      strutsLikeConfiguration());
    Map<String, Object> model = new HashMap<String, Object>();
    model.put("v", "<script>\"x\"</script>");
    StringWriter out = new StringWriter();
    template.process(model, out);
    assertFalse(out.toString(), out.toString().contains("<script>"));
    assertTrue(out.toString(), out.toString().contains("&lt;script&gt;&quot;x&quot;&lt;/script&gt;"));
  }

  @Test
  public void everyNameAndDescriptionInterpolationKeepsTheAutoEscaping() throws IOException {
    String source = readTemplate();
    String withoutComments = source.replaceAll("(?s)\\[#--.*?--\\]", "");
    int descriptions = 0;
    for (String expression : interpolations(source)) {
      if (expression.contains("section.description")) {
        descriptions++;
      }
    }
    assertEquals("the description of a section is interpolated once, in the template", 1, descriptions);
    // The code and the name go through the customForm.input macro, as the value argument
    assertEquals("the name of a section is passed once to the macro", 1,
      count(withoutComments, "value=(section.name)"));
    assertEquals("the code of a section is passed once to the macro", 1,
      count(withoutComments, "value=(section.code)"));
    for (String forbidden : new String[] { "?html", "?no_esc", "?noEsc", "noautoesc", "output_format" }) {
      assertFalse("the template must not use " + forbidden + ": it opts out of, or breaks, the auto-escaping",
        withoutComments.contains(forbidden));
    }
  }

  @Test
  public void theMacroThatRendersTheNameKeepsTheAutoEscaping() throws IOException {
    String forms = new String(Files.readAllBytes(FORMS), StandardCharsets.UTF_8);
    int start = forms.indexOf("[#macro input ");
    int end = forms.indexOf("[#macro ", start + 1);
    assertTrue("the input macro must exist in forms.ftl", start >= 0 && end > start);
    String macro = forms.substring(start, end);
    assertTrue("the macro reads the value through an interpolation", macro.contains("${value}"));
    assertTrue("the macro renders the server-side field error", macro.contains("fielderror"));
    for (String forbidden : new String[] { "?no_esc", "?noEsc", "noautoesc" }) {
      assertFalse("the input macro must not use " + forbidden, macro.contains(forbidden));
    }
  }

  /** The template with its FreeMarker comments removed, so a hook named only in a comment never counts. */
  private static String sourceWithoutComments() throws IOException {
    return readTemplate().replaceAll("(?s)\\[#--.*?--\\]", "");
  }

  @Test
  public void everyHookThePageScriptFindsItsControlsByIsStillInTheTemplate() throws IOException {
    String source = sourceWithoutComments();
    // CHG-SUPREDES-001 P-5: the classes, the template row id and the field name prefix of specificitySections.js
    for (String hook : new String[] { "spsec-row", "spsec-up", "spsec-down", "spsec-switch", "spsec-add",
      "id=\"specificitySection-template\"", "sections[" }) {
      assertTrue("the page script finds a control by " + hook + ", the template must keep it", source.contains(hook));
    }
    // Each variant class sits beside its hook class on the same element, never in place of it
    assertTrue("the add control keeps spsec-add and takes the primary variant",
      Pattern.compile("class=\"[^\"]*spsec-btn--primary[^\"]*spsec-add[^\"]*\"").matcher(source).find());
    assertEquals("up and down buttons are ghost variants that keep their hook classes", 2,
      count(source, "class=\"spsec-btn spsec-btn--ghost spsec-move spsec-"));
  }

  @Test
  public void theSaveControlKeepsItsNameAndTheLoadingOverlayClass() throws IOException {
    String source = sourceWithoutComments();
    Matcher save = Pattern.compile("\\[@s\\.submit[^\\]]*\\]").matcher(source);
    assertTrue("the Save control must be a s.submit", save.find());
    assertTrue("Save keeps name=\"save\" and button-save (global.js binds the loading overlay to it): " + save.group(),
      save.group().contains("name=\"save\"") && save.group().contains("cssClass=\"button-save\""));
    assertFalse("there is one Save control only", save.find());
  }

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
    String source = sourceWithoutComments();
    int bar = source.indexOf("class=\"spsec-saveBar\"");
    assertTrue("the save bar must exist", bar >= 0);
    // The element that holds the bar opens at the "<" before its class attribute: look only at what precedes it
    int barTag = source.lastIndexOf('<', bar);
    for (String classes : openElementClasses(source.substring(0, barTag))) {
      assertFalse("the save bar must not sit inside an element with class buttons (global.js would float it): "
        + classes, Arrays.asList(classes.trim().split("\\s+")).contains("buttons"));
    }
    // The form comes from the s.form macro: the bar is a direct child when no HTML element opened after it is open
    int formOpen = source.lastIndexOf("[@s.form", barTag);
    int formClose = source.indexOf("[/@s.form]", barTag);
    assertTrue("the save bar must be inside the form", formOpen >= 0 && formClose > barTag);
    assertEquals("the save bar must be a direct child of the form, but these elements are still open around it", 0,
      openElementClasses(source.substring(formOpen, barTag)).size());
  }

  @Test
  public void theLiveRegionAndTheSaveStateTextsAreInTheTemplate() throws IOException {
    String source = sourceWithoutComments();
    assertTrue("the polite live region must exist",
      Pattern.compile("class=\"spsec-live[^\"]*\"[^>]*aria-live=\"polite\"").matcher(source).find());
    assertTrue("the state element must carry the data-spsec-save-state attribute",
      source.contains("data-spsec-save-state="));
    assertTrue("the clean text is an i18n key", source.contains("name=\"specificitySections.saveState.clean\""));
    assertTrue("the dirty text is an i18n key", source.contains("name=\"specificitySections.saveState.dirty\""));
  }

  private static int count(String text, String needle) {
    int total = 0;
    int from = text.indexOf(needle);
    while (from >= 0) {
      total++;
      from = text.indexOf(needle, from + needle.length());
    }
    return total;
  }
}
