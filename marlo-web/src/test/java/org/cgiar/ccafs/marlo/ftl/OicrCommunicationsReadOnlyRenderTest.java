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

package org.cgiar.ccafs.marlo.ftl;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freemarker.cache.FileTemplateLoader;
import freemarker.core.Environment;
import freemarker.core.HTMLOutputFormat;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateDirectiveBody;
import freemarker.template.TemplateDirectiveModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import freemarker.template.TemplateModel;
import freemarker.template.TemplateScalarModel;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Guards the communications section of the OICR form ({@code oicrCommunications} in {@code studiesTemplates.ftl}).
 * A read-only form drops the blank rows, so each row must show its own value and not the one the index points at in
 * the unfiltered list; in edit mode every control keeps the name, id and value it had. The test renders the real
 * template, and the real {@code urlGlobalParams.ftl}, with the Struts view configuration.
 */
public class OicrCommunicationsReadOnlyRenderTest {

  private static final String MACROS = "/WEB-INF/global/macros/";

  private static final String LINK = "https://example.org/a?x=1&y=2";

  private static final String LINK_ESCAPED = "https://example.org/a?x=1&amp;y=2";

  private static final String PUBLICATION_ESCAPED = "Jane &lt;Doe&gt;";

  private static final Pattern INPUT = Pattern.compile("<input\\b([^>]*)>");

  private static final Pattern ATTRIBUTE = Pattern.compile("([a-zA-Z-]+)=\"([^\"]*)\"");

  private static final Pattern PATH_STEP = Pattern.compile("([^.\\[\\]]+)|\\[(\\d+)\\]");

  /** The {@code action} the macros read: no field is marked as changed and every list is empty. */
  public static class FakeAction {

    public Object changedField(String name) {
      return null;
    }

    public List<Object> getUserList(Object institutionId) {
      return Collections.emptyList();
    }

    public boolean hasSpecificities(String key) {
      return false;
    }
  }

  /** A {@code [@s.xxx]} tag: it writes what {@code text} gives it, and {@code url} renders its body for the include. */
  private static TemplateDirectiveModel tag(final String kind, final Map<String, Object> model) {
    return new TemplateDirectiveModel() {

      @Override
      public void execute(Environment env, Map params, TemplateModel[] loopVars, TemplateDirectiveBody body)
        throws TemplateException, IOException {
        if ("url".equals(kind)) {
          body.render(new StringWriter());
          env.getOut().write("/url");
        } else if ("text".equals(kind)) {
          env.getOut().write(((TemplateScalarModel) params.get("name")).getAsString());
        } else if ("property".equals(kind)) {
          String path = ((TemplateScalarModel) params.get("value")).getAsString();
          env.getOut().write(HTMLOutputFormat.INSTANCE.escapePlainText(String.valueOf(resolve(model, path))));
        }
      }
    };
  }

  /** Follows an OGNL-like path such as {@code expectedStudy.links[1].link} through the maps and lists of the model. */
  private static Object resolve(Map<String, Object> model, String path) {
    Object current = model;
    Matcher step = PATH_STEP.matcher(path);
    while (step.find() && current != null) {
      if (step.group(2) != null) {
        int index = Integer.parseInt(step.group(2));
        List<?> list = (List<?>) current;
        current = index < list.size() ? list.get(index) : null;
      } else {
        current = ((Map<?, ?>) current).get(step.group(1));
      }
    }
    return current == null ? "" : current;
  }

  /** The view configuration as Struts 6.8 builds it, with the template errors rethrown. */
  private static Configuration configuration() throws IOException {
    Configuration configuration = new Configuration(Configuration.VERSION_2_3_28);
    configuration.setDefaultEncoding(StandardCharsets.UTF_8.name());
    configuration.setLocalizedLookup(false);
    configuration.setWhitespaceStripping(true);
    configuration.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
    configuration.setOutputFormat(HTMLOutputFormat.INSTANCE);
    configuration.setTagSyntax(Configuration.SQUARE_BRACKET_TAG_SYNTAX);
    configuration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
    File webapp = new File("src/main/webapp");
    assertTrue("the webapp folder must exist: " + webapp.getAbsolutePath(), webapp.isDirectory());
    configuration.setTemplateLoader(new FileTemplateLoader(webapp));
    configuration.addAutoImport("customForm", MACROS + "forms.ftl");
    return configuration;
  }

  private static Map<String, Object> map(String... pairs) {
    Map<String, Object> map = new LinkedHashMap<>();
    for (int i = 0; i < pairs.length; i += 2) {
      map.put(pairs[i], pairs[i + 1]);
    }
    return map;
  }

  /** Renders the section for a study of type 1 with a blank and a filled row of each list. */
  private static String render(boolean editable) throws IOException, TemplateException {
    Map<String, Object> model = new HashMap<>();
    Map<String, Object> study = new HashMap<>();
    study.put("links", Arrays.asList(map("link", ""), map("link", LINK)));
    study.put("publications", Arrays.asList(map("name", "", "position", "", "affiliation", ""),
      map("name", "Jane <Doe>", "position", "Lead", "affiliation", "CIAT")));
    study.put("projectExpectedStudyInfo", Collections.singletonMap("studyType", Collections.singletonMap("id", 1)));
    model.put("expectedStudy", study);
    Map<String, Object> s = new HashMap<>();
    for (String kind : new String[] {"text", "url", "property", "param", "fielderror", "select"}) {
      s.put(kind, tag(kind, model));
    }
    model.put("s", s);
    model.put("action", new FakeAction());
    model.put("partners", Collections.emptyList());
    model.put("crpSession", "crp");
    model.put("baseUrl", "/base");
    model.put("baseUrlCdn", "/cdn");
    model.put("editable", editable);
    model.put("logged", true);
    Template template = new Template("section", new StringReader("[#import \"" + MACROS + "studiesTemplates.ftl\" "
      + "as studies /][@studies.oicrCommunications element=expectedStudy name=\"expectedStudy\" /]"), configuration());
    Writer out = new StringWriter();
    template.process(model, out);
    return out.toString().replaceAll("(?s)<!--.*?-->", "");
  }

  /** The inputs of the links and publications rows, as name to value, with their ids checked against the names. */
  private static Map<String, String> rowInputs(String html) {
    Map<String, String> inputs = new LinkedHashMap<>();
    Matcher tag = INPUT.matcher(html);
    while (tag.find()) {
      Map<String, String> attributes = new HashMap<>();
      Matcher attribute = ATTRIBUTE.matcher(tag.group(1));
      while (attribute.find()) {
        attributes.put(attribute.group(1), attribute.group(2));
      }
      String name = attributes.get("name");
      if (name.startsWith("expectedStudy.links[") || name.startsWith("expectedStudy.publications[")) {
        assertTrue("an id, when there is one, is the name: " + tag.group(),
          attributes.get("id") == null || name.equals(attributes.get("id")));
        inputs.put(name, attributes.get("value"));
      }
    }
    return inputs;
  }

  /** The rows of both lists, without the template rows and the rest of the form. */
  private static String rows(String html) {
    return html.substring(html.indexOf("id=\"sec-links\""), html.indexOf("id=\"partnerUsers\""));
  }

  private static int count(String html, String text) {
    return html.split(Pattern.quote(text), -1).length - 1;
  }

  @Test
  public void readOnlyLinkShowsItsOwnValue() throws Exception {
    String html = render(false);
    assertEquals("the one filled link keeps its value, escaped once", LINK_ESCAPED,
      rowInputs(html).get("expectedStudy.links[0].link"));
    assertTrue("the link is shown", Pattern.compile("<p>\\s*" + Pattern.quote(LINK_ESCAPED) + "\\s*</p>")
      .matcher(html).find());
  }

  @Test
  public void readOnlyPublicationShowsItsOwnValues() throws Exception {
    Map<String, String> inputs = rowInputs(render(false));
    assertEquals(PUBLICATION_ESCAPED, inputs.get("expectedStudy.publications[0].name"));
    assertEquals("Lead", inputs.get("expectedStudy.publications[0].position"));
    assertEquals("CIAT", inputs.get("expectedStudy.publications[0].affiliation"));
  }

  @Test
  public void readOnlyHasNoPlaceholderAndNoBlankRow() throws Exception {
    String rows = rows(render(false));
    assertEquals("one link row: the blank link is dropped", 1, count(rows, "studyLink ocf-link"));
    assertEquals("one publication row: the blank publication is dropped", 1, count(rows, "studyPublication ocf-pub"));
    assertFalse("a filled row must not show the Prefilled if available placeholder", rows.contains("fieldEmpty"));
  }

  @Test
  public void editModeKeepsNamesIdsAndValues() throws Exception {
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("expectedStudy.links[0].id", "");
    expected.put("expectedStudy.links[0].link", "");
    expected.put("expectedStudy.links[1].id", "");
    expected.put("expectedStudy.links[1].link", LINK_ESCAPED);
    expected.put("expectedStudy.publications[0].id", "");
    for (String field : new String[] {"name", "position", "affiliation"}) {
      expected.put("expectedStudy.publications[0]." + field, "");
    }
    expected.put("expectedStudy.publications[1].id", "");
    expected.put("expectedStudy.publications[1].name", PUBLICATION_ESCAPED);
    expected.put("expectedStudy.publications[1].position", "Lead");
    expected.put("expectedStudy.publications[1].affiliation", "CIAT");
    assertEquals(expected, rowInputs(render(true)));
  }

  @Test
  public void studiesTemplatesParses() throws Exception {
    assertNotNull(configuration().getTemplate(MACROS + "studiesTemplates.ftl"));
  }
}
