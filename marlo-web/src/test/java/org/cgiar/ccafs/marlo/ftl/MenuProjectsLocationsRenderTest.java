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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guards the project menu ({@code menu-projects.ftl}) for the {@code project_locations_section_hidden} specificity
 * (CHG-LOCSPEC-001). The real template is rendered for an open project (Open for Project Leaders is on): with the flag
 * on the Locations item and its entry in {@code #sectionsForChecking} must be gone, with it off both must be there. In
 * both cases the General Information and Partners items must still render, which proves the menu was drawn at all.
 */
public class MenuProjectsLocationsRenderTest {

  private static final String TEMPLATE = "WEB-INF/crp/views/projects/menu-projects.ftl";

  private static final long PROJECT_ID = 102079L;

  /** The project info the menu reads: an open project that is not administrative and has no cluster type. */
  public static class FakeProjectInfo {

    public boolean isProjectEditLeader() {
      return true;
    }

    public boolean getAdministrative() {
      return false;
    }
  }

  /** The project the menu reads. */
  public static class FakeProject {

    public long getId() {
      return PROJECT_ID;
    }

    public FakeProjectInfo getProjectInfo() {
      return new FakeProjectInfo();
    }
  }

  /** The {@code action} the menu reads: the text key itself, the given hidden flag and nothing else on. */
  public static class FakeAction {

    private final boolean locationsHidden;

    public FakeAction(boolean locationsHidden) {
      this.locationsHidden = locationsHidden;
    }

    public String getText(String key) {
      return key;
    }

    public boolean hasSpecificities(String key) {
      return false;
    }

    public boolean isProjectLocationsSectionHidden() {
      return locationsHidden;
    }

    public boolean isProjectCrpOrPlatform(long projectId) {
      return true;
    }

    public boolean isProjectCenter(long projectId) {
      return false;
    }

    public boolean getProjectSectionStatus(String section, Object projectId) {
      return false;
    }

    public boolean getAutoSaveFilePath(String className, String section, long projectId) {
      return false;
    }

    public boolean isProjectSubmitted(Object projectId) {
      return false;
    }

    public boolean hasPersmissionSubmit(Object projectId) {
      return false;
    }

    public boolean hasPersmissionUnSubmit(Object projectId) {
      return false;
    }

    public boolean canAccessSuperAdmin() {
      return false;
    }

    public String crpActivitesModule() {
      return "crp_activities_module";
    }

    public String feedbackModule() {
      return "feedback_module";
    }

    public String changedField(String name) {
      return null;
    }
  }

  /**
   * A non-superadmin with the submit permission on a cluster whose every section is complete except Locations,
   * which was never filled in.
   */
  public static class CompleteExceptLocationsAction extends FakeAction {

    public CompleteExceptLocationsAction(boolean locationsHidden) {
      super(locationsHidden);
    }

    @Override
    public boolean getProjectSectionStatus(String section, Object projectId) {
      return !"locations".equals(section);
    }

    @Override
    public boolean hasPersmissionSubmit(Object projectId) {
      return true;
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

  /** Renders the menu with the flag as given and returns the output; template errors go to {@code errors}. */
  private static String render(boolean locationsHidden, final List<TemplateException> errors) throws Exception {
    return render(new FakeAction(locationsHidden), errors);
  }

  /** Renders the menu against the given {@code action} and returns the output. */
  private static String render(FakeAction action, final List<TemplateException> errors) throws Exception {
    Configuration configuration = new Configuration(Configuration.VERSION_2_3_28);
    configuration.setDefaultEncoding(StandardCharsets.UTF_8.name());
    configuration.setLocalizedLookup(false);
    configuration.setWhitespaceStripping(true);
    configuration.setAutoEscapingPolicy(Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY);
    configuration.setOutputFormat(HTMLOutputFormat.INSTANCE);
    configuration.setTagSyntax(Configuration.SQUARE_BRACKET_TAG_SYNTAX);
    // As in src/main/resources/freemarker.properties, so ids render without grouping separators.
    configuration.setNumberFormat("0.####");
    configuration.setTemplateExceptionHandler((exception, env, out) -> errors.add(exception));
    File webapp = new File("src/main/webapp");
    assertTrue("the webapp folder must exist: " + webapp.getAbsolutePath(), webapp.isDirectory());
    StringTemplateLoader stubs = new StringTemplateLoader();
    stubs.putTemplate("WEB-INF/global/pages/urlGlobalParams.ftl", "");
    stubs.putTemplate("WEB-INF/global/macros/discardChangesPopup.ftl", "");
    configuration
      .setTemplateLoader(new MultiTemplateLoader(new TemplateLoader[] {stubs, new FileTemplateLoader(webapp)}));
    configuration.addAutoImport("customForm", "/WEB-INF/global/macros/forms.ftl");

    Map<String, Object> model = new HashMap<>();
    model.put("action", action);
    model.put("crpSession", "AICCRA");
    model.put("baseUrl", "");
    model.put("baseUrlMedia", "");
    model.put("baseUrlCdn", "");
    model.put("canEdit", Boolean.TRUE);
    model.put("centerGlobalUnit", Boolean.FALSE);
    model.put("reportingActive", Boolean.FALSE);
    model.put("upKeepActive", Boolean.FALSE);
    model.put("UpKeepActive", Boolean.FALSE);
    model.put("phaseOne", Boolean.FALSE);
    model.put("crpClosed", Boolean.FALSE);
    model.put("canSwitchProject", Boolean.FALSE);
    model.put("canEditPhase", Boolean.TRUE);
    model.put("currentStage", "description");
    model.put("project", new FakeProject());
    model.put("projectID", PROJECT_ID);
    model.put("currentCrp", Collections.singletonMap("acronym", "AICCRA"));
    model.put("config", Collections.singletonMap("production", Boolean.TRUE));
    model.put("customJS", Collections.emptyList());
    Map<String, Object> directives = new HashMap<>();
    directives.put("url", tag("url"));
    directives.put("text", tag("text"));
    directives.put("param", tag("param"));
    for (String quiet : new String[] {"fielderror", "property", "textarea", "hidden", "radio", "checkbox"}) {
      directives.put(quiet, tag("param"));
    }
    model.put("s", directives);

    Template template = configuration.getTemplate(TEMPLATE);
    Writer out = new StringWriter();
    template.process(model, out);
    return out.toString();
  }

  /** The comma separated text inside the hidden {@code #sectionsForChecking} span. */
  private static String sectionsForChecking(String html) {
    String open = "<span id=\"sectionsForChecking\" style=\"display:none\">";
    int start = html.indexOf(open);
    assertTrue("the menu must render #sectionsForChecking", start >= 0);
    start += open.length();
    return html.substring(start, html.indexOf("</span>", start));
  }

  @Test
  public void flagOnHidesTheLocationsItemAndItsCheck() throws Exception {
    List<TemplateException> errors = new ArrayList<>();
    String html = render(true, errors);

    assertEquals("the menu must render without template errors", Collections.emptyList(), errors);
    assertTrue("the menu was drawn: description is present", html.contains("id=\"menu-description\""));
    assertTrue("the menu was drawn: partners is present", html.contains("id=\"menu-partners\""));
    assertFalse("the Locations item must be gone", html.contains("id=\"menu-locations\""));
    String sections = sectionsForChecking(html);
    assertTrue("description stays in #sectionsForChecking: " + sections, sections.contains("description"));
    assertTrue("partners stays in #sectionsForChecking: " + sections, sections.contains("partners"));
    assertFalse("locations must leave #sectionsForChecking: " + sections, sections.contains("locations"));
  }

  @Test
  public void flagOffKeepsTheLocationsItemAndItsCheck() throws Exception {
    List<TemplateException> errors = new ArrayList<>();
    String html = render(false, errors);

    assertEquals("the menu must render without template errors", Collections.emptyList(), errors);
    assertTrue("the menu was drawn: description is present", html.contains("id=\"menu-description\""));
    assertTrue("the Locations item must be there", html.contains("id=\"menu-locations\""));
    String sections = sectionsForChecking(html);
    assertTrue("locations stays in #sectionsForChecking: " + sections, sections.contains("locations"));
    assertTrue("partners stays in #sectionsForChecking: " + sections, sections.contains("partners"));
  }

  /** The opening tag of the non-superadmin submit link. */
  private static String submitLink(String html) {
    int start = html.indexOf("<a id=\"submitProject-" + PROJECT_ID + "\" class=\"projectSubmitButton");
    assertTrue("the menu must render the submit link", start >= 0);
    return html.substring(start, html.indexOf(">", start));
  }

  @Test
  public void flagOnLetsACompleteClusterBeSubmittedWithoutLocations() throws Exception {
    List<TemplateException> errors = new ArrayList<>();
    String html = render(new CompleteExceptLocationsAction(true), errors);

    assertEquals("the menu must render without template errors", Collections.emptyList(), errors);
    assertTrue("the submit link must be shown: " + submitLink(html), submitLink(html).contains("display:flex"));
    assertFalse("the check button is not offered on a complete cluster",
      html.contains("id=\"validateProject-" + PROJECT_ID + "\""));
  }

  @Test
  public void flagOffKeepsTheSubmitLinkHiddenWhileLocationsIsIncomplete() throws Exception {
    List<TemplateException> errors = new ArrayList<>();
    String html = render(new CompleteExceptLocationsAction(false), errors);

    assertEquals("the menu must render without template errors", Collections.emptyList(), errors);
    assertTrue("the submit link must stay hidden: " + submitLink(html), submitLink(html).contains("display:none"));
    assertTrue("the check button is offered while Locations is incomplete",
      html.contains("id=\"validateProject-" + PROJECT_ID + "\""));
  }
}
