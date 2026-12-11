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
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import freemarker.cache.FileTemplateLoader;
import freemarker.cache.MultiTemplateLoader;
import freemarker.cache.StringTemplateLoader;
import freemarker.cache.TemplateLoader;
import freemarker.core.Environment;
import freemarker.core.HTMLOutputFormat;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateDirectiveBody;
import freemarker.template.TemplateDirectiveModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateModel;
import freemarker.template.TemplateScalarModel;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Guards the OICR list ({@code projectStudies.ftl}) against a {@code projectID} that is text. When Struts cannot
 * convert the parameter (it was sent more than once), the action returns INPUT and this page gets the raw request text
 * instead of the long; comparing an OICR's project id with it threw "Can't compare values of these types" and
 * studies.do answered 500 (aiccratest, 2026-12-10). The test renders the real template with {@code projectID} as text,
 * stubbing only the shared page parts it includes, and records every template error instead of stopping at the first.
 */
public class ProjectStudiesProjectIdRenderTest {

  private static final String TEMPLATE = "WEB-INF/crp/views/projects/projectStudies.ftl";

  private static final long CLUSTER_ID = 102079L;

  private static final List<String> STUBBED_PAGES = Arrays.asList("WEB-INF/global/pages/header.ftl",
    "WEB-INF/global/pages/main-menu.ftl", "WEB-INF/crp/views/projects/menu-projects.ftl",
    "WEB-INF/crp/views/projects/messages-projects.ftl", "WEB-INF/global/pages/footer.ftl");

  /** The {@code action} the page reads: the text key itself, and no specificity on. */
  public static class FakeAction {

    public String getText(String key) {
      return key;
    }

    public boolean hasSpecificities(String key) {
      return false;
    }
  }

  /** A {@code [@s.xxx]} tag: {@code text} writes its key, {@code url} a fixed path, {@code param} nothing. */
  private static TemplateDirectiveModel tag(final String kind) {
    return new TemplateDirectiveModel() {

      @Override
      public void execute(Environment env, Map params, TemplateModel[] loopVars, TemplateDirectiveBody body)
        throws TemplateException, IOException {
        if ("url".equals(kind)) {
          if (body != null) {
            body.render(new StringWriter());
          }
          env.getOut().write("/url");
        } else if ("text".equals(kind)) {
          env.getOut().write(((TemplateScalarModel) params.get("name")).getAsString());
        }
      }
    };
  }

  private static Map<String, Object> map(Object... keysAndValues) {
    Map<String, Object> map = new HashMap<>();
    for (int i = 0; i < keysAndValues.length; i += 2) {
      map.put((String) keysAndValues[i], keysAndValues[i + 1]);
    }
    return map;
  }

  /** Renders the page with {@code projectID} as given and returns the output; template errors go to {@code errors}. */
  private static String render(Object projectId, final List<TemplateException> errors) throws Exception {
    Configuration configuration = new Configuration(Configuration.VERSION_2_3_28);
    configuration.setDefaultEncoding(StandardCharsets.UTF_8.name());
    configuration.setLocalizedLookup(false);
    configuration.setWhitespaceStripping(true);
    configuration.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
    configuration.setOutputFormat(HTMLOutputFormat.INSTANCE);
    configuration.setTagSyntax(Configuration.SQUARE_BRACKET_TAG_SYNTAX);
    configuration.setTemplateExceptionHandler((exception, env, out) -> errors.add(exception));
    File webapp = new File("src/main/webapp");
    assertTrue("the webapp folder must exist: " + webapp.getAbsolutePath(), webapp.isDirectory());
    StringTemplateLoader stubs = new StringTemplateLoader();
    for (String page : STUBBED_PAGES) {
      stubs.putTemplate(page, "");
    }
    configuration
      .setTemplateLoader(new MultiTemplateLoader(new TemplateLoader[] {stubs, new FileTemplateLoader(webapp)}));
    configuration.addAutoImport("customForm", "/WEB-INF/global/macros/forms.ftl");

    Map<String, Object> cluster = map("id", CLUSTER_ID);
    Map<String, Object> ownStudy = map("id", 3705L, "project", cluster);
    Map<String, Object> sharedStudy = map("id", 3700L, "project", map("id", 102084L));

    Map<String, Object> model = new HashMap<>();
    model.put("action", new FakeAction());
    model.put("actionName", "AICCRA/studies");
    model.put("crpSession", "AICCRA");
    model.put("namespace", "/projects");
    model.put("baseUrl", "");
    model.put("baseUrlMedia", "");
    model.put("baseUrlCdn", "");
    model.put("canEdit", Boolean.TRUE);
    model.put("editable", Boolean.TRUE);
    model.put("project", cluster);
    model.put("projectID", projectId);
    model.put("projectStudies", Arrays.asList(ownStudy, sharedStudy));
    model.put("projectOldStudies", Collections.emptyList());
    model.put("actualPhase", map("id", 431L, "name", "AR", "year", 2026, "editable", Boolean.TRUE));
    model.put("s", map("url", tag("url"), "text", tag("text"), "param", tag("param")));

    Template template = configuration.getTemplate(TEMPLATE);
    Writer out = new StringWriter();
    template.process(model, out);
    return out.toString();
  }

  /** The template errors whose failing expression reads projectID. */
  private static List<String> projectIdErrors(List<TemplateException> errors) {
    List<String> found = new ArrayList<>();
    for (TemplateException error : errors) {
      String blamed = error.getBlamedExpressionString();
      boolean blamesProjectId = blamed != null && blamed.contains("projectID");
      if (blamesProjectId || String.valueOf(error.getMessage()).contains("projectID")) {
        found.add(error.getMessageWithoutStackTop());
      }
    }
    return found;
  }

  @Test
  public void projectIdAsTextRendersLikeTheNumber() throws Exception {
    List<TemplateException> errors = new ArrayList<>();
    String html = render(String.valueOf(CLUSTER_ID), errors);

    assertEquals("no template error may come from projectID being text", Collections.emptyList(),
      projectIdErrors(errors));
    assertTrue("the list carries the cluster id as a plain number",
      html.contains("data-project-id=\"" + CLUSTER_ID + "\""));
  }

  @Test
  public void projectIdAsNumberStillRenders() throws Exception {
    List<TemplateException> errors = new ArrayList<>();
    String html = render(Long.valueOf(CLUSTER_ID), errors);

    assertEquals(Collections.emptyList(), projectIdErrors(errors));
    assertTrue(html.contains("data-project-id=\"" + CLUSTER_ID + "\""));
  }
}
