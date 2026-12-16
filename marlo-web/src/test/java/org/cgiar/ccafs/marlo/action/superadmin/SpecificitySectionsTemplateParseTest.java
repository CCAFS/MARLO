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
