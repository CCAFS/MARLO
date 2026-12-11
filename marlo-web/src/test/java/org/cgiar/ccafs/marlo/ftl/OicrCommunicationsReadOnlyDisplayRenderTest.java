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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Companion to {@code OicrCommunicationsReadOnlyRenderTest}. Covers the clauses that test does not prove: the text a
 * read-only OICR shows for each filled publication (the paragraph, not the hidden input), and the absence of the
 * read-only <em>Not provided</em> placeholder while the rows are filled. Same template, same Struts view configuration.
 */
public class OicrCommunicationsReadOnlyDisplayRenderTest {

  private static final String MACROS = "/WEB-INF/global/macros/";

  private static final String PUBLICATION_ESCAPED = "Jane &lt;Doe&gt;";

  private static final String LINK = "https://example.org/a?x=1&y=2";

  private static final String NOT_PROVIDED_KEY = "project.deliverable.redesign.notProvided";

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

  /** Follows an OGNL-like path such as {@code expectedStudy.publications[1].name} through the model. */
  private static Object resolve(Map<String, Object> model, String path) {
    Object current = model;
    Matcher step = Pattern.compile("([^.\\[\\]]+)|\\[(\\d+)\\]").matcher(path);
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

  /** Renders the section for a study of type 1 with a blank and a filled row of each list, as the author test does. */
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

  /** The rows of both lists, without the template rows and the rest of the form. */
  private static String rows(String html) {
    return html.substring(html.indexOf("id=\"sec-links\""), html.indexOf("id=\"partnerUsers\""));
  }

  @Test
  public void readOnlyPublicationShowsItsValuesAsText() throws Exception {
    String rows = rows(render(false));
    for (String shown : new String[] {PUBLICATION_ESCAPED, "Lead", "CIAT"}) {
      assertTrue("the read-only publication must show " + shown + " as text in a paragraph: " + rows,
        Pattern.compile("<p>\\s*" + Pattern.quote(shown) + "\\s*</p>").matcher(rows).find());
    }
  }

  @Test
  public void readOnlyFilledRowsShowNoNotProvidedPlaceholder() throws Exception {
    String rows = rows(render(false));
    assertFalse("a filled read-only list must not show the Not provided paragraph: " + rows,
      rows.contains("dlf-roEmpty"));
    assertFalse("a filled read-only list must not carry the Not provided key: " + rows,
      rows.contains(NOT_PROVIDED_KEY));
  }
}
